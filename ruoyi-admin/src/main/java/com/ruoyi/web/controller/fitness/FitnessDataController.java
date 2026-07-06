package com.ruoyi.web.controller.fitness;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.FitnessData;
import com.ruoyi.system.service.IFitnessDataService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 健身数据管理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/data")
public class FitnessDataController extends BaseController
{
    @Autowired
    private IFitnessDataService fitnessDataService;

    @Autowired
    private ISysUserService userService;

    /**
     * 查询健身数据列表
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:list')")
    @GetMapping("/list")
    public TableDataInfo list(FitnessData fitnessData)
    {
        startPage();
        // 学员角色：只能查看自己的数据
        String fitnessRole = getFitnessRole();
        if ("student".equals(fitnessRole))
        {
            fitnessData.setUserId(SecurityUtils.getUserId());
        }
        List<FitnessData> list = fitnessDataService.selectFitnessDataList(fitnessData);
        return getDataTable(list);
    }

    /**
     * 导出健身数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:export')")
    @Log(title = "健身数据", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, FitnessData fitnessData)
    {
        List<FitnessData> list = fitnessDataService.selectFitnessDataList(fitnessData);
        ExcelUtil<FitnessData> util = new ExcelUtil<FitnessData>(FitnessData.class);
        util.exportExcel(response, list, "健身数据");
    }

    /**
     * 根据ID获取健身数据详情
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(fitnessDataService.selectFitnessDataById(id));
    }

    /**
     * 新增健身数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:add')")
    @Log(title = "健身数据", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody FitnessData fitnessData)
    {
        // 设置当前用户ID
        fitnessData.setUserId(SecurityUtils.getUserId());
        fitnessData.setCreateBy(getUsername());
        // 自动计算BMI
        if (fitnessData.getHeight() != null && fitnessData.getWeight() != null)
        {
            double heightInMeters = fitnessData.getHeight().doubleValue() / 100;
            double bmi = fitnessData.getWeight().doubleValue() / (heightInMeters * heightInMeters);
            fitnessData.setBmi(java.math.BigDecimal.valueOf(Math.round(bmi * 100.0) / 100.0));
        }
        return toAjax(fitnessDataService.insertFitnessData(fitnessData));
    }

    /**
     * 修改健身数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:edit')")
    @Log(title = "健身数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody FitnessData fitnessData)
    {
        fitnessData.setUpdateBy(getUsername());
        // 自动计算BMI
        if (fitnessData.getHeight() != null && fitnessData.getWeight() != null)
        {
            double heightInMeters = fitnessData.getHeight().doubleValue() / 100;
            double bmi = fitnessData.getWeight().doubleValue() / (heightInMeters * heightInMeters);
            fitnessData.setBmi(java.math.BigDecimal.valueOf(Math.round(bmi * 100.0) / 100.0));
        }
        return toAjax(fitnessDataService.updateFitnessData(fitnessData));
    }

    /**
     * 删除健身数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:data:remove')")
    @Log(title = "健身数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        return toAjax(fitnessDataService.deleteFitnessDataById(id));
    }

    /**
     * 获取当前用户的健身角色
     */
    private String getFitnessRole()
    {
        try
        {
            Long userId = SecurityUtils.getUserId();
            return userService.selectUserById(userId).getFitnessRole();
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
