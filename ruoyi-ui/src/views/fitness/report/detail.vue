<template>
  <div class="app-container" v-loading="loading">
    <!-- 页面头部 -->
    <div class="report-header" v-if="report.id">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-left">
          <h1 class="report-title">{{ report.reportTitle || 'AI健身分析报告' }}</h1>
          <div class="header-meta">
            <span><i class="el-icon-date"></i> {{ parseTime(report.createTime) }}</span>
            <span><i class="el-icon-user"></i> 用户ID: {{ report.userId }}</span>
            <el-tag :type="bmiTagType(report.bmi)" effect="dark" size="medium">BMI {{ report.bmi }}</el-tag>
          </div>
        </div>
        <div class="header-right">
          <el-button @click="goBack" icon="el-icon-back" plain>返回列表</el-button>
        </div>
      </div>
    </div>

    <!-- 分析区域 -->
    <el-row :gutter="20" v-if="report.id">
      <!-- 身体状态分析 -->
      <el-col :span="12">
        <el-card shadow="hover" class="analysis-card body-analysis">
          <div slot="header" class="card-header-blue">
            <i class="el-icon-data-analysis"></i>
            <span>身体状态分析</span>
          </div>
          <div class="analysis-content">{{ report.bodyAnalysis || '暂无数据' }}</div>
        </el-card>
      </el-col>

      <!-- 运动习惯评价 -->
      <el-col :span="12">
        <el-card shadow="hover" class="analysis-card exercise-analysis">
          <div slot="header" class="card-header-green">
            <i class="el-icon-s-data"></i>
            <span>运动习惯评价</span>
          </div>
          <div class="analysis-content">{{ report.exerciseEvaluation || '暂无数据' }}</div>
        </el-card>
      </el-col>

      <!-- 体能薄弱项 -->
      <el-col :span="12">
        <el-card shadow="hover" class="analysis-card weakness-analysis">
          <div slot="header" class="card-header-orange">
            <i class="el-icon-warning-outline"></i>
            <span>体能薄弱项</span>
          </div>
          <div class="analysis-content">{{ report.weaknessAnalysis || '暂无数据' }}</div>
        </el-card>
      </el-col>

      <!-- 综合建议 -->
      <el-col :span="12">
        <el-card shadow="hover" class="analysis-card suggestion-analysis">
          <div slot="header" class="card-header-red">
            <i class="el-icon-document"></i>
            <span>综合建议</span>
          </div>
          <div class="analysis-content">{{ report.comprehensiveAdvice || '暂无数据' }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 底部操作 -->
    <div class="bottom-actions" v-if="report.id">
      <el-button type="primary" size="medium" icon="el-icon-magic-stick" @click="handleGenerateRecommendation" :loading="genLoading">
        生成个性化推荐方案
      </el-button>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && !report.id" description="报告不存在或已被删除" />
  </div>
</template>

<script>
import { getReport } from '@/api/fitness/aiReport'
import { generateRecommendation } from '@/api/fitness/aiRecommendation'

export default {
  name: 'AiReportDetail',
  data() {
    return {
      loading: false,
      genLoading: false,
      report: {}
    }
  },
  created() {
    const id = this.$route.query.id
    if (id) {
      this.fetchReport(id)
    }
  },
  methods: {
    fetchReport(id) {
      this.loading = true
      getReport(id).then(response => {
        this.report = response.data || {}
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    goBack() {
      this.$router.push({ path: '/fitness/report' })
    },
    handleGenerateRecommendation() {
      this.genLoading = true
      generateRecommendation(this.report.userId, this.report.id).then(response => {
        this.genLoading = false
        this.$modal.msgSuccess('推荐方案生成成功')
        const recId = response.data && response.data.id ? response.data.id : response.data
        this.$router.push({ path: '/fitness/recommendation/detail', query: { id: recId } })
      }).catch(() => {
        this.genLoading = false
      })
    },
    bmiTagType(bmi) {
      if (!bmi || bmi <= 0) return 'info'
      bmi = parseFloat(bmi)
      if (bmi < 18.5) return 'warning'
      if (bmi < 24) return 'success'
      if (bmi < 28) return 'warning'
      return 'danger'
    }
  }
}
</script>

<style scoped>
.report-header {
  position: relative;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 24px;
}
.header-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  opacity: 0.9;
}
.header-content {
  position: relative;
  padding: 28px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #fff;
}
.report-title {
  font-size: 24px;
  font-weight: 700;
  margin: 0 0 10px 0;
}
.header-meta {
  display: flex;
  gap: 20px;
  align-items: center;
  font-size: 14px;
  opacity: 0.9;
  flex-wrap: wrap;
}
.header-meta i {
  margin-right: 4px;
}
.analysis-card {
  margin-bottom: 20px;
  border-radius: 10px;
  overflow: hidden;
  min-height: 220px;
}
.card-header-blue,
.card-header-green,
.card-header-orange,
.card-header-red {
  font-size: 16px;
  font-weight: 600;
  padding: 2px 0;
}
.card-header-blue i,
.card-header-blue span {
  color: #3b82f6;
}
.card-header-green i,
.card-header-green span {
  color: #10b981;
}
.card-header-orange i,
.card-header-orange span {
  color: #f59e0b;
}
.card-header-red i,
.card-header-red span {
  color: #ef4444;
}
.card-header-blue {
  border-bottom: 2px solid #3b82f6;
}
.card-header-green {
  border-bottom: 2px solid #10b981;
}
.card-header-orange {
  border-bottom: 2px solid #f59e0b;
}
.card-header-red {
  border-bottom: 2px solid #ef4444;
}
.analysis-content {
  line-height: 1.8;
  color: #4a5568;
  font-size: 14px;
  white-space: pre-wrap;
  min-height: 120px;
}
.bottom-actions {
  text-align: center;
  padding: 30px 0;
}
.bottom-actions .el-button {
  padding: 12px 36px;
  font-size: 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}
.bottom-actions .el-button:hover {
  opacity: 0.9;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(102, 126, 234, 0.4);
}
</style>
