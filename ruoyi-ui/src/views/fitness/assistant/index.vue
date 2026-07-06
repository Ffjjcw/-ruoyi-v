<template>
  <div class="app-container assistant-page">
    <el-row :gutter="20">
      <!-- 左侧：快捷提问 + 欢迎区 -->
      <el-col :span="7">
        <div class="assistant-sidebar">
          <div class="assistant-intro">
            <div class="intro-avatar">🏋️</div>
            <h3>铁哥助教</h3>
            <p>DeepSeek V4 驱动 | 15年IFBB Pro经验</p>
            <el-divider />
            <p class="intro-desc">不懂就问，铁哥在线解答：增肌减脂、动作纠正、饮食安排、训练计划，像老大哥一样带你入门！</p>
          </div>
          <el-card shadow="hover" class="quick-card">
            <div slot="header"><i class="el-icon-menu"></i> 新手常见问题</div>
            <div v-for="q in quickQuestions" :key="q.content" class="quick-item" @click="sendQuick(q.content)">
              <span class="quick-label">{{ q.label }}</span>
              <p class="quick-text">{{ q.content }}</p>
            </div>
          </el-card>
        </div>
      </el-col>

      <!-- 右侧：聊天区 -->
      <el-col :span="17">
        <el-card shadow="hover" class="chat-card" :body-style="{padding:'0'}">
          <div slot="header" class="chat-header">
            <i class="el-icon-s-comment"></i> 智能健身助手
            <el-tag size="mini" type="success" style="margin-left:8px">DeepSeek V4</el-tag>
            <el-button size="mini" type="text" style="float:right" @click="clearChat">清空会话</el-button>
          </div>

          <!-- 消息列表 -->
          <div class="chat-messages" ref="chatBox">
            <div v-if="messages.length === 0" class="chat-welcome">
              <div class="welcome-emoji">💪</div>
              <h3>欢迎使用智能健身助手！</h3>
              <p>我是由 DeepSeek V4 驱动的 AI 教练，可以帮你：</p>
              <div class="welcome-features">
                <span>📋 规划训练计划</span><span>🍗 调整饮食方案</span>
                <span>✅ 纠正训练动作</span><span>📈 解答健身疑惑</span>
              </div>
              <p style="color:#999;font-size:12px;margin-top:10px">左侧选择问题，或直接输入框提问</p>
            </div>
            <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role === 'user' ? 'msg-user' : 'msg-ai']">
              <div class="msg-avatar">{{ msg.role === 'user' ? '👤' : '🏋️' }}</div>
              <div class="msg-bubble">
                <div class="msg-text" v-html="formatMsg(msg.content)"></div>
                <div class="msg-time">{{ msg.time }}</div>
              </div>
            </div>
            <div v-if="loading" class="msg-row msg-ai">
              <div class="msg-avatar">🏋️</div>
              <div class="msg-bubble"><div class="typing-dots"><span></span><span></span><span></span></div></div>
            </div>
          </div>

          <!-- 输入框 -->
          <div class="chat-input-box">
            <el-input
              v-model="inputText"
              type="textarea"
              :rows="2"
              placeholder="输入你的健身问题，例如：新手怎么安排一周训练..."
              resize="none"
              @keydown.native.enter.exact.prevent="sendMsg"
            />
            <el-button type="primary" icon="el-icon-s-promotion" :loading="loading" :disabled="!inputText.trim()" @click="sendMsg">发送</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { chatAssistant, getQuickQuestions } from '@/api/fitness/assistant'

