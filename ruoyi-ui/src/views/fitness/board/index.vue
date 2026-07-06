<template>
  <div class="app-container board-page">
    <!-- 总览卡片 -->
    <el-row :gutter="16" class="overview-row">
      <el-col :span="4" v-for="card in overviewCards" :key="card.label">
        <div class="ov-card" :style="{background:card.bg}"><div class="ov-icon">{{card.icon}}</div><div class="ov-val">{{card.val}}</div><div class="ov-label">{{card.label}}</div></div>
      </el-col>
    </el-row>

    <!-- 图表区 + 积分排名 -->
    <el-row :gutter="16">
      <el-col :span="15">
        <el-card shadow="hover"><div slot="header"><i class="el-icon-data-line"></i> 体重 & 力量趋势（近30天）</div>
          <div ref="trendChart" style="height:320px"></div>
        </el-card>
        <el-card shadow="hover" style="margin-top:16px"><div slot="header"><i class="el-icon-pie-chart"></i> 训练肌群分布</div>
          <div ref="muscleChart" style="height:260px"></div>
        </el-card>
      </el-col>
      <el-col :span="9">
        <el-card shadow="hover" style="margin-bottom:16px"><div slot="header"><i class="el-icon-trophy"></i> 积分排名 TOP10</div>
          <div v-for="(r,i) in rankings" :key="r.userId" class="rank-item">
            <span class="rank-num" :class="'rank-'+Math.min(i+1,3)">{{i+1}}</span>
            <span class="rank-name">{{r.nickName||r.userName}}</span>
            <span class="rank-pts">{{r.totalPoints}}分</span>
          </div>
        </el-card>
        <el-card shadow="hover"><div slot="header"><i class="el-icon-medal"></i> 积分记录</div>
          <div v-for="p in pointsLog" :key="p.id" class="point-item">
            <span class="pt-desc">{{p.description}}</span>
            <span class="pt-val" :class="p.points>0?'positive':'negative'">{{p.points>0?'+':''}}{{p.points}}</span>
            <span class="pt-time">{{p.createTime}}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 月度报告 -->
    <el-card shadow="hover" style="margin-top:16px">
      <div slot="header"><i class="el-icon-document"></i> 月度健身总结 <el-date-picker v-model="reportMonth" type="month" value-format="yyyy-MM" size="small" @change="loadMonthlyReport" style="margin-left:12px;width:160px"/></div>
      <div v-if="monthlyReport" v-loading="reportLoading" class="monthly-report">
        <h3>📊 {{reportMonth}} 训练总结</h3>
        <p v-html="formatMsg(monthlyReport)"></p>
      </div>
      <el-empty v-else description="选择月份查看总结" :image-size="80"/>
    </el-card>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import { getBoardSummary,getBoardCharts,getRankings,getPoints,getMonthlyReport } from '@/api/fitness/board'

