package com.ruoyi.web.controller.fitness;

import java.time.LocalDateTime;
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 智能穿戴设备
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/device")
public class FitnessDeviceController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 设备数据列表（分页）
     */
    @PreAuthorize("@ss.hasPermi('fitness:device:list')")
    @GetMapping("/list")
    public TableDataInfo list()
    {
        startPage();
        Long userId = SecurityUtils.getUserId();
        String sql = "SELECT * FROM fitness_device_data WHERE user_id = ? ORDER BY sync_time DESC";
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, userId);
        return getDataTable(list);
    }

    /**
     * 同步设备数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:device:list')")
    @Log(title = "同步设备数据", businessType = BusinessType.INSERT)
    @PostMapping("/sync")
    public AjaxResult sync(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();

        // 获取原始JSON数据
        Object rawDataObj = params.get("rawData");
        String dataJson = rawDataObj != null ? rawDataObj.toString() : "";

        // 解析设备数据
        Integer heartRate = null;
        Integer steps = null;
        Double calories = null;
        Double sleepHours = null;
        String deviceType = "";

        try
        {
            if (!dataJson.isEmpty())
            {
                JsonNode root = objectMapper.readTree(dataJson);
                if (root.has("heartRate"))
                {
                    heartRate = root.get("heartRate").asInt();
                }
                if (root.has("steps"))
                {
                    steps = root.get("steps").asInt();
                }
                if (root.has("calories"))
                {
                    calories = root.get("calories").asDouble();
                }
                if (root.has("sleep"))
                {
                    sleepHours = root.get("sleep").asDouble();
                }
                if (root.has("sleepHours"))
                {
                    sleepHours = root.get("sleepHours").asDouble();
                }
            }
        }
        catch (Exception e)
        {
            logger.warn("设备数据解析异常: {}", e.getMessage());
        }

        deviceType = params.get("deviceType") != null ? params.get("deviceType").toString() : "";

        // 写入设备数据
        String insertSql = "INSERT INTO fitness_device_data (user_id, device_type, data_json, heart_rate, steps, "
                + "calories, sleep_hours, sync_time, create_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(insertSql,
                userId,
                deviceType,
                dataJson,
                heartRate,
                steps,
                calories,
                sleepHours,
                LocalDateTime.now(),
                LocalDateTime.now());

        return success("设备数据同步成功");
    }

    /**
     * 设备数据摘要
     */
    @PreAuthorize("@ss.hasPermi('fitness:device:list')")
    @GetMapping("/summary")
    public AjaxResult summary()
    {
        Long userId = SecurityUtils.getUserId();

        // 最近一条有心率的数据
        String heartRateSql = "SELECT heart_rate, sync_time FROM fitness_device_data "
                + "WHERE user_id = ? AND heart_rate IS NOT NULL ORDER BY sync_time DESC LIMIT 1";
        List<Map<String, Object>> heartRateList = jdbcTemplate.queryForList(heartRateSql, userId);

        // 今日步数合计
        String today = java.time.LocalDate.now().toString();
        String stepsSql = "SELECT COALESCE(SUM(steps), 0) AS totalSteps FROM fitness_device_data "
                + "WHERE user_id = ? AND DATE(sync_time) = ?";
        Map<String, Object> stepsMap = jdbcTemplate.queryForMap(stepsSql, userId, today);

        // 最近一条有睡眠数据
        String sleepSql = "SELECT sleep_hours, sync_time FROM fitness_device_data "
                + "WHERE user_id = ? AND sleep_hours IS NOT NULL ORDER BY sync_time DESC LIMIT 1";
        List<Map<String, Object>> sleepList = jdbcTemplate.queryForList(sleepSql, userId);

        // 今日总卡路里
        String calorieSql = "SELECT COALESCE(SUM(calories), 0) AS totalCalories FROM fitness_device_data "
                + "WHERE user_id = ? AND DATE(sync_time) = ?";
        Map<String, Object> calorieMap = jdbcTemplate.queryForMap(calorieSql, userId, today);

        Map<String, Object> result = new HashMap<>();
        if (!heartRateList.isEmpty())
        {
            result.put("latestHeartRate", heartRateList.get(0).get("heart_rate"));
            result.put("heartRateTime", heartRateList.get(0).get("sync_time"));
        }
        else
        {
            result.put("latestHeartRate", null);
            result.put("heartRateTime", null);
        }

        result.put("todaySteps", stepsMap.getOrDefault("totalSteps", 0L));
        result.put("todayCalories", calorieMap.getOrDefault("totalCalories", 0.0));

        if (!sleepList.isEmpty())
        {
            result.put("latestSleepHours", sleepList.get(0).get("sleep_hours"));
            result.put("sleepTime", sleepList.get(0).get("sync_time"));
        }
        else
        {
            result.put("latestSleepHours", null);
            result.put("sleepTime", null);
        }

        return success(result);
    }
}
