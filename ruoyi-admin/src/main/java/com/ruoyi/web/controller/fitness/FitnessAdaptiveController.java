package com.ruoyi.web.controller.fitness;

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
 * 自适应训练控制器 - 训练反馈收集与AI自适应调整
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/adaptive")
public class FitnessAdaptiveController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AIService aiService;

    /**
     * 提交训练反馈
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @Log(title = "训练反馈", businessType = BusinessType.INSERT)
    @PostMapping("/feedback")
    public AjaxResult submitFeedback(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();

        String trainingDate = params.get("trainingDate") != null
                ? params.get("trainingDate").toString() : LocalDate.now().toString();
        String bodyPart = (String) params.getOrDefault("bodyPart", "");
        Integer completionRate = params.get("completionRate") != null
                ? ((Number) params.get("completionRate")).intValue() : null;
        Integer sorenessLevel = params.get("sorenessLevel") != null
                ? ((Number) params.get("sorenessLevel")).intValue() : null;
        Integer fatigueLevel = params.get("fatigueLevel") != null
                ? ((Number) params.get("fatigueLevel")).intValue() : null;
        String painAreas = (String) params.getOrDefault("painAreas", "");
        String mood = (String) params.getOrDefault("mood", "normal");

        jdbcTemplate.update(
                "INSERT INTO fitness_training_feedback (user_id, training_date, body_part, completion_rate, "
                        + "soreness_level, fatigue_level, pain_areas, mood, create_time) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, sysdate())",
                userId, trainingDate, bodyPart, completionRate, sorenessLevel, fatigueLevel, painAreas, mood);

        return success("训练反馈已记录");
    }

    /**
     * 获取AI自适应调整建议
     * 根据最近3次训练反馈+酸痛趋势，调用AI生成调整建议
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/adjust")
    public AjaxResult adjust()
    {
        Long userId = SecurityUtils.getUserId();

        // 1. 查询最近3次反馈
        List<Map<String, Object>> recentFeedbacks = jdbcTemplate.queryForList(
                "SELECT * FROM fitness_training_feedback WHERE user_id = ? ORDER BY training_date DESC LIMIT 3",
                userId);

        // 2. 查询酸痛趋势（近7天）
        List<Map<String, Object>> sorenessTrend = jdbcTemplate.queryForList(
                "SELECT training_date, soreness_level, fatigue_level, completion_rate "
                        + "FROM fitness_training_feedback WHERE user_id = ? "
                        + "AND training_date >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) ORDER BY training_date ASC",
                userId);

        // 3. 如果无反馈数据，返回默认建议
        if (recentFeedbacks.isEmpty())
        {
            Map<String, Object> defaultResult = new HashMap<>();
            defaultResult.put("adjustLoad", "维持现负荷");
            defaultResult.put("adjustVolume", "维持现训练量");
            defaultResult.put("intensityChange", "不变");
            defaultResult.put("weeklySuggestion", "暂无足够反馈数据，请坚持记录训练反馈以获取个性化调整建议。");
            return success(defaultResult);
        }

        // 4. 获取最近一次反馈数据
        Map<String, Object> latestFeedback = recentFeedbacks.get(0);
        int latestSoreness = latestFeedback.get("soreness_level") != null
                ? ((Number) latestFeedback.get("soreness_level")).intValue() : 0;
        int latestFatigue = latestFeedback.get("fatigue_level") != null
                ? ((Number) latestFeedback.get("fatigue_level")).intValue() : 0;
        int latestCompletion = latestFeedback.get("completion_rate") != null
                ? ((Number) latestFeedback.get("completion_rate")).intValue() : 100;

        // 5. 规则引擎 - 根据指标计算调整建议
        String adjustLoad = "维持现负荷";
        String adjustVolume = "维持现训练量";
        String intensityChange = "不变";

        if (latestSoreness >= 7)
        {
            adjustLoad = "降低20%负荷";
            intensityChange = "降低";
        }
        if (latestFatigue >= 8)
        {
            adjustVolume = "减少30%训练量";
            intensityChange = "降低";
        }
        if (latestCompletion < 60)
        {
            adjustLoad = "降低难度";
            intensityChange = "降低";
        }

        // 6. 构建AI分析prompt
        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("你是一位专业的力量训练教练。请根据以下训练者的近期反馈数据，给出个性化训练调整建议。\n\n");
        promptBuilder.append("【最近反馈】\n");
        for (int i = 0; i < recentFeedbacks.size(); i++)
        {
            Map<String, Object> fb = recentFeedbacks.get(i);
            promptBuilder.append(String.format("第%d次: 肌群=%s, 完成度=%s%%, 酸痛度=%s/10, 疲劳度=%s/10, 疼痛部位=%s, 心情=%s\n",
                    i + 1,
                    fb.getOrDefault("body_part", ""),
                    fb.getOrDefault("completion_rate", ""),
                    fb.getOrDefault("soreness_level", ""),
                    fb.getOrDefault("fatigue_level", ""),
                    fb.getOrDefault("pain_areas", ""),
                    fb.getOrDefault("mood", "")));
        }

        promptBuilder.append("\n【酸痛趋势（最近7天）】\n");
        for (Map<String, Object> st : sorenessTrend)
        {
            promptBuilder.append(String.format("%s: 酸痛%d/10, 疲劳%d/10, 完成度%s%%\n",
                    st.get("training_date"), st.get("soreness_level"),
                    st.get("fatigue_level"), st.get("completion_rate")));
        }

        promptBuilder.append("\n【规则引擎初步判断】\n");
        promptBuilder.append(String.format("负荷调整: %s, 训练量调整: %s, 强度变化: %s\n", adjustLoad, adjustVolume, intensityChange));
        promptBuilder.append("\n请基于以上数据，给出最终的个性化调整建议。严格按照以下JSON格式返回（不要包含其他文字）：\n");
        promptBuilder.append("{\n");
        promptBuilder.append("  \"adjustLoad\": \"具体负荷调整建议(如: 降低20%负荷 或 维持现负荷)\",\n");
        promptBuilder.append("  \"adjustVolume\": \"具体训练量调整建议(如: 减少30%训练量 或 维持现训练量)\",\n");
        promptBuilder.append("  \"intensityChange\": \"强度变化方向(降低/不变/提升)\",\n");
        promptBuilder.append("  \"weeklySuggestion\": \"本周综合训练建议(200-400字)\"\n");
        promptBuilder.append("}");

        try
        {
            String systemPrompt = "你是一位专业的力量训练教练，擅长根据训练反馈数据给出精准的训练调整建议。请只返回JSON格式数据。";
            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", promptBuilder.toString());
            messages.add(userMsg);

            String aiResponse = aiService.fitnessChat(messages, systemPrompt);

            // 尝试从AI响应中提取JSON
            String jsonStr = extractJson(aiResponse);
            if (jsonStr != null)
            {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = new com.fasterxml.jackson.databind.ObjectMapper().readValue(jsonStr, Map.class);

                // 同时更新最近一条反馈的AI建议
                if (!recentFeedbacks.isEmpty())
                {
                    String suggestion = (String) result.getOrDefault("weeklySuggestion", "");
                    Long feedbackId = ((Number) recentFeedbacks.get(0).get("id")).longValue();
                    jdbcTemplate.update(
                            "UPDATE fitness_training_feedback SET adjustment_suggestion = ? WHERE id = ?",
                            suggestion, feedbackId);
                }

                return success(result);
            }
        }
        catch (Exception e)
        {
            logger.warn("AI自适应调整分析失败: {}", e.getMessage());
        }

        // AI调用失败时的降级方案
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("adjustLoad", adjustLoad);
        fallback.put("adjustVolume", adjustVolume);
        fallback.put("intensityChange", intensityChange);
        fallback.put("weeklySuggestion",
                intensityChange.equals("降低")
                        ? "本周建议降低训练强度，增加恢复时间。重点关注酸痛部位，适当进行拉伸和泡沫轴放松。如疼痛部位持续不适，建议就医检查。"
                        : "本周可维持现有训练计划。注意动作质量，保持渐进超负荷节奏。确保充足睡眠和营养摄入。");
        return success(fallback);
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
}
