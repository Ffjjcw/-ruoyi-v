<template>
  <div class="app-container fitness-dashboard">
    <!-- 角色选择弹窗 -->
    <RoleSelect ref="roleSelect" @role-ready="onRoleReady" />

    <!-- 风险预警条 -->
    <RiskAlerts ref="riskAlerts" />

    <!-- ========== 学员端视图 ========== -->
    <template v-if="fitnessRole === 'student'">
      <!-- 顶部欢迎区 -->
      <div class="welcome-section welcome-student">
        <div class="welcome-bg"></div>
        <div class="welcome-content">
          <div class="welcome-text">
            <h1 class="welcome-title">我的健身中心</h1>
            <p class="welcome-subtitle">科学记录，AI分析，达成你的健身目标</p>
          </div>
          <div class="welcome-icon"><i class="el-icon-s-data"></i></div>
        </div>
      </div>

      <!-- 角色标签 -->
      <div class="role-bar">
        <el-tag type="success" size="medium"><i class="el-icon-user-solid"></i> 学员</el-tag>
        <span class="role-tip">记录健身数据，获取AI智能分析与个性化推荐</span>
        <el-button type="text" class="switch-role-btn" @click="switchRole"><i class="el-icon-refresh"></i> 切换为教练</el-button>
      </div>

      <!-- 学员统计卡片 -->
      <el-row :gutter="20" class="stats-row">
        <el-col :span="8">
          <div class="stat-card stat-data" @click="$router.push('/fitness/data')">
            <div class="stat-icon"><i class="el-icon-s-data"></i></div>
            <div class="stat-info"><div class="stat-value">{{ stats.dataCount }}</div><div class="stat-label">健身数据记录</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="stat-card stat-report" @click="$router.push('/fitness/report')">
            <div class="stat-icon"><i class="el-icon-document-copy"></i></div>
            <div class="stat-info"><div class="stat-value">{{ stats.reportCount }}</div><div class="stat-label">AI分析报告</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="stat-card stat-recommendation" @click="$router.push('/fitness/recommendation')">
            <div class="stat-icon"><i class="el-icon-star-on"></i></div>
            <div class="stat-info"><div class="stat-value">{{ stats.recCount }}</div><div class="stat-label">推荐方案</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 学员快捷入口 -->
      <el-card shadow="hover" class="quick-entry-card">
        <div slot="header" class="quick-header"><i class="el-icon-thumb"></i> 快捷入口</div>
        <el-row :gutter="20">
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/data')">
              <div class="entry-circle entry-circle-blue"><i class="el-icon-edit-outline"></i></div>
              <div class="entry-text"><h4>录入数据</h4><p>记录身体与运动数据</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/report')">
              <div class="entry-circle entry-circle-purple"><i class="el-icon-cpu"></i></div>
              <div class="entry-text"><h4>AI分析报告</h4><p>智能分析健身状况</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/recommendation')">
              <div class="entry-circle entry-circle-green"><i class="el-icon-present"></i></div>
              <div class="entry-text"><h4>推荐方案</h4><p>个性化运动饮食计划</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="switchRole">
              <div class="entry-circle entry-circle-orange"><i class="el-icon-s-custom"></i></div>
              <div class="entry-text"><h4>我是教练</h4><p>切换为教练身份</p></div>
            </div>
          </el-col>
        </el-row>
      </el-card>

      <!-- 学员 - 最近数据 -->
      <el-card shadow="hover" class="recent-card" v-loading="recentLoading">
        <div slot="header" class="quick-header"><i class="el-icon-time"></i> 最近健身记录</div>
        <el-table :data="recentDataList" stripe>
          <el-table-column prop="height" label="身高(cm)" align="center" width="90" />
          <el-table-column prop="weight" label="体重(kg)" align="center" width="90" />
          <el-table-column label="BMI" align="center" width="80">
            <template slot-scope="scope"><el-tag :type="bmiTagType(scope.row.bmi)" size="small">{{ scope.row.bmi }}</el-tag></template>
          </el-table-column>
          <el-table-column label="运动频次" align="center" width="130">
            <template slot-scope="scope"><dict-tag :options="dict.type.fitness_exercise_frequency" :value="scope.row.exerciseFrequency" /></template>
          </el-table-column>
          <el-table-column label="健身阶段" align="center" width="100">
            <template slot-scope="scope"><dict-tag :options="dict.type.fitness_stage" :value="scope.row.fitnessStage" /></template>
          </el-table-column>
          <el-table-column label="目标" prop="fitnessGoal" min-width="120" show-overflow-tooltip />
          <el-table-column label="记录时间" align="center" width="160">
            <template slot-scope="scope"><span>{{ parseTime(scope.row.createTime) }}</span></template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!recentLoading && recentDataList.length === 0" description="暂无健身数据" />
      </el-card>
    </template>

    <!-- ========== 教练端视图 ========== -->
    <template v-if="fitnessRole === 'coach'">
      <!-- 顶部欢迎区 -->
      <div class="welcome-section welcome-coach">
        <div class="welcome-bg"></div>
        <div class="welcome-content">
          <div class="welcome-text">
            <h1 class="welcome-title">教练工作台</h1>
            <p class="welcome-subtitle">管理学员数据，审核AI报告，优化训练方案</p>
          </div>
          <div class="welcome-icon"><i class="el-icon-s-custom"></i></div>
        </div>
      </div>

      <!-- 角色标签 -->
      <div class="role-bar">
        <el-tag type="warning" size="medium"><i class="el-icon-s-custom"></i> 教练</el-tag>
        <span class="role-tip">您可以查看学员数据、审核AI报告、优化推荐方案</span>
        <el-button type="text" class="switch-role-btn" @click="switchRole"><i class="el-icon-refresh"></i> 切换为学员</el-button>
      </div>

      <!-- 教练统计卡片 -->
      <el-row :gutter="20" class="stats-row">
        <el-col :span="6">
          <div class="stat-card stat-coach-blue" @click="$router.push('/fitness/student')">
            <div class="stat-icon"><i class="el-icon-user-solid"></i></div>
            <div class="stat-info"><div class="stat-value">{{ coachStats.studentCount }}</div><div class="stat-label">学员总数</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-coach-purple">
            <div class="stat-icon"><i class="el-icon-document-copy"></i></div>
            <div class="stat-info"><div class="stat-value">{{ coachStats.reportTotal }}</div><div class="stat-label">报告总数</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-coach-orange">
            <div class="stat-icon"><i class="el-icon-warning-outline"></i></div>
            <div class="stat-info"><div class="stat-value">{{ coachStats.pendingReview }}</div><div class="stat-label">待审核报告</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-coach-green">
            <div class="stat-icon"><i class="el-icon-star-on"></i></div>
            <div class="stat-info"><div class="stat-value">{{ coachStats.recTotal }}</div><div class="stat-label">推荐方案</div></div>
            <div class="stat-bg-pattern"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 教练快捷入口 -->
      <el-card shadow="hover" class="quick-entry-card">
        <div slot="header" class="quick-header"><i class="el-icon-s-tools"></i> 教练工作台</div>
        <el-row :gutter="20">
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/student')">
              <div class="entry-circle entry-circle-blue"><i class="el-icon-user-solid"></i></div>
              <div class="entry-text"><h4>学员管理</h4><p>查看所有学员数据</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/report')">
              <div class="entry-circle entry-circle-warn"><i class="el-icon-s-check"></i></div>
              <div class="entry-text"><h4>审核报告</h4><p>审核学员AI分析报告</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="$router.push('/fitness/recommendation')">
              <div class="entry-circle entry-circle-green"><i class="el-icon-s-opportunity"></i></div>
              <div class="entry-text"><h4>方案优化</h4><p>审核推荐方案并优化</p></div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="entry-item" @click="switchRole">
              <div class="entry-circle entry-circle-orange"><i class="el-icon-user"></i></div>
              <div class="entry-text"><h4>学员视角</h4><p>切换为学员身份</p></div>
            </div>
          </el-col>
        </el-row>
      </el-card>

      <!-- 教练 - 最近学员动态 -->
      <el-card shadow="hover" class="recent-card" v-loading="coachLoading">
        <div slot="header" class="quick-header">
          <i class="el-icon-time"></i> 学员动态
          <el-button style="float: right; padding: 3px 0" type="text" @click="$router.push('/fitness/student')">查看全部</el-button>
        </div>
        <el-table :data="coachStudentList" stripe>
          <el-table-column label="学员" min-width="120">
            <template slot-scope="scope">
              <span style="font-weight: 600;">{{ scope.row.nickName }}</span>
              <span style="color: #999; font-size: 12px; margin-left: 8px;">@{{ scope.row.userName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="健身数据" prop="dataCount" align="center" width="90">
            <template slot-scope="scope"><el-tag type="info" size="small">{{ scope.row.dataCount }}条</el-tag></template>
          </el-table-column>
          <el-table-column label="报告" prop="reportCount" align="center" width="80">
            <template slot-scope="scope"><el-tag :type="scope.row.reportCount > 0 ? 'success' : 'info'" size="small">{{ scope.row.reportCount }}份</el-tag></template>
          </el-table-column>
          <el-table-column label="方案" prop="recCount" align="center" width="80">
            <template slot-scope="scope"><el-tag :type="scope.row.recCount > 0 ? 'warning' : 'info'" size="small">{{ scope.row.recCount }}个</el-tag></template>
          </el-table-column>
          <el-table-column label="操作" align="center" width="180">
            <template slot-scope="scope">
              <el-button size="mini" type="text" @click="$router.push('/fitness/student')">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!coachLoading && coachStudentList.length === 0" description="暂无学员数据" />
      </el-card>
    </template>
  </div>
</template>

<script>
import { listFitnessData } from '@/api/fitness/fitnessData'
import { listReport } from '@/api/fitness/aiReport'
import { listRecommendation } from '@/api/fitness/aiRecommendation'
import { getRoleInfo } from '@/api/fitness/role'
import { getStudentList } from '@/api/fitness/coach'
import RoleSelect from './components/RoleSelect'
import RiskAlerts from './components/RiskAlerts'

export default {
  name: 'FitnessDashboard',
  components: { RoleSelect, RiskAlerts },
  dicts: ['fitness_exercise_frequency', 'fitness_stage'],
  data() {
    return {
      fitnessRole: null,
      recentLoading: false,
      recentDataList: [],
      coachLoading: false,
      coachStudentList: [],
      stats: { dataCount: 0, reportCount: 0, recCount: 0 },
      coachStats: { studentCount: 0, reportTotal: 0, pendingReview: 0, recTotal: 0 }
    }
  },
  created() { this.initRole() },
  methods: {
    async initRole() {
      try {
        const res = await getRoleInfo()
        if (res.data && res.data.isSet) {
          this.fitnessRole = res.data.fitnessRole
          this.fitnessRole === 'coach' ? this.loadCoachData() : this.loadStudentData()
        } else {
          this.$nextTick(() => { if (this.$refs.roleSelect) this.$refs.roleSelect.checkRole() })
        }
      } catch (e) {
        this.$nextTick(() => { if (this.$refs.roleSelect) this.$refs.roleSelect.checkRole() })
      }
    },
    onRoleReady(roleData) {
      if (roleData && roleData.fitnessRole) {
        this.fitnessRole = roleData.fitnessRole
        this.fitnessRole === 'coach' ? this.loadCoachData() : this.loadStudentData()
      }
    },
    switchRole() {
      this.$confirm('确定要切换健身身份吗？', '切换身份', {
        confirmButtonText: '确定', cancelButtonText: '取消', type: 'info'
      }).then(() => {
        this.$refs.roleSelect.visible = true
        this.$refs.roleSelect.selectedRole = ''
      }).catch(() => {})
    },
    // ===== 学员数据 =====
    loadStudentData() {
      listFitnessData({ pageNum: 1, pageSize: 1 }).then(r => { this.stats.dataCount = r.total || 0 }).catch(() => {})
      listReport({ pageNum: 1, pageSize: 1 }).then(r => { this.stats.reportCount = r.total || 0 }).catch(() => {})
      listRecommendation({ pageNum: 1, pageSize: 1 }).then(r => { this.stats.recCount = r.total || 0 }).catch(() => {})
      this.recentLoading = true
      listFitnessData({ pageNum: 1, pageSize: 5 }).then(r => { this.recentDataList = r.rows || []; this.recentLoading = false }).catch(() => { this.recentLoading = false })
    },
    // ===== 教练数据 =====
    loadCoachData() {
      this.coachLoading = true
      getStudentList({ pageNum: 1, pageSize: 10 }).then(res => {
        const students = res.rows || []
        this.coachStudentList = students
        this.coachStats.studentCount = res.total || 0
        this.coachStats.reportTotal = students.reduce((s, u) => s + (u.reportCount || 0), 0)
        this.coachStats.recTotal = students.reduce((s, u) => s + (u.recCount || 0), 0)
        this.coachStats.pendingReview = students.filter(u => u.reportCount > 0).length
        this.coachLoading = false
      }).catch(() => { this.coachLoading = false })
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
.fitness-dashboard { max-width: 1200px; margin: 0 auto; }

.welcome-section { position: relative; border-radius: 16px; overflow: hidden; margin-bottom: 24px; }
.welcome-student .welcome-bg { position: absolute; inset: 0; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.welcome-coach .welcome-bg { position: absolute; inset: 0; background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); }
.welcome-content { position: relative; display: flex; justify-content: space-between; align-items: center; padding: 36px 40px; }
.welcome-title { font-size: 26px; font-weight: 700; color: #fff; margin: 0 0 8px 0; }
.welcome-subtitle { font-size: 14px; color: rgba(255,255,255,0.85); margin: 0; }
.welcome-icon { font-size: 64px; color: rgba(255,255,255,0.3); }

.role-bar { display: flex; align-items: center; gap: 12px; margin-bottom: 20px; padding: 10px 16px; background: #f0f2f5; border-radius: 8px; }
.role-tip { color: #666; font-size: 13px; flex: 1; }
.switch-role-btn { margin-left: auto; color: #667eea; font-size: 13px; }

.stats-row { margin-bottom: 24px; }
.stat-card { position: relative; border-radius: 12px; padding: 24px 20px; display: flex; align-items: center; gap: 16px; cursor: pointer; overflow: hidden; transition: transform 0.3s ease; min-height: 100px; }
.stat-card:hover { transform: translateY(-4px); box-shadow: 0 8px 25px rgba(0,0,0,0.15); }
.stat-data { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.stat-report { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); }
.stat-recommendation { background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%); }
.stat-coach-blue { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.stat-coach-purple { background: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%); }
.stat-coach-orange { background: linear-gradient(135deg, #fa709a 0%, #fee140 100%); }
.stat-coach-green { background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%); }
.stat-icon { font-size: 40px; color: rgba(255,255,255,0.5); flex-shrink: 0; }
.stat-info { position: relative; z-index: 1; }
.stat-value { font-size: 32px; font-weight: 700; color: #fff; line-height: 1.2; }
.stat-label { font-size: 14px; color: rgba(255,255,255,0.85); margin-top: 4px; }
.stat-bg-pattern { position: absolute; right: -20px; bottom: -20px; width: 100px; height: 100px; border-radius: 50%; background: rgba(255,255,255,0.08); }

.quick-entry-card { border-radius: 12px; margin-bottom: 24px; }
.quick-header { font-size: 16px; font-weight: 600; color: #303133; }
.quick-header i { color: #667eea; margin-right: 6px; }
.entry-item { text-align: center; padding: 20px 10px; border-radius: 12px; cursor: pointer; transition: all 0.3s ease; }
.entry-item:hover { background: #f5f5ff; transform: translateY(-2px); }
.entry-circle { width: 60px; height: 60px; border-radius: 50%; display: flex; align-items: center; justify-content: center; margin: 0 auto 12px; font-size: 26px; color: #fff; }
.entry-circle-blue { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.entry-circle-purple { background: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%); }
.entry-circle-green { background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%); }
.entry-circle-orange { background: linear-gradient(135deg, #fa709a 0%, #fee140 100%); }
.entry-circle-warn { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); }
.entry-text h4 { margin: 0 0 4px 0; font-size: 15px; color: #303133; }
.entry-text p { margin: 0; font-size: 12px; color: #909399; }

.recent-card { border-radius: 12px; }
</style>
