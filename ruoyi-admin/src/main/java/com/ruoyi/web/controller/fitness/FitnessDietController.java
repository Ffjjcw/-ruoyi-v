package com.ruoyi.web.controller.fitness;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 饮食记录模块
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/diet")
public class FitnessDietController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 按日期查询饮食列表（分页）
     */
    @PreAuthorize("@ss.hasPermi('fitness:diet:list')")
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String recordDate)
    {
        startPage();
        Long userId = SecurityUtils.getUserId();

        String sql;
        List<Map<String, Object>> list;
        if (recordDate != null && !recordDate.isEmpty())
        {
            sql = "SELECT * FROM fitness_diet_record WHERE user_id = ? AND record_date = ? ORDER BY meal_type, create_time";
            list = jdbcTemplate.queryForList(sql, userId, recordDate);
        }
        else
        {
            sql = "SELECT * FROM fitness_diet_record WHERE user_id = ? ORDER BY record_date DESC, meal_type, create_time";
            list = jdbcTemplate.queryForList(sql, userId);
        }

        return getDataTable(list);
    }

    /**
     * 新增饮食记录
     */
    @PreAuthorize("@ss.hasPermi('fitness:diet:list')")
    @Log(title = "新增饮食记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Map<String, Object> params)
    {
        Long userId = SecurityUtils.getUserId();

        String insertSql = "INSERT INTO fitness_diet_record (user_id, record_date, meal_type, food_name, "
                + "portion_g, calories, protein_g, carbs_g, fat_g, notes, create_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(insertSql,
                userId,
                params.getOrDefault("recordDate", ""),
                params.getOrDefault("mealType", ""),
                params.getOrDefault("foodName", ""),
                params.getOrDefault("portionG", 0),
                params.getOrDefault("calories", 0),
                params.getOrDefault("proteinG", 0),
                params.getOrDefault("carbsG", 0),
                params.getOrDefault("fatG", 0),
                params.getOrDefault("notes", ""),
                LocalDateTime.now());

        return success("饮食记录添加成功");
    }

    /**
     * 当日营养汇总
     */
    @PreAuthorize("@ss.hasPermi('fitness:diet:list')")
    @GetMapping("/summary")
    public AjaxResult summary(@RequestParam(required = false) String recordDate)
    {
        Long userId = SecurityUtils.getUserId();
        String queryDate = recordDate != null && !recordDate.isEmpty() ? recordDate : java.time.LocalDate.now().toString();

        String sql = "SELECT COALESCE(SUM(calories), 0) AS totalCalories, "
                + "COALESCE(SUM(protein_g), 0) AS totalProtein, "
                + "COALESCE(SUM(carbs_g), 0) AS totalCarbs, "
                + "COALESCE(SUM(fat_g), 0) AS totalFat, "
                + "COUNT(*) AS recordCount "
                + "FROM fitness_diet_record WHERE user_id = ? AND record_date = ?";
        Map<String, Object> summaryMap = jdbcTemplate.queryForMap(sql, userId, queryDate);

        Map<String, Object> result = new HashMap<>();
        result.put("recordDate", queryDate);
        result.put("totalCalories", summaryMap.getOrDefault("totalCalories", 0L));
        result.put("totalProtein", summaryMap.getOrDefault("totalProtein", 0.0));
        result.put("totalCarbs", summaryMap.getOrDefault("totalCarbs", 0.0));
        result.put("totalFat", summaryMap.getOrDefault("totalFat", 0.0));
        result.put("recordCount", summaryMap.getOrDefault("recordCount", 0));
        return success(result);
    }

    /**
     * 删除饮食记录
     */
    @PreAuthorize("@ss.hasPermi('fitness:diet:list')")
    @Log(title = "删除饮食记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        Long userId = SecurityUtils.getUserId();

        // 校验是否为当前用户的记录
        String checkSql = "SELECT COUNT(*) FROM fitness_diet_record WHERE id = ? AND user_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, id, userId);
        if (count == null || count == 0)
        {
            return error("记录不存在或无权删除");
        }

        String deleteSql = "DELETE FROM fitness_diet_record WHERE id = ?";
        int rows = jdbcTemplate.update(deleteSql, id);
        return toAjax(rows);
    }
}
