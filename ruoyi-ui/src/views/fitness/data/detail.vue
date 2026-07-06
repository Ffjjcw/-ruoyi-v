<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="16" :offset="4">
        <el-card shadow="hover" v-loading="loading">
          <div slot="header" class="clearfix">
            <span class="card-title">健身数据详情</span>
            <el-button style="float: right; padding: 3px 0" type="text" icon="el-icon-back" @click="goBack">返回列表</el-button>
          </div>
          <el-descriptions :column="2" border size="medium">
            <el-descriptions-item label="数据ID">{{ data.id }}</el-descriptions-item>
            <el-descriptions-item label="用户ID">{{ data.userId }}</el-descriptions-item>
            <el-descriptions-item label="身高">
              {{ data.height }} cm
            </el-descriptions-item>
            <el-descriptions-item label="体重">
              {{ data.weight }} kg
            </el-descriptions-item>
            <el-descriptions-item label="BMI">
              <el-tag :type="bmiTagType(data.bmi)" size="medium">
                {{ data.bmi }} - {{ bmiLevel(data.bmi) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="运动频次">{{ data.exerciseFrequency }}</el-descriptions-item>
            <el-descriptions-item label="运动类型" :span="2">{{ data.exerciseType }}</el-descriptions-item>
            <el-descriptions-item label="健身阶段">
              <el-tag>{{ data.fitnessPhase }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ parseTime(data.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="健身目标" :span="2">
              <div class="content-text">{{ data.fitnessGoal }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="身体补充数据" :span="2">
              <div class="content-text">{{ data.bodySupplement }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { getFitnessData } from '@/api/fitness/fitnessData'

export default {
  name: 'FitnessDataDetail',
  data() {
    return {
      loading: false,
      data: {}
    }
  },
  created() {
    const id = this.$route.query.id
    if (id) {
      this.fetchData(id)
    }
  },
  methods: {
    fetchData(id) {
      this.loading = true
      getFitnessData(id).then(response => {
        this.data = response.data
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    goBack() {
      this.$router.push({ path: '/fitness/data' })
    },
    bmiTagType(bmi) {
      if (!bmi || bmi <= 0) return 'info'
      bmi = parseFloat(bmi)
      if (bmi < 18.5) return 'warning'
      if (bmi < 24) return 'success'
      if (bmi < 28) return 'warning'
      return 'danger'
    },
    bmiLevel(bmi) {
      if (!bmi || bmi <= 0) return '--'
      bmi = parseFloat(bmi)
      if (bmi < 18.5) return '偏瘦'
      if (bmi < 24) return '正常'
      if (bmi < 28) return '偏胖'
      return '肥胖'
    }
  }
}
</script>

<style scoped>
.card-title {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
}
.card-title::before {
  content: '';
  display: inline-block;
  width: 4px;
  height: 18px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  margin-right: 8px;
  vertical-align: middle;
  border-radius: 2px;
}
.content-text {
  white-space: pre-wrap;
  line-height: 1.6;
}
</style>
