<template>
  <div class="app-container">
    <el-row :gutter="20" class="stats-row">
      <el-col :span="8">
        <div class="coach-stat-card">
          <i class="el-icon-user-solid stat-icon blue"></i>
          <div class="stat-info">
            <div class="stat-value">{{ studentCount }}</div>
            <div class="stat-label">学员总数</div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="coach-stat-card">
          <i class="el-icon-document-copy stat-icon purple"></i>
          <div class="stat-info">
            <div class="stat-value">{{ totalReports }}</div>
            <div class="stat-label">报告总数</div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="coach-stat-card">
          <i class="el-icon-star-on stat-icon orange"></i>
          <div class="stat-info">
            <div class="stat-value">{{ pendingReviews }}</div>
            <div class="stat-label">待审核</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-card shadow="hover" class="table-card">
      <div slot="header">
        <span><i class="el-icon-user-solid"></i> 学员列表</span>
      </div>
      <el-table v-loading="loading" :data="studentList" stripe>
        <el-table-column label="编号" prop="userId" width="70" />
        <el-table-column label="昵称" prop="nickName" />
        <el-table-column label="账号" prop="userName" />
        <el-table-column label="手机号" prop="phonenumber" width="130" />
        <el-table-column label="健身数据" prop="dataCount" width="90" align="center">
          <template slot-scope="scope">
            <el-tag type="info">{{ scope.row.dataCount }}条</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分析报告" prop="reportCount" width="90" align="center">
          <template slot-scope="scope">
            <el-tag type="success">{{ scope.row.reportCount }}份</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="推荐方案" prop="recCount" width="90" align="center">
          <template slot-scope="scope">
            <el-tag type="warning">{{ scope.row.recCount }}个</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center">
          <template slot-scope="scope">
            <el-button size="mini" type="primary" @click="viewDetail(scope.row, 'data')">数据</el-button>
            <el-button size="mini" type="success" @click="viewDetail(scope.row, 'reports')">报告</el-button>
            <el-button size="mini" type="warning" @click="viewDetail(scope.row, 'recommendations')">推荐</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 查看学员数据弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="80%" top="5vh">
      <template v-if="dialogType === 'data'">
        <el-table :data="detailList" stripe v-loading="detailLoading">
          <el-table-column label="ID" prop="id" width="60" />
          <el-table-column label="身高(cm)" prop="height" width="100" />
          <el-table-column label="体重(kg)" prop="weight" width="100" />
          <el-table-column label="BMI" prop="bmi" width="80" />
          <el-table-column label="运动频次" prop="exerciseFrequency" width="130">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.fitness_exercise_frequency" :value="scope.row.exerciseFrequency" />
            </template>
          </el-table-column>
          <el-table-column label="健身阶段" prop="fitnessStage" width="110">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.fitness_stage" :value="scope.row.fitnessStage" />
            </template>
          </el-table-column>
          <el-table-column label="健身目标" prop="fitnessGoal" min-width="150" show-overflow-tooltip />
          <el-table-column label="录入时间" prop="createTime" width="160" />
        </el-table>
      </template>
      <template v-else-if="dialogType === 'reports'">
        <el-table :data="detailList" stripe v-loading="detailLoading">
          <el-table-column label="ID" prop="id" width="60" />
          <el-table-column label="报告标题" prop="reportTitle" min-width="200" show-overflow-tooltip />
          <el-table-column label="审核状态" prop="reviewStatus" width="100">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.fitness_review_status" :value="scope.row.reviewStatus" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" align="center">
            <template slot-scope="scope">
              <el-button size="mini" @click="viewReportDetail(scope.row)">查看</el-button>
              <el-button v-if="scope.row.reviewStatus === '0'" size="mini" type="warning" @click="showReviewDialog(scope.row, 'report')">审核</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <template v-else-if="dialogType === 'recommendations'">
        <el-table :data="detailList" stripe v-loading="detailLoading">
          <el-table-column label="ID" prop="id" width="60" />
          <el-table-column label="关联报告ID" prop="reportId" width="100" />
          <el-table-column label="审核状态" prop="reviewStatus" width="100">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.fitness_review_status" :value="scope.row.reviewStatus" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" align="center">
            <template slot-scope="scope">
              <el-button size="mini" @click="viewRecDetail(scope.row)">查看</el-button>
              <el-button v-if="scope.row.reviewStatus === '0'" size="mini" type="warning" @click="showReviewDialog(scope.row, 'recommendation')">审核</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <pagination
        v-show="detailTotal > 0"
        :total="detailTotal"
        :page.sync="detailQueryParams.pageNum"
        :limit.sync="detailQueryParams.pageSize"
        @pagination="refreshDetail"
      />
    </el-dialog>

    <!-- 审核弹窗 -->
    <el-dialog :title="'审核' + (reviewTarget === 'report' ? '报告' : '方案')" :visible.sync="reviewVisible" width="500px">
      <el-form ref="reviewForm" label-width="100px">
        <el-form-item label="审核结果">
          <el-radio-group v-model="reviewForm.reviewStatus">
            <el-radio label="1">通过</el-radio>
            <el-radio label="2">需修改</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input v-model="reviewForm.coachReview" type="textarea" :rows="4" placeholder="请输入审核意见..." />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReview">确认审核</el-button>
      </span>
    </el-dialog>

    <!-- 报告详情弹窗 -->
    <el-dialog title="报告详情" :visible.sync="reportDetailVisible" width="700px" top="5vh">
      <div v-if="currentReport" class="report-detail">
        <h3>{{ currentReport.reportTitle }}</h3>
        <el-divider />
        <h4>身体状态分析</h4>
        <p>{{ currentReport.bodyAnalysis }}</p>
        <h4>运动习惯评价</h4>
        <p>{{ currentReport.exerciseEvaluation }}</p>
        <h4>体能薄弱项</h4>
        <p>{{ currentReport.weaknesses }}</p>
        <h4>综合建议</h4>
        <p>{{ currentReport.suggestions }}</p>
      </div>
    </el-dialog>

    <!-- 推荐方案详情弹窗 -->
    <el-dialog title="推荐方案详情" :visible.sync="recDetailVisible" width="700px" top="5vh">
      <div v-if="currentRec" class="rec-detail">
        <h4>运动计划</h4>
        <pre class="plan-json">{{ formatJson(currentRec.exercisePlan) }}</pre>
        <el-divider />
        <h4>饮食方案</h4>
        <pre class="plan-json">{{ formatJson(currentRec.dietPlan) }}</pre>
        <el-divider />
        <h4>教练意见</h4>
        <p>{{ currentRec.coachReview || '暂无' }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getStudentList, getStudentData, getStudentReports, getStudentRecommendations, reviewReport, reviewRecommendation } from '@/api/fitness/coach'

