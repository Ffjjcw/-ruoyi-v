<template>
  <div class="app-container">
    <el-alert title="填写伤病体态信息后，AI将自动过滤危险动作并生成安全训练方案" type="info" :closable="false" style="margin-bottom:16px"/>
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-warning-outline"></i> 我的伤病档案</div>
          <el-table :data="profiles" stripe v-loading="loading">
            <el-table-column label="伤病/体态" prop="injuryType" width="130"><template slot-scope="s"><dict-tag :options="dict.type.fitness_injury_type" :value="s.row.injuryType"/></template></el-table-column>
            <el-table-column label="具体名称" prop="injuryName" width="140"/>
            <el-table-column label="严重程度" width="100"><template slot-scope="s"><el-tag :type="s.row.severity==='severe'?'danger':s.row.severity==='moderate'?'warning':'info'" size="small">{{s.row.severity==='severe'?'重度':s.row.severity==='moderate'?'中度':'轻度'}}</el-tag></template></el-table-column>
            <el-table-column label="不良体态" width="110"><template slot-scope="s"><dict-tag :options="dict.type.fitness_posture_type" :value="s.row.postureIssue"/></template></el-table-column>
            <el-table-column label="状态" width="80"><template slot-scope="s"><el-tag size="mini" :type="s.row.isActive==='1'?'success':'info'">{{s.row.isActive==='1'?'活跃':'已恢复'}}</el-tag></template></el-table-column>
            <el-table-column label="操作"><template slot-scope="s"><el-button size="mini" @click="editProfile(s.row)">编辑</el-button></template></el-table-column>
          </el-table>
          <el-button type="primary" style="margin-top:12px" @click="editProfile({})">+ 新增伤病档案</el-button>
          <el-button type="success" @click="generatePlan" :loading="planLoading" style="margin-left:8px">🤖 AI生成安全训练方案</el-button>
        </el-card>

        <!-- AI方案 -->
        <el-card shadow="hover" style="margin-top:16px" v-if="safePlan">
          <div slot="header"><i class="el-icon-cpu"></i> AI安全训练方案</div>
          <div v-if="safePlan.safeExercises" class="safe-ex-list">
            <h4>✅ 推荐安全动作</h4>
            <el-tag v-for="e in safePlan.safeExercises" :key="e" type="success" size="small" style="margin:3px">{{e}}</el-tag>
          </div>
          <div v-if="safePlan.dangerousExercises" style="margin-top:12px">
            <h4>⚠️ 已过滤危险动作</h4>
            <el-tag v-for="e in safePlan.dangerousExercises" :key="e" type="danger" size="small" style="margin:3px">{{e}}</el-tag>
          </div>
          <div v-if="safePlan.weeklyPlan" style="margin-top:12px"><h4>📋 一周安全训练安排</h4><p style="color:#666;line-height:1.8;white-space:pre-wrap" v-html="formatMsg(safePlan.weeklyPlan)"/></div>
          <div v-if="safePlan.precautions" style="margin-top:12px"><h4>💡 注意事项</h4><p style="color:#666;line-height:1.8" v-html="formatMsg(safePlan.precautions)"/></div>
        </el-card>
      </el-col>

      <el-col :span="10">
        <el-card shadow="hover" style="margin-bottom:16px">
          <div slot="header"><i class="el-icon-s-shield"></i> 风险动作规则</div>
          <div v-for="r in rules" :key="r.id" class="rule-item">
            <div class="rule-header"><el-tag :type="r.riskLevel==='high'?'danger':'warning'" size="mini">{{r.riskLevel==='high'?'高风险':'中风险'}}</el-tag> <b>{{r.dangerousExercise}}</b></div>
            <p class="rule-reason">{{r.riskReason}}</p>
            <p class="rule-alt">💡 替代：{{r.alternativeExercise}} | {{r.modificationTip}}</p>
          </div>
        </el-card>

        <el-card><div slot="header"><i class="el-icon-circle-check"></i> 矫正训练建议</div><p style="color:#666;font-size:13px;line-height:1.8">根据您的体态问题，建议每天额外进行 5-10 分钟的矫正训练，重点关注：<br>• 头前伸 → YTWL训练 + 靠墙天使<br>• 圆肩 → 面拉 + 弹力带扩胸<br>• 骨盆前倾 → 髋屈肌拉伸 + 臀桥<br>• 脊柱侧弯 → Schröth呼吸训练</p></el-card>
      </el-col>
    </el-row>

    <!-- 编辑弹窗 -->
    <el-dialog :title="editForm.id?'编辑伤病档案':'新增伤病档案'" :visible.sync="dialogVisible" width="520px">
      <el-form label-width="100px" size="small">
        <el-form-item label="伤病类型"><el-select v-model="editForm.injuryType" style="width:100%" placeholder="请选择"><el-option v-for="d in dict.type.fitness_injury_type" :key="d.value" :label="d.label" :value="d.value"/></el-select></el-form-item>
        <el-form-item label="伤病名称"><el-input v-model="editForm.injuryName" placeholder="如：右膝半月板损伤"/></el-form-item>
        <el-form-item label="严重程度"><el-radio-group v-model="editForm.severity"><el-radio label="mild">轻度</el-radio><el-radio label="moderate">中度</el-radio><el-radio label="severe">重度</el-radio></el-radio-group></el-form-item>
        <el-form-item label="受伤部位"><el-input v-model="editForm.injuredBodyPart" placeholder="如：右膝关节"/></el-form-item>
        <el-form-item label="不良体态"><el-select v-model="editForm.postureIssue" style="width:100%" placeholder="请选择"><el-option v-for="d in dict.type.fitness_posture_type" :key="d.value" :label="d.label" :value="d.value"/></el-select></el-form-item>
        <el-form-item label="医嘱建议"><el-input v-model="editForm.doctorAdvice" type="textarea" :rows="2"/></el-form-item>
        <el-form-item label="当前有效"><el-switch v-model="editForm.isActive" active-value="1" inactive-value="0"/></el-form-item>
      </el-form>
      <span slot="footer"><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="saveProfile">保存</el-button></span>
    </el-dialog>
  </div>
