package com.ruoyi.web.controller.fitness;

import java.util.List;
import java.util.Map;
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
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.AiRecommendation;
import com.ruoyi.system.domain.AiReport;
import com.ruoyi.system.service.IAiRecommendationService;
import com.ruoyi.system.service.IAiReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * AI推荐方案管理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/recommendation")
public class AiRecommendationController extends BaseController
{
    @Autowired
    private IAiRecommendationService aiRecommendationService;

    @Autowired
    private IAiReportService aiReportService;

    @Autowired
    private AIService aiService;

    private final ObjectMapper objectMapper;

    public AiRecommendationController()
    {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * 查询AI推荐方案列表
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiRecommendation aiRecommendation)
    {
        startPage();
        List<AiRecommendation> list = aiRecommendationService.selectAiRecommendationList(aiRecommendation);
        return getDataTable(list);
    }

    /**
     * 导出AI推荐方案
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:export')")
    @Log(title = "AI推荐方案", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AiRecommendation aiRecommendation)
    {
        List<AiRecommendation> list = aiRecommendationService.selectAiRecommendationList(aiRecommendation);
        ExcelUtil<AiRecommendation> util = new ExcelUtil<AiRecommendation>(AiRecommendation.class);
        util.exportExcel(response, list, "AI推荐方案");
    }

    /**
     * 根据ID获取AI推荐方案详情
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(aiRecommendationService.selectAiRecommendationById(id));
    }

    /**
     * AI推荐接口：根据报告ID调用AI生成推荐方案
     * 流程：查询报告 → 调用AI生成推荐 → 保存推荐方案 → 返回结果
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:generate')")
    @RateLimiter(count = 5, time = 60)  // 每分钟最多5次AI推荐
    @Log(title = "AI推荐方案", businessType = BusinessType.INSERT)
    @PostMapping("/generate/{reportId}")
    public AjaxResult generate(@PathVariable Long reportId)
    {
        // 1. 查询分析报告
        AiReport report = aiReportService.selectAiReportById(reportId);
        if (report == null)
        {
            return error("分析报告不存在，ID：" + reportId);
        }

        // 2. 调用AI服务生成推荐方案
        Map<String, Object> recommendationResult = aiService.generateRecommendation(
                report.getBodyAnalysis() != null ? report.getBodyAnalysis() : "",
                report.getWeaknesses() != null ? report.getWeaknesses() : "",
                report.getSuggestions() != null ? report.getSuggestions() : "");

        // 3. 保存推荐方案到数据库
        AiRecommendation recommendation = new AiRecommendation();
        recommendation.setUserId(report.getUserId());
        recommendation.setReportId(reportId);

        try
        {
            @SuppressWarnings("unchecked")
            Map<String, Object> exercisePlan = (Map<String, Object>) recommendationResult.get("exercisePlan");
            @SuppressWarnings("unchecked")
            Map<String, Object> dietPlan = (Map<String, Object>) recommendationResult.get("dietPlan");

            if (exercisePlan != null)
            {
                recommendation.setExercisePlan(objectMapper.writeValueAsString(exercisePlan));
            }
            if (dietPlan != null)
            {
                recommendation.setDietPlan(objectMapper.writeValueAsString(dietPlan));
            }
        }
        catch (Exception e)
        {
            logger.error("序列化推荐方案失败", e);
        }

        recommendation.setCreateBy(getUsername());
        aiRecommendationService.insertAiRecommendation(recommendation);

        // 4. 返回推荐方案信息
        return success(recommendation);
    }

    /**
     * 修改AI推荐方案（如教练审核意见）
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:edit')")
    @Log(title = "AI推荐方案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiRecommendation aiRecommendation)
    {
        aiRecommendation.setUpdateBy(getUsername());
        return toAjax(aiRecommendationService.updateAiRecommendation(aiRecommendation));
    }

    /**
     * 删除AI推荐方案
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:remove')")
    @Log(title = "AI推荐方案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        return toAjax(aiRecommendationService.deleteAiRecommendationById(id));
    }
}