export default {
  name: 'StudentIndex',
  dicts: ['fitness_exercise_frequency', 'fitness_stage', 'fitness_review_status'],
  data() {
    return {
      loading: false,
      studentList: [],
      total: 0,
      queryParams: { pageNum: 1, pageSize: 10 },
      // 详情弹窗
      dialogVisible: false,
      dialogTitle: '',
      dialogType: '',
      detailList: [],
      detailTotal: 0,
      detailLoading: false,
      detailQueryParams: { pageNum: 1, pageSize: 10 },
      currentStudent: null,
      // 审核
      reviewVisible: false,
      reviewTarget: '',
      reviewItem: null,
      reviewForm: { reviewStatus: '1', coachReview: '' },
      // 报告/推荐详情
      reportDetailVisible: false,
      currentReport: null,
      recDetailVisible: false,
      currentRec: null
    }
  },
  computed: {
    studentCount() { return this.total },
    totalReports() {
      return this.studentList.reduce((sum, s) => sum + (s.reportCount || 0), 0)
    },
    pendingReviews() {
      return this.studentList.filter(s => s.reportCount > 0).length
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      getStudentList(this.queryParams).then(res => {
        this.studentList = res.rows || []
        this.total = res.total || 0
        this.loading = false
      }).catch(() => { this.loading = false })
    },
    viewDetail(row, type) {
      this.currentStudent = row
      this.dialogType = type
      this.detailQueryParams = { pageNum: 1, pageSize: 10 }
      if (type === 'data') {
        this.dialogTitle = `${row.nickName} - 健身数据`
        this.loadDetail(getStudentData, row.userId)
      } else if (type === 'reports') {
        this.dialogTitle = `${row.nickName} - AI分析报告`
        this.loadDetail(getStudentReports, row.userId)
      } else {
        this.dialogTitle = `${row.nickName} - AI推荐方案`
        this.loadDetail(getStudentRecommendations, row.userId)
      }
      this.dialogVisible = true
    },
    loadDetail(apiFn, userId) {
      this.detailLoading = true
      apiFn(userId, this.detailQueryParams).then(res => {
        this.detailList = res.rows || []
        this.detailTotal = res.total || 0
        this.detailLoading = false
      }).catch(() => { this.detailLoading = false })
    },
    refreshDetail() {
      if (this.currentStudent) {
        const type = this.dialogType
        if (type === 'data') this.loadDetail(getStudentData, this.currentStudent.userId)
        else if (type === 'reports') this.loadDetail(getStudentReports, this.currentStudent.userId)
        else this.loadDetail(getStudentRecommendations, this.currentStudent.userId)
      }
    },
    viewReportDetail(row) {
      this.currentReport = row
      this.reportDetailVisible = true
    },
    viewRecDetail(row) {
      this.currentRec = row
      this.recDetailVisible = true
    },
    showReviewDialog(item, target) {
      this.reviewTarget = target
      this.reviewItem = item
      this.reviewForm = { reviewStatus: '1', coachReview: '' }
      this.reviewVisible = true
    },
    submitReview() {
      const apiFn = this.reviewTarget === 'report' ? reviewReport : reviewRecommendation
      const id = this.reviewItem.id
      apiFn(id, this.reviewForm).then(() => {
        this.$message.success('审核完成')
        this.reviewVisible = false
        this.refreshDetail()
        this.getList()
      })
    },
    formatJson(str) {
      try {
        return JSON.stringify(JSON.parse(str), null, 2)
      } catch {
        return str
      }
    }
  }
}
</script>

<style scoped>
.stats-row { margin-bottom: 20px; }
.coach-stat-card {
  display: flex; align-items: center; padding: 20px; background: #fff;
  border-radius: 10px; box-shadow: 0 2px 12px rgba(0,0,0,0.08); cursor: pointer;
}
.stat-icon { font-size: 42px; margin-right: 15px; }
.stat-icon.blue { color: #409eff; }
.stat-icon.purple { color: #667eea; }
.stat-icon.orange { color: #e6a23c; }
.stat-value { font-size: 28px; font-weight: 700; color: #333; }
.stat-label { font-size: 13px; color: #999; margin-top: 4px; }
.report-detail h4 { color: #333; margin: 15px 0 8px; }
.report-detail p, .rec-detail p { color: #666; line-height: 1.6; }
.plan-json { background: #f5f7fa; padding: 15px; border-radius: 6px; font-size: 12px; max-height: 300px; overflow-y: auto; }
</style>
