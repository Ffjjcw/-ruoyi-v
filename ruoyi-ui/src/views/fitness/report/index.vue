<template>
  <div class="app-container">
    <el-row :gutter="16">
      <el-col :span="16">
        <el-card shadow="hover" v-loading="loading">
          <div slot="header"><i class="el-icon-document"></i> AI综合分析报告
            <el-button size="small" type="primary" style="float:right" @click="generateReport" :loading="loading">🤖 生成新报告</el-button>
          </div>
          <!-- 鼓励卡片（<7天） -->
          <div v-if="report.type==='encourage'" class="encourage-card">
            <div class="enc-emoji">💪</div>
            <h2>{{ report.title }}</h2>
            <el-progress :percentage="Math.round((report.days/7)*100)" :color="'#67c23a'" :stroke-width="20" style="margin:20px 0"/>
            <p style="white-space:pre-wrap;line-height:1.8;color:#666">{{ report.body }}</p>
            <p style="color:#667eea;font-weight:600">再坚持 {{ report.nextCheckDays }} 天即可获得第一份专业分析！</p>
          </div>
          <!-- 正常报告 -->
          <div v-else-if="report" class="report-content">
            <p style="white-space:pre-wrap;line-height:1.8;color:#333;font-size:15px" v-html="formatMsg(report)"></p>
          </div>
          <el-empty v-else description="点击「生成新报告」获取AI综合分析" :image-size="80"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <!-- 我的数据一览 -->
        <el-card shadow="hover" style="margin-bottom:16px">
          <div slot="header"><i class="el-icon-data-line"></i> 综合数据看板</div>
          <el-descriptions :column="2" size="small" border>
            <el-descriptions-item label="训练天数">{{ stats.trainDays||0 }}天</el-descriptions-item>
            <el-descriptions-item label="总训练量">{{ formatKg(stats.totalVolume||0) }}</el-descriptions-item>
            <el-descriptions-item label="连签天数">{{ stats.streakDays||0 }}天</el-descriptions-item>
            <el-descriptions-item label="总积分">{{ stats.totalPoints||0 }}</el-descriptions-item>
            <el-descriptions-item label="体重">{{ stats.latestWeight||'-' }}kg</el-descriptions-item>
            <el-descriptions-item label="训练年资">{{ stats.trainingAge||'新人' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
        <!-- 一键分享 -->
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-share"></i> 一键分享</div>
          <el-button type="success" @click="shareRecord('training')" icon="el-icon-share" style="width:100%;margin-bottom:8px">分享训练数据</el-button>
          <div v-if="shareResult" class="share-box">
            <p style="color:#666;font-size:12px;margin-bottom:6px">复制以下内容分享给好友：</p>
            <div class="share-text">{{ shareResult.copyText||shareResult.summary }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import request from '@/utils/request'
export default {
  name:'ReportIndex', data(){return{loading:false,report:null,stats:{},shareResult:null}},
  mounted(){this.loadStats()},
  methods:{
    async loadStats(){
      try{let r=await request({url:'/fitness/board/summary',method:'get'});this.stats=r.data||{};this.stats.trainingAge=this.stats.totalTrainingDays>180?'资深(6月+)':this.stats.totalTrainingDays>30?'入门(1月+)':'新手'}catch(e){}
      try{let r2=await request({url:'/fitness/report/list',method:'get'});let list=r2.data||[];if(list.length)this.report=list[0]}catch(e){}
    },
    async generateReport(){this.loading=true;try{let r=await request({url:'/fitness/report/generate',method:'post'});this.report=r.data||r;this.loadStats()}catch(e){this.$message.error('生成失败')};this.loading=false},
    async shareRecord(type){try{let r=await request({url:'/fitness/social/share',method:'post',data:{shareType:type}});this.shareResult=r.data||r;this.$message.success('已生成分享内容')}catch(e){this.$message.error('分享失败')}},
    formatMsg(t){if(!t||typeof t==='object')return JSON.stringify(t);return String(t).replace(/\n/g,'<br>')},
    formatKg(v){return v>1000?(v/1000).toFixed(1)+'吨':v+'kg'}
  }
}
</script>
<style scoped>
.encourage-card{text-align:center;padding:20px}.enc-emoji{font-size:64px;margin-bottom:10px}
.report-content{line-height:1.8}.share-box{background:#f0f9ff;border-radius:8px;padding:12px;margin-top:8px}
.share-text{background:#fff;border:1px solid #d9ecff;border-radius:6px;padding:10px;font-size:13px;line-height:1.6;word-break:break-all}
</style>
