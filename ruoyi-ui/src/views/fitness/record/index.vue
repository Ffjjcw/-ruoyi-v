<template>
  <div class="app-container">
    <el-row :gutter="20">
      <!-- 左侧：记录表单 -->
      <el-col :span="15">
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-edit-outline"></i> 记录训练数据</div>
          <el-form :model="form" label-width="100px" size="small" inline>
            <el-form-item label="训练日期"><el-date-picker v-model="form.trainingDate" type="date" value-format="yyyy-MM-dd" style="width:160px"/></el-form-item>
            <el-form-item label="肌群分组">
              <el-select v-model="form.category" style="width:130px">
                <el-option v-for="d in dict.type.fitness_exercise_category" :key="d.value" :label="d.label" :value="d.value"/>
              </el-select>
            </el-form-item>
            <el-dialog :visible.sync="exerciseSelector" title="选择训练动作" width="400px" append-to-body>
              <el-input v-model="exerciseSearch" placeholder="搜索动作..." prefix-icon="el-icon-search" style="margin-bottom:10px"/>
              <el-radio-group v-model="selectedExercise" style="width:100%">
                <el-radio v-for="e in filteredExercises" :key="e.exercise_name" :label="e.exercise_name" style="display:block;margin:8px 0">{{ e.exercise_name }} <el-tag size="mini">{{ e.equipment_type }}</el-tag></el-radio>
              </el-radio-group>
              <span slot="footer"><el-button @click="exerciseSelector=false">取消</el-button><el-button type="primary" @click="addExerciseToForm">确定</el-button></span>
            </el-dialog>
          </el-form>
          <el-button size="small" type="primary" @click="exerciseSelector=true">+ 添加动作</el-button>
          <el-divider/>
          <div v-for="(ex,i) in form.exercises" :key="i" class="exercise-row">
            <div class="ex-header">
              <strong>{{ ex.name }}</strong>
              <el-button type="text" size="mini" style="color:#f56c6c" @click="form.exercises.splice(i,1)">移除</el-button>
            </div>
            <el-row :gutter="8">
              <el-col :span="4"><el-input v-model="ex.set1Weight" placeholder="重量kg" size="mini"><template slot="prepend">组1</template></el-input></el-col>
              <el-col :span="3"><el-input v-model="ex.set1Reps" placeholder="次" size="mini"/></el-col>
              <el-col :span="4"><el-input v-model="ex.set2Weight" placeholder="重量kg" size="mini"><template slot="prepend">组2</template></el-input></el-col>
              <el-col :span="3"><el-input v-model="ex.set2Reps" placeholder="次" size="mini"/></el-col>
              <el-col :span="4"><el-input v-model="ex.set3Weight" placeholder="重量kg" size="mini"><template slot="prepend">组3</template></el-input></el-col>
              <el-col :span="3"><el-input v-model="ex.set3Reps" placeholder="次" size="mini"/></el-col>
              <el-col :span="3"><el-input v-model="ex.set4Weight" placeholder="重" size="mini"><template slot="prepend">组4</template></el-input><el-input v-model="ex.set4Reps" placeholder="次" size="mini"/></el-col>
            </el-row>
          </div>
          <el-button type="primary" :disabled="!form.exercises.length" :loading="saving" @click="submitRecords" style="margin-top:15px">保存训练记录</el-button>
        </el-card>
      </el-col>

      <!-- 右侧：负荷曲线 -->
      <el-col :span="9">
        <el-card shadow="hover" style="margin-bottom:15px">
          <div slot="header"><i class="el-icon-data-line"></i> 肌群训练量汇总(30天)</div>
          <div v-for="m in muscleData" :key="m.exercise_category" class="muscle-item">
            <span class="muscle-name">{{ m.exercise_category }}</span>
            <el-progress :percentage="getVolumePercent(m.total_volume)" :color="volumeColor" :stroke-width="16" :format="()=>formatVolume(m.total_volume)"/>
          </div>
          <el-empty v-if="!muscleData.length" description="暂无训练数据" :image-size="60"/>
        </el-card>
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-time"></i> 历史记录</div>
          <el-table :data="recordList" stripe size="small" v-loading="recLoading" max-height="400">
            <el-table-column prop="training_date" label="日期" width="100"/>
            <el-table-column prop="exercise_name" label="动作" min-width="100" show-overflow-tooltip/>
            <el-table-column prop="weight_kg" label="重量" width="70"/>
            <el-table-column prop="reps" label="次" width="50"/>
            <el-table-column label="操作" width="50">
              <template slot-scope="scope"><el-button size="mini" type="text" style="color:#f56c6c" @click="delRecord(scope.row.id)">删</el-button></template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { listRecords,batchAddRecord,getMuscleSummary,delRecord } from '@/api/fitness/record'
import { listExercises } from '@/api/fitness/exercise'

export default {
  name:'RecordIndex',
  dicts:['fitness_exercise_category'],
  data(){return{
    form:{trainingDate:new Date().toISOString().slice(0,10),category:'chest',exercises:[]},
    exerciseSelector:false,exerciseSearch:'',selectedExercise:'',allExercises:[],saving:false,
    recordList:[],recLoading:false,muscleData:[]
  }},
  computed:{
    filteredExercises(){return this.allExercises.filter(e=>!this.exerciseSearch||e.exercise_name.includes(this.exerciseSearch))}
  },
  created(){this.loadData()},
  methods:{
    async loadData(){
      this.recLoading=true
      try{let r=await listRecords({pageNum:1,pageSize:50});this.recordList=r.rows||[]}catch(e){}
      try{let r=await getMuscleSummary(30);this.muscleData=r.data||[]}catch(e){}
      this.recLoading=false
      try{let r=await listExercises({pageNum:1,pageSize:200});this.allExercises=r.rows||[]}catch(e){}
    },
    addExerciseToForm(){
      if(!this.selectedExercise)return
      this.form.exercises.push({name:this.selectedExercise,set1Weight:'',set1Reps:'',set2Weight:'',set2Reps:'',set3Weight:'',set3Reps:'',set4Weight:'',set4Reps:''})
      this.exerciseSelector=false;this.selectedExercise=''
    },
    async submitRecords(){
      this.saving=true;let records=[]
      this.form.exercises.forEach(ex=>{
        [{w:ex.set1Weight,r:ex.set1Reps},{w:ex.set2Weight,r:ex.set2Reps},{w:ex.set3Weight,r:ex.set3Reps},{w:ex.set4Weight,r:ex.set4Reps}].forEach(s=>{
          if(s.w&&s.r)records.push({exerciseName:ex.name,weightKg:parseFloat(s.w),reps:parseInt(s.r)})
        })
      })
      if(!records.length){this.$message.warning('请至少填入一组数据');this.saving=false;return}
      try{await batchAddRecord({trainingDate:this.form.trainingDate,category:this.form.category,records});this.$message.success('已记录'+records.length+'组训练');this.form.exercises=[];this.loadData()}catch(e){}
      this.saving=false
    },
    getVolumePercent(v){if(!v||!this.muscleData.length)return 0;let max=Math.max(...this.muscleData.map(m=>m.total_volume||0));return max>0?Math.round(v/max*100):0},
    formatVolume(v){return v>1000?(v/1000).toFixed(1)+'T':v}
  }
}
</script>

<style scoped>
.exercise-row{margin-bottom:16px;padding:10px;background:#fafafa;border-radius:8px}
.ex-header{display:flex;justify-content:space-between;align-items:center;margin-bottom:8px}
.muscle-item{margin-bottom:12px}
.muscle-name{font-size:13px;color:#666;display:block;margin-bottom:4px}
</style>
