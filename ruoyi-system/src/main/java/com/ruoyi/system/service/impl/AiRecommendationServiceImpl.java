package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.AiRecommendation;
import com.ruoyi.system.mapper.AiRecommendationMapper;
import com.ruoyi.system.service.IAiRecommendationService;

/**
 * AI推荐方案 服务层实现
 *
 * @author ruoyi
 */
@Service
public class AiRecommendationServiceImpl implements IAiRecommendationService
{
    @Autowired
    private AiRecommendationMapper aiRecommendationMapper;

    /**
     * 查询AI推荐方案列表
     *
     * @param aiRecommendation AI推荐方案查询条件
     * @return AI推荐方案集合
     */
    @Override
    public List<AiRecommendation> selectAiRecommendationList(AiRecommendation aiRecommendation)
    {
        return aiRecommendationMapper.selectAiRecommendationList(aiRecommendation);
    }

    /**
     * 根据ID查询AI推荐方案
     *
     * @param id AI推荐方案ID
     * @return AI推荐方案信息
     */
    @Override
    public AiRecommendation selectAiRecommendationById(Long id)
    {
        return aiRecommendationMapper.selectAiRecommendationById(id);
    }

    /**
     * 新增AI推荐方案
     *
     * @param aiRecommendation AI推荐方案信息
     * @return 结果
     */
    @Override
    public int insertAiRecommendation(AiRecommendation aiRecommendation)
    {
        return aiRecommendationMapper.insertAiRecommendation(aiRecommendation);
    }

    /**
     * 修改AI推荐方案
     *
     * @param aiRecommendation AI推荐方案信息
     * @return 结果
     */
    @Override
    public int updateAiRecommendation(AiRecommendation aiRecommendation)
    {
        return aiRecommendationMapper.updateAiRecommendation(aiRecommendation);
    }

    /**
     * 删除AI推荐方案（逻辑删除）
     *
     * @param id AI推荐方案ID
     * @return 结果
     */
    @Override
    public int deleteAiRecommendationById(Long id)
    {
        return aiRecommendationMapper.deleteAiRecommendationById(id);
    }
}
