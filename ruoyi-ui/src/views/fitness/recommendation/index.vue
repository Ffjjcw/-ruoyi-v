<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="方案名称" prop="planName">
        <el-input v-model="queryParams.planName" placeholder="请输入方案名称" clearable style="width: 200px" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <div v-loading="loading">
      <el-row :gutter="20">
        <el-col :span="8" v-for="item in recommendationList" :key="item.id">
          <el-card shadow="hover" class="rec-card" @click.native="handleDetail(item)">
            <div class="rec-header-stripe"></div>
            <div class="rec-body">
              <h3 class="rec-title">{{ item.planName || '健身推荐方案' }}</h3>
              <p class="rec-desc">{{ item.description || '基于AI分析生成的个性化健身与饮食方案' }}</p>
              <div class="rec-meta">
                <span><i class="el-icon-date"></i> {{ parseTime(item.createTime, '{y}-{m}-{d}') }}</span>
                <el-tag size="mini" v-if="item.targetArea">{{ item.targetArea }}</el-tag>
              </div>
              <div class="rec-actions" @click.stop>
                <el-button type="primary" plain size="small" icon="el-icon-view" @click="handleDetail(item)">查看详情</el-button>
                <el-button type="danger" plain size="small" icon="el-icon-delete" @click="handleDelete(item)">删除</el-button>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-empty v-if="!loading && recommendationList.length === 0" description="暂无推荐方案" />

      <pagination
        v-show="total>0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </div>
  </div>
</template>

<script>
import { listRecommendation, delRecommendation } from '@/api/fitness/aiRecommendation'

export default {
  name: 'AiRecommendation',
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      recommendationList: [],
      queryParams: {
        pageNum: 1,
        pageSize: 9,
        planName: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listRecommendation(this.queryParams).then(response => {
        this.recommendationList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleDetail(row) {
      this.$router.push({ path: '/fitness/recommendation/detail', query: { id: row.id } })
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除该推荐方案？').then(() => {
        return delRecommendation(row.id)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.rec-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  margin-bottom: 20px;
}
.rec-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 25px rgba(102, 126, 234, 0.3);
}
.rec-header-stripe {
  height: 6px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.rec-body {
  padding: 10px 0 5px;
}
.rec-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}
.rec-desc {
  font-size: 13px;
  color: #909399;
  margin: 0 0 12px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.rec-meta {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 15px;
  font-size: 13px;
  color: #909399;
}
.rec-meta i {
  margin-right: 3px;
}
.rec-actions {
  display: flex;
  gap: 8px;
}
</style>
