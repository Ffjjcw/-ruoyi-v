<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="健身阶段" prop="fitnessPhase">
        <el-select v-model="queryParams.fitnessPhase" placeholder="请选择健身阶段" clearable style="width: 200px">
          <el-option label="减脂期" value="减脂期" />
          <el-option label="增肌期" value="增肌期" />
          <el-option label="塑形期" value="塑形期" />
          <el-option label="维持期" value="维持期" />
        </el-select>
      </el-form-item>
      <el-form-item label="运动频次" prop="exerciseFrequency">
        <el-select v-model="queryParams.exerciseFrequency" placeholder="请选择运动频次" clearable style="width: 200px">
          <el-option label="每周1-2次" value="每周1-2次" />
          <el-option label="每周3-4次" value="每周3-4次" />
          <el-option label="每周5-6次" value="每周5-6次" />
          <el-option label="每天运动" value="每天运动" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-view" size="mini" :disabled="single" @click="handleDetail">查看详情</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="id" width="80" />
      <el-table-column label="用户ID" align="center" prop="userId" width="100" />
      <el-table-column label="身高(cm)" align="center" prop="height" width="100" />
      <el-table-column label="体重(kg)" align="center" prop="weight" width="100" />
      <el-table-column label="BMI" align="center" width="100">
        <template slot-scope="scope">
          <el-tag :type="bmiTagType(scope.row.bmi)" size="small">{{ scope.row.bmi }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="运动频次" align="center" prop="exerciseFrequency" width="120" />
      <el-table-column label="运动类型" align="center" prop="exerciseType" :show-overflow-tooltip="true" />
      <el-table-column label="健身阶段" align="center" prop="fitnessPhase" width="100">
        <template slot-scope="scope">
          <el-tag>{{ scope.row.fitnessPhase }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="健身目标" align="center" prop="fitnessGoal" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="240" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="handleDetail(scope.row)">详情</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 新增/修改对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="650px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="身高(cm)" prop="height">
              <el-input-number v-model="form.height" :min="50" :max="250" :precision="1" placeholder="请输入身高" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体重(kg)" prop="weight">
              <el-input-number v-model="form.weight" :min="20" :max="300" :precision="1" placeholder="请输入体重" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20" v-if="form.height && form.weight">
          <el-col :span="24">
            <el-form-item label="BMI自动计算">
              <el-tag :type="bmiTagType(computedBmi)" size="medium">
                {{ computedBmi }} - {{ bmiLevel(computedBmi) }}
              </el-tag>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="运动频次" prop="exerciseFrequency">
              <el-select v-model="form.exerciseFrequency" placeholder="请选择运动频次" style="width:100%">
                <el-option label="每周1-2次" value="每周1-2次" />
                <el-option label="每周3-4次" value="每周3-4次" />
                <el-option label="每周5-6次" value="每周5-6次" />
                <el-option label="每天运动" value="每天运动" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="健身阶段" prop="fitnessPhase">
              <el-radio-group v-model="form.fitnessPhase">
                <el-radio label="减脂期">减脂期</el-radio>
                <el-radio label="增肌期">增肌期</el-radio>
                <el-radio label="塑形期">塑形期</el-radio>
                <el-radio label="维持期">维持期</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="运动类型" prop="exerciseType">
          <el-checkbox-group v-model="form.exerciseTypeList">
            <el-checkbox label="有氧运动">有氧运动</el-checkbox>
            <el-checkbox label="力量训练">力量训练</el-checkbox>
            <el-checkbox label="柔韧训练">柔韧训练</el-checkbox>
            <el-checkbox label="高强度间歇">高强度间歇</el-checkbox>
            <el-checkbox label="瑜伽">瑜伽</el-checkbox>
            <el-checkbox label="游泳">游泳</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="健身目标" prop="fitnessGoal">
          <el-input v-model="form.fitnessGoal" type="textarea" :rows="3" placeholder="请输入健身目标" />
        </el-form-item>
        <el-form-item label="身体补充数据" prop="bodySupplement">
          <el-input v-model="form.bodySupplement" type="textarea" :rows="3" placeholder="请输入身体补充数据，如腰围、臀围、体脂率等" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listFitnessData, getFitnessData, addFitnessData, updateFitnessData, delFitnessData } from '@/api/fitness/fitnessData'

export default {
  name: 'FitnessData',
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      dataList: [],
      title: '',
      open: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        fitnessPhase: undefined,
        exerciseFrequency: undefined
      },
      form: {},
      rules: {
        height: [
          { required: true, message: '身高不能为空', trigger: 'blur' }
        ],
        weight: [
          { required: true, message: '体重不能为空', trigger: 'blur' }
        ],
        exerciseFrequency: [
          { required: true, message: '请选择运动频次', trigger: 'change' }
        ],
        fitnessPhase: [
          { required: true, message: '请选择健身阶段', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    computedBmi() {
      if (!this.form.height || !this.form.weight) return 0
      const h = this.form.height / 100
      return (this.form.weight / (h * h)).toFixed(1)
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listFitnessData(this.queryParams).then(response => {
        this.dataList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        id: undefined,
        userId: undefined,
        height: undefined,
        weight: undefined,
        exerciseFrequency: undefined,
        exerciseTypeList: [],
        fitnessPhase: undefined,
        fitnessGoal: undefined,
        bodySupplement: undefined
      }
      this.resetForm('form')
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '新增健身数据'
    },
    handleUpdate(row) {
      this.reset()
      const id = row.id || this.ids[0]
      getFitnessData(id).then(response => {
        this.form = response.data
        if (this.form.exerciseType && typeof this.form.exerciseType === 'string') {
          this.form.exerciseTypeList = this.form.exerciseType.split(',')
        }
        this.open = true
        this.title = '修改健身数据'
      })
    },
    handleDetail(row) {
      const id = row.id || this.ids[0]
      this.$router.push({ path: '/fitness/data/detail', query: { id: id } })
    },
    submitForm() {
      this.$refs['form'].validate(valid => {
        if (valid) {
          const data = { ...this.form }
          if (data.exerciseTypeList && data.exerciseTypeList.length > 0) {
            data.exerciseType = data.exerciseTypeList.join(',')
          }
          if (data.id != undefined) {
            updateFitnessData(data).then(() => {
              this.$modal.msgSuccess('修改成功')
              this.open = false
              this.getList()
            })
          } else {
            addFitnessData(data).then(() => {
              this.$modal.msgSuccess('新增成功')
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    handleDelete(row) {
      const ids = row.id || this.ids
      this.$modal.confirm('是否确认删除所选的健身数据？').then(function() {
        return delFitnessData(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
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