export default {
  name:'FitnessAssistant',
  data(){return{
    inputText:'',loading:false,
    messages:[],
    quickQuestions:[]
  }},
  created(){ this.loadQuickQuestions() },
  methods:{
    async loadQuickQuestions(){
      try{let r=await getQuickQuestions();this.quickQuestions=r.data||[]}catch(e){}
    },
    sendQuick(content){ this.inputText=content; this.sendMsg() },
    async sendMsg(){
      let text=this.inputText.trim(); if(!text||this.loading)return
      this.messages.push({role:'user',content:text,time:this.now()});this.inputText='';this.loading=true
      this.$nextTick(()=>this.scrollBottom())
      try{
        let msgs=this.messages.slice(-10).map(m=>({role:m.role,content:m.content}))
        let r=await chatAssistant(msgs)
        this.messages.push({role:'assistant',content:r.data||r.msg||r,time:this.now()})
      }catch(e){ this.messages.push({role:'assistant',content:'抱歉，AI服务暂时不可用，请稍后重试。',time:this.now()}) }
      this.loading=false
      this.$nextTick(()=>this.scrollBottom())
    },
    clearChat(){ this.$confirm('清空全部对话?').then(()=>this.messages=[]).catch(()=>{}) },
    scrollBottom(){ let el=this.$refs.chatBox; if(el) el.scrollTop=el.scrollHeight },
    now(){ return new Date().toLocaleTimeString('zh-CN',{hour:'2-digit',minute:'2-digit'}) },
    formatMsg(text){
      if(!text)return''
      return text.replace(/\n/g,'<br>').replace(/\*\*(.*?)\*\*/g,'<b>$1</b>')
    }
  }
}
</script>

<style scoped>
.assistant-page{height:calc(100vh - 130px);min-height:600px}
.assistant-sidebar{height:100%;display:flex;flex-direction:column;gap:15px}
.assistant-intro{text-align:center;background:#fff;border-radius:12px;padding:24px 20px;box-shadow:0 2px 12px rgba(0,0,0,.08)}
.intro-avatar{font-size:56px;margin-bottom:8px}
.assistant-intro h3{font-size:20px;color:#303133;margin:0 0 4px}
.assistant-intro>p{color:#999;font-size:13px;margin:0}
.intro-desc{color:#666;font-size:13px;line-height:1.8}
.quick-card{flex:1;overflow-y:auto;border-radius:12px}
.quick-item{padding:10px 12px;border-bottom:1px solid #f0f0f0;cursor:pointer;transition:background .2s}
.quick-item:hover{background:#f5f5ff}
.quick-label{font-size:12px;color:#667eea;font-weight:600}
.quick-text{font-size:12px;color:#666;margin:4px 0 0;line-height:1.5}
.chat-card{height:100%;display:flex;flex-direction:column;border-radius:12px}
.chat-header{font-size:16px;font-weight:600}
.chat-messages{flex:1;overflow-y:auto;padding:20px;background:#f8f9fb}
.chat-welcome{text-align:center;padding:60px 40px}
.welcome-emoji{font-size:48px;margin-bottom:16px}
.chat-welcome h3{color:#333;margin:0 0 10px}
.chat-welcome>p{color:#666;font-size:14px}
.welcome-features{display:flex;flex-wrap:wrap;justify-content:center;gap:10px;margin-top:12px}
.welcome-features span{background:#fff;padding:6px 14px;border-radius:20px;font-size:13px;color:#555}
.msg-row{display:flex;gap:10px;margin-bottom:18px}
.msg-user{flex-direction:row-reverse}
.msg-avatar{width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:20px;flex-shrink:0}
.msg-bubble{max-width:75%;padding:12px 16px;border-radius:14px;font-size:14px;line-height:1.7}
.msg-user .msg-bubble{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;border-bottom-right-radius:4px}
.msg-ai .msg-bubble{background:#fff;color:#333;border-bottom-left-radius:4px;box-shadow:0 1px 4px rgba(0,0,0,.06)}
.msg-time{font-size:11px;color:#999;margin-top:6px}.msg-user .msg-time{color:rgba(255,255,255,.7)}
.chat-input-box{display:flex;gap:10px;padding:15px 20px;border-top:1px solid #eee;background:#fff}
.chat-input-box>.el-textarea{flex:1}
.typing-dots{display:flex;gap:4px;padding:8px 0}
.typing-dots span{width:8px;height:8px;border-radius:50%;background:#bbb;animation:typing 1.4s infinite}
.typing-dots span:nth-child(2){animation-delay:.2s}.typing-dots span:nth-child(3){animation-delay:.4s}
@keyframes typing{0%,60%,100%{opacity:.3}30%{opacity:1}}
</style>
