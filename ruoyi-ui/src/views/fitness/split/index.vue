<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-list"></i> 我的分化训练计划</div>
          <div v-if="activePlan" class="plan-detail">
            <div class="plan-header">
              <el-tag :type="activePlan.is_active==='1'?'success':'info'">{{ activePlan.is_active==='1'?'当前使用中':'待激活' }}</el-tag>
              <span class="plan-name">{{ activePlan.plan_name }}</span>
              <span class="plan-type">{{ activePlan.split_type }}</span>
            </div>
            <el-divider />
            <div v-for="(day,dayName) in activePlan.schedule||{}" :key="dayName" class="day-block">
              <h4 class="day-title">{{ dayName }}</h4>
              <template v-if="typeof day === 'object'">
                <p class="day-focus"><i class="el-icon-aim"></i> 训练肌群：{{ day.focus }}</p>
                <el-tag size="small" v-for="(ex,i) in (day.exercises||[])" :key="i" style="margin:3px">{{ ex }}</el-tag>
                <p class="day-note" v-if="day.warmUp">热身：{{ day.warmUp }}</p>
              </template>
              <template v-else><p class="day-rest">{{ day }}</p></template>
            </div>
          </div>
          <el-empty v-else description="还没有训练计划">
            <el-button type="primary" @click="showTemplates">选择预设模板</el-button>
          </el-empty>
          <div style="margin-top:15px">
            <el-button size="small" type="primary" @click="showTemplates">选择预设模板</el-button>
            <el-button size="small" @click="showCustomDialog">自定义计划</el-button>
          </div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-collection-tag"></i> 我的计划列表</div>
          <el-table :data="planList" stripe size="small" v-loading="loading">
            <el-table-column prop="plan_name" label="计划名称" />
            <el-table-column prop="split_type" label="分化类型" width="100" />
            <el-table-column label="状态" width="80">
              <template slot-scope="scope"><el-tag size="mini" :type="scope.row.is_active==='1'?'success':'info'">{{ scope.row.is_active==='1'?'激活':'待用' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template slot-scope="scope">
                <el-button v-if="scope.row.is_active!=='1'" size="mini" type="text" @click="doActivate(scope.row.id)">激活</el-button>
                <el-button size="mini" type="text" style="color:#f56c6c" @click="doDelete(scope.row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="hover" style="margin-top:15px">
          <div slot="header"><i class="el-icon-cpu"></i> AI训练建议</div>
          <p style="color:#666;font-size:13px;line-height:1.8">
            🏋️ <b>渐进超负荷</b>：每周增加2.5-5kg或1-2次<br>
            📐 <b>训练量参考</b>：每个肌群每周10-20组<br>
            🍗 <b>蛋白质摄入</b>：每kg体重1.6-2.2g/天<br>
            😴 <b>恢复管理</b>：7-8小时睡眠，同一肌群间隔48h
          </p>
        </el-card>
      </el-col>
    </el-row>

    <!-- 模板选择弹窗 -->
    <el-dialog title="选择预设训练模板" :visible.sync="templateVisible" width="800px">
      <el-row :gutter="15">
        <el-col :span="8" v-for="tpl in templates" :key="tpl.type">
          <div class="tpl-card" :class="{selected:selectedTpl===tpl}" @click="selectedTpl=tpl">
            <h4>{{ tpl.name }}</h4>
            <p>{{ tpl.description }}</p>
            <el-tag size="mini">{{ tpl.type }}</el-tag>
          </div>
        </el-col>
      </el-row>
      <span slot="footer">
        <el-button @click="templateVisible=false">取消</el-button>
        <el-button type="primary" :disabled="!selectedTpl" @click="applyTemplate">应用此模板</el-button>
      </span>
    </el-dialog>

    <!-- 自定义弹窗 -->
    <el-dialog title="自定义训练计划" :visible.sync="customVisible" width="500px">
      <el-form label-width="100px">
        <el-form-item label="计划名称"><el-input v-model="customForm.planName" placeholder="如：胸背腿分化" /></el-form-item>
        <el-form-item label="分化类型">
          <el-select v-model="customForm.splitType" style="width:100%">
            <el-option label="推拉腿分化(PPL)" value="push_pull_legs" />
            <el-option label="五分化Bro Split" value="bro_split" />
            <el-option label="上下肢分化" value="upper_lower" />
            <el-option label="全身训练" value="full_body" />
            <el-option label="自定义" value="custom" />
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="customVisible=false">取消</el-button>
        <el-button type="primary" @click="saveCustom">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listPlans,getActivePlan,getTemplates,savePlan,activatePlan,delPlan } from '@/api/fitness/split'

export default {
  name:'SplitIndex',
  data(){return{
    loading:false,planList:[],activePlan:null,
    templates:[],templateVisible:false,selectedTpl:null,
    customVisible:false,customForm:{planName:'',splitType:'push_pull_legs'}
  }},
  created(){ this.loadPlans() },
  methods:{
    async loadPlans(){
      this.loading=true
      try{let r1=await listPlans();this.planList=r1.rows||[]}catch(e){}
      try{let r2=await getActivePlan();if(r2.data){this.activePlan=r2.data;this.activePlan.schedule=r2.data.schedule||r2.data.schedule_json}
      }catch(e){}
      this.loading=false
    },
    async showTemplates(){
      try{let r=await getTemplates();this.templates=r.data||[]}catch(e){}
      this.selectedTpl=null;this.templateVisible=true
    },
    async applyTemplate(){
      if(!this.selectedTpl)return;
      await savePlan({planName:this.selectedTpl.name,splitType:this.selectedTpl.type,schedule:this.selectedTpl.schedule,isActive:'1'})
      this.templateVisible=false;this.loadPlans();this.$message.success('计划已创建')
    },
    async doActivate(id){await activatePlan(id);this.loadPlans();this.$message.success('已激活')},
    async doDelete(id){await this.$confirm('确认删除?').then(()=>delPlan(id).then(()=>this.loadPlans()))},
    showCustomDialog(){this.customForm={planName:'',splitType:'push_pull_legs'};this.customVisible=true},
    async saveCustom(){
      await savePlan({planName:this.customForm.planName,splitType:this.customForm.splitType,schedule:{},isActive:'0'})
      this.customVisible=false;this.loadPlans();this.$message.success('已创建')
    }
  }
}
</script>

<style scoped>
.plan-header{display:flex;align-items:center;gap:12px;margin-bottom:10px}
.plan-name{font-size:18px;font-weight:700}
.plan-type{color:#999;font-size:13px}
.day-block{margin-bottom:16px;background:#fafafa;padding:12px;border-radius:8px;border-left:3px solid #667eea}
.day-title{font-weight:700;color:#333;margin:0 0 6px}
.day-focus{color:#666;margin:4px 0;font-size:13px}
.day-rest{color:#999;font-style:italic}
.day-note{color:#999;font-size:12px;margin-top:6px}
.tpl-card{border:2px solid #e8e8e8;border-radius:10px;padding:15px;cursor:pointer;transition:all .3s}
.tpl-card:hover{border-color:#667eea;transform:translateY(-2px)}
.tpl-card.selected{border-color:#667eea;background:rgba(102,126,234,.05)}
.tpl-card h4{margin:0 0 8px}
.tpl-card p{color:#666;font-size:12px;margin:0 0 8px}
</style>
