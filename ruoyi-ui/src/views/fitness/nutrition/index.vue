<template>
  <div class="app-container">
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="hover" style="margin-bottom:16px">
          <div slot="header"><i class="el-icon-edit-outline"></i> 记录饮食</div>
          <el-form :model="form" label-width="80px" size="small">
            <el-form-item label="日期"><el-date-picker v-model="form.recordDate" type="date" value-format="yyyy-MM-dd" style="width:100%"/></el-form-item>
            <el-form-item label="餐次"><el-select v-model="form.mealType" style="width:100%"><el-option label="早餐" value="breakfast"/><el-option label="午餐" value="lunch"/><el-option label="晚餐" value="dinner"/><el-option label="加餐" value="snack"/></el-select></el-form-item>
            <el-form-item label="食物">
              <el-input v-model="form.foodName" placeholder="如：鸡胸肉" style="width:calc(100% - 90px)"/>
              <el-button type="success" size="small" @click="autoCalc" :loading="calcLoading" style="margin-left:6px;width:80px">自动计算</el-button>
            </el-form-item>
            <el-form-item label="份量(g)"><el-input-number v-model="form.portionG" :min="1" :max="2000" controls-position="right"/></el-form-item>
            <el-form-item v-if="calcResult" class="calc-result-box">
              <div class="auto-result">
                <el-tag size="mini" type="info">{{calcResult.source||'计算结果'}}</el-tag>
                <span class="auto-meta" v-if="calcResult.matchedFood">匹配：{{calcResult.matchedFood}}</span>
                <el-row :gutter="8" style="margin-top:6px">
                  <el-col :span="6"><span class="nut-num">{{calcResult.calories}}</span><span class="nut-unit">kcal</span></el-col>
                  <el-col :span="6"><span class="nut-num">{{calcResult.protein}}</span><span class="nut-unit">g蛋白</span></el-col>
                  <el-col :span="6"><span class="nut-num">{{calcResult.carbs}}</span><span class="nut-unit">g碳水</span></el-col>
                  <el-col :span="6"><span class="nut-num">{{calcResult.fat}}</span><span class="nut-unit">g脂肪</span></el-col>
                </el-row>
                <el-button type="primary" size="mini" style="margin-top:6px" @click="fillCalcResult">填入表单</el-button>
              </div>
            </el-form-item>
            <el-form-item label="热量(kcal)"><el-col :span="8"><el-input-number v-model="form.calories" :min="0" controls-position="right"/></el-col><el-col :span="8"><span style="line-height:32px;margin-left:8px">蛋白质(g)</span></el-col><el-col :span="8"><el-input-number v-model="form.protein" :min="0" :step="0.1" controls-position="right"/></el-col></el-form-item>
            <el-form-item label="碳水/脂肪"><el-col :span="12"><el-input-number v-model="form.carbs" :min="0" :step="0.1" controls-position="right"/></el-col><el-col :span="12"><el-input-number v-model="form.fat" :min="0" :step="0.1" controls-position="right"/></el-col></el-form-item>
            <el-button type="primary" @click="saveIntake" :loading="saving">保存</el-button>
          </el-form>
        </el-card>

        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-data-analysis"></i> 今日营养摘要</div>
          <div v-if="todaySummary" class="nutrition-summary">
            <el-row :gutter="12"><el-col :span="12"><div class="nut-card"><div class="nut-val">{{todaySummary.totalCalories||0}}</div><div class="nut-label">摄入(kcal)</div></div></el-col>
            <el-col :span="12"><div class="nut-card"><div class="nut-val" :class="(todaySummary.calorieGap||0)>0?'positive':'negative'">{{todaySummary.calorieGap>0?'+':''}}{{todaySummary.calorieGap||0}}</div><div class="nut-label">热量缺口</div></div></el-col></el-row>
            <div style="margin-top:12px">
              <span class="macro-label">蛋白质</span><el-progress :text-inside="true" :stroke-width="18" :percentage="getMacroPercent(todaySummary.totalProtein,todaySummary.proteinTarget||100)" :color="'#667eea'"/>
              <span class="macro-label">碳水</span><el-progress :text-inside="true" :stroke-width="18" :percentage="getMacroPercent(todaySummary.totalCarbs,300)" :color="'#f5576c'"/>
              <span class="macro-label">脂肪</span><el-progress :text-inside="true" :stroke-width="18" :percentage="getMacroPercent(todaySummary.totalFat,65)" :color="'#e6a23c'"/>
            </div>
          </div>
          <el-empty v-else description="今天还没有饮食记录" :image-size="60"/>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card shadow="hover" style="margin-bottom:16px">
          <div slot="header"><i class="el-icon-time"></i> 近7天营养趋势</div>
          <div ref="nutChart" style="height:280px"></div>
        </el-card>
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-cpu"></i> 营养联动分析</div>
          <div v-if="adjustAdvice" class="advice-box"><p style="white-space:pre-wrap;line-height:1.8;color:#666" v-html="formatMsg(adjustAdvice)"/></div>
          <el-empty v-else description="连续记录饮食后可获取AI营养调整建议" :image-size="60"><el-button size="small" type="primary" @click="checkNutrition">立即分析</el-button></el-empty>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import request from '@/utils/request'
