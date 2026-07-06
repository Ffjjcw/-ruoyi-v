package com.ruoyi.web.controller.fitness;

import java.util.Date;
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
import com.ruoyi.system.domain.AiReport;
import com.ruoyi.system.domain.FitnessData;
import com.ruoyi.system.service.IAiReportService;
import com.ruoyi.system.service.IFitnessDataService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * AI分析报告管理（核心控制器）
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/ai-report")
public class AiReportController extends BaseController
{
    @Autowired
    private IAiReportService aiReportService;

    @Autowired
    private IFitnessDataService fitnessDataService;

    @Autowired
    private AIService aiService;

    private final ObjectMapper objectMapper;

    public AiReportController()
    {
        this.objectMapper = new ObjectMapper();
        // 禁用将日期序列化为时间戳，使用ISO格式
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * 查询AI分析报告列表
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiReport aiReport)
    {
        startPage();
        List<AiReport> list = aiReportService.selectAiReportList(aiReport);
        return getDataTable(list);
    }

    /**
     * 导出AI分析报告
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:export')")
    @Log(title = "AI分析报告", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AiReport aiReport)
    {
        List<AiReport> list = aiReportService.selectAiReportList(aiReport);
        ExcelUtil<AiReport> util = new ExcelUtil<AiReport>(AiReport.class);
        util.exportExcel(response, list, "AI分析报告");
    }

    /**
     * 根据ID获取AI分析报告详情
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(aiReportService.selectAiReportById(id));
    }

    /**
     * AI分析接口（核心！）：根据健身数据ID调用AI生成分析报告
     * 流程：查询健身数据 → 调用AIService分析 → 保存报告 → 返回结果
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:analyze')")
    @RateLimiter(count = 5, time = 60)  // 每分钟最多5次AI调用
    @Log(title = "AI分析报告", businessType = BusinessType.INSERT)
    @PostMapping("/analyze/{fitnessDataId}")
    public AjaxResult analyze(@PathVariable Long fitnessDataId)
    {
        // 1. 查询健身数据
        FitnessData fitnessData = fitnessDataService.selectFitnessDataById(fitnessDataId);
        if (fitnessData == null)
        {
            return error("健身数据不存在，ID：" + fitnessDataId);
        }

        // 2. 调用AI服务进行分析
        Map<String, Object> analysisResult = aiService.analyzeFitnessData(
                fitnessData.getHeight() != null ? fitnessData.getHeight().toString() : "未知",
                fitnessData.getWeight() != null ? fitnessData.getWeight().toString() : "未知",
                fitnessData.getBmi() != null ? fitnessData.getBmi().toString() : "未知",
                fitnessData.getExerciseFrequency() != null ? fitnessData.getExerciseFrequency() : "未知",
                fitnessData.getExerciseType() != null ? fitnessData.getExerciseType() : "未知",
                fitnessData.getFitnessStage() != null ? fitnessData.getFitnessStage() : "未知",
                fitnessData.getFitnessGoal() != null ? fitnessData.getFitnessGoal() : "未设定");

        // 3. 保存分析报告到数据库
        AiReport report = new AiReport();
        report.setUserId(fitnessData.getUserId());
        report.setFitnessDataId(fitnessDataId);
        report.setReportTitle("健身数据AI分析报告 - " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date()));
        report.setBodyAnalysis((String) analysisResult.get("bodyAnalysis"));
        report.setExerciseEvaluation((String) analysisResult.get("exerciseEvaluation"));
        report.setWeaknesses((String) analysisResult.get("weaknesses"));
        report.setSuggestions((String) analysisResult.get("suggestions"));

        try
        {
            report.setReportContent(objectMapper.writeValueAsString(analysisResult));
        }
        catch (Exception e)
        {
            logger.error("序列化分析报告失败", e);
        }

        report.setCreateBy(getUsername());
        aiReportService.insertAiReport(report);

        // 4. 返回报告信息（包含数据库生成的ID）
        return success(report);
    }

    /**
     * 修改AI分析报告
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:edit')")
    @Log(title = "AI分析报告", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiReport aiReport)
    {
        aiReport.setUpdateBy(getUsername());
        return toAjax(aiReportService.updateAiReport(aiReport));
    }

    /**
     * 删除AI分析报告
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:remove')")
    @Log(title = "AI分析报告", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        return toAjax(aiReportService.deleteAiReportById(id));
    }
}
