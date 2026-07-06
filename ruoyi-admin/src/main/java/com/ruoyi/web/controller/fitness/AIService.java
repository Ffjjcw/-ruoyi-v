package com.ruoyi.web.controller.fitness;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * AI服务 - 调用大模型API进行健身数据分析和方案推荐
 *
 * @author ruoyi
 */
@Service
public class AIService
{
    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /** AI API调用地址 */
    @Value("${ai.api.url:}")
    private String aiApiUrl;

    /** AI API密钥 */
    @Value("${ai.api.key:}")
    private String aiApiKey;

    /** AI模型名称 */
    @Value("${ai.api.model:deepseek-chat}")
    private String aiModel;

    public AIService()
    {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 智能健身助手 - 自由对话（非缓存，支持上下文）
     * @param messages 对话历史 [{role,content}, ...]
     * @param systemPrompt 系统角色设定
     * @return AI回复文本
     */
    public String fitnessChat(List<Map<String, Object>> messages, String systemPrompt)
    {
        log.info("智能健身助手对话, messages: {}条", messages != null ? messages.size() : 0);

        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            return "系统暂未配置AI服务，请联系管理员配置API密钥。";
        }

        try
        {
            // 构建消息数组
            List<Map<String, String>> msgList = new ArrayList<>();
            if (systemPrompt != null && !systemPrompt.isEmpty())
            {
                Map<String, String> sysMsg = new HashMap<>();
                sysMsg.put("role", "system");
                sysMsg.put("content", systemPrompt);
                msgList.add(sysMsg);
            }
            if (messages != null)
            {
                for (Map<String, Object> m : messages)
                {
                    Map<String, String> msg = new HashMap<>();
                    msg.put("role", (String) m.getOrDefault("role", "user"));
                    msg.put("content", (String) m.getOrDefault("content", ""));
                    msgList.add(msg);
                }
            }
            String response = callAiApiChat(msgList);
            return response;
        }
        catch (Exception e)
        {
            log.error("AI助手调用失败: {}", e.getMessage());
            return "抱歉，AI服务暂时不可用，请稍后重试。\n\n您可以尝试以下操作：\n1. 在「动作教学库」查看标准动作要领\n2. 在「分化计划」选择预设训练模板\n3. 在「饮食记录」记录每日营养摄入";
        }
    }

    /**
     * AI分析健身数据，生成分析报告
     * 内置缓存注解，相同参数短时间内不重复调用
     *
     * @param height 身高(cm)
     * @param weight 体重(kg)
     * @param bmi BMI指数
     * @param exerciseFrequency 运动频次
     * @param exerciseType 运动类型
     * @param fitnessStage 健身阶段
     * @param fitnessGoal 健身目标
     * @return 分析结果Map，包含bodyAnalysis/exerciseEvaluation/weaknesses/suggestions
     */
    @SuppressWarnings("unchecked")
    @Cacheable(value = "aiFitnessAnalysis", key = "#height + '_' + #weight + '_' + #exerciseFrequency + '_' + #fitnessStage + '_' + #fitnessGoal")
    public Map<String, Object> analyzeFitnessData(String height, String weight, String bmi,
            String exerciseFrequency, String exerciseType, String fitnessStage, String fitnessGoal)
    {
        log.info("AI分析健身数据: height={}, weight={}, bmi={}, frequency={}, stage={}, goal={}",
                height, weight, bmi, exerciseFrequency, fitnessStage, fitnessGoal);

        // 构建分析prompt
        String prompt = buildAnalysisPrompt(height, weight, bmi, exerciseFrequency, exerciseType,
                fitnessStage, fitnessGoal);

        // 如果AI API未配置，使用模拟返回
        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            log.info("AI API未配置，使用模拟返回数据");
            return buildMockAnalysisResult(height, weight, bmi, exerciseFrequency, fitnessStage, fitnessGoal);
        }

