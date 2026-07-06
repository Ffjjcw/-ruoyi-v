package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.FitnessData;

/**
 * 健身数据 数据层
 *
 * @author ruoyi
 */
public interface FitnessDataMapper
{
    /**
     * 查询健身数据列表
     *
     * @param fitnessData 健身数据查询条件
     * @return 健身数据集合
     */
    public List<FitnessData> selectFitnessDataList(FitnessData fitnessData);

    /**
     * 根据ID查询健身数据
     *
     * @param id 健身数据ID
     * @return 健身数据信息
     */
    public FitnessData selectFitnessDataById(Long id);

    /**
     * 新增健身数据
     *
     * @param fitnessData 健身数据信息
     * @return 结果
     */
    public int insertFitnessData(FitnessData fitnessData);

    /**
     * 修改健身数据
     *
     * @param fitnessData 健身数据信息
     * @return 结果
     */
    public int updateFitnessData(FitnessData fitnessData);

    /**
     * 删除健身数据（逻辑删除，设置del_flag=2）
     *
     * @param id 健身数据ID
     * @return 结果
     */
    public int deleteFitnessDataById(Long id);
}