export default {
  name:'FitnessBoard',
  data(){return{
    overviewCards:[],rankings:[],pointsLog:[],reportMonth:'',reportLoading:false,monthlyReport:'',
    trendChart:null,muscleChart:null
  }},
  mounted(){this.loadAll()},
  methods:{
    async loadAll(){
      try{let r=await getBoardSummary();let d=r.data||{};
        this.overviewCards=[
          {label:'训练天数',val:d.totalTrainingDays||0,icon:'📅',bg:'linear-gradient(135deg,#667eea,#764ba2)'},
          {label:'总积分',val:d.totalPoints||0,icon:'⭐',bg:'linear-gradient(135deg,#f093fb,#f5576c)'},
          {label:'勋章数',val:d.totalAchievements||0,icon:'🏅',bg:'linear-gradient(135deg,#fa709a,#fee140)'},
          {label:'体重变化',val:(d.weightChange||'0')+'kg',icon:'⚖️',bg:'linear-gradient(135deg,#43e97b,#38f9d7)'},
          {label:'总卡路里',val:((d.totalCalories||0)/1000).toFixed(1)+'K',icon:'🔥',bg:'linear-gradient(135deg,#4facfe,#00f2fe)'},
          {label:'连签天数',val:d.streakDays||0,icon:'📆',bg:'linear-gradient(135deg,#a18cd1,#fbc2eb)'}
        ]
      }catch(e){}
      // 图表
      try{let r2=await getBoardCharts();let cd=r2.data||{};this.$nextTick(()=>{this.initTrendChart(cd);this.initMuscleChart(cd)})}catch(e){}
      // 排名
      try{let r3=await getRankings();this.rankings=r3.data||[]}catch(e){}
      // 积分
      try{let r4=await getPoints({pageNum:1,pageSize:15});this.pointsLog=r4.rows||[]}catch(e){}
    },
    initTrendChart(data){
      if(this.trendChart) this.trendChart.dispose()
      let dom=this.$refs.trendChart; if(!dom)return
      this.trendChart=echarts.init(dom)
      let dates=(data.weightDates||[]).map(d=>d.date)
      let sDates=(data.strengthDates||[]).map(d=>d.date)
      this.trendChart.setOption({
        tooltip:{trigger:'axis'},legend:{data:['体重(kg)','1RM趋势(kg)']},
        xAxis:{type:'category',data:dates},yAxis:[{type:'value',name:'体重(kg)'},{type:'value',name:'1RM(kg)'}],
        series:[
          {name:'体重(kg)',type:'line',data:(data.weightDates||[]).map(d=>d.weight),smooth:true,itemStyle:{color:'#667eea'}},
          {name:'1RM趋势(kg)',type:'line',yAxisIndex:1,data:(data.strengthDates||[]).map(d=>d.maxRm),smooth:true,itemStyle:{color:'#f5576c'}}
        ]
      })
    },
    initMuscleChart(data){
      if(this.muscleChart) this.muscleChart.dispose()
      let dom=this.$refs.muscleChart; if(!dom)return
      this.muscleChart=echarts.init(dom)
      let md=data.muscleDist||[]
      this.muscleChart.setOption({
        tooltip:{trigger:'item'},series:[{type:'pie',radius:['40%','70%'],data:md.map(m=>({name:m.category,value:m.volume})),itemStyle:{borderRadius:6},label:{formatter:'{b}\n{d}%'}}]
      })
    },
    async loadMonthlyReport(m){
      if(!m)return; this.reportLoading=true
      try{let r=await getMonthlyReport(m);this.monthlyReport=r.data||r.msg||JSON.stringify(r.data)}catch(e){}
      this.reportLoading=false
    },
    formatMsg(t){if(!t)return'';return String(t).replace(/\n/g,'<br>')}
  },
  beforeDestroy(){if(this.trendChart)this.trendChart.dispose();if(this.muscleChart)this.muscleChart.dispose()}
}
</script>

<style scoped>
.overview-row{margin-bottom:16px}
.ov-card{border-radius:10px;padding:16px;color:#fff;text-align:center}
.ov-icon{font-size:28px;margin-bottom:4px}
.ov-val{font-size:24px;font-weight:700}
.ov-label{font-size:12px;opacity:.85;margin-top:4px}
.rank-item{display:flex;align-items:center;padding:8px 0;border-bottom:1px solid #f5f5f5}
.rank-num{width:24px;height:24px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:700;background:#f0f0f0;color:#999}
.rank-1{background:#ffd700;color:#fff}.rank-2{background:#c0c0c0;color:#fff}.rank-3{background:#cd7f32;color:#fff}
.rank-name{flex:1;margin-left:10px}
.rank-pts{color:#667eea;font-weight:600}
.point-item{display:flex;align-items:center;padding:7px 0;border-bottom:1px solid #fafafa}
.pt-desc{flex:1;font-size:13px}
.pt-val{font-weight:600;margin:0 10px}.positive{color:#67c23a}.negative{color:#f56c6c}
.pt-time{font-size:11px;color:#999}
.monthly-report h3{color:#333;margin:0 0 12px}
.monthly-report p{line-height:1.8}
</style>
