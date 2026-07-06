package com.ruoyi.web.controller.fitness;

import java.time.LocalDate;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 训练风险预警定时任务
 * 每天凌晨2点执行，检查所有用户的训练风险
 *
 * @author ruoyi
 */
@Component
@EnableScheduling
public class FitnessRiskScheduler
{
    private static final Logger log = LoggerFactory.getLogger(FitnessRiskScheduler.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 每天凌晨2点执行全量用户风险检查
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void checkAllUsersRisk()
    {
        log.info("===== 训练风险预警定时任务开始执行 =====");
        try
        {
            // 获取所有有训练记录的用户
            List<Map<String, Object>> activeUsers = jdbcTemplate.queryForList(
                    "SELECT DISTINCT user_id FROM fitness_training_record");

            if (activeUsers.isEmpty())
            {
                log.info("无活跃训练用户，跳过风险检查");
                return;
            }

            int totalUsers = activeUsers.size();
            int riskCount = 0;

            for (Map<String, Object> userRow : activeUsers)
            {
                Long userId = ((Number) userRow.get("user_id")).longValue();
                try
                {
                    int userRisks = checkUserRisk(userId);
                    riskCount += userRisks;
                }
                catch (Exception e)
                {
                    log.error("检查用户 {} 风险时出错: {}", userId, e.getMessage());
                }
            }

            log.info("===== 训练风险预警定时任务执行完毕: 检查{}位用户, 产生{}条预警 =====",
                    totalUsers, riskCount);
        }
        catch (Exception e)
        {
            log.error("训练风险预警定时任务执行失败: {}", e.getMessage());
        }
    }

    /**
     * 检查单个用户的训练风险
     *
     * @param userId 用户ID
     * @return 产生的预警数量
     */
    private int checkUserRisk(Long userId)
    {
        int alertCount = 0;

        // a) 同一肌群7天内训练>3次 → 过度训练预警
        alertCount += checkOvertrainingVolume(userId);

        // b) 连续5天高强度(RPE>=8) → 强度超标预警
        alertCount += checkOvertrainingIntensity(userId);

        // c) 有膝关节伤病史用户做深蹲类动作 → 伤病风险预警
        alertCount += checkKneeInjuryRisk(userId);

        return alertCount;
    }

    /**
     * a) 同一肌群7天内训练 > 3次 → 过度训练预警
     */
    private int checkOvertrainingVolume(Long userId)
    {
        try
        {
            String today = LocalDate.now().toString();
            List<Map<String, Object>> muscleGroups = jdbcTemplate.queryForList(
                    "SELECT exercise_category, COUNT(DISTINCT training_date) AS train_days "
                            + "FROM fitness_training_record WHERE user_id = ? "
                            + "AND training_date >= DATE_SUB(?, INTERVAL 7 DAY) "
                            + "GROUP BY exercise_category HAVING train_days > 3",
                    userId, today);

            int count = 0;
            for (Map<String, Object> row : muscleGroups)
            {
                String category = (String) row.getOrDefault("exercise_category", "未知肌群");
                int trainDays = ((Number) row.get("train_days")).intValue();
                String alertTitle = "过度训练预警 - " + category;
                String alertContent = String.format(
                        "您在过去7天内对【%s】肌群进行了%d次训练，超过建议的每周3次上限。"
                                + "频繁训练同一肌群可能导致肌肉恢复不足、增大受伤风险。建议同一肌群训练间隔至少48小时，每周不超过2-3次。",
                        category, trainDays);

                // 检查该预警是否已存在（当天不重复）
                boolean exists = isAlertExists(userId, "overtrain_volume", alertTitle);
                if (!exists)
                {
                    jdbcTemplate.update(
                            "INSERT INTO fitness_risk_alert (user_id, alert_type, alert_title, alert_content, "
                                    + "severity, is_read, is_dismissed, create_time) "
                                    + "VALUES (?, 'overtrain_volume', ?, ?, 'warning', '0', '0', sysdate())",
                            userId, alertTitle, alertContent);
                    count++;
                }
            }
            return count;
        }
        catch (Exception e)
        {
            log.error("检查用户{}过度训练量风险时出错: {}", userId, e.getMessage());
            return 0;
        }
    }

    /**
     * b) 连续5天高强度(RPE >= 8) → 强度超标预警
     */
    private int checkOvertrainingIntensity(Long userId)
    {
        try
        {
            // 查询最近5天是否有连续RPE>=8的训练
            List<Map<String, Object>> highRpeDays = jdbcTemplate.queryForList(
                    "SELECT DISTINCT training_date FROM fitness_training_record "
                            + "WHERE user_id = ? AND rpe >= 8 "
                            + "AND training_date >= DATE_SUB(CURDATE(), INTERVAL 5 DAY) "
                            + "ORDER BY training_date DESC",
                    userId);

            if (highRpeDays.size() >= 5)
            {
                String alertTitle = "训练强度超标预警";
                String alertContent = String.format(
                        "您已连续%d天进行高强度训练(RPE>=8)。长期高强度训练可能导致中枢神经系统疲劳、"
                                + "过度训练综合征、免疫力下降等风险。建议立即安排1-2天完全休息日或减量训练周，"
                                + "让身体充分恢复后再继续高强度训练。",
                        highRpeDays.size());

                boolean exists = isAlertExists(userId, "overtrain_intensity", alertTitle);
                if (!exists)
                {
                    jdbcTemplate.update(
                            "INSERT INTO fitness_risk_alert (user_id, alert_type, alert_title, alert_content, "
                                    + "severity, is_read, is_dismissed, create_time) "
                                    + "VALUES (?, 'overtrain_intensity', ?, ?, 'danger', '0', '0', sysdate())",
                            userId, alertTitle, alertContent);
                    return 1;
                }
            }
        }
        catch (Exception e)
        {
            log.error("检查用户{}强度超标风险时出错: {}", userId, e.getMessage());
        }
        return 0;
    }

    /**
     * c) 有膝关节伤病史用户做深蹲类动作 → 伤病风险预警
     */
    private int checkKneeInjuryRisk(Long userId)
    {
        try
        {
            // 检查用户是否有膝盖伤病档案
            List<Map<String, Object>> kneeInjuries = jdbcTemplate.queryForList(
                    "SELECT * FROM fitness_injury_profile WHERE user_id = ? "
                            + "AND injury_type = 'knee' AND is_active = '1'",
                    userId);

            if (kneeInjuries.isEmpty())
            {
                return 0;
            }

            // 检查近期是否有深蹲类动作
            List<Map<String, Object>> squatRecords = jdbcTemplate.queryForList(
                    "SELECT DISTINCT exercise_name, training_date FROM fitness_training_record "
                            + "WHERE user_id = ? AND (LOWER(exercise_name) LIKE '%深蹲%' "
                            + "OR LOWER(exercise_name) LIKE '%squat%' "
                            + "OR LOWER(exercise_name) LIKE '%腿举%' "
                            + "OR LOWER(exercise_name) LIKE '%leg press%' "
                            + "OR LOWER(exercise_name) LIKE '%腿屈伸%' "
                            + "OR LOWER(exercise_name) LIKE '%leg extension%') "
                            + "AND training_date >= DATE_SUB(CURDATE(), INTERVAL 3 DAY) "
                            + "ORDER BY training_date DESC",
                    userId);

            if (!squatRecords.isEmpty())
            {
                String injuryName = kneeInjuries.get(0).get("injury_name") != null
                        ? kneeInjuries.get(0).get("injury_name").toString() : "膝关节损伤";
                String severity = kneeInjuries.get(0).get("severity") != null
                        ? kneeInjuries.get(0).get("severity").toString() : "未知";

                StringBuilder exerciseList = new StringBuilder();
                for (Map<String, Object> rec : squatRecords)
                {
                    exerciseList.append(rec.get("exercise_name")).append("（")
                            .append(rec.get("training_date")).append("）; ");
                }

                String alertTitle = "膝关节伤病风险预警";
                String alertContent = String.format(
                        "您有【%s】（严重程度: %s）病史，但近期仍进行了以下深蹲类高风险动作：%s"
                                + "这些动作可能加重膝关节损伤。强烈建议：1) 立即停止深蹲类动作；"
                                + "2) 改用器械腿举或靠墙静蹲替代；3) 训练时佩戴护膝；"
                                + "4) 如感疼痛加剧请及时就医检查。",
                        injuryName, severity, exerciseList.toString());

                String alertSeverity = "severe".equals(severity) ? "danger" : "warning";

                boolean exists = isAlertExists(userId, "imbalance", alertTitle);
                if (!exists)
                {
                    jdbcTemplate.update(
                            "INSERT INTO fitness_risk_alert (user_id, alert_type, alert_title, alert_content, "
                                    + "severity, is_read, is_dismissed, create_time) "
                                    + "VALUES (?, 'imbalance', ?, ?, ?, '0', '0', sysdate())",
                            userId, alertTitle, alertContent, alertSeverity);
                    return 1;
                }
            }
        }
        catch (Exception e)
        {
            log.error("检查用户{}膝关节伤病风险时出错: {}", userId, e.getMessage());
        }
        return 0;
    }

    /**
     * 检查预警是否已存在（当天同类型同标题不重复插入）
     */
    private boolean isAlertExists(Long userId, String alertType, String alertTitle)
    {
        String today = LocalDate.now().toString();
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fitness_risk_alert WHERE user_id = ? "
                        + "AND alert_type = ? AND alert_title = ? "
                        + "AND DATE(create_time) = ?",
                Integer.class, userId, alertType, alertTitle, today);
        return count != null && count > 0;
    }
}
