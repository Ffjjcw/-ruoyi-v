package com.ruoyi.system.domain;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 健身数据表 fitness_data
 *
 * @author ruoyi
 */
public class FitnessData extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 用户ID（关联sys_user） */
    @Excel(name = "用户ID")
    private Long userId;

    /** 身高(cm) */
    @Excel(name = "身高(cm)")
    private BigDecimal height;

    /** 体重(kg) */
    @Excel(name = "体重(kg)")
    private BigDecimal weight;

    /** BMI指数 */
    @Excel(name = "BMI指数")
    private BigDecimal bmi;

    /** 运动频次 */
    @Excel(name = "运动频次", dictType = "fitness_exercise_frequency")
    private String exerciseFrequency;

    /** 运动类型（逗号分隔） */
    @Excel(name = "运动类型")
    private String exerciseType;

    /** 健身阶段（新手/进阶/高阶） */
    @Excel(name = "健身阶段", dictType = "fitness_stage")
    private String fitnessStage;

    /** 健身目标 */
    @Excel(name = "健身目标")
    private String fitnessGoal;

    /** 身体补充数据(JSON) */
    private String bodyData;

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

    public BigDecimal getHeight()
    {
        return height;
    }

    public void setHeight(BigDecimal height)
    {
        this.height = height;
    }

    public BigDecimal getWeight()
    {
        return weight;
    }

    public void setWeight(BigDecimal weight)
    {
        this.weight = weight;
    }

    public BigDecimal getBmi()
    {
        return bmi;
    }

    public void setBmi(BigDecimal bmi)
    {
        this.bmi = bmi;
    }

    public String getExerciseFrequency()
    {
        return exerciseFrequency;
    }

    public void setExerciseFrequency(String exerciseFrequency)
    {
        this.exerciseFrequency = exerciseFrequency;
    }

    public String getExerciseType()
    {
        return exerciseType;
    }

    public void setExerciseType(String exerciseType)
    {
        this.exerciseType = exerciseType;
    }

    public String getFitnessStage()
    {
        return fitnessStage;
    }

    public void setFitnessStage(String fitnessStage)
    {
        this.fitnessStage = fitnessStage;
    }

    public String getFitnessGoal()
    {
        return fitnessGoal;
    }

    public void setFitnessGoal(String fitnessGoal)
    {
        this.fitnessGoal = fitnessGoal;
    }

    public String getBodyData()
    {
        return bodyData;
    }

    public void setBodyData(String bodyData)
    {
        this.bodyData = bodyData;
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
            .append("height", getHeight())
            .append("weight", getWeight())
            .append("bmi", getBmi())
            .append("exerciseFrequency", getExerciseFrequency())
            .append("exerciseType", getExerciseType())
            .append("fitnessStage", getFitnessStage())
            .append("fitnessGoal", getFitnessGoal())
            .append("bodyData", getBodyData())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
