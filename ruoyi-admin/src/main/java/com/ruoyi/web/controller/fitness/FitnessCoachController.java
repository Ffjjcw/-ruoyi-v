package com.ruoyi.web.controller.fitness;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.AiRecommendation;
import com.ruoyi.system.domain.AiReport;
import com.ruoyi.system.domain.FitnessData;
import com.ruoyi.system.service.IAiRecommendationService;
import com.ruoyi.system.service.IAiReportService;
import com.ruoyi.system.service.IFitnessDataService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 教练专用控制器 - 学员数据管理、报告审核、方案优化
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/coach")
public class FitnessCoachController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private IFitnessDataService fitnessDataService;

    @Autowired
    private IAiReportService aiReportService;

    @Autowired
    private IAiRecommendationService aiRecommendationService;

    /**
     * 获取所有学员列表（含健身数据统计）
     */
    @PreAuthorize("@ss.hasPermi('fitness:student:query')")
    @GetMapping("/students")
    public TableDataInfo studentList()
    {
        startPage();
        // 查询 fitness_role='student' 的用户
        SysUser queryParam = new SysUser();
        queryParam.getParams().put("fitnessRole", "student");
        List<SysUser> students = userService.selectUserList(queryParam);

        // 为每个学员附上统计数据
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysUser student : students)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("userId", student.getUserId());
            item.put("userName", student.getUserName());
            item.put("nickName", student.getNickName());
            item.put("phonenumber", student.getPhonenumber());
            item.put("email", student.getEmail());
            item.put("sex", student.getSex());
            item.put("createTime", student.getCreateTime());

            // 统计健身数据条数
            FitnessData queryData = new FitnessData();
            queryData.setUserId(student.getUserId());
            int dataCount = fitnessDataService.selectFitnessDataList(queryData).size();
            item.put("dataCount", dataCount);

            // 统计报告数
            AiReport queryReport = new AiReport();
            queryReport.setUserId(student.getUserId());
            int reportCount = aiReportService.selectAiReportList(queryReport).size();
            item.put("reportCount", reportCount);

            // 统计推荐方案数
            AiRecommendation queryRec = new AiRecommendation();
            queryRec.setUserId(student.getUserId());
            int recCount = aiRecommendationService.selectAiRecommendationList(queryRec).size();
            item.put("recCount", recCount);

            result.add(item);
        }
        return getDataTable(result);
    }

    /**
     * 查看某个学员的健身数据
     */
    @PreAuthorize("@ss.hasPermi('fitness:student:query')")
    @GetMapping("/student/{userId}/data")
    public TableDataInfo studentData(@PathVariable Long userId)
    {
        startPage();
        FitnessData queryData = new FitnessData();
        queryData.setUserId(userId);
        List<FitnessData> list = fitnessDataService.selectFitnessDataList(queryData);
        return getDataTable(list);
    }

    /**
     * 查看某个学员的AI分析报告
     */
    @PreAuthorize("@ss.hasPermi('fitness:student:query')")
    @GetMapping("/student/{userId}/reports")
    public TableDataInfo studentReports(@PathVariable Long userId)
    {
        startPage();
        AiReport queryReport = new AiReport();
        queryReport.setUserId(userId);
        List<AiReport> list = aiReportService.selectAiReportList(queryReport);
        return getDataTable(list);
    }

    /**
     * 查看某个学员的AI推荐方案
     */
    @PreAuthorize("@ss.hasPermi('fitness:student:query')")
    @GetMapping("/student/{userId}/recommendations")
    public TableDataInfo studentRecommendations(@PathVariable Long userId)
    {
        startPage();
        AiRecommendation queryRec = new AiRecommendation();
        queryRec.setUserId(userId);
        List<AiRecommendation> list = aiRecommendationService.selectAiRecommendationList(queryRec);
        return getDataTable(list);
    }

    /**
     * 教练审核AI分析报告
     */
    @PreAuthorize("@ss.hasPermi('fitness:report:review')")
    @Log(title = "教练审核报告", businessType = BusinessType.UPDATE)
    @PutMapping("/report/{reportId}/review")
    public AjaxResult reviewReport(@PathVariable Long reportId, @RequestBody Map<String, String> params)
    {
        AiReport report = aiReportService.selectAiReportById(reportId);
        if (report == null)
        {
            return error("报告不存在，ID：" + reportId);
        }

        report.setReviewStatus(params.get("reviewStatus"));
        report.setCoachReview(params.get("coachReview"));
        report.setReviewBy(getUsername());
        report.setReviewTime(new Date());
        report.setUpdateBy(getUsername());

        aiReportService.updateAiReport(report);
        return success("审核完成");
    }

    /**
     * 教练审核AI推荐方案
     */
    @PreAuthorize("@ss.hasPermi('fitness:recommendation:review')")
    @Log(title = "教练审核推荐方案", businessType = BusinessType.UPDATE)
    @PutMapping("/recommendation/{recId}/review")
    public AjaxResult reviewRecommendation(@PathVariable Long recId, @RequestBody Map<String, String> params)
    {
        AiRecommendation recommendation = aiRecommendationService.selectAiRecommendationById(recId);
        if (recommendation == null)
        {
            return error("推荐方案不存在，ID：" + recId);
        }

        recommendation.setReviewStatus(params.get("reviewStatus"));
        recommendation.setCoachReview(params.get("coachReview"));
        recommendation.setReviewBy(getUsername());
        recommendation.setReviewTime(new Date());
        recommendation.setUpdateBy(getUsername());

        aiRecommendationService.updateAiRecommendation(recommendation);
        return success("审核完成");
    }
}
