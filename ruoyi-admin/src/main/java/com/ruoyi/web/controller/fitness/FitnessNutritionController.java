package com.ruoyi.web.controller.fitness;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 运动饮食联动控制器 - 饮食记录、营养分析与AI调整建议
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/nutrition")
public class FitnessNutritionController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AIService aiService;

    /**
     * 记录饮食摄入
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @Log(title = "饮食摄入", businessType = BusinessType.INSERT)
    @PostMapping("/intake")
    public AjaxResult recordIntake(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();
        String recordDate = params.get("recordDate") != null
                ? params.get("recordDate").toString() : LocalDate.now().toString();
        String mealType = (String) params.getOrDefault("mealType", "");
        String foodName = (String) params.getOrDefault("foodName", "");

        jdbcTemplate.update(
                "INSERT INTO fitness_diet_intake (user_id, record_date, meal_type, food_name, "
                        + "portion_g, calories, protein, carbs, fat, create_time) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, sysdate())",
                userId,
                recordDate,
                mealType,
                foodName,
                params.getOrDefault("portionG", 0),
                params.getOrDefault("calories", 0),
                params.getOrDefault("protein", 0),
                params.getOrDefault("carbs", 0),
                params.getOrDefault("fat", 0));

        return success("饮食摄入已记录");
    }

    /**
     * 当日营养摘要
     * 总摄入、对比训练消耗差额、蛋白质缺口
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/summary")
    public AjaxResult summary(@RequestParam(required = false) String date)
    {
        Long userId = SecurityUtils.getUserId();
        String queryDate = date != null ? date : LocalDate.now().toString();

        // 1. 当日饮食总摄入
        Map<String, Object> intakeSummary = jdbcTemplate.queryForMap(
                "SELECT COALESCE(SUM(calories), 0) AS totalCalories, "
                        + "COALESCE(SUM(protein), 0) AS totalProtein, "
                        + "COALESCE(SUM(carbs), 0) AS totalCarbs, "
                        + "COALESCE(SUM(fat), 0) AS totalFat, "
                        + "COUNT(*) AS recordCount "
                        + "FROM fitness_diet_intake WHERE user_id = ? AND record_date = ?",
                userId, queryDate);

        // 2. 当日训练消耗（从打卡记录获取）
        Map<String, Object> trainingConsumption = jdbcTemplate.queryForMap(
                "SELECT COALESCE(SUM(calories_burned), 0) AS trainingCalories "
                        + "FROM fitness_checkin WHERE user_id = ? AND checkin_date = ?",
                userId, queryDate);

        // 3. 用户体重信息
        Double weight = null;
        try
        {
            List<Map<String, Object>> weightData = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? ORDER BY create_time DESC LIMIT 1",
                    userId);
            if (!weightData.isEmpty() && weightData.get(0).get("weight") != null)
            {
                weight = ((Number) weightData.get(0).get("weight")).doubleValue();
            }
        }
        catch (Exception e)
        {
            logger.debug("获取体重数据失败: {}", e.getMessage());
        }

        double totalCalories = intakeSummary.get("totalCalories") != null
                ? ((Number) intakeSummary.get("totalCalories")).doubleValue() : 0;
        double totalProtein = intakeSummary.get("totalProtein") != null
                ? ((Number) intakeSummary.get("totalProtein")).doubleValue() : 0;
        double trainingCalories = trainingConsumption.get("trainingCalories") != null
                ? ((Number) trainingConsumption.get("trainingCalories")).doubleValue() : 0;

        // 计算蛋白质缺口（建议1.6g/kg体重）
        double proteinTarget = weight != null ? round2(weight * 1.6) : 0;
        double proteinGap = round2(proteinTarget - totalProtein);

        Map<String, Object> result = new HashMap<>();
        result.put("recordDate", queryDate);
        result.put("totalCalories", totalCalories);
        result.put("totalProtein", round2(totalProtein));
        result.put("totalCarbs", intakeSummary.getOrDefault("totalCarbs", 0));
        result.put("totalFat", intakeSummary.getOrDefault("totalFat", 0));
        result.put("recordCount", intakeSummary.getOrDefault("recordCount", 0));
        result.put("trainingCalories", trainingCalories);
        result.put("calorieGap", round2(totalCalories - trainingCalories));
        result.put("bodyWeight", weight);
        result.put("proteinTarget", proteinTarget);
        result.put("proteinGap", proteinGap);

        return success(result);
    }

    /**
     * 近7天营养趋势数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/weekly")
    public AjaxResult weekly()
    {
        Long userId = SecurityUtils.getUserId();
        List<Map<String, Object>> trend = jdbcTemplate.queryForList(
                "SELECT record_date, "
                        + "COALESCE(SUM(calories), 0) AS totalCalories, "
                        + "COALESCE(SUM(protein), 0) AS totalProtein, "
                        + "COALESCE(SUM(carbs), 0) AS totalCarbs, "
                        + "COALESCE(SUM(fat), 0) AS totalFat, "
                        + "COUNT(*) AS mealCount "
                        + "FROM fitness_diet_intake WHERE user_id = ? "
                        + "AND record_date >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) "
                        + "GROUP BY record_date ORDER BY record_date ASC",
                userId);

        return success(trend);
    }

    /**
     * AI自动计算食物营养成分
     * 输入食物名称和份量，调用DeepSeek返回热量、蛋白质、碳水、脂肪
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @PostMapping("/calculate")
    public AjaxResult calculateNutrition(@RequestBody Map<String, Object> params)
    {
        String foodName = (String) params.get("foodName");
        Double portionG = params.get("portionG") != null ? ((Number) params.get("portionG")).doubleValue() : 100;

        if (foodName == null || foodName.trim().isEmpty())
        {
            return error("请输入食物名称");
        }

        try
        {
            String prompt = String.format(
                "请根据食品营养数据库知识，估算以下食物的营养成分（以%.0fg份量为准）：\n"
                + "食物名称：%s\n\n"
                + "请严格按照以下JSON格式返回（只返回JSON，不要任何解释文字）：\n"
                + "{\"calories\":热量(kcal),\"protein\":蛋白质(g),\"carbs\":碳水(g),\"fat\":脂肪(g),\"fiber\":膳食纤维(g),\"foodCategory\":\"食物分类中文名\"}",
                portionG, foodName);

            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);
            messages.add(userMsg);

            String systemPrompt = "你是一个专业的食品营养数据库，精通各类食物的营养成分。请只返回JSON格式的营养数据，不要添加任何解释文字。";
            String aiResponse = aiService.fitnessChat(messages, systemPrompt);

            String jsonStr = extractJson(aiResponse);
            if (jsonStr != null)
            {
                @SuppressWarnings("unchecked")
                Map<String, Object> nutrition = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(jsonStr, Map.class);
                nutrition.put("foodName", foodName);
                nutrition.put("portionG", portionG);
                nutrition.put("source", "AI估算(DeepSeek)");
                return success(nutrition);
            }
            return error("AI未返回有效营养数据，请手动输入");
        }
        catch (Exception e)
        {
            // 降级方案：使用内置常见食物数据库
            Map<String, Object> fallback = getBuiltinNutrition(foodName, portionG);
            if (fallback != null)
            {
                fallback.put("source", "内置数据库(离线)");
                return success(fallback);
            }
            return error("无法识别该食物，请手动输入营养成分: " + e.getMessage());
        }
    }

    /** 内置常见食物营养数据库（每100g计） */
    private Map<String, Object> getBuiltinNutrition(String foodName, double portionG)
    {
        // 常见食物营养数据 (每100g: 热量/蛋白质/碳水/脂肪/纤维)
        Map<String, double[]> db = new LinkedHashMap<>();
        db.put("鸡胸肉", new double[]{133, 31, 0, 1.2, 0});
        db.put("鸡蛋", new double[]{155, 12.6, 1.1, 10.6, 0});
        db.put("牛肉", new double[]{250, 26, 0, 15, 0});
        db.put("三文鱼", new double[]{208, 20, 0, 13, 0});
        db.put("米饭", new double[]{116, 2.6, 25.9, 0.3, 0.3});
        db.put("全麦面包", new double[]{247, 13, 41, 3.4, 7});
        db.put("红薯", new double[]{86, 1.6, 20, 0.1, 3});
        db.put("燕麦", new double[]{389, 16.9, 66, 6.9, 10.6});
        db.put("香蕉", new double[]{89, 1.1, 23, 0.3, 2.6});
        db.put("苹果", new double[]{52, 0.3, 14, 0.2, 2.4});
        db.put("牛油果", new double[]{160, 2, 9, 15, 7});
        db.put("西兰花", new double[]{34, 2.8, 7, 0.4, 2.6});
        db.put("菠菜", new double[]{23, 2.9, 3.6, 0.4, 2.2});
        db.put("牛奶", new double[]{42, 3.4, 5, 1, 0});
        db.put("希腊酸奶", new double[]{97, 10, 3.6, 5, 0});
        db.put("蛋白粉", new double[]{400, 80, 5, 5, 0});
        db.put("豆腐", new double[]{76, 8, 1.9, 4.8, 0.3});
        db.put("虾", new double[]{99, 24, 0.2, 0.3, 0});
        db.put("金枪鱼罐头", new double[]{116, 26, 0, 1, 0});
        db.put("意大利面", new double[]{131, 5, 25, 1.1, 1.8});
        db.put("土豆", new double[]{77, 2, 17.5, 0.1, 2.2});
        db.put("杏仁", new double[]{579, 21, 22, 50, 12.5});
        db.put("花生酱", new double[]{588, 25, 20, 50, 6});
        db.put("橄榄油", new double[]{884, 0, 0, 100, 0});

        // 模糊匹配
        String key = foodName.trim();
        double[] values = db.get(key);
        if (values == null) {
            for (Map.Entry<String, double[]> entry : db.entrySet()) {
                if (key.contains(entry.getKey()) || entry.getKey().contains(key)) {
                    values = entry.getValue();
                    key = entry.getKey();
                    break;
                }
            }
        }
        if (values == null) return null;

        double ratio = portionG / 100.0;
        Map<String, Object> result = new HashMap<>();
        result.put("foodName", foodName);
        result.put("matchedFood", key);
        result.put("portionG", portionG);
        result.put("calories", round2(values[0] * ratio));
        result.put("protein", round2(values[1] * ratio));
        result.put("carbs", round2(values[2] * ratio));
        result.put("fat", round2(values[3] * ratio));
        result.put("fiber", round2(values[4] * ratio));
        result.put("foodCategory", "通用");
        return result;
    }

    /**
     * 长期营养不良时AI调整训练建议
     * 连续3天蛋白摄入 < 1.6g/kg 时触发降低训练强度建议
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/adjust")
    public AjaxResult adjustTraining()
    {
        Long userId = SecurityUtils.getUserId();

        // 1. 获取用户体重
        Double weight = null;
        try
        {
            List<Map<String, Object>> weightData = jdbcTemplate.queryForList(
                    "SELECT weight FROM fitness_data WHERE user_id = ? ORDER BY create_time DESC LIMIT 1",
                    userId);
            if (!weightData.isEmpty() && weightData.get(0).get("weight") != null)
            {
                weight = ((Number) weightData.get(0).get("weight")).doubleValue();
            }
        }
        catch (Exception e)
        {
            logger.debug("获取体重数据失败: {}", e.getMessage());
        }

        if (weight == null || weight <= 0)
        {
            Map<String, Object> noWeight = new HashMap<>();
            noWeight.put("triggered", false);
            noWeight.put("message", "请先在健身数据中录入体重信息，以便计算蛋白质需求。");
            return success(noWeight);
        }

        double proteinTarget = weight * 1.6;

        // 2. 查询最近3天蛋白质摄入
        List<Map<String, Object>> last3Days = jdbcTemplate.queryForList(
                "SELECT record_date, COALESCE(SUM(protein), 0) AS daily_protein "
                        + "FROM fitness_diet_intake WHERE user_id = ? "
                        + "AND record_date >= DATE_SUB(CURDATE(), INTERVAL 2 DAY) "
                        + "GROUP BY record_date ORDER BY record_date DESC",
                userId);

        // 3. 判断是否连续3天蛋白质不足
        int consecutiveLowProtein = 0;
        for (Map<String, Object> day : last3Days)
        {
            double dp = ((Number) day.get("daily_protein")).doubleValue();
            if (dp < proteinTarget)
            {
                consecutiveLowProtein++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("bodyWeight", weight);
        result.put("proteinTarget", round2(proteinTarget));
        result.put("last3DaysProtein", last3Days);
        result.put("consecutiveLowProteinDays", consecutiveLowProtein);

        if (consecutiveLowProtein >= 3 || (last3Days.size() < 3 && consecutiveLowProtein == last3Days.size()))
        {
            result.put("triggered", true);
            result.put("severity", "warning");

            // 4. 调用AI生成调整建议
            try
            {
                StringBuilder prompt = new StringBuilder();
                prompt.append("你是一位专业的运动营养教练。用户的营养状况如下：\n\n");
                prompt.append(String.format("体重: %.1f kg\n", weight));
                prompt.append(String.format("建议蛋白质摄入: %.1f g/天 (1.6g/kg)\n", proteinTarget));
                prompt.append("最近3天蛋白质摄入均低于目标，处于营养不良状态。\n");
                prompt.append("\n请根据此营养状况，给出训练调整建议。严格按照以下JSON格式返回（不要包含其他文字）：\n");
                prompt.append("{\n");
                prompt.append("  \"trainingAdvice\": \"训练强度调整建议(100-200字)\",\n");
                prompt.append("  \"dietAdvice\": \"饮食改善建议(100-200字)\",\n");
                prompt.append("  \"urgentActions\": [\"紧急措施1\", \"紧急措施2\", \"紧急措施3\"]\n");
                prompt.append("}");

                String systemPrompt = "你是一位专业的运动营养教练，擅长结合营养状况给出训练调整建议。请只返回JSON格式数据。";
                List<Map<String, Object>> messages = new ArrayList<>();
                Map<String, Object> userMsg = new HashMap<>();
                userMsg.put("role", "user");
                userMsg.put("content", prompt.toString());
                messages.add(userMsg);

                String aiResponse = aiService.fitnessChat(messages, systemPrompt);
                String jsonStr = extractJson(aiResponse);
                if (jsonStr != null)
                {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> aiResult = new com.fasterxml.jackson.databind.ObjectMapper()
                            .readValue(jsonStr, Map.class);
                    result.putAll(aiResult);
                    return success(result);
                }
            }
            catch (Exception e)
            {
                logger.warn("AI营养调整分析失败: {}", e.getMessage());
            }

            // 降级建议
            result.put("trainingAdvice",
                    "由于连续多日蛋白质摄入不足，建议本周降低训练强度和训练量30-40%，以中低强度训练为主，避免大重量高强度训练导致肌肉进一步分解。增加休息日，关注恢复质量。");
            result.put("dietAdvice",
                    "蛋白质严重摄入不足！建议每日增加优质蛋白来源：鸡蛋(2-3个/天)、鸡胸肉(150-200g)、鱼类、牛肉、乳清蛋白粉等。目标每日蛋白质摄入不低于"
                            + round2(proteinTarget) + "g。分4-5餐均匀摄入以促进吸收。");
            List<String> urgentActions = new ArrayList<>();
            urgentActions.add("立即补充蛋白质：每餐保证25-35g优质蛋白");
            urgentActions.add("本周训练强度降低30%，避免力竭组");
            urgentActions.add("增加1-2个休息日，确保充分恢复");
            result.put("urgentActions", urgentActions);
        }
        else
        {
            result.put("triggered", false);
            result.put("message", "营养摄入正常，无需调整训练计划。");
        }

        return success(result);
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
