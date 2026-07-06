package com.ruoyi.web.controller.fitness;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 撸铁训练记录控制器 - 追踪渐进超负荷 & 负荷曲线数据
 */
@RestController
@RequestMapping("/fitness/record")
public class FitnessTrainingRecordController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 训练记录列表 */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) String exerciseName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate)
    {
        startPage();
        Long userId = SecurityUtils.getUserId();
        StringBuilder sql = new StringBuilder(
            "SELECT id,user_id,training_date,exercise_name,exercise_category," +
            "set_number,weight_kg,reps,rm_estimated,rpe,rest_seconds,notes,create_time " +
            "FROM fitness_training_record WHERE user_id=?");
        List<Object> params = new ArrayList<>(); params.add(userId);
        if (exerciseName != null && !exerciseName.isEmpty()) {
            sql.append(" AND exercise_name LIKE ?"); params.add("%"+exerciseName+"%");
        }
        if (startDate != null) { sql.append(" AND training_date >= ?"); params.add(startDate); }
        if (endDate != null)   { sql.append(" AND training_date <= ?"); params.add(endDate); }
        sql.append(" ORDER BY training_date DESC, set_number ASC");
        return getDataTable(jdbcTemplate.queryForList(sql.toString(), params.toArray()));
    }

    /** 新增一组训练记录 */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @Log(title="训练记录",businessType=BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Map<String,Object> record) {
        Long userId = SecurityUtils.getUserId();
        String trainingDate = (String)record.get("trainingDate");
        String exerciseName = (String)record.get("exerciseName");
        Integer setNumber = record.get("setNumber")!=null ? ((Number)record.get("setNumber")).intValue() : 1;
        Double weightKg   = record.get("weightKg")!=null   ? ((Number)record.get("weightKg")).doubleValue()  : 0;
        Integer reps      = record.get("reps")!=null       ? ((Number)record.get("reps")).intValue()         : 0;
        Integer rpe        = record.get("rpe")!=null        ? ((Number)record.get("rpe")).intValue()          : null;
        Integer restSeconds= record.get("restSeconds")!=null? ((Number)record.get("restSeconds")).intValue()  : 90;
        String notes       = (String)record.get("notes");

        // 估算1RM (Epley公式)
        double rmEstimated = reps > 0 ? round2(weightKg * (1 + reps / 30.0)) : 0;

        jdbcTemplate.update(
            "INSERT INTO fitness_training_record (user_id,training_date,exercise_name,set_number," +
            "weight_kg,reps,rm_estimated,rpe,rest_seconds,notes,create_time) VALUES (?,?,?,?,?,?,?,?,?,?,sysdate())",
            userId,trainingDate,exerciseName,setNumber,weightKg,reps,rmEstimated,rpe,restSeconds,notes);
        return success();
    }

    /** 批量新增（一次训练多组） */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @Log(title="训练记录批量",businessType=BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batchAdd(@RequestBody Map<String,Object> body) {
        Long userId = SecurityUtils.getUserId();
        String trainingDate = (String)body.get("trainingDate");
        String category = (String)body.getOrDefault("category","");
        @SuppressWarnings("unchecked")
        List<Map<String,Object>> records = (List<Map<String,Object>>)body.get("records");
        if (records == null || records.isEmpty()) return error("请输入训练数据");
        for (int i=0;i<records.size();i++) {
            Map<String,Object> r = records.get(i);
            String exName = (String)r.get("exerciseName");
            Double w = r.get("weightKg")!=null ? ((Number)r.get("weightKg")).doubleValue() : 0;
            Integer rep = r.get("reps")!=null ? ((Number)r.get("reps")).intValue() : 0;
            double rmE = rep > 0 ? round2(w * (1 + rep / 30.0)) : 0;
            jdbcTemplate.update(
                "INSERT INTO fitness_training_record (user_id,training_date,exercise_name,exercise_category,set_number,weight_kg,reps,rm_estimated,create_time) VALUES (?,?,?,?,?,?,?,?,sysdate())",
                userId,trainingDate,exName,category,i+1,w,rep,rmE);
        }
        return success("已记录"+records.size()+"组训练数据");
    }

    /** 负荷曲线数据 - 核心！ */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @GetMapping("/load-curve")
    public AjaxResult loadCurve(@RequestParam String exerciseName) {
        Long userId = SecurityUtils.getUserId();
        List<Map<String,Object>> data = jdbcTemplate.queryForList(
            "SELECT training_date,MAX(rm_estimated) as max_1rm,MAX(weight_kg) as max_weight," +
            "SUM(weight_kg*reps) as total_volume FROM fitness_training_record " +
            "WHERE user_id=? AND exercise_name=? GROUP BY training_date ORDER BY training_date ASC",
            userId, exerciseName);
        return success(data);
    }

    /** 按肌群汇总近期负荷 */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @GetMapping("/muscle-summary")
    public AjaxResult muscleSummary(@RequestParam(defaultValue="30") int days) {
        Long userId = SecurityUtils.getUserId();
        List<Map<String,Object>> data = jdbcTemplate.queryForList(
            "SELECT exercise_category,COUNT(*) as set_count,SUM(weight_kg*reps) as total_volume," +
            "MAX(rm_estimated) as max_rm FROM fitness_training_record " +
            "WHERE user_id=? AND training_date >= DATE_SUB(CURDATE(),INTERVAL ? DAY) " +
            "GROUP BY exercise_category ORDER BY total_volume DESC",
            userId, days);
        return success(data);
    }

    /** 训练频次热力图数据 */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @GetMapping("/heatmap")
    public AjaxResult heatmap(@RequestParam(defaultValue="90") int days) {
        Long userId = SecurityUtils.getUserId();
        List<Map<String,Object>> data = jdbcTemplate.queryForList(
            "SELECT training_date,COUNT(*) as set_count,SUM(weight_kg*reps) as volume " +
            "FROM fitness_training_record WHERE user_id=? AND training_date >= DATE_SUB(CURDATE(),INTERVAL ? DAY) " +
            "GROUP BY training_date", userId, days);
        return success(data);
    }

    /** 删除记录 */
    @PreAuthorize("@ss.hasPermi('fitness:record:list')")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        jdbcTemplate.update("DELETE FROM fitness_training_record WHERE id=? AND user_id=?", id, SecurityUtils.getUserId());
        return success();
    }

    private double round2(double v) {
        return new BigDecimal(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
