<template>
  <div class="risk-alerts-bar" v-if="alerts.length">
    <div v-for="a in alerts" :key="a.id" :class="['risk-alert', 'risk-'+a.severity]" @click="dismiss(a)">
      <i :class="a.severity==='danger'?'el-icon-warning':a.severity==='warning'?'el-icon-warning-outline':'el-icon-info'"></i>
      <span class="risk-title">{{ a.alertTitle }}</span>
      <el-button type="text" size="mini" class="risk-close">✕</el-button>
    </div>
  </div>
</template>

<script>
import { getRiskAlerts, readAlert } from '@/api/fitness/v4'

export default {
  name:'RiskAlerts',
  data(){return{alerts:[]}},
  mounted(){this.loadAlerts()},
  methods:{
    async loadAlerts(){try{let r=await getRiskAlerts();this.alerts=(r.rows||r.data||[]).filter(a=>a.isRead==='0'||a.isDismissed==='0')}catch(e){}},
    async dismiss(a){
      try{await readAlert(a.id)}catch(e){}
      a._dismissed=true;this.alerts=this.alerts.filter(x=>!x._dismissed)
    }
  }
}
</script>

<style scoped>
.risk-alerts-bar{margin-bottom:16px}.risk-alert{display:flex;align-items:center;gap:8px;padding:10px 14px;border-radius:8px;margin-bottom:6px;cursor:pointer;color:#fff;font-size:13px}
.risk-danger{background:linear-gradient(135deg,#f56c6c,#e4393c)}.risk-warning{background:linear-gradient(135deg,#e6a23c,#f39c12)}.risk-info{background:linear-gradient(135deg,#409eff,#66b1ff)}
.risk-title{flex:1}.risk-close{color:#fff!important}
</style>
