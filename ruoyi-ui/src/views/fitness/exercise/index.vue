<template>
  <div class="app-container">
    <el-row :gutter="15">
      <el-col :span="6">
        <el-card shadow="hover" class="filter-card">
          <div slot="header"><i class="el-icon-s-operation"></i> 筛选</div>
          <el-input v-model="searchKey" placeholder="搜索动作..." prefix-icon="el-icon-search" size="small" style="margin-bottom:10px"/>
          <div class="filter-section">
            <h4>目标肌群</h4>
            <el-radio-group v-model="filterCategory" size="small" style="display:flex;flex-wrap:wrap">
              <el-radio-button label="" style="margin:2px">全部</el-radio-button>
              <el-radio-button v-for="d in dict.type.fitness_exercise_category" :key="d.value" :label="d.value" style="margin:2px">{{ d.label }}</el-radio-button>
            </el-radio-group>
          </div>
          <div class="filter-section" style="margin-top:15px">
            <h4>器械类型</h4>
            <el-radio-group v-model="filterEquipment" size="small" style="display:flex;flex-wrap:wrap">
              <el-radio-button label="" style="margin:2px">全部</el-radio-button>
              <el-radio-button v-for="d in dict.type.fitness_equipment_type" :key="d.value" :label="d.value" style="margin:2px">{{ d.label }}</el-radio-button>
            </el-radio-group>
          </div>
          <div class="filter-section" style="margin-top:15px">
            <h4>难度</h4>
            <el-radio-group v-model="filterDifficulty" size="small">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="beginner">新手</el-radio-button>
              <el-radio-button label="intermediate">进阶</el-radio-button>
              <el-radio-button label="advanced">高阶</el-radio-button>
            </el-radio-group>
          </div>
        </el-card>
      </el-col>
      <el-col :span="18">
        <el-card shadow="hover" v-loading="loading">
          <div slot="header"><i class="el-icon-skill"></i> 动作教学库 <span style="color:#999;font-size:12px;margin-left:8px">共{{ total }}个动作</span></div>
          <div v-for="ex in exerciseList" :key="ex.id" class="ex-card" @click="showDetail(ex)">
            <div class="ex-left">
              <h4 class="ex-name">{{ ex.exercise_name }}</h4>
              <div class="ex-tags">
                <el-tag size="mini" effect="dark">🏋️ {{ getEquipLabel(ex.equipment_type) }}</el-tag>
                <el-tag size="mini" :type="ex.compound_isolation==='compound'?'success':'warning'">{{ ex.compound_isolation==='compound'?'复合动作':'孤立动作' }}</el-tag>
                <el-tag size="mini" type="info">{{ ex.target_muscle }}</el-tag>
              </div>
            </div>
            <div class="ex-right">
              <div class="ex-reps">
                <span class="rep-item">新手:{{ ex.rep_range_beg }}</span>
                <span class="rep-item">进阶:{{ ex.rep_range_int }}</span>
                <span class="rep-item">高阶:{{ ex.rep_range_adv }}</span>
              </div>
              <span class="ex-sets">{{ ex.set_range }}组 | 组休{{ ex.rest_between_sets }}s</span>
            </div>
          </div>
          <pagination :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="loadData"/>
        </el-card>
      </el-col>
    </el-row>

    <!-- 动作详情弹窗 -->
    <el-dialog :title="detail ? detail.exercise_name : ''" :visible.sync="detailVisible" width="700px" top="5vh">
      <div v-if="detail" class="ex-detail">
        <div class="detail-tags" style="margin-bottom:15px">
          <el-tag size="small">🏋️ {{ getEquipLabel(detail.equipment_type) }}</el-tag>
          <el-tag size="small" :type="detail.compound_isolation==='compound'?'success':'warning'">{{ detail.compound_isolation==='compound'?'复合动作':'孤立动作' }}</el-tag>
          <el-tag size="small" type="info">{{ detail.difficulty }}</el-tag>
        </div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="目标肌群">{{ detail.target_muscle }}</el-descriptions-item>
          <el-descriptions-item label="协同肌群">{{ detail.synergist_muscle||'-' }}</el-descriptions-item>
          <el-descriptions-item label="建议组数">{{ detail.set_range }}组</el-descriptions-item>
          <el-descriptions-item label="组间休息">{{ detail.rest_between_sets }}秒</el-descriptions-item>
          <el-descriptions-item label="新手次数">{{ detail.rep_range_beg }}</el-descriptions-item>
          <el-descriptions-item label="进阶次数">{{ detail.rep_range_int }}</el-descriptions-item>
          <el-descriptions-item label="动作节奏">{{ detail.tempo||'-' }}</el-descriptions-item>
          <el-descriptions-item label="呼吸模式">{{ detail.breath_pattern||'-' }}</el-descriptions-item>
          <el-descriptions-item label="RPE目标">{{ detail.rpe_target }}/10</el-descriptions-item>
          <el-descriptions-item label="消耗热量">{{ detail.etimated_cal_per_min||'-' }}kcal/min</el-descriptions-item>
        </el-descriptions>
        <el-divider/>
        <h4>动作描述</h4><p style="color:#666;line-height:1.8">{{ detail.description }}</p>
        <h4>准备指南</h4><p style="color:#666;line-height:1.8">{{ detail.setup_guide||detail.description }}</p>
        <h4>动作要领</h4><p style="color:#666;line-height:1.8">{{ detail.form_tips||'熟练掌握动作模式后再增加重量' }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listExercises } from '@/api/fitness/exercise'

export default {
  name:'ExerciseIndex',
  dicts:['fitness_exercise_category','fitness_equipment_type'],
  data(){return{
    loading:false,exerciseList:[],total:0,
    query:{pageNum:1,pageSize:15},searchKey:'',
    filterCategory:'',filterEquipment:'',filterDifficulty:'',
    detailVisible:false,detail:null
  }},
  created(){this.loadData()},
  methods:{
    async loadData(){
      this.loading=true
      try{
        let params={...this.query,exerciseName:this.searchKey||undefined,category:this.filterCategory||undefined,difficulty:this.filterDifficulty||undefined}
        let r=await listExercises(params);this.exerciseList=r.rows||[];this.total=r.total||0
      }catch(e){}
      this.loading=false
    },
    getEquipLabel(v){let map={barbell:'杠铃',dumbbell:'哑铃',cable:'龙门架',machine:'器械',smith:'史密斯',bodyweight:'自重'};return map[v]||v},
    showDetail(ex){this.detail=ex;this.detailVisible=true}
  },
  watch:{searchKey(){this.query.pageNum=1;this.loadData()},filterCategory(){this.query.pageNum=1;this.loadData()},filterEquipment(){this.query.pageNum=1;this.loadData()},filterDifficulty(){this.query.pageNum=1;this.loadData()}}
}
</script>

<style scoped>
.filter-card h4{font-size:13px;color:#333;margin:0 0 8px}
.filter-section{margin-bottom:5px}
.ex-card{display:flex;justify-content:space-between;align-items:center;padding:14px 16px;border-bottom:1px solid #f0f0f0;cursor:pointer;transition:background .2s}
.ex-card:hover{background:#f5f5ff}
.ex-name{margin:0 0 6px;font-size:15px;color:#303133}
.ex-tags{display:flex;gap:6px}
.ex-right{text-align:right}
.ex-reps{display:flex;gap:8px;margin-bottom:4px}
.rep-item{font-size:11px;color:#999}
.ex-sets{font-size:12px;color:#999}
.ex-detail h4{margin:15px 0 8px;color:#333}
</style>
