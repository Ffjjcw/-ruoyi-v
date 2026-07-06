package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AiReport;

/**
 * AI分析报告 数据层
 *
 * @author ruoyi
 */
public interface AiReportMapper
{
    /**
     * 查询AI分析报告列表
     *
     * @param aiReport AI分析报告查询条件
     * @return AI分析报告集合
     */
    public List<AiReport> selectAiReportList(AiReport aiReport);

    /**
     * 根据ID查询AI分析报告
     *
     * @param id AI分析报告ID
     * @return AI分析报告信息
     */
    public AiReport selectAiReportById(Long id);

    /**
     * 新增AI分析报告
     *
     * @param aiReport AI分析报告信息
     * @return 结果
     */
    public int insertAiReport(AiReport aiReport);

    /**
     * 修改AI分析报告
     *
     * @param aiReport AI分析报告信息
     * @return 结果
     */
    public int updateAiReport(AiReport aiReport);

    /**
     * 删除AI分析报告（逻辑删除，设置del_flag=2）
     *
     * @param id AI分析报告ID
     * @return 结果
     */
    public int deleteAiReportById(Long id);
}
