package com.ruoyi.system.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * AI推荐方案表 ai_recommendation
 *
 * @author ruoyi
 */
public class AiRecommendation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long userId;

    /** 关联报告ID */
    @Excel(name = "关联报告ID")
    private Long reportId;

    /** 运动计划(JSON) */
    private String exercisePlan;

    /** 饮食方案(JSON) */
    private String dietPlan;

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

    public Long getReportId()
    {
        return reportId;
    }

    public void setReportId(Long reportId)
    {
        this.reportId = reportId;
    }

    public String getExercisePlan()
    {
        return exercisePlan;
    }

    public void setExercisePlan(String exercisePlan)
    {
        this.exercisePlan = exercisePlan;
    }

    public String getDietPlan()
    {
        return dietPlan;
    }

    public void setDietPlan(String dietPlan)
    {
        this.dietPlan = dietPlan;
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
            .append("reportId", getReportId())
            .append("exercisePlan", getExercisePlan())
            .append("dietPlan", getDietPlan())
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
