package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.AiReport;
import com.ruoyi.system.mapper.AiReportMapper;
import com.ruoyi.system.service.IAiReportService;

/**
 * AI分析报告 服务层实现
 *
 * @author ruoyi
 */
@Service
public class AiReportServiceImpl implements IAiReportService
{
    @Autowired
    private AiReportMapper aiReportMapper;

    /**
     * 查询AI分析报告列表
     *
     * @param aiReport AI分析报告查询条件
     * @return AI分析报告集合
     */
    @Override
    public List<AiReport> selectAiReportList(AiReport aiReport)
    {
        return aiReportMapper.selectAiReportList(aiReport);
    }

    /**
     * 根据ID查询AI分析报告
     *
     * @param id AI分析报告ID
     * @return AI分析报告信息
     */
    @Override
    public AiReport selectAiReportById(Long id)
    {
        return aiReportMapper.selectAiReportById(id);
    }

    /**
     * 新增AI分析报告
     *
     * @param aiReport AI分析报告信息
     * @return 结果
     */
    @Override
    public int insertAiReport(AiReport aiReport)
    {
        return aiReportMapper.insertAiReport(aiReport);
    }

    /**
     * 修改AI分析报告
     *
     * @param aiReport AI分析报告信息
     * @return 结果
     */
    @Override
    public int updateAiReport(AiReport aiReport)
    {
        return aiReportMapper.updateAiReport(aiReport);
    }

    /**
     * 删除AI分析报告（逻辑删除）
     *
     * @param id AI分析报告ID
     * @return 结果
     */
    @Override
    public int deleteAiReportById(Long id)
    {
        return aiReportMapper.deleteAiReportById(id);
    }
}
