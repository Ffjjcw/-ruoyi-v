package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AiRecommendation;

/**
 * AI推荐方案 数据层
 *
 * @author ruoyi
 */
public interface AiRecommendationMapper
{
    /**
     * 查询AI推荐方案列表
     *
     * @param aiRecommendation AI推荐方案查询条件
     * @return AI推荐方案集合
     */
    public List<AiRecommendation> selectAiRecommendationList(AiRecommendation aiRecommendation);

    /**
     * 根据ID查询AI推荐方案
     *
     * @param id AI推荐方案ID
     * @return AI推荐方案信息
     */
    public AiRecommendation selectAiRecommendationById(Long id);

    /**
     * 新增AI推荐方案
     *
     * @param aiRecommendation AI推荐方案信息
     * @return 结果
     */
    public int insertAiRecommendation(AiRecommendation aiRecommendation);

    /**
     * 修改AI推荐方案
     *
     * @param aiRecommendation AI推荐方案信息
     * @return 结果
     */
    public int updateAiRecommendation(AiRecommendation aiRecommendation);

    /**
     * 删除AI推荐方案（逻辑删除，设置del_flag=2）
     *
     * @param id AI推荐方案ID
     * @return 结果
     */
    public int deleteAiRecommendationById(Long id);
}
