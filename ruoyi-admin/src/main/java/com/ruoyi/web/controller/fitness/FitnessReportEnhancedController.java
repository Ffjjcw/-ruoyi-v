package com.ruoyi.web.controller.fitness;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * AI分析报告控制器（增强版）
 * 综合训练记录+饮食数据+伤病档案生成深度分析
 */
@RestController
@RequestMapping("/fitness/report")
public class FitnessReportEnhancedController extends BaseController
{
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AIService ai;

    /** 获取报告列表 */
    @GetMapping("/list")
    public AjaxResult list() {
        Long uid = SecurityUtils.getUserId();
        return success(jdbc.queryForList("SELECT * FROM ai_report WHERE user_id=? AND del_flag='0' ORDER BY create_time DESC", uid));
    }

    /** AI生成综合分析报告 */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @RateLimiter(count = 5, time = 60)
    @Log(title = "AI分析报告", businessType = BusinessType.INSERT)
    @PostMapping("/generate")
    public AjaxResult generate() {
        Long uid = SecurityUtils.getUserId();

        // 1. 计算训练天数
        int totalDays = jdbc.queryForObject(
            "SELECT COUNT(DISTINCT training_date) FROM fitness_training_record WHERE user_id=?", Integer.class, uid);
        long firstDate = 0;
        try {
            var r = jdbc.queryForList("SELECT MIN(create_time) as d FROM fitness_data WHERE user_id=?", uid);
            if (!r.isEmpty() && r.get(0).get("d") != null) firstDate = ((java.sql.Timestamp)r.get(0).get("d")).getTime();
        } catch(Exception e) {}

        // 2. <7天 → 鼓励报告
        if (totalDays < 7) {
            return success(buildEncourageReport(uid, totalDays));
        }

        // 3. 收集综合数据
        Map<String,Object> ctx = collectContext(uid);
        // 4. 检查>6个月 → 加分
        if (firstDate > 0 && System.currentTimeMillis() - firstDate > 180L*24*3600*1000) {
            grantLongTermBonus(uid);
        }

        // 5. 调用AI
        try {
            String prompt = buildPrompt(ctx);
            List<Map<String,Object>> msgs = new ArrayList<>();
            Map<String,Object> m = new HashMap<>(); m.put("role","user"); m.put("content",prompt); msgs.add(m);
            String reply = ai.fitnessChat(msgs,
                "你是资深运动科学专家和IFBB Pro教练。请根据综合数据深度分析用户现状并给出专业建议。返回纯文本报告。");

            // 保存报告
            jdbc.update("INSERT INTO ai_report(user_id,report_title,body_analysis,exercise_evaluation,weaknesses,suggestions,create_by,create_time) VALUES(?,?,?,?,?,?,?,sysdate())",
                uid, "综合训练分析报告("+LocalDate.now()+")", reply, "综合评估", "趋势分析", "建议", "admin");
            return success(reply);
        } catch(Exception e) {
            return success(buildFallbackReport(ctx, totalDays));
        }
    }

    /** 鼓励报告（<7天） */
    private Map<String,Object> buildEncourageReport(Long uid, int days) {
        Map<String,Object> r = new HashMap<>();
        r.put("title","💪 加油！你正在开启健身之旅");
        r.put("type","encourage");
        r.put("days", days);
        r.put("body", String.format(
            "你已经坚持了 %d 天训练，每一滴汗水都在塑造更好的你！\n\n" +
            "🏋️ 健身是一场马拉松，不是短跑\n" +
            "📈 研究表明，坚持21天就能养成习惯\n" +
            "🔥 你的每一次训练都在为未来积累\n\n" +
            "继续坚持下去，7天后我会为你生成第一份专业分析报告！", days));
        r.put("nextCheckDays", 7 - days);
        return r;
    }