        try
        {
            String response = callAiApi(prompt);
            return objectMapper.readValue(response, Map.class);
        }
        catch (Exception e)
        {
            log.error("AI API调用失败，降级为模拟返回: {}", e.getMessage());
            return buildMockAnalysisResult(height, weight, bmi, exerciseFrequency, fitnessStage, fitnessGoal);
        }
    }

    /**
     * AI生成推荐方案（运动计划+饮食方案）
     * 内置缓存注解
     *
     * @param bodyAnalysis 身体状态分析
     * @param weaknesses 体能薄弱项
     * @param fitnessGoal 健身目标
     * @return 推荐方案Map，包含exercisePlan/dietPlan
     */
    @SuppressWarnings("unchecked")
    @Cacheable(value = "aiRecommendation", key = "#bodyAnalysis + '_' + #weaknesses + '_' + #fitnessGoal")
    public Map<String, Object> generateRecommendation(String bodyAnalysis, String weaknesses, String fitnessGoal)
    {
        log.info("AI生成推荐方案: goal={}", fitnessGoal);

        String prompt = buildRecommendationPrompt(bodyAnalysis, weaknesses, fitnessGoal);

        // 如果AI API未配置，使用模拟返回
        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            log.info("AI API未配置，使用模拟返回数据");
            return buildMockRecommendationResult(fitnessGoal);
        }

        try
        {
            String response = callAiApi(prompt);
            return objectMapper.readValue(response, Map.class);
        }
        catch (Exception e)
        {
            log.error("AI API调用失败，降级为模拟返回: {}", e.getMessage());
            return buildMockRecommendationResult(fitnessGoal);
        }
    }

    /**
     * 周期自适应训练计划
     * 内置缓存注解
     *
     * @param fitnessStage 健身阶段（新手/进阶/高阶）
     * @param fitnessGoal 健身目标
     * @param weaknesses 体能薄弱项
     * @param currentWeek 当前周数
     * @return 周期化训练计划Map，包含phaseName/weeklyPlan/periodNotes
     */
    @SuppressWarnings("unchecked")
    @Cacheable(value = "aiPeriodizedPlan", key = "#fitnessStage + '_' + #fitnessGoal + '_' + #weaknesses + '_' + #currentWeek")
    public Map<String, Object> periodizedTrainingPlan(String fitnessStage, String fitnessGoal,
            String weaknesses, int currentWeek)
    {
        log.info("AI生成周期训练计划: stage={}, goal={}, week={}", fitnessStage, fitnessGoal, currentWeek);

        String prompt = buildPeriodizedPlanPrompt(fitnessStage, fitnessGoal, weaknesses, currentWeek);

        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            log.info("AI API未配置，使用模拟返回数据");
            return buildMockPeriodizedPlanResult(fitnessStage, fitnessGoal, weaknesses, currentWeek);
        }

        try
        {
            String response = callAiApi(prompt);
            return objectMapper.readValue(response, Map.class);
        }
        catch (Exception e)
        {
            log.error("AI API调用失败，降级为模拟返回: {}", e.getMessage());
            return buildMockPeriodizedPlanResult(fitnessStage, fitnessGoal, weaknesses, currentWeek);
        }
    }

    /**
     * 饮食热量分析
     * 内置缓存注解
     *
     * @param dailyDietData 当日饮食数据（totalCalories/protein/carbs/fat/fitnessGoal）
     * @return 饮食分析结果Map，包含assessment/calorieGap/proteinAdvice/carbsAdvice/fatAdvice/mealAdjustments
     */
    @SuppressWarnings("unchecked")
    @Cacheable(value = "aiDietAnalysis", key = "#dailyDietData.toString()")
    public Map<String, Object> dietAnalysis(Map<String, Object> dailyDietData)
    {
        log.info("AI饮食热量分析");

        String prompt = buildDietAnalysisPrompt(dailyDietData);

        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            log.info("AI API未配置，使用模拟返回数据");
            return buildMockDietAnalysisResult(dailyDietData);
        }

        try
        {
            String response = callAiApi(prompt);
            return objectMapper.readValue(response, Map.class);
        }
        catch (Exception e)
        {
            log.error("AI API调用失败，降级为模拟返回: {}", e.getMessage());
            return buildMockDietAnalysisResult(dailyDietData);
        }
    }

    /**
     * 生成动作教学指导
     * 内置缓存注解
     *
     * @param exerciseName 动作名称
     * @return 动作教学Map，包含steps/tips/commonMistakes/breathPattern/videoReference
     */
    @SuppressWarnings("unchecked")
    @Cacheable(value = "aiExerciseTutorial", key = "#exerciseName")
    public Map<String, Object> generateExerciseTutorial(String exerciseName)
    {
        log.info("AI生成动作教学指导: {}", exerciseName);

        String prompt = buildExerciseTutorialPrompt(exerciseName);

        if (aiApiUrl == null || aiApiUrl.isEmpty() || aiApiKey == null || aiApiKey.isEmpty())
        {
            log.info("AI API未配置，使用模拟返回数据");
            return buildMockExerciseTutorialResult(exerciseName);
        }

        try
        {
            String response = callAiApi(prompt);
            return objectMapper.readValue(response, Map.class);
        }
        catch (Exception e)
        {
            log.error("AI API调用失败，降级为模拟返回: {}", e.getMessage());
            return buildMockExerciseTutorialResult(exerciseName);
        }
    }

    /**
     * 调用大模型API
     */
    private String callAiApi(String prompt)
    {
        // 构建单轮对话
        List<Map<String, String>> msgs = new ArrayList<>();
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        msgs.add(userMsg);
        return callAiApiChat(msgs);
    }

    /**
     * 多轮对话API调用（支持system prompt + 多轮历史）
     */
    private String callAiApiChat(List<Map<String, String>> messages)
    {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + aiApiKey);

        try
        {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", aiModel);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 2048);

            String requestJson = objectMapper.writeValueAsString(requestBody);
            HttpEntity<String> request = new HttpEntity<>(requestJson, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(aiApiUrl, request, String.class);

            if (response.getBody() != null)
            {
                Map<String, Object> responseMap = objectMapper.readValue(response.getBody(), Map.class);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
                if (choices != null && !choices.isEmpty())
                {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            return "AI未返回有效内容";
        }
        catch (Exception e)
        {
            log.warn("AI API调用异常: {}", e.getMessage());
            throw new RuntimeException("AI API调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建健身分析prompt
     */
    private String buildAnalysisPrompt(String height, String weight, String bmi,
            String exerciseFrequency, String exerciseType, String fitnessStage, String fitnessGoal)
    {
        return String.format(
                "你是一位职业力量训练教练和运动科学专家。请根据以下撸铁训练者数据，进行专业增肌/力量分析。\n\n"
                + "训练者数据：\n"
                + "- 身高：%s cm\n"
                + "- 体重：%s kg\n"
                + "- BMI：%s\n"
                + "- 训练频次：%s\n"
                + "- 训练类型：%s\n"
                + "- 训练阶段：%s\n"
                + "- 训练目标：%s\n\n"
                + "请从增肌/力量训练角度分析，并严格按照以下JSON格式返回（不要包含其他文字）：\n"
                + "{\n"
                + "  \"bodyAnalysis\": \"身体状态与增肌潜力评估（含BMI评价、体脂估计、肌肉量分析、基础代谢估算、当前体质适合增肌/减脂/维持的判断，150-300字）\",\n"
                + "  \"exerciseEvaluation\": \"当前训练计划评价（训练量是否合理、动作选择是否优化、分化方式建议、渐进超负荷是否到位，150-300字）\",\n"
                + "  \"weaknesses\": \"肌群薄弱项推断（如胸肌内侧不足、后束忽略、腘绳肌弱于股四、核心稳定性差等，100-200字）\",\n"
                + "  \"suggestions\": \"针对性改善建议（含推荐的训练分化方式、周期安排、宏量素建议蛋白摄入2-2.5g/kg、休息管理，200-400字）\"\n"
                + "}",
                height, weight, bmi, exerciseFrequency, exerciseType, fitnessStage, fitnessGoal);
    }

    /**
     * 构建推荐方案prompt
     */
    private String buildRecommendationPrompt(String bodyAnalysis, String weaknesses, String fitnessGoal)
    {
        return String.format(
                "你是一位专业的健身教练。请根据以下分析结果，为用户制定个性化的运动和饮食方案。\n\n"
                + "身体状态分析：%s\n"
                + "体能薄弱项：%s\n"
                + "健身目标：%s\n\n"
                + "请严格按照以下JSON格式返回推荐方案（不要包含其他文字）：\n"
                + "{\n"
                + "  \"exercisePlan\": {\n"
                + "    \"weeklySchedule\": [\n"
                + "      {\"day\": \"周一\", \"content\": \"训练内容描述\", \"duration\": \"45分钟\", \"intensity\": \"中等\"},\n"
                + "      {\"day\": \"周二\", \"content\": \"训练内容描述\", \"duration\": \"30分钟\", \"intensity\": \"低\"}\n"
                + "    ],\n"
                + "    \"warmUp\": \"热身建议\",\n"
                + "    \"coolDown\": \"拉伸建议\",\n"
                + "    \"notes\": \"运动注意事项\"\n"
                + "  },\n"
                + "  \"dietPlan\": {\n"
                + "    \"dailyCalories\": \"建议每日摄入热量(kcal)\",\n"
                + "    \"proteinRatio\": \"蛋白质占比\",\n"
                + "    \"carbRatio\": \"碳水占比\",\n"
                + "    \"fatRatio\": \"脂肪占比\",\n"
                + "    \"mealSuggestions\": [\n"
                + "      {\"meal\": \"早餐\", \"content\": \"推荐内容\", \"calories\": \"约400kcal\"},\n"
                + "      {\"meal\": \"午餐\", \"content\": \"推荐内容\", \"calories\": \"约600kcal\"},\n"
                + "      {\"meal\": \"晚餐\", \"content\": \"推荐内容\", \"calories\": \"约500kcal\"}\n"
                + "    ],\n"
                + "    \"notes\": \"饮食注意事项\"\n"
                + "  }\n"
                + "}",
                bodyAnalysis, weaknesses, fitnessGoal);
    }

    /**
     * 构建周期训练计划prompt
     */
    private String buildPeriodizedPlanPrompt(String fitnessStage, String fitnessGoal,
            String weaknesses, int currentWeek)
    {
        String stageDesc;
        if ("beginner".equals(fitnessStage) || "新手".equals(fitnessStage))
        {
            stageDesc = "新手阶段：第1周适应期（低强度+动作学习）、第2-3周增肌期（中等强度+逐步加负荷）、第4周恢复期";
        }
        else
        {
            stageDesc = "进阶/高阶阶段：第1周力量期（大重量低次数）、第2-3周增肌期（中重量中次数）、第4周超量恢复期";
        }
        return String.format(
                "你是一位专业的健身教练和运动科学专家。请根据以下信息，生成一个4周为一周期的自适应训练计划。\n\n"
                + "用户信息：\n"
                + "- 健身阶段：%s\n"
                + "- 健身目标：%s\n"
                + "- 体能薄弱项：%s\n"
                + "- 当前周期第几周：第%d周\n"
                + "- 周期规则：%s\n\n"
                + "请严格按照以下JSON格式返回周期训练计划（不要包含其他文字）：\n"
                + "{\n"
                + "  \"phaseName\": \"当前周期名称（如：适应期/增肌期/力量期/恢复期/超量恢复期）\",\n"
                + "  \"weeklyPlan\": [\n"
                + "    {\n"
                + "      \"week\": 1,\n"
                + "      \"focus\": \"本周训练重点\",\n"
                + "      \"workouts\": [\n"
                + "        {\"day\": \"周一\", \"name\": \"训练名称\", \"sets\": 3, \"reps\": \"8-12\", \"weightPercent\": \"65%%-75%%\", \"restSeconds\": 90, \"notes\": \"备注\"}\n"
                + "      ]\n"
                + "    }\n"
                + "  ],\n"
                + "  \"periodNotes\": \"整个周期的注意事项和建议（200-300字）\"\n"
                + "}",
                fitnessStage, fitnessGoal, weaknesses, currentWeek, stageDesc);
    }

    /**
     * 构建饮食分析prompt
     */
    private String buildDietAnalysisPrompt(Map<String, Object> dailyDietData)
    {
        return String.format(
                "你是一位专业的营养师和运动营养专家。请根据以下当日饮食数据，进行全面的营养分析和调整建议。\n\n"
                + "当日饮食数据：\n"
                + "- 总热量：%s kcal\n"
                + "- 蛋白质：%s g\n"
                + "- 碳水：%s g\n"
                + "- 脂肪：%s g\n"
                + "- 健身目标：%s\n\n"
                + "请分析是否符合健身目标（减脂/增肌/维持），并给出具体调整建议。\n"
                + "请严格按照以下JSON格式返回（不要包含其他文字）：\n"
                + "{\n"
                + "  \"assessment\": \"整体饮食评估（包括热量是否达标、营养结构是否合理，150-250字）\",\n"
                + "  \"calorieGap\": \"热量缺口或盈余（如+200kcal或-150kcal）\",\n"
                + "  \"proteinAdvice\": \"蛋白质摄入建议（当前水平评价+调整方向，50-100字）\",\n"
                + "  \"carbsAdvice\": \"碳水摄入建议（当前水平评价+调整方向，50-100字）\",\n"
                + "  \"fatAdvice\": \"脂肪摄入建议（当前水平评价+调整方向，50-100字）\",\n"
                + "  \"mealAdjustments\": [\n"
                + "    {\"meal\": \"早餐\", \"currentIssue\": \"当前问题\", \"suggestion\": \"调整建议\", \"targetCalories\": \"目标热量\"},\n"
                + "    {\"meal\": \"午餐\", \"currentIssue\": \"当前问题\", \"suggestion\": \"调整建议\", \"targetCalories\": \"目标热量\"},\n"
                + "    {\"meal\": \"晚餐\", \"currentIssue\": \"当前问题\", \"suggestion\": \"调整建议\", \"targetCalories\": \"目标热量\"}\n"
                + "  ]\n"
                + "}",
                String.valueOf(dailyDietData.getOrDefault("totalCalories", "未知")),
                String.valueOf(dailyDietData.getOrDefault("protein", "未知")),
                String.valueOf(dailyDietData.getOrDefault("carbs", "未知")),
                String.valueOf(dailyDietData.getOrDefault("fat", "未知")),
                String.valueOf(dailyDietData.getOrDefault("fitnessGoal", "未知")));
    }

    /**
     * 构建动作教学prompt
     */
    private String buildExerciseTutorialPrompt(String exerciseName)
    {
        return String.format(
                "你是一位专业的健身教练和运动康复专家。请为以下动作生成详细的教学指导。\n\n"
                + "动作名称：%s\n\n"
                + "请严格按照以下JSON格式返回（不要包含其他文字）：\n"
                + "{\n"
                + "  \"steps\": [\n"
                + "    \"步骤1：详细描述（包括起始姿势、身体位置）\",\n"
                + "    \"步骤2：详细描述（包括动作过程、运动轨迹）\",\n"
                + "    \"步骤3：详细描述（包括结束姿势、注意事项）\"\n"
                + "  ],\n"
                + "  \"tips\": [\n"
                + "    \"技巧1：提高训练效果的技巧\",\n"
                + "    \"技巧2：发力技巧\"\n"
                + "  ],\n"
                + "  \"commonMistakes\": [\n"
                + "    \"常见错误1：描述+纠正方法\",\n"
                + "    \"常见错误2：描述+纠正方法\"\n"
                + "  ],\n"
                + "  \"breathPattern\": \"呼吸方式描述（如：发力时呼气，还原时吸气）\",\n"
                + "  \"videoReference\": \"参考视频建议（描述可参考的关键词或视频类型）\"\n"
                + "}",
                exerciseName);
    }

    /**
     * 模拟分析结果（当AI API不可用时降级使用）
     */
    private Map<String, Object> buildMockAnalysisResult(String height, String weight, String bmi,
            String exerciseFrequency, String fitnessStage, String fitnessGoal)
    {
        try
        {
            String mockJson = String.format(
                    "{"
                    + "\"bodyAnalysis\": \"根据您提供的数据（身高%s cm，体重%s kg，BMI=%s），您的体重处于正常范围。"
                    + "建议维持当前体重并关注体成分的优化。对于%s阶段的训练者，"
                    + "当前的身体基础条件适合进行系统化的健身训练。\","
                    + "\"exerciseEvaluation\": \"您的当前运动频次为%s，运动习惯%s。"
                    + "在%s阶段，建议逐步建立规律的运动习惯，"
                    + "确保每周至少3-4次有效的训练。运动类型建议多样化，兼顾有氧和力量训练。\","
                    + "\"weaknesses\": \"根据您的%s阶段和数据推断，可能存在的薄弱项包括："
                    + "核心稳定性不足、上肢力量偏弱、心肺耐力有提升空间。建议针对性加强这些方面。\","
                    + "\"suggestions\": \"1. 饮食方面：保证每日蛋白质摄入充足（1.6-2.0g/kg体重），"
                    + "控制精制碳水摄入。2. 训练方面：建议采用'热身-力量-有氧-拉伸'的四段式训练结构，"
                    + "每周训练4次。3. 休息方面：保证每天7-8小时睡眠，训练间隔至少24小时。"
                    + "4. 阶段性目标：前4周以适应性训练为主，逐步增加训练负荷。\""
                    + "}",
                    height, weight, bmi, fitnessStage,
                    exerciseFrequency,
                    fitnessStage.equals("beginner") ? "处于起步阶段" : "已建立基础",
                    fitnessStage);
            return objectMapper.readValue(mockJson, Map.class);
        }
        catch (Exception e)
        {
            log.error("构建模拟分析结果失败", e);
            return java.util.Collections.emptyMap();
        }
    }

    /**
     * 模拟推荐方案结果（当AI API不可用时降级使用）
     */
    private Map<String, Object> buildMockRecommendationResult(String fitnessGoal)
    {
        try
        {
            String mockJson = "{"
                    + "\"exercisePlan\": {"
                    + "  \"weeklySchedule\": ["
                    + "    {\"day\": \"周一\", \"content\": \"上肢力量训练（俯卧撑、哑铃推举、划船）+ 30分钟有氧\", \"duration\": \"60分钟\", \"intensity\": \"中等\"},"
                    + "    {\"day\": \"周二\", \"content\": \"下肢训练（深蹲、弓步、腿举）+ 核心训练\", \"duration\": \"45分钟\", \"intensity\": \"中等\"},"
                    + "    {\"day\": \"周三\", \"content\": \"主动恢复日（瑜伽、拉伸、散步30分钟）\", \"duration\": \"30分钟\", \"intensity\": \"低\"},"
                    + "    {\"day\": \"周四\", \"content\": \"上肢+核心综合训练 + HIIT 20分钟\", \"duration\": \"60分钟\", \"intensity\": \"高\"},"
                    + "    {\"day\": \"周五\", \"content\": \"下肢力量训练（硬拉、臀桥、小腿提踵）+ 柔韧性训练\", \"duration\": \"50分钟\", \"intensity\": \"中等\"},"
                    + "    {\"day\": \"周六\", \"content\": \"户外有氧运动（跑步、骑行、游泳任选）45分钟\", \"duration\": \"45分钟\", \"intensity\": \"中等\"},"
                    + "    {\"day\": \"周日\", \"content\": \"完全休息日\""
                    + ", \"duration\": \"-\", \"intensity\": \"休息\"}"
                    + "  ],"
                    + "  \"warmUp\": \"每次训练前进行5-10分钟动态热身：开合跳、肩关节环绕、髋关节激活、动态拉伸\","
                    + "  \"coolDown\": \"每次训练后进行5-10分钟静态拉伸：重点拉伸胸大肌、背阔肌、股四头肌、腘绳肌\","
                    + "  \"notes\": \"1. 训练前确保充分热身；2. 动作质量优先于重量；3. 感到不适立即停止；4. 每次训练间隔至少24小时让肌肉恢复\""
                    + "},"
                    + "\"dietPlan\": {"
                    + "  \"dailyCalories\": \"2200-2500\","
                    + "  \"proteinRatio\": \"30%\","
                    + "  \"carbRatio\": \"45%\","
                    + "  \"fatRatio\": \"25%\","
                    + "  \"mealSuggestions\": ["
                    + "    {\"meal\": \"早餐\", \"content\": \"全麦面包2片 + 鸡蛋2个 + 牛奶250ml + 香蕉1根\", \"calories\": \"约450kcal\"},"
                    + "    {\"meal\": \"午餐\", \"content\": \"糙米饭150g + 鸡胸肉150g + 西兰花200g + 橄榄油10ml\", \"calories\": \"约650kcal\"},"
                    + "    {\"meal\": \"加餐\", \"content\": \"希腊酸奶150g + 坚果30g\", \"calories\": \"约250kcal\"},"
                    + "    {\"meal\": \"晚餐\", \"content\": \"红薯150g + 三文鱼150g + 混合蔬菜沙拉\", \"calories\": \"约550kcal\"},"
                    + "    {\"meal\": \"练后加餐\", \"content\": \"乳清蛋白粉1勺 + 脱脂牛奶250ml\", \"calories\": \"约200kcal\"}"
                    + "  ],"
                    + "  \"notes\": \"1. 保证每日饮水量2-3升；2. 训练日适当增加碳水摄入；3. 避免高糖加工食品；4. 晚餐在睡前3小时完成\""
                    + "}"
                    + "}";
            return objectMapper.readValue(mockJson, Map.class);
        }
        catch (Exception e)
        {
            log.error("构建模拟推荐方案结果失败", e);
            return java.util.Collections.emptyMap();
        }
    }

    /**
     * 模拟周期训练计划结果（当AI API不可用时降级使用）
     */
    private Map<String, Object> buildMockPeriodizedPlanResult(String fitnessStage, String fitnessGoal,
            String weaknesses, int currentWeek)
    {
        try
        {
            boolean isBeginner = "beginner".equals(fitnessStage) || "新手".equals(fitnessStage);
            int weekInPeriod = ((currentWeek - 1) % 4) + 1;
            String mockJson;

            if (isBeginner)
            {
                switch (weekInPeriod)
                {
                    case 1:
                        mockJson = "{"
                                + "\"phaseName\": \"适应期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"低强度适应+动作学习\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"全身适应性训练\", \"sets\": 2, \"reps\": \"12-15\", \"weightPercent\": \"40%-50%\", \"restSeconds\": 120, \"notes\": \"以学习动作为主\"},"
                                + "    {\"day\": \"周三\", \"name\": \"核心稳定性训练\", \"sets\": 2, \"reps\": \"10-12\", \"weightPercent\": \"40%-50%\", \"restSeconds\": 120, \"notes\": \"关注核心发力\"},"
                                + "    {\"day\": \"周五\", \"name\": \"有氧基础训练\", \"sets\": 1, \"reps\": \"持续20-30分钟\", \"weightPercent\": \"-\", \"restSeconds\": 0, \"notes\": \"低强度恒速有氧\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"适应期重点：学习正确的动作模式，建立神经肌肉连接。不要追求重量，动作质量优先。每次训练后进行充分拉伸，保证充足睡眠促进恢复。\""
                                + "}";
                        break;
                    case 2:
                    case 3:
                        mockJson = "{"
                                + "\"phaseName\": \"增肌期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"中等强度+逐步加负荷\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"上肢推拉训练\", \"sets\": 3, \"reps\": \"10-12\", \"weightPercent\": \"60%-70%\", \"restSeconds\": 90, \"notes\": \"逐渐增加重量\"},"
                                + "    {\"day\": \"周三\", \"name\": \"下肢力量训练\", \"sets\": 3, \"reps\": \"10-12\", \"weightPercent\": \"60%-70%\", \"restSeconds\": 90, \"notes\": \"注意膝盖不超过脚尖\"},"
                                + "    {\"day\": \"周五\", \"name\": \"全身循环训练\", \"sets\": 3, \"reps\": \"10-12\", \"weightPercent\": \"55%-65%\", \"restSeconds\": 60, \"notes\": \"兼顾心肺和力量\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"增肌期重点：保持渐进超负荷原则，每周尝试增加2.5-5kg重量或增加1-2次重复。确保每日蛋白质摄入1.6-2.0g/kg体重。记录每次训练数据以便追踪进步。\""
                                + "}";
                        break;
                    default:
                        mockJson = "{"
                                + "\"phaseName\": \"恢复期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"主动恢复+技术打磨\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"轻量技术训练\", \"sets\": 2, \"reps\": \"12-15\", \"weightPercent\": \"40%-50%\", \"restSeconds\": 120, \"notes\": \"回归基础动作\"},"
                                + "    {\"day\": \"周三\", \"name\": \"柔韧性与灵活度训练\", \"sets\": 1, \"reps\": \"-\", \"weightPercent\": \"-\", \"restSeconds\": 0, \"notes\": \"瑜伽/拉伸为主\"},"
                                + "    {\"day\": \"周五\", \"name\": \"低强度有氧\", \"sets\": 1, \"reps\": \"20分钟\", \"weightPercent\": \"-\", \"restSeconds\": 0, \"notes\": \"散步/游泳/骑行\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"恢复期重点：让身体充分恢复，为下一个训练周期做准备。保持轻度活动促进血液循环，帮助肌肉修复。可以尝试泡沫轴放松和按摩。检查并调整下个周期的训练目标。\""
                                + "}";
                }
            }
            else
            {
                switch (weekInPeriod)
                {
                    case 1:
                        mockJson = "{"
                                + "\"phaseName\": \"力量期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"大重量低次数力量突破\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"大重量上肢训练\", \"sets\": 5, \"reps\": \"3-5\", \"weightPercent\": \"85%-95%\", \"restSeconds\": 180, \"notes\": \"每组做到力竭前停止\"},"
                                + "    {\"day\": \"周三\", \"name\": \"大重量下肢训练\", \"sets\": 5, \"reps\": \"3-5\", \"weightPercent\": \"85%-95%\", \"restSeconds\": 180, \"notes\": \"确保充分热身\"},"
                                + "    {\"day\": \"周五\", \"name\": \"辅助力量+核心\", \"sets\": 4, \"reps\": \"6-8\", \"weightPercent\": \"75%-85%\", \"restSeconds\": 120, \"notes\": \"辅助肌群力量训练\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"力量期重点：以三大项（深蹲、卧推、硬拉）为基础，追求神经系统的适应和力量突破。组间充分休息（3-5分钟），关注动作技术避免受伤。训练前进行充分热身激活。\""
                                + "}";
                        break;
                    case 2:
                    case 3:
                        mockJson = "{"
                                + "\"phaseName\": \"增肌期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"中重量中次数肌肥大训练\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"胸+三头训练\", \"sets\": 4, \"reps\": \"8-12\", \"weightPercent\": \"70%-80%\", \"restSeconds\": 90, \"notes\": \"关注肌肉感受度\"},"
                                + "    {\"day\": \"周二\", \"name\": \"背+二头训练\", \"sets\": 4, \"reps\": \"8-12\", \"weightPercent\": \"70%-80%\", \"restSeconds\": 90, \"notes\": \"控制离心阶段\"},"
                                + "    {\"day\": \"周四\", \"name\": \"肩部训练\", \"sets\": 4, \"reps\": \"10-15\", \"weightPercent\": \"65%-75%\", \"restSeconds\": 60, \"notes\": \"侧重中后束\"},"
                                + "    {\"day\": \"周五\", \"name\": \"腿部训练\", \"sets\": 4, \"reps\": \"8-12\", \"weightPercent\": \"70%-80%\", \"restSeconds\": 90, \"notes\": \"深蹲+腿举+腿弯举\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"增肌期重点：采用分化训练（推/拉/腿），每个肌群每周训练2次。保持每组做至接近力竭，注重离心控制（2-4秒）。日摄入热量需盈余300-500kcal，确保蛋白质2.0g/kg体重。\""
                                + "}";
                        break;
                    default:
                        mockJson = "{"
                                + "\"phaseName\": \"超量恢复期\","
                                + "\"weeklyPlan\": [{"
                                + "  \"week\": " + currentWeek + ","
                                + "  \"focus\": \"减量训练+超量恢复\","
                                + "  \"workouts\": ["
                                + "    {\"day\": \"周一\", \"name\": \"减量全身训练\", \"sets\": 3, \"reps\": \"8-10\", \"weightPercent\": \"60%-70%\", \"restSeconds\": 120, \"notes\": \"训练量减少30%-50%\"},"
                                + "    {\"day\": \"周三\", \"name\": \"技术训练+灵活性\", \"sets\": 2, \"reps\": \"10-12\", \"weightPercent\": \"50%-60%\", \"restSeconds\": 90, \"notes\": \"打磨动作技术\"},"
                                + "    {\"day\": \"周五\", \"name\": \"主动恢复\", \"sets\": 1, \"reps\": \"-\", \"weightPercent\": \"-\", \"restSeconds\": 0, \"notes\": \"按摩/拉伸/轻度有氧\"}"
                                + "  ]"
                                + "}],"
                                + "\"periodNotes\": \"超量恢复期重点：大幅降低训练量和强度，让身体从累积的疲劳中恢复。这个阶段后力量和肌肉会进入超量恢复状态。保持营养摄入不减少，尤其是蛋白质。可以进行身体成分测量评估周期训练成果。\""
                                + "}";
                }
            }
            return objectMapper.readValue(mockJson, Map.class);
        }
        catch (Exception e)
        {
            log.error("构建模拟周期训练计划结果失败", e);
            return java.util.Collections.emptyMap();
        }
    }

    /**
     * 模拟饮食分析结果（当AI API不可用时降级使用）
     */
    private Map<String, Object> buildMockDietAnalysisResult(Map<String, Object> dailyDietData)
    {
        try
        {
            String fitnessGoal = String.valueOf(dailyDietData.getOrDefault("fitnessGoal", "维持"));
            String mockJson = "{"
                    + "\"assessment\": \"根据您当日饮食数据分析，整体营养结构基本合理。"
                    + "若您的目标是" + fitnessGoal + "，建议进一步调整三大营养素的比例以达到最佳效果。"
                    + "注意保持饮食的多样性和均衡性，避免单一营养素摄入过度。\","
                    + "\"calorieGap\": \"估算约" + ("减脂".equals(fitnessGoal) ? "-200" : "增肌".equals(fitnessGoal) ? "+300" : "\u00B10") + "kcal\","
                    + "\"proteinAdvice\": \"蛋白质是肌肉修复和生长的关键。"
                    + ("减脂".equals(fitnessGoal) ? "减脂期需保证每日1.8-2.2g/kg体重的蛋白质摄入，防止肌肉流失。"
                    : "增肌".equals(fitnessGoal) ? "增肌期建议每日1.6-2.0g/kg体重的蛋白质摄入，分4-5餐均匀摄入。"
                    : "维持期保持每日1.2-1.6g/kg体重即可。") + "\","
                    + "\"carbsAdvice\": \"碳水是运动的主要能量来源。"
                    + ("减脂".equals(fitnessGoal) ? "减脂期建议碳水占总热量35%-40%，优先选择低GI食物，训练前后适量补充。"
                    : "增肌".equals(fitnessGoal) ? "增肌期可适当增加碳水比例至45%-55%，训练日碳水摄入可略高于休息日。"
                    : "维持期碳水占比保持在40%-50%即可。") + "\","
                    + "\"fatAdvice\": \"健康脂肪对激素水平维持至关重要。"
                    + "建议脂肪占总热量的20%-30%，优先选择不饱和脂肪酸（橄榄油、鱼油、坚果等），"
                    + "避免反式脂肪和过量饱和脂肪。\","
                    + "\"mealAdjustments\": ["
                    + "  {\"meal\": \"早餐\", \"currentIssue\": \"待优化\", \"suggestion\": \"增加优质蛋白来源（鸡蛋、牛奶、豆浆），搭配复合碳水\", \"targetCalories\": \"约400-500kcal\"},"
                    + "  {\"meal\": \"午餐\", \"currentIssue\": \"待优化\", \"suggestion\": \"保证足量蛋白质+蔬菜+粗粮主食，七八分饱为宜\", \"targetCalories\": \"约600-700kcal\"},"
                    + "  {\"meal\": \"晚餐\", \"currentIssue\": \"待优化\", \"suggestion\": \"减少碳水摄入，以蛋白质和蔬菜为主，睡前3小时完成\", \"targetCalories\": \"约400-500kcal\"}"
                    + "]"
                    + "}";
            return objectMapper.readValue(mockJson, Map.class);
        }
        catch (Exception e)
        {
            log.error("构建模拟饮食分析结果失败", e);
            return java.util.Collections.emptyMap();
        }
    }

    /**
     * 模拟动作教学结果（当AI API不可用时降级使用）
     */
    private Map<String, Object> buildMockExerciseTutorialResult(String exerciseName)
    {
        try
        {
            String mockJson = "{"
                    + "\"steps\": ["
                    + "  \"步骤1：起始姿势 - 选择适当的重量，调整器械/站位，确保身体稳定，脊柱保持中立位\","
                    + "  \"步骤2：动作执行 - 以可控的速度进行" + exerciseName + "，注意全程保持肌肉张力，避免借力\","
                    + "  \"步骤3：结束姿势 - 在动作末端稍作停顿（1-2秒），感受目标肌群的收缩，然后缓慢还原至起始位置\""
                    + "],"
                    + "\"tips\": ["
                    + "  \"技巧1：保持核心收紧，这能帮助稳定躯干，提高力量传导效率\","
                    + "  \"技巧2：关注离心阶段（下降/还原阶段），建议用时2-4秒，离心训练对肌肉生长刺激更强\","
                    + "  \"技巧3：训练前进行目标肌群的激活训练（如弹力带激活），可以提高训练效果\""
                    + "],"
                    + "\"commonMistakes\": ["
                    + "  \"常见错误1：使用过大重量导致动作变形 - 建议降低重量，确保全程动作标准\","
                    + "  \"常见错误2：耸肩/含胸 - 注意保持肩胛骨稳定，挺胸收腹\","
                    + "  \"常见错误3：速度过快 - 控制动作节奏，避免使用惯性完成动作\""
                    + "],"
                    + "\"breathPattern\": \"发力/推举阶段呼气，还原/下降阶段吸气。保持呼吸均匀，避免憋气（Valsalva动作除外，适用于大重量训练时保护脊柱）\","
                    + "\"videoReference\": \"可在视频平台搜索'" + exerciseName + " 标准动作教学'或'" + exerciseName + " tutorial'查看专业教练的动作演示\""
                    + "}";
            return objectMapper.readValue(mockJson, Map.class);
        }
        catch (Exception e)
        {
            log.error("构建模拟动作教学结果失败", e);
            return java.util.Collections.emptyMap();
        }
    }
}