import { saveIntake,getNutritionSummary,getNutritionWeekly,getNutritionAdjust } from '@/api/fitness/v4'

export default {
  name:'NutritionIndex',
  data(){return{
    form:{recordDate:new Date().toISOString().slice(0,10),mealType:'breakfast',foodName:'',portionG:100,calories:0,protein:0,carbs:0,fat:0},
    saving:false,calcLoading:false,calcResult:null,todaySummary:null,adjustAdvice:null,nutChart:null,weeklyData:[]
  }},
  mounted(){this.loadSummary()},
  methods:{
    async autoCalc(){
      if(!this.form.foodName.trim()){this.$message.warning('请先输入食物名称');return}
      this.calcLoading=true;this.calcResult=null
      try{
        let r=await request({url:'/fitness/nutrition/calculate',method:'post',data:{foodName:this.form.foodName,portionG:this.form.portionG}})
        this.calcResult=r.data||r;this.$message.success('营养计算完成')
      }catch(e){this.$message.error('计算失败，请手动输入')}
      this.calcLoading=false
    },
    fillCalcResult(){
      if(!this.calcResult)return
      this.form.calories=this.calcResult.calories||0
      this.form.protein=this.calcResult.protein||0
      this.form.carbs=this.calcResult.carbs||0
      this.form.fat=this.calcResult.fat||0
      this.calcResult=null
    },
    async loadSummary(){
      let today=new Date().toISOString().slice(0,10)
      try{let r=await getNutritionSummary(today);this.todaySummary=r.data||{}}catch(e){}
      try{let r=await getNutritionWeekly();this.weeklyData=r.data||[];this.$nextTick(()=>this.initChart())}catch(e){}
    },
    async saveIntake(){
      this.saving=true
      try{await saveIntake(this.form);this.$message.success('已记录');this.form={...this.form,foodName:'',portionG:100,calories:0,protein:0,carbs:0,fat:0};this.loadSummary()}catch(e){}
      this.saving=false
    },
    async checkNutrition(){try{let r=await getNutritionAdjust();this.adjustAdvice=r.data||r.msg||r}catch(e){};},
    getMacroPercent(val,target){if(!target||target<=0)return 0;return Math.min(100,Math.round(val/target*100))},
    initChart(){
      if(this.nutChart) this.nutChart.dispose()
      let dom=this.$refs.nutChart; if(!dom||!this.weeklyData.length)return
      this.nutChart=echarts.init(dom)
      let dates=this.weeklyData.map(d=>d.date)
      this.nutChart.setOption({
        tooltip:{trigger:'axis'},legend:{data:['热量(kcal)','蛋白质(g)']},
        xAxis:{type:'category',data:dates},yAxis:{type:'value'},
        series:[
          {name:'热量(kcal)',type:'bar',data:this.weeklyData.map(d=>d.totalCalories||0),itemStyle:{color:'#667eea',borderRadius:4}},
          {name:'蛋白质(g)',type:'line',data:this.weeklyData.map(d=>d.totalProtein||0),itemStyle:{color:'#67c23a'}}
        ]
      })
    },
    formatMsg(t){if(!t)return'';return String(t).replace(/\n/g,'<br>')}
  },
  beforeDestroy(){if(this.nutChart)this.nutChart.dispose()}
}
</script>

<style scoped>
.nut-card{background:#f8f9fb;border-radius:8px;padding:12px;text-align:center}
.nut-val{font-size:24px;font-weight:700}.positive{color:#67c23a}.negative{color:#f56c6c}
.nut-label{font-size:12px;color:#999;margin-top:4px}
.macro-label{font-size:12px;color:#666;display:block;margin:8px 0 4px}
.advice-box{background:#f0f9eb;border-radius:8px;padding:16px;border-left:3px solid #67c23a}
.calc-result-box>>>.el-form-item__content{margin-left:0!important}
.auto-result{background:#f0f9ff;border-radius:8px;padding:10px 14px;border:1px solid #d9ecff;width:100%}
.auto-meta{font-size:12px;color:#999;margin-left:8px}
.nut-num{font-size:16px;font-weight:700;color:#409eff}
.nut-unit{font-size:11px;color:#999;margin-left:2px}
</style>