    /** 收集总体上下文 */
    private Map<String,Object> collectContext(Long uid) {
        Map<String,Object> ctx = new HashMap<>();
        // 训练频次
        var trainStats = jdbc.queryForMap("SELECT COUNT(*) cnt,SUM(weight_kg*reps) vol FROM fitness_training_record WHERE user_id=? AND training_date>=DATE_SUB(CURDATE(),INTERVAL 30 DAY)", uid);
        ctx.put("trainDays30", trainStats.get("cnt"));
        ctx.put("totalVolume", trainStats.get("vol"));
        // 肌群分布
        ctx.put("muscleDist", jdbc.queryForList("SELECT exercise_category,COUNT(*) cnt,SUM(weight_kg*reps) vol FROM fitness_training_record WHERE user_id=? AND training_date>=DATE_SUB(CURDATE(),INTERVAL 30 DAY) GROUP BY exercise_category ORDER BY vol DESC", uid));
        // 体重变化
        ctx.put("weightTrend", jdbc.queryForList("SELECT create_time,weight,bmi FROM fitness_data WHERE user_id=? AND create_time>=DATE_SUB(CURDATE(),INTERVAL 30 DAY) ORDER BY create_time", uid));
        // 近7天饮食
        ctx.put("diet7", jdbc.queryForList("SELECT record_date,SUM(calories) cal,SUM(protein) pro FROM fitness_diet_intake WHERE user_id=? AND record_date>=DATE_SUB(CURDATE(),INTERVAL 6 DAY) GROUP BY record_date", uid));
        // 伤病档案
        ctx.put("injuries", jdbc.queryForList("SELECT * FROM fitness_injury_profile WHERE user_id=? AND is_active='1'", uid));
        // 最新健身数据
        var latest = jdbc.queryForList("SELECT * FROM fitness_data WHERE user_id=? ORDER BY create_time DESC LIMIT 1", uid);
        if (!latest.isEmpty()) ctx.put("latestData", latest.get(0));

        return ctx;
    }

    private void grantLongTermBonus(Long uid) {
        try {
            String exist = jdbc.queryForObject("SELECT COUNT(*) FROM fitness_points WHERE user_id=? AND event_type='long_term_bonus' AND DATE(create_time)=CURDATE()", String.class, uid);
            if ("0".equals(exist)) {
                jdbc.update("INSERT INTO fitness_points(user_id,event_type,points,description,create_time) VALUES(?,'long_term_bonus',200,'坚持训练超过6个月专属奖励',sysdate())", uid);
            }
        } catch(Exception e) { logger.debug("加分失败:{}", e.getMessage()); }
    }

    private String buildPrompt(Map<String,Object> ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是IFBB Pro级健身教练。请根据以下综合数据，生成一份专业分析报告（400-600字）：\n\n");
        sb.append("=== 训练数据 ===\n");
        sb.append("近30天训练天数：").append(ctx.get("trainDays30")).append("\n");
        sb.append("总训练量：").append(ctx.get("totalVolume")).append("kg\n");
        sb.append("肌群分布：").append(ctx.get("muscleDist")).append("\n");
        sb.append("体重趋势：").append(ctx.get("weightTrend")).append("\n");
        sb.append("=== 饮食数据 ===\n");
        sb.append("近7天：").append(ctx.get("diet7")).append("\n");
        sb.append("=== 伤病情况 ===\n");
        sb.append(ctx.get("injuries")).append("\n");
        sb.append("=== 最新体检 ===\n");
        sb.append(ctx.get("latestData")).append("\n\n");
        sb.append("请分析：1.训练现状评价 2.肌群平衡性 3.营养匹配度 4.伤病风险 5.下阶段重点。纯文本，不要JSON。");
        return sb.toString();
    }

    private String buildFallbackReport(Map<String,Object> ctx, int days) {
        return String.format("【健身综合报告】\n\n训练天数：%d天 | 肌群数：%d\n\n建议：\n1. 保持每周3-5次规律训练\n2. 确保蛋白质摄入1.6-2.2g/kg\n3. 关注肌群平衡发展\n\n继续加油，AI深度报告将在数据更充足后自动生成！",
            days, ((List)ctx.get("muscleDist")).size());
    }

    private double r2(double v) { return new BigDecimal(v).setScale(2,RoundingMode.HALF_UP).doubleValue(); }
}
