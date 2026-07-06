package com.ruoyi.web.controller.fitness;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 打卡成就模块
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/checkin")
public class FitnessCheckinController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 查询打卡列表（分页）
     */
    @PreAuthorize("@ss.hasPermi('fitness:checkin:list')")
    @GetMapping("/list")
    public TableDataInfo list()
    {
        startPage();
        Long userId = SecurityUtils.getUserId();
        String sql = "SELECT * FROM fitness_checkin WHERE user_id = ? ORDER BY checkin_date DESC";
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, userId);
        return getDataTable(list);
    }

    /**
     * 新增打卡
     */
    @PreAuthorize("@ss.hasPermi('fitness:checkin:list')")
    @Log(title = "新增打卡", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();

        // 检查今天是否已打卡
        String checkSql = "SELECT COUNT(*) FROM fitness_checkin WHERE user_id = ? AND checkin_date = ?";
        String checkinDate = params.get("checkinDate") != null ? params.get("checkinDate").toString() : LocalDate.now().toString();
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId, checkinDate);
        if (count != null && count > 0)
        {
            return error("今天已经打卡过了");
        }

        // 写入打卡记录
        String insertSql = "INSERT INTO fitness_checkin (user_id, checkin_date, exercise_type, exercise_duration_min, "
                + "calories_burned, feeling, notes, photo_url, create_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(insertSql,
                userId,
                checkinDate,
                params.getOrDefault("exerciseType", ""),
                params.getOrDefault("exerciseDurationMin", 0),
                params.getOrDefault("caloriesBurned", 0),
                params.getOrDefault("feeling", ""),
                params.getOrDefault("notes", ""),
                params.getOrDefault("photoUrl", ""),
                LocalDateTime.now());

        return success("打卡成功");
    }

    /**
     * 打卡统计
     */
    @PreAuthorize("@ss.hasPermi('fitness:checkin:list')")
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        Long userId = SecurityUtils.getUserId();

        // 总打卡天数
        String totalSql = "SELECT COUNT(DISTINCT checkin_date) FROM fitness_checkin WHERE user_id = ?";
        Integer totalDays = jdbcTemplate.queryForObject(totalSql, Integer.class, userId);

        // 本周开始和结束日期
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        String weekSql = "SELECT COUNT(DISTINCT checkin_date) FROM fitness_checkin WHERE user_id = ? AND checkin_date >= ? AND checkin_date <= ?";
        Integer weekDays = jdbcTemplate.queryForObject(weekSql, Integer.class, userId, weekStart.toString(), today.toString());

        // 本月
        LocalDate monthStart = today.withDayOfMonth(1);
        String monthSql = "SELECT COUNT(DISTINCT checkin_date) FROM fitness_checkin WHERE user_id = ? AND checkin_date >= ? AND checkin_date <= ?";
        Integer monthDays = jdbcTemplate.queryForObject(monthSql, Integer.class, userId, monthStart.toString(), today.toString());

        // 总卡路里
        String calorieSql = "SELECT COALESCE(SUM(calories_burned), 0) FROM fitness_checkin WHERE user_id = ?";
        Long totalCalories = jdbcTemplate.queryForObject(calorieSql, Long.class, userId);

        // 总运动分钟
        String minuteSql = "SELECT COALESCE(SUM(exercise_duration_min), 0) FROM fitness_checkin WHERE user_id = ?";
        Long totalMinutes = jdbcTemplate.queryForObject(minuteSql, Long.class, userId);

        // 计算连续打卡天数
        Integer streakDays = calcStreakDays(userId, today);

        Map<String, Object> result = new HashMap<>();
        result.put("totalDays", totalDays != null ? totalDays : 0);
        result.put("streakDays", streakDays);
        result.put("weekDays", weekDays != null ? weekDays : 0);
        result.put("monthDays", monthDays != null ? monthDays : 0);
        result.put("totalCalories", totalCalories != null ? totalCalories : 0);
        result.put("totalMinutes", totalMinutes != null ? totalMinutes : 0);

        return success(result);
    }

    /**
     * 用户成就列表（含progress百分比）
     */
    @PreAuthorize("@ss.hasPermi('fitness:checkin:list')")
    @GetMapping("/achievements")
    public AjaxResult achievements()
    {
        Long userId = SecurityUtils.getUserId();

        // 获取用户已解锁的成就
        String unlockedSql = "SELECT achievement_id, progress FROM fitness_user_achievement WHERE user_id = ?";
        Map<Long, Integer> unlockedMap = new HashMap<>();
        List<Map<String, Object>> unlockedList = jdbcTemplate.queryForList(unlockedSql, userId);
        for (Map<String, Object> row : unlockedList)
        {
            Long achId = ((Number) row.get("achievement_id")).longValue();
            Integer progress = ((Number) row.get("progress")).intValue();
            unlockedMap.put(achId, progress);
        }

        // 获取所有成就定义
        String achSql = "SELECT * FROM fitness_achievement ORDER BY id";
        List<Map<String, Object>> achievements = jdbcTemplate.queryForList(achSql);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> ach : achievements)
        {
            Long achId = ((Number) ach.get("id")).longValue();
            Map<String, Object> item = new HashMap<>();
            item.put("id", achId);
            item.put("name", ach.get("name"));
            item.put("description", ach.get("description"));
            item.put("icon", ach.get("icon"));
            item.put("conditionType", ach.get("condition_type"));
            item.put("conditionValue", ach.get("condition_value"));
            item.put("unlocked", unlockedMap.containsKey(achId));
            item.put("progress", unlockedMap.getOrDefault(achId, 0));
            result.add(item);
        }

        return success(result);
    }

    /**
     * 检测并解锁新成就
     */
    @PreAuthorize("@ss.hasPermi('fitness:checkin:list')")
    @Log(title = "检测成就", businessType = BusinessType.UPDATE)
    @PostMapping("/check-achievements")
    public AjaxResult checkAchievements()
    {
        Long userId = SecurityUtils.getUserId();
        List<Map<String, Object>> newAchievements = new ArrayList<>();

        // 获取总打卡天数
        String totalSql = "SELECT COUNT(DISTINCT checkin_date) FROM fitness_checkin WHERE user_id = ?";
        Integer totalDays = jdbcTemplate.queryForObject(totalSql, Integer.class, userId);
        totalDays = totalDays != null ? totalDays : 0;

        // 获取所有成就
        String achSql = "SELECT * FROM fitness_achievement";
        List<Map<String, Object>> allAchievements = jdbcTemplate.queryForList(achSql);

        // 已解锁成就
        String unlockedSql = "SELECT achievement_id FROM fitness_user_achievement WHERE user_id = ? AND progress >= 100";
        List<Long> unlockedIds = new ArrayList<>();
        List<Map<String, Object>> unlockedList = jdbcTemplate.queryForList(unlockedSql, userId);
        for (Map<String, Object> row : unlockedList)
        {
            unlockedIds.add(((Number) row.get("achievement_id")).longValue());
        }

        for (Map<String, Object> ach : allAchievements)
        {
            Long achId = ((Number) ach.get("id")).longValue();
            if (unlockedIds.contains(achId))
            {
                continue;
            }

            // 计算进度
            int progress = calculateProgress(ach, totalDays);
            if (progress >= 100)
            {
                // 插入或更新用户成就
                String upsertSql = "INSERT INTO fitness_user_achievement (user_id, achievement_id, progress, unlocked_time) "
                        + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE progress = ?, unlocked_time = ?";
                jdbcTemplate.update(upsertSql, userId, achId, progress, LocalDateTime.now(), progress, LocalDateTime.now());

                Map<String, Object> newAch = new HashMap<>();
                newAch.put("id", achId);
                newAch.put("name", ach.get("name"));
                newAch.put("description", ach.get("description"));
                newAch.put("icon", ach.get("icon"));
                newAchievements.add(newAch);
            }
            else
            {
                // 更新进度
                String updateProgressSql = "INSERT INTO fitness_user_achievement (user_id, achievement_id, progress) "
                        + "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE progress = ?";
                jdbcTemplate.update(updateProgressSql, userId, achId, progress, progress);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("newAchievements", newAchievements);
        result.put("newCount", newAchievements.size());
        return success(result);
    }

    /**
     * 计算成就进度
     */
    private int calculateProgress(Map<String, Object> achievement, int totalDays)
    {
        String conditionType = achievement.get("condition_type") != null ? achievement.get("condition_type").toString() : "";
        int conditionValue = achievement.get("condition_value") != null ? ((Number) achievement.get("condition_value")).intValue() : 1;
        if (conditionValue <= 0) conditionValue = 1;

        switch (conditionType)
        {
            case "total_checkins":
                return Math.min(100, totalDays * 100 / conditionValue);
            case "total_calories":
            case "total_minutes":
            default:
                return Math.min(100, totalDays * 100 / conditionValue);
        }
    }

    /**
     * 计算连续打卡天数
     */
    private int calcStreakDays(Long userId, LocalDate today)
    {
        int streak = 0;
        LocalDate checkDate = today;
        while (true)
        {
            String sql = "SELECT COUNT(*) FROM fitness_checkin WHERE user_id = ? AND checkin_date = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, checkDate.toString());
            if (count != null && count > 0)
            {
                streak++;
                checkDate = checkDate.minusDays(1);
            }
            else
            {
                break;
            }
        }
        return streak;
    }
}