</template>

<script>
import { getInjuryList,saveInjury,getInjuryRules,generateSafePlan } from '@/api/fitness/v4'
export default {
  name:'InjuryIndex',dicts:['fitness_injury_type','fitness_posture_type'],
  data(){return{loading:false,profiles:[],rules:[],safePlan:null,planLoading:false,dialogVisible:false,editForm:{injuryType:'',severity:'mild',isActive:'1',postureIssue:''}}},
  created(){this.loadAll()},
  methods:{
    async loadAll(){
      this.loading=true
      try{let r=await getInjuryList();this.profiles=r.rows||r.data||[]}catch(e){}
      try{let r2=await getInjuryRules('knee,shoulder,back,neck,wrist');this.rules=r2.rows||r2.data||[]}catch(e){}
      this.loading=false
    },
    editProfile(row){this.editForm={...row,isActive:row.isActive||'1',severity:row.severity||'mild'};this.dialogVisible=true},
    async saveProfile(){await saveInjury(this.editForm);this.dialogVisible=false;this.loadAll();this.$message.success('保存成功')},
    async generatePlan(){this.planLoading=true;try{let r=await generateSafePlan();this.safePlan=r.data||r;this.$message.success('方案已生成')}catch(e){this.$message.error('生成失败，请先填写伤病档案')};this.planLoading=false},
    formatMsg(t){if(!t)return'';return String(t).replace(/\n/g,'<br>')}
  }
}
</script>

<style scoped>
.rule-item{padding:10px;border-left:3px solid #f56c6c;margin-bottom:10px;background:#fef0f0;border-radius:4px}
.rule-header{margin-bottom:4px}.rule-reason{font-size:12px;color:#999;margin:4px 0}.rule-alt{font-size:12px;color:#67c23a}
.safe-ex-list h4,.safe-ex-list h4{margin:0 0 8px;color:#333}
</style>
