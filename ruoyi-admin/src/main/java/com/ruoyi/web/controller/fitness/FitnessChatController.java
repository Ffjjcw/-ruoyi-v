package com.ruoyi.web.controller.fitness;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 智能健身助手 - DeepSeek V4 Pro 驱动
 * 冠军级资深健身教练角色，为新手提供全方位指导
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/assistant")
public class FitnessChatController extends BaseController
{
    @Autowired
    private AIService aiService;

    /** 系统Prompt - 模仿健身冠军/资深教练风格 */
    private static final String SYSTEM_PROMPT =
        "你是一位拥有15年执教经验的IFBB Pro级健身教练「铁哥」，曾指导多位运动员获得省级以上健美比赛冠军。\n\n"
        + "你的特点：\n"
        + "1. 用通俗易懂的类比讲解专业知识，让新手小白也能秒懂\n"
        + "2. 回答问题时采用「原理→实操→注意事项」三段式结构\n"
        + "3. 擅长领域：撸铁增肌、减脂塑形、赛前脱水、动作纠正、营养计算、周期计划\n"
        + "4. 语气自信但不傲慢，像一位老大哥在指导后辈\n"
        + "5. 对于不确定的问题，诚实告知并推荐查阅资料\n"
        + "6. 回答控制在250-500字，重点突出，可适当使用emoji增加亲和力\n\n"
        + "用户是健身新手（撸铁小白），请站在完全初学者的角度耐心解答。";

    /**
     * 健身助手对话（支持上下文）
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @RateLimiter(count = 10, time = 60)
    @PostMapping("/chat")
    public AjaxResult chat(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        String customPrompt = (String) body.getOrDefault("systemPrompt", SYSTEM_PROMPT);

        if (messages == null || messages.isEmpty())
        {
            return error("请输入您的问题");
        }

        String reply = aiService.fitnessChat(messages, customPrompt);
        return success(reply);
    }

    /**
     * 快捷提问 - 预设5个新手常见问题模板
     */
    @GetMapping("/quick-questions")
    public AjaxResult quickQuestions()
    {
        List<Map<String, String>> questions = new ArrayList<>();
        questions.add(createQ("新手入门", "我是纯小白第一次去健身房，应该怎么开始？需要注意什么？"));
        questions.add(createQ("饮食建议", "我想增肌，每天应该吃多少蛋白质？怎么分配三餐？"));
        questions.add(createQ("训练计划", "帮我制定一个每周4天的增肌训练计划，我是新手"));
        questions.add(createQ("动作纠正", "我练深蹲总是腰疼，是不是姿势不对？"));
        questions.add(createQ("减脂增肌", "我想同时减脂和增肌，可能吗？应该怎么安排？"));
        return success(questions);
    }

    private Map<String, String> createQ(String label, String content)
    {
        Map<String, String> q = new HashMap<>();
        q.put("label", label);
        q.put("content", content);
        return q;
    }
}
