package com.ruoyi.web.controller.fitness;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 训练风险预警控制器 - 预警列表查询与已读标记
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/risk")
public class FitnessRiskAlertController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 获取当前用户未读预警列表
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @GetMapping("/alerts")
    public AjaxResult getAlerts()
    {
        Long userId = SecurityUtils.getUserId();
        List<Map<String, Object>> alerts = jdbcTemplate.queryForList(
                "SELECT * FROM fitness_risk_alert WHERE user_id = ? AND is_read = '0' "
                        + "ORDER BY create_time DESC",
                userId);
        return success(alerts);
    }

    /**
     * 标记预警为已读
     */
    @PreAuthorize("@ss.hasPermi('fitness:dashboard:view')")
    @PutMapping("/alerts/{id}/read")
    public AjaxResult markRead(@PathVariable Long id)
    {
        Long userId = SecurityUtils.getUserId();
        int rows = jdbcTemplate.update(
                "UPDATE fitness_risk_alert SET is_read = '1' WHERE id = ? AND user_id = ?",
                id, userId);
        if (rows > 0)
        {
            return success("已标记为已读");
        }
        return error("预警不存在或无权操作");
    }
}
