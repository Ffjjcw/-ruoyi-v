<template>
  <div class="app-container" v-loading="loading">
    <!-- 页面头部 -->
    <div class="detail-header" v-if="detail.id">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-left">
          <h1 class="detail-title">{{ detail.planName || '个性化推荐方案' }}</h1>
          <div class="header-meta">
            <span><i class="el-icon-date"></i> {{ parseTime(detail.createTime) }}</span>
            <span><i class="el-icon-user"></i> 用户ID: {{ detail.userId }}</span>
          </div>
        </div>
        <div class="header-right">
          <el-button @click="goBack" icon="el-icon-back" plain>返回列表</el-button>
        </div>
      </div>
    </div>

    <div v-if="detail.id">
      <!-- 方案描述 -->
      <el-card shadow="never" class="section-card" v-if="detail.description">
        <div slot="header" class="section-header">
          <i class="el-icon-document"></i> 方案概述
        </div>
        <p class="desc-text">{{ detail.description }}</p>
      </el-card>

      <!-- 一周运动计划 -->
      <el-card shadow="hover" class="section-card">
        <div slot="header" class="section-header">
          <i class="el-icon-timer"></i> 一周运动计划
        </div>
        <el-table :data="weeklyPlanList" border stripe style="width: 100%">
          <el-table-column prop="dayOfWeek" label="星期" width="100" align="center" />
          <el-table-column prop="exerciseItem" label="运动项目" min-width="150" align="center" />
          <el-table-column prop="duration" label="时长(分钟)" width="120" align="center" />
          <el-table-column prop="intensity" label="强度" width="100" align="center">
            <template slot-scope="scope">
              <el-tag :type="intensityTagType(scope.row.intensity)" size="small">{{ scope.row.intensity }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="200" align="center" :show-overflow-tooltip="true" />
        </el-table>
        <div v-if="weeklyPlanList.length === 0" style="text-align:center;padding:20px;color:#909399">暂无运动计划数据</div>
      </el-card>

      <!-- 三餐饮食方案 -->
      <el-card shadow="hover" class="section-card">
        <div slot="header" class="section-header">
          <i class="el-icon-food"></i> 三餐饮食方案
        </div>
        <el-row :gutter="20">
          <!-- 早餐 -->
          <el-col :span="8">
            <div class="meal-card meal-breakfast">
              <div class="meal-icon">
                <i class="el-icon-sunny"></i>
              </div>
              <h3 class="meal-title">早餐</h3>
              <div class="meal-content">
                <div class="meal-line" v-for="(line, idx) in breakfastLines" :key="idx">{{ line }}</div>
                <div v-if="breakfastLines.length === 0" class="meal-empty">暂无数据</div>
              </div>
            </div>
          </el-col>
          <!-- 午餐 -->
          <el-col :span="8">
            <div class="meal-card meal-lunch">
              <div class="meal-icon">
                <i class="el-icon-sunrise-1"></i>
              </div>
              <h3 class="meal-title">午餐</h3>
              <div class="meal-content">
                <div class="meal-line" v-for="(line, idx) in lunchLines" :key="idx">{{ line }}</div>
                <div v-if="lunchLines.length === 0" class="meal-empty">暂无数据</div>
              </div>
            </div>
          </el-col>
          <!-- 晚餐 -->
          <el-col :span="8">
            <div class="meal-card meal-dinner">
              <div class="meal-icon">
                <i class="el-icon-moon"></i>
              </div>
              <h3 class="meal-title">晚餐</h3>
              <div class="meal-content">
                <div class="meal-line" v-for="(line, idx) in dinnerLines" :key="idx">{{ line }}</div>
                <div v-if="dinnerLines.length === 0" class="meal-empty">暂无数据</div>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-card>

      <!-- 教练审核意见区 -->
      <el-card shadow="hover" class="section-card coach-section" v-if="isCoach">
        <div slot="header" class="section-header coach-header">
          <i class="el-icon-s-check"></i> 教练审核意见
        </div>
        <div v-if="detail.coachReview">
          <div class="coach-review-content">{{ detail.coachReview }}</div>
          <div class="coach-info">
            <span>审核教练: {{ detail.coachName || '--' }}</span>
            <span>审核时间: {{ parseTime(detail.reviewTime) || '--' }}</span>
          </div>
        </div>
        <div v-else>
          <el-input
            type="textarea"
            :rows="4"
            v-model="coachReviewText"
            placeholder="请输入审核意见..."
          />
          <div style="margin-top: 12px; text-align: right;">
            <el-button type="primary" size="small" @click="submitCoachReview" :loading="reviewLoading">提交审核意见</el-button>
          </div>
        </div>
      </el-card>

      <!-- 底部操作 -->
      <div class="bottom-actions">
        <el-button type="primary" size="medium" icon="el-icon-refresh" @click="handleRefresh" :loading="refreshLoading">
          刷新方案
        </el-button>
      </div>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && !detail.id" description="推荐方案不存在或已被删除" />
  </div>
</template>

<script>
import { getRecommendation, generateRecommendation } from '@/api/fitness/aiRecommendation'
import store from '@/store'

export default {
  name: 'RecommendationDetail',
  data() {
    return {
      loading: false,
      refreshLoading: false,
      reviewLoading: false,
      detail: {},
      coachReviewText: '',
      weeklyPlanList: [],
      breakfastLines: [],
      lunchLines: [],
      dinnerLines: []
    }
  },
  computed: {
    isCoach() {
      const roles = store.getters && store.getters.roles
      return roles && roles.includes('coach')
    }
  },
  created() {
    this.initPage()
  },
  methods: {
    initPage() {
      const id = this.$route.query.id
      const reportId = this.$route.query.reportId
      const userId = this.$route.query.userId

      if (id) {
        this.fetchDetail(id)
      } else if (reportId && userId) {
        this.generateNew(reportId, userId)
      }
    },
    fetchDetail(id) {
      this.loading = true
      getRecommendation(id).then(response => {
        this.detail = response.data || {}
        this.parseData()
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    generateNew(reportId, userId) {
      this.loading = true
      generateRecommendation(userId, reportId).then(response => {
        const data = response.data
        if (data && data.id) {
          this.$router.replace({ path: '/fitness/recommendation/detail', query: { id: data.id } })
          this.fetchDetail(data.id)
        } else {
          this.loading = false
          this.$modal.msgSuccess('推荐方案生成成功，请刷新列表查看')
        }
      }).catch(() => {
        this.loading = false
      })
    },
    parseData() {
      // 解析运动计划
      if (this.detail.weeklyPlan) {
        if (typeof this.detail.weeklyPlan === 'string') {
          try {
            this.weeklyPlanList = JSON.parse(this.detail.weeklyPlan)
          } catch {
            this.weeklyPlanList = []
          }
        } else if (Array.isArray(this.detail.weeklyPlan)) {
          this.weeklyPlanList = this.detail.weeklyPlan
        }
      }

      // 解析饮食方案
      const dietMap = { '早餐': 'breakfastLines', '午餐': 'lunchLines', '晚餐': 'dinnerLines' }
      if (this.detail.dietPlan) {
        let dietPlan = this.detail.dietPlan
        if (typeof dietPlan === 'string') {
          try { dietPlan = JSON.parse(dietPlan) } catch { dietPlan = null }
        }
        if (dietPlan && typeof dietPlan === 'object') {
          for (const [meal, target] of Object.entries(dietMap)) {
            const content = dietPlan[meal]
            this[target] = typeof content === 'string'
              ? content.split('\n').filter(Boolean)
              : Array.isArray(content) ? content : []
          }
        }
      }
    },
    goBack() {
      this.$router.push({ path: '/fitness/recommendation' })
    },
    handleRefresh() {
      this.refreshLoading = true
      generateRecommendation(this.detail.userId, this.detail.reportId || this.detail.id).then(response => {
        this.refreshLoading = false
        this.$modal.msgSuccess('方案刷新成功')
        const newId = (response.data && response.data.id) ? response.data.id : response.data
        if (newId && newId !== this.detail.id) {
          this.$router.replace({ path: '/fitness/recommendation/detail', query: { id: newId } })
        }
        this.fetchDetail(newId || this.detail.id)
      }).catch(() => {
        this.refreshLoading = false
      })
    },
    submitCoachReview() {
      if (!this.coachReviewText.trim()) {
        this.$modal.msgWarning('请输入审核意见')
        return
      }
      this.reviewLoading = true
      // 模拟提交 - 实际项目中应调用后端接口
      setTimeout(() => {
        this.reviewLoading = false
        this.detail.coachReview = this.coachReviewText
        this.detail.reviewTime = new Date().toISOString()
        this.$modal.msgSuccess('审核意见提交成功')
      }, 1000)
    },
    intensityTagType(intensity) {
      if (!intensity) return 'info'
      if (intensity.includes('低') || intensity.includes('轻度')) return 'success'
      if (intensity.includes('中') || intensity.includes('适中')) return 'warning'
      if (intensity.includes('高') || intensity.includes('剧烈')) return 'danger'
      return 'info'
    }
  }
}
</script>

<style scoped>
.detail-header {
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
.detail-title {
  font-size: 24px;
  font-weight: 700;
  margin: 0 0 10px 0;
}
.header-meta {
  display: flex;
  gap: 20px;
  font-size: 14px;
  opacity: 0.9;
}
.header-meta i {
  margin-right: 4px;
}
.section-card {
  border-radius: 10px;
  margin-bottom: 20px;
}
.section-header {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.section-header i {
  color: #667eea;
  margin-right: 6px;
}
.desc-text {
  line-height: 1.8;
  color: #4a5568;
  font-size: 14px;
  margin: 0;
}

/* 饮食方案卡片 */
.meal-card {
  background: #fafafa;
  border-radius: 10px;
  padding: 20px;
  text-align: center;
  transition: transform 0.3s ease;
  min-height: 200px;
}
.meal-card:hover {
  transform: translateY(-3px);
}
.meal-icon {
  font-size: 32px;
  margin-bottom: 8px;
}
.meal-breakfast .meal-icon { color: #f59e0b; }
.meal-lunch .meal-icon { color: #ef4444; }
.meal-dinner .meal-icon { color: #6366f1; }
.meal-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 12px 0;
}
.meal-breakfast .meal-title { color: #f59e0b; }
.meal-lunch .meal-title { color: #ef4444; }
.meal-dinner .meal-title { color: #6366f1; }
.meal-content {
  text-align: left;
  font-size: 13px;
  color: #555;
  line-height: 1.7;
}
.meal-line::before {
  content: '• ';
  color: #667eea;
}
.meal-empty {
  color: #c0c4cc;
  text-align: center;
  padding: 10px 0;
}

/* 教练审核 */
.coach-section {
  border: 1px solid #e6a23c;
}
.coach-header i,
.coach-header span {
  color: #e6a23c !important;
}
.coach-review-content {
  background: #fef9e7;
  border-radius: 8px;
  padding: 16px;
  line-height: 1.8;
  color: #7d6608;
  font-size: 14px;
  margin-bottom: 12px;
}
.coach-info {
  display: flex;
  gap: 24px;
  font-size: 13px;
  color: #909399;
}

/* 底部 */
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
