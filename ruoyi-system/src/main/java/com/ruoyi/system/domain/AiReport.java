package com.ruoyi.system.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;

/**
 * AI分析报告表 ai_report
 *
 * @author ruoyi
 */
public class AiReport extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long userId;

    /** 关联健身数据ID */
    @Excel(name = "健身数据ID")
    private Long fitnessDataId;

    /** 报告标题 */
    @Excel(name = "报告标题")
    private String reportTitle;

    /** AI分析报告内容(JSON) */
    private String reportContent;

    /** 身体状态分析 */
    private String bodyAnalysis;

    /** 运动习惯评价 */
    private String exerciseEvaluation;

    /** 体能薄弱项 */
    private String weaknesses;

    /** 综合建议 */
    private String suggestions;

    /** 教练审核意见 */
    private String coachReview;

    /** 审核状态 0待审核 1已通过 2已拒绝 */
    private String reviewStatus;

    /** 审核人 */
    private String reviewBy;

    /** 审核时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;

    /** 删除标志 0存在 2删除 */
    private String delFlag;

    // ==================== Getter/Setter ====================

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getFitnessDataId()
    {
        return fitnessDataId;
    }

    public void setFitnessDataId(Long fitnessDataId)
    {
        this.fitnessDataId = fitnessDataId;
    }

    public String getReportTitle()
    {
        return reportTitle;
    }

    public void setReportTitle(String reportTitle)
    {
        this.reportTitle = reportTitle;
    }

    public String getReportContent()
    {
        return reportContent;
    }

    public void setReportContent(String reportContent)
    {
        this.reportContent = reportContent;
    }

    public String getBodyAnalysis()
    {
        return bodyAnalysis;
    }

    public void setBodyAnalysis(String bodyAnalysis)
    {
        this.bodyAnalysis = bodyAnalysis;
    }

    public String getExerciseEvaluation()
    {
        return exerciseEvaluation;
    }

    public void setExerciseEvaluation(String exerciseEvaluation)
    {
        this.exerciseEvaluation = exerciseEvaluation;
    }

    public String getWeaknesses()
    {
        return weaknesses;
    }

    public void setWeaknesses(String weaknesses)
    {
        this.weaknesses = weaknesses;
    }

    public String getSuggestions()
    {
        return suggestions;
    }

    public void setSuggestions(String suggestions)
    {
        this.suggestions = suggestions;
    }

    public String getCoachReview()
    {
        return coachReview;
    }

    public void setCoachReview(String coachReview)
    {
        this.coachReview = coachReview;
    }

    public String getReviewStatus()
    {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus)
    {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewBy()
    {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy)
    {
        this.reviewBy = reviewBy;
    }

    public Date getReviewTime()
    {
        return reviewTime;
    }

    public void setReviewTime(Date reviewTime)
    {
        this.reviewTime = reviewTime;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("userId", getUserId())
            .append("fitnessDataId", getFitnessDataId())
            .append("reportTitle", getReportTitle())
            .append("reportContent", getReportContent())
            .append("bodyAnalysis", getBodyAnalysis())
            .append("exerciseEvaluation", getExerciseEvaluation())
            .append("weaknesses", getWeaknesses())
            .append("suggestions", getSuggestions())
            .append("coachReview", getCoachReview())
            .append("reviewStatus", getReviewStatus())
            .append("reviewBy", getReviewBy())
            .append("reviewTime", getReviewTime())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
