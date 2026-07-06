package com.ruoyi.web.controller.fitness;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 动作教学素材库
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/exercise")
public class FitnessExerciseController extends BaseController
{
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 动作列表（支持按类别和难度筛选，分页）
     */
    @PreAuthorize("@ss.hasPermi('fitness:exercise:list')")
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String category,
                              @RequestParam(required = false) String difficulty)
    {
        startPage();

        StringBuilder sql = new StringBuilder("SELECT * FROM fitness_exercise WHERE 1=1");
        List<Map<String, Object>> list;

        boolean hasCategory = category != null && !category.isEmpty();
        boolean hasDifficulty = difficulty != null && !difficulty.isEmpty();

        if (hasCategory && hasDifficulty)
        {
            sql.append(" AND category = ? AND difficulty = ?");
            list = jdbcTemplate.queryForList(sql.toString(), category, difficulty);
        }
        else if (hasCategory)
        {
            sql.append(" AND category = ?");
            list = jdbcTemplate.queryForList(sql.toString(), category);
        }
        else if (hasDifficulty)
        {
            sql.append(" AND difficulty = ?");
            list = jdbcTemplate.queryForList(sql.toString(), difficulty);
        }
        else
        {
            list = jdbcTemplate.queryForList(sql.toString());
        }

        return getDataTable(list);
    }

    /**
     * 动作详情
     */
    @PreAuthorize("@ss.hasPermi('fitness:exercise:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        String sql = "SELECT * FROM fitness_exercise WHERE id = ?";
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, id);
        if (list.isEmpty())
        {
            return error("动作不存在");
        }
        return success(list.get(0));
    }
}
