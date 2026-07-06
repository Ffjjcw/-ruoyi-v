package com.ruoyi.web.controller.fitness;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 数据看板+积分排名控制器 - 个人总览、图表数据、积分排名、月度报告
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/board")
public class FitnessBoardController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AIService aiService;

    /**
     * 个人总览
     * 总训练天数/总打卡/总积分/勋章数/体重变化
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/summary")
    public AjaxResult summary()
    {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> result = new HashMap<>();

        // 总训练天数
        Integer totalTrainDays = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT training_date) FROM fitness_training_record WHERE user_id = ?",
                Integer.class, userId);

        // 总打卡次数
        Integer totalCheckins = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fitness_checkin WHERE user_id = ?",
                Integer.class, userId);

        // 总积分
        Integer totalPoints = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(points), 0) FROM fitness_points WHERE user_id = ?",
                Integer.class, userId);

        // 勋章数（已解锁）
        Integer badgeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fitness_user_achievement WHERE user_id = ? AND progress >= 100",
                Integer.class, userId);

        // 体重变化（第一次记录 vs 最新记录）
        Double startWeight = null;
        Double currentWeight = null;
        Double weightChange = null;
        try
        {
            List<Map<String, Object>> firstWeight = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? AND weight IS NOT NULL "
                            + "ORDER BY create_time ASC LIMIT 1",
                    userId);
            List<Map<String, Object>> lastWeight = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? AND weight IS NOT NULL "
                            + "ORDER BY create_time DESC LIMIT 1",
                    userId);
            if (!firstWeight.isEmpty() && firstWeight.get(0).get("weight") != null)
            {
                startWeight = ((Number) firstWeight.get(0).get("weight")).doubleValue();
            }
            if (!lastWeight.isEmpty() && lastWeight.get(0).get("weight") != null)
            {
                currentWeight = ((Number) lastWeight.get(0).get("weight")).doubleValue();
            }
            if (startWeight != null && currentWeight != null)
            {
                weightChange = round2(currentWeight - startWeight);
            }
        }
        catch (Exception e)
        {
            logger.debug("获取体重变化数据失败: {}", e.getMessage());
        }

        result.put("totalTrainDays", totalTrainDays != null ? totalTrainDays : 0);
        result.put("totalCheckins", totalCheckins != null ? totalCheckins : 0);
        result.put("totalPoints", totalPoints != null ? totalPoints : 0);
        result.put("badgeCount", badgeCount != null ? badgeCount : 0);
        result.put("startWeight", startWeight != null ? round2(startWeight) : null);
        result.put("currentWeight", currentWeight != null ? round2(currentWeight) : null);
        result.put("weightChange", weightChange);

        return success(result);
    }

    /**
     * 图表数据
     * 近30天体重曲线 / 力量1RM趋势 / 训练时长分布
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/charts")
    public AjaxResult charts()
    {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> result = new HashMap<>();

        // 1. 近30天体重曲线
        List<Map<String, Object>> weightCurve = jdbcTemplate.queryForList(
                "SELECT DATE(create_time) AS record_date, weight FROM fitness_data "
                        + "WHERE user_id = ? AND weight IS NOT NULL "
                        + "AND create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) "
                        + "ORDER BY create_time ASC",
                userId);
        result.put("weightCurve", weightCurve);

        // 2. 力量1RM趋势（各动作近期最大1RM）
        List<Map<String, Object>> strengthTrend = jdbcTemplate.queryForList(
                "SELECT training_date, exercise_name, MAX(rm_estimated) AS max_1rm "
                        + "FROM fitness_training_record WHERE user_id = ? "
                        + "AND training_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) "
                        + "GROUP BY training_date, exercise_name ORDER BY training_date ASC, max_1rm DESC",
                userId);
        result.put("strengthTrend", strengthTrend);

        // 3. 训练时长分布（从打卡记录统计）
        List<Map<String, Object>> durationDist = jdbcTemplate.queryForList(
                "SELECT checkin_date, SUM(exercise_duration_min) AS total_minutes "
                        + "FROM fitness_checkin WHERE user_id = ? "
                        + "AND checkin_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) "
                        + "GROUP BY checkin_date ORDER BY checkin_date ASC",
                userId);
        result.put("durationDistribution", durationDist);

        return success(result);
    }

    /**
     * 积分记录
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/points")
    public AjaxResult points()
    {
        Long userId = SecurityUtils.getUserId();
        List<Map<String, Object>> pointsList = jdbcTemplate.queryForList(
                "SELECT * FROM fitness_points WHERE user_id = ? ORDER BY create_time DESC",
                userId);
        return success(pointsList);
    }

    /**
     * 全员积分排名TOP10
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/rankings")
    public AjaxResult rankings()
    {
        // 按用户汇总积分，联表查用户名
        List<Map<String, Object>> rankingList = jdbcTemplate.queryForList(
                "SELECT p.user_id, u.nick_name AS nick_name, u.user_name AS user_name, "
                        + "COALESCE(SUM(p.points), 0) AS total_points, "
                        + "(SELECT COUNT(*) FROM fitness_user_achievement ua WHERE ua.user_id = p.user_id AND ua.progress >= 100) AS badge_count "
                        + "FROM fitness_points p "
                        + "LEFT JOIN sys_user u ON u.user_id = p.user_id "
                        + "GROUP BY p.user_id, u.nick_name, u.user_name "
                        + "HAVING total_points > 0 "
                        + "ORDER BY total_points DESC LIMIT 10");

        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (Map<String, Object> row : rankingList)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("rank", rank++);
            item.put("userId", row.get("user_id"));
            item.put("nickName", row.get("nick_name"));
            item.put("userName", row.get("user_name"));
            item.put("totalPoints", row.get("total_points"));
            item.put("badgeCount", row.get("badge_count"));

            // 标记当前用户
            Long rowUserId = ((Number) row.get("user_id")).longValue();
            item.put("isMe", rowUserId.equals(SecurityUtils.getUserId()));

            result.add(item);
        }

        // 如果当前用户不在TOP10中，追加当前用户排名
        Long currentUserId = SecurityUtils.getUserId();
        boolean foundMe = result.stream().anyMatch(r -> Boolean.TRUE.equals(r.get("isMe")));
        if (!foundMe)
        {
            try
            {
                Map<String, Object> myRank = jdbcTemplate.queryForMap(
                        "SELECT COALESCE(SUM(points), 0) AS total_points FROM fitness_points WHERE user_id = ?",
                        currentUserId);
                double myPoints = myRank.get("total_points") != null
                        ? ((Number) myRank.get("total_points")).doubleValue() : 0;
                if (myPoints > 0)
                {
                    // 计算排名
                    Integer myRankNum = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) + 1 FROM ("
                                    + "SELECT user_id, COALESCE(SUM(points), 0) AS total_points "
                                    + "FROM fitness_points GROUP BY user_id HAVING total_points > ?"
                                    + ") AS ranked",
                            Integer.class, myPoints);

                    Map<String, Object> me = new HashMap<>();
                    me.put("rank", myRankNum != null ? myRankNum : 0);
                    me.put("userId", currentUserId);
                    me.put("nickName", "我");
                    me.put("userName", SecurityUtils.getLoginUser().getUsername());
                    me.put("totalPoints", myPoints);
                    me.put("badgeCount", 0);
                    me.put("isMe", true);
                    result.add(me);
                }
            }
            catch (Exception e)
            {
                logger.debug("查询当前用户积分排名失败: {}", e.getMessage());
            }
        }

        return success(result);
    }

    /**
     * 生成月度总结报告
     * 调用AIService生成月度训练总结
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/monthly-report")
    public AjaxResult monthlyReport(@RequestParam(required = false) String month)
    {
        Long userId = SecurityUtils.getUserId();

        // 默认当前月
        YearMonth ym;
        if (month != null && !month.isEmpty())
        {
            ym = YearMonth.parse(month);
        }
        else
        {
            ym = YearMonth.now();
        }

        String monthStart = ym.atDay(1).toString();
        String monthEnd = ym.atEndOfMonth().toString();

        // 1. 本月训练天数
        Integer trainDays = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT training_date) FROM fitness_training_record "
                        + "WHERE user_id = ? AND training_date BETWEEN ? AND ?",
                Integer.class, userId, monthStart, monthEnd);

        // 2. 本月打卡次数
        Integer checkinCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fitness_checkin "
                        + "WHERE user_id = ? AND checkin_date BETWEEN ? AND ?",
                Integer.class, userId, monthStart, monthEnd);

        // 3. 本月训练总组数
        Integer totalSets = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fitness_training_record "
                        + "WHERE user_id = ? AND training_date BETWEEN ? AND ?",
                Integer.class, userId, monthStart, monthEnd);

        // 4. 本月总训练量(重量*次数)
        Double totalVolume = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(weight_kg * reps), 0) FROM fitness_training_record "
                        + "WHERE user_id = ? AND training_date BETWEEN ? AND ?",
                Double.class, userId, monthStart, monthEnd);

        // 5. 本月积分
        Integer monthPoints = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(points), 0) FROM fitness_points "
                        + "WHERE user_id = ? AND create_time BETWEEN ? AND ?",
                Integer.class, userId, monthStart + " 00:00:00", monthEnd + " 23:59:59");

        // 6. 本月体重变化
        Double weightStart = null;
        Double weightEnd = null;
        try
        {
            List<Map<String, Object>> ws = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? AND weight IS NOT NULL "
                            + "AND create_time BETWEEN ? AND ? ORDER BY create_time ASC LIMIT 1",
                    userId, monthStart + " 00:00:00", monthEnd + " 23:59:59");
            if (!ws.isEmpty() && ws.get(0).get("weight") != null)
            {
                weightStart = ((Number) ws.get(0).get("weight")).doubleValue();
            }
            List<Map<String, Object>> we = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? AND weight IS NOT NULL "
                            + "AND create_time BETWEEN ? AND ? ORDER BY create_time DESC LIMIT 1",
                    userId, monthStart + " 00:00:00", monthEnd + " 23:59:59");
            if (!we.isEmpty() && we.get(0).get("weight") != null)
            {
                weightEnd = ((Number) we.get(0).get("weight")).doubleValue();
            }
        }
        catch (Exception e)
        {
            logger.debug("获取月度体重变化失败: {}", e.getMessage());
        }
        Double weightChange = (weightStart != null && weightEnd != null)
                ? round2(weightEnd - weightStart) : null;

        // 7. 本月训练过的动作
        List<Map<String, Object>> exercises = jdbcTemplate.queryForList(
                "SELECT DISTINCT exercise_name FROM fitness_training_record "
                        + "WHERE user_id = ? AND training_date BETWEEN ? AND ?",
                userId, monthStart, monthEnd);
        List<String> exerciseNames = new ArrayList<>();
        for (Map<String, Object> ex : exercises)
        {
            exerciseNames.add((String) ex.get("exercise_name"));
        }

        // 8. 构建AI prompt
        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("你是一位专业的健身教练。请根据用户的本月训练数据，生成一份月度训练总结报告。\n\n");
        promptBuilder.append(String.format("【%d年%d月训练摘要】\n", ym.getYear(), ym.getMonthValue()));
        promptBuilder.append(String.format("训练天数: %d天\n", trainDays != null ? trainDays : 0));
        promptBuilder.append(String.format("打卡次数: %d次\n", checkinCount != null ? checkinCount : 0));
        promptBuilder.append(String.format("训练总组数: %d组\n", totalSets != null ? totalSets : 0));
        promptBuilder.append(String.format("总训练量(kg*reps): %.0f\n",
                totalVolume != null ? totalVolume : 0));
        promptBuilder.append(String.format("本月积分: %d分\n", monthPoints != null ? monthPoints : 0));
        if (weightChange != null)
        {
            promptBuilder.append(String.format("体重变化: %.1f kg (%s %.1f → %.1f)\n",
                    weightChange, weightChange >= 0 ? "+" : "", weightStart, weightEnd));
        }
        promptBuilder.append(String.format("训练动作: %s\n", String.join("、", exerciseNames)));
        promptBuilder.append("\n请严格按照以下JSON格式返回月度报告（不要包含其他文字）：\n");
        promptBuilder.append("{\n");
        promptBuilder.append("  \"monthSummary\": \"月度整体总结(150-300字)\",\n");
        promptBuilder.append("  \"highlights\": [\"亮点1\", \"亮点2\", \"亮点3\"],\n");
        promptBuilder.append("  \"areasForImprovement\": [\"待改善1\", \"待改善2\"],\n");
        promptBuilder.append("  \"nextMonthGoals\": [\"下月目标1\", \"下月目标2\", \"下月目标3\"],\n");
        promptBuilder.append("  \"score\": 85\n");
        promptBuilder.append("}");

        Map<String, Object> report = new HashMap<>();
        report.put("month", ym.toString());
        report.put("trainDays", trainDays != null ? trainDays : 0);
        report.put("checkinCount", checkinCount != null ? checkinCount : 0);
        report.put("totalSets", totalSets != null ? totalSets : 0);
        report.put("totalVolume", totalVolume != null ? totalVolume.longValue() : 0);
        report.put("monthPoints", monthPoints != null ? monthPoints : 0);
        report.put("weightStart", weightStart != null ? round2(weightStart) : null);
        report.put("weightEnd", weightEnd != null ? round2(weightEnd) : null);
        report.put("weightChange", weightChange);
        report.put("exercises", exerciseNames);

        // 9. 调用AI生成月度报告
        try
        {
            String systemPrompt = "你是一位专业的健身教练，擅长撰写月度训练总结报告。请只返回JSON格式数据。";
            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", promptBuilder.toString());
            messages.add(userMsg);

            String aiResponse = aiService.fitnessChat(messages, systemPrompt);
            String jsonStr = extractJson(aiResponse);
            if (jsonStr != null)
            {
                @SuppressWarnings("unchecked")
                Map<String, Object> aiResult = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(jsonStr, Map.class);
                report.putAll(aiResult);
                return success(report);
            }
        }
        catch (Exception e)
        {
            logger.warn("AI生成月度报告失败: {}", e.getMessage());
        }

        // 降级方案
        report.put("monthSummary",
                String.format("本月您共训练%d天，完成%d次打卡，累计%d组训练。继续保持，下月加油！",
                        trainDays != null ? trainDays : 0,
                        checkinCount != null ? checkinCount : 0,
                        totalSets != null ? totalSets : 0));
        report.put("highlights", Arrays.asList("坚持完成本月训练", "训练动作覆盖全面", "保持良好的训练习惯"));
        report.put("areasForImprovement", Arrays.asList("可适当增加训练频率", "关注饮食营养搭配"));
        report.put("nextMonthGoals", Arrays.asList("每周至少训练4次", "尝试增加训练重量", "保证每日蛋白质摄入达标"));
        report.put("score", Math.min(100, (trainDays != null ? trainDays : 0) * 4 + 40));

        return success(report);
    }

    /**
     * 从AI响应字符串中提取JSON
     */
    private String extractJson(String response)
    {
        if (response == null || response.isEmpty())
        {
            return null;
        }
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start)
        {
            return response.substring(start, end + 1);
        }
        return null;
    }

    private double round2(double v)
    {
        return new BigDecimal(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
