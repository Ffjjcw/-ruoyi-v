package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.FitnessData;
import com.ruoyi.system.mapper.FitnessDataMapper;
import com.ruoyi.system.service.IFitnessDataService;

/**
 * 健身数据 服务层实现
 *
 * @author ruoyi
 */
@Service
public class FitnessDataServiceImpl implements IFitnessDataService
{
    @Autowired
    private FitnessDataMapper fitnessDataMapper;

    /**
     * 查询健身数据列表
     *
     * @param fitnessData 健身数据查询条件
     * @return 健身数据集合
     */
    @Override
    public List<FitnessData> selectFitnessDataList(FitnessData fitnessData)
    {
        return fitnessDataMapper.selectFitnessDataList(fitnessData);
    }

    /**
     * 根据ID查询健身数据
     *
     * @param id 健身数据ID
     * @return 健身数据信息
     */
    @Override
    public FitnessData selectFitnessDataById(Long id)
    {
        return fitnessDataMapper.selectFitnessDataById(id);
    }

    /**
     * 新增健身数据
     *
     * @param fitnessData 健身数据信息
     * @return 结果
     */
    @Override
    public int insertFitnessData(FitnessData fitnessData)
    {
        return fitnessDataMapper.insertFitnessData(fitnessData);
    }

    /**
     * 修改健身数据
     *
     * @param fitnessData 健身数据信息
     * @return 结果
     */
    @Override
    public int updateFitnessData(FitnessData fitnessData)
    {
        return fitnessDataMapper.updateFitnessData(fitnessData);
    }

    /**
     * 删除健身数据（逻辑删除）
     *
     * @param id 健身数据ID
     * @return 结果
     */
    @Override
    public int deleteFitnessDataById(Long id)
    {
        return fitnessDataMapper.deleteFitnessDataById(id);
    }
}
