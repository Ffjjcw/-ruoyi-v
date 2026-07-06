package com.ruoyi.web.controller.fitness;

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
 * 伤病体态适配控制器 - 伤病档案管理与无损伤训练计划生成
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/injury")
public class FitnessInjuryController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AIService aiService;

    /**
     * 查询用户伤病档案列表
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        Long userId = SecurityUtils.getUserId();
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT * FROM fitness_injury_profile WHERE user_id = ? ORDER BY is_active DESC, create_time DESC",
                userId);
        return success(list);
    }

    /**
     * 新建或更新伤病档案
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @Log(title = "伤病档案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult saveProfile(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();
        String injuryType = (String) params.getOrDefault("injuryType", "");
        String injuryName = (String) params.getOrDefault("injuryName", "");
        String severity = (String) params.getOrDefault("severity", "mild");
        String injuredBodyPart = (String) params.getOrDefault("injuredBodyPart", "");
        String restrictedMovements = params.get("restrictedMovements") != null
                ? params.get("restrictedMovements").toString() : "[]";
        String recommendedExercises = params.get("recommendedExercises") != null
                ? params.get("recommendedExercises").toString() : "[]";
        String doctorAdvice = (String) params.getOrDefault("doctorAdvice", "");
        String postureIssue = (String) params.getOrDefault("postureIssue", "");
        String correctionExercises = params.get("correctionExercises") != null
                ? params.get("correctionExercises").toString() : "{}";

        // 检查是否已存在同类型伤病记录（update or insert）
        Long existingId = params.get("id") != null ? ((Number) params.get("id")).longValue() : null;
        if (existingId != null)
        {
            jdbcTemplate.update(
                    "UPDATE fitness_injury_profile SET injury_type=?, injury_name=?, severity=?, "
                            + "injured_body_part=?, restricted_movements=?, recommended_exercises=?, "
                            + "doctor_advice=?, posture_issue=?, correction_exercises=?, update_time=sysdate() "
                            + "WHERE id=? AND user_id=?",
                    injuryType, injuryName, severity, injuredBodyPart, restrictedMovements,
                    recommendedExercises, doctorAdvice, postureIssue, correctionExercises,
                    existingId, userId);
            return success("伤病档案已更新");
        }
        else
        {
            jdbcTemplate.update(
                    "INSERT INTO fitness_injury_profile (user_id, injury_type, injury_name, severity, "
                            + "injured_body_part, restricted_movements, recommended_exercises, doctor_advice, "
                            + "posture_issue, correction_exercises, is_active, create_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '1', sysdate())",
                    userId, injuryType, injuryName, severity, injuredBodyPart, restrictedMovements,
                    recommendedExercises, doctorAdvice, postureIssue, correctionExercises);
            return success("伤病档案已创建");
        }
    }

    /**
     * 获取指定伤病类型的风险动作规则
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/rules")
    public AjaxResult getRules(@RequestParam(required = false) String injuryType)
    {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM fitness_injury_rule WHERE is_active = '1'");
        List<Object> params = new ArrayList<>();
        if (injuryType != null && !injuryType.isEmpty())
        {
            sql.append(" AND injury_type = ?");
            params.add(injuryType);
        }
        sql.append(" ORDER BY risk_level DESC");
        List<Map<String, Object>> rules = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        return success(rules);
    }

    /**
     * AI生成无损伤专属训练计划
     * 结合伤病档案 + 风险规则过滤危险动作，调用AI生成安全训练方案
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @Log(title = "AI生成伤病安全训练计划", businessType = BusinessType.INSERT)
    @PostMapping("/generate-plan")
    public AjaxResult generatePlan()
    {
        Long userId = SecurityUtils.getUserId();

        // 1. 获取用户活跃伤病档案
        List<Map<String, Object>> injuryProfiles = jdbcTemplate.queryForList(
                "SELECT * FROM fitness_injury_profile WHERE user_id = ? AND is_active = '1'",
                userId);

        // 2. 收集所有伤病类型对应的风险规则
        Set<String> injuryTypes = new HashSet<>();
        for (Map<String, Object> profile : injuryProfiles)
        {
            String it = (String) profile.get("injury_type");
            if (it != null && !it.isEmpty())
            {
                injuryTypes.add(it);
            }
            String posture = (String) profile.get("posture_issue");
            if (posture != null && !posture.isEmpty())
            {
                injuryTypes.add(posture);
            }
        }

        List<Map<String, Object>> dangerRules = new ArrayList<>();
        if (!injuryTypes.isEmpty())
        {
            StringBuilder ruleSql = new StringBuilder(
                    "SELECT * FROM fitness_injury_rule WHERE is_active = '1' AND injury_type IN (");
            List<Object> ruleParams = new ArrayList<>();
            int idx = 0;
            for (String type : injuryTypes)
            {
                if (idx > 0) ruleSql.append(",");
                ruleSql.append("?");
                ruleParams.add(type);
                idx++;
            }
            ruleSql.append(")");
            dangerRules = jdbcTemplate.queryForList(ruleSql.toString(), ruleParams.toArray());
        }

        // 3. 如果没有伤病档案，提示用户
        if (injuryProfiles.isEmpty())
        {
            Map<String, Object> emptyResult = new HashMap<>();
            emptyResult.put("message", "您尚未记录伤病档案，无法生成专属安全训练计划。请先填写伤病信息。");
            emptyResult.put("safeExercises", new ArrayList<>());
            emptyResult.put("dangerousExercises", new ArrayList<>());
            emptyResult.put("weeklyPlan", new ArrayList<>());
            emptyResult.put("precautions", "无伤病记录，请按常规训练计划执行。");
            return success(emptyResult);
        }

        // 4. 构建AI分析prompt
        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("你是一位专业的运动康复教练和训练专家。请根据以下伤病档案和风险规则，为用户生成一份无损伤风险的专属训练计划。\n\n");

        promptBuilder.append("【用户伤病档案】\n");
        for (Map<String, Object> profile : injuryProfiles)
        {
            promptBuilder.append(String.format(
                    "- 伤病类型: %s, 伤病名称: %s, 严重程度: %s, 受伤部位: %s\n",
                    profile.getOrDefault("injury_type", ""),
                    profile.getOrDefault("injury_name", ""),
                    profile.getOrDefault("severity", ""),
                    profile.getOrDefault("injured_body_part", "")));
            if (profile.get("posture_issue") != null && !profile.get("posture_issue").toString().isEmpty())
            {
                promptBuilder.append(String.format("  不良体态: %s\n", profile.get("posture_issue")));
            }
            if (profile.get("doctor_advice") != null && !profile.get("doctor_advice").toString().isEmpty())
            {
                promptBuilder.append(String.format("  医嘱: %s\n", profile.get("doctor_advice")));
            }
        }

        promptBuilder.append("\n【必须规避的危险动作】\n");
        for (Map<String, Object> rule : dangerRules)
        {
            promptBuilder.append(String.format(
                    "- 动作: %s | 风险等级: %s | 原因: %s | 替代: %s | 修改建议: %s\n",
                    rule.getOrDefault("dangerous_exercise", ""),
                    rule.getOrDefault("risk_level", ""),
                    rule.getOrDefault("risk_reason", ""),
                    rule.getOrDefault("alternative_exercise", "无"),
                    rule.getOrDefault("modification_tip", "无")));
        }

        promptBuilder.append("\n请严格按照以下JSON格式返回无损伤训练计划（不要包含其他文字）：\n");
        promptBuilder.append("{\n");
        promptBuilder.append("  \"safeExercises\": [\"安全动作1\", \"安全动作2\", ...],\n");
        promptBuilder.append("  \"dangerousExercises\": [\"需规避动作1\", \"需规避动作2\", ...],\n");
        promptBuilder.append("  \"weeklyPlan\": [\n");
        promptBuilder.append("    {\"day\": \"周一\", \"workout\": \"训练内容\", \"exercises\": [{\"name\": \"动作名\", \"sets\": 3, \"reps\": \"12-15\", \"notes\": \"注意事项\"}]}\n");
        promptBuilder.append("  ],\n");
        promptBuilder.append("  \"precautions\": \"训练注意事项和康复建议(200-400字)\"\n");
        promptBuilder.append("}");

        try
        {
            String systemPrompt = "你是一位专业的运动康复教练，擅长根据伤病情况设计安全的训练方案。请只返回JSON格式数据。";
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
                Map<String, Object> result = new com.fasterxml.jackson.databind.ObjectMapper().readValue(jsonStr, Map.class);
                return success(result);
            }
        }
        catch (Exception e)
        {
            logger.warn("AI生成伤病安全训练计划失败: {}", e.getMessage());
        }

        // 降级方案
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("message", "AI服务暂时不可用，以下是基于风险规则的降级建议。");
        List<String> safeEx = new ArrayList<>();
        List<String> dangerEx = new ArrayList<>();
        List<Map<String, Object>> weeklyPlan = new ArrayList<>();

        for (Map<String, Object> rule : dangerRules)
        {
            String alt = (String) rule.getOrDefault("alternative_exercise", "");
            if (alt != null && !alt.isEmpty())
            {
                safeEx.add(alt);
            }
            dangerEx.add((String) rule.getOrDefault("dangerous_exercise", ""));
        }

        // 生成简单降级周计划
        Map<String, Object> monPlan = new HashMap<>();
        monPlan.put("day", "周一");
        monPlan.put("workout", "上肢安全训练（避开危险动作）");
        List<Map<String, String>> monEx = new ArrayList<>();
        Map<String, String> ex1 = new HashMap<>();
        ex1.put("name", safeEx.size() > 0 ? safeEx.get(0) : "哑铃弯举");
        ex1.put("sets", "3");
        ex1.put("reps", "12-15");
        ex1.put("notes", "控制动作速度，避免过重");
        monEx.add(ex1);
        monPlan.put("exercises", monEx);
        weeklyPlan.add(monPlan);

        fallback.put("safeExercises", safeEx);
        fallback.put("dangerousExercises", dangerEx);
        fallback.put("weeklyPlan", weeklyPlan);
        fallback.put("precautions", "请避开以上危险动作，选择轻重量高次数训练模式。训练前充分热身，训练后拉伸放松。如有疼痛立即停止。建议每周训练不超过4次，确保充分休息恢复。");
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
