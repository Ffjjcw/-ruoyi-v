<template>
  <div class="app-container">
    <el-row :gutter="16">
      <!-- 搜索加好友 -->
      <el-col :span="8">
        <el-card shadow="hover" style="margin-bottom:16px">
          <div slot="header"><i class="el-icon-user"></i> 添加好友</div>
          <el-input v-model="searchKey" placeholder="搜索昵称或账号..." prefix-icon="el-icon-search" size="small" @keyup.enter.native="searchUsers"/>
          <div v-if="searchResults.length" style="margin-top:10px">
            <div v-for="u in searchResults" :key="u.userId" class="user-item" @click="addFriend(u)">
              <span>{{ u.nickName }} <span style="color:#999;font-size:11px">@{{ u.userName }}</span></span>
              <el-button size="mini" type="primary">添加</el-button>
            </div>
          </div>
        </el-card>
        <!-- 好友列表 -->
        <el-card shadow="hover">
          <div slot="header"><i class="el-icon-user-solid"></i> 我的好友({{friends.length}})</div>
          <div v-for="f in friends" :key="f.friendUserId" class="friend-item" @click="doPK(f.friendUserId)" :class="{active:pkFriendId===f.friendUserId}">
            <span class="f-avatar">🏋️</span>
            <div class="f-info"><strong>{{ f.nickName }}</strong><span class="f-role" v-if="f.fitnessRole">{{ f.fitnessRole==='coach'?'教练':'学员' }}</span></div>
            <el-button size="mini" type="warning">PK</el-button>
          </div>
          <el-empty v-if="!friends.length" description="搜索好友一起PK吧" :image-size="50"/>
        </el-card>
      </el-col>

      <!-- PK面板 -->
      <el-col :span="16">
        <el-card shadow="hover" v-if="pkData">
          <div slot="header"><i class="el-icon-s-data"></i> PK对比</div>
          <el-row :gutter="20">
            <el-col :span="11" class="pk-side pk-me">
              <h3 class="pk-name">🏆 {{ pkData.me.nickName||'我' }}</h3>
              <div class="pk-stat"><span class="pk-val">{{ pkData.me.totalTrainDays||0 }}</span><span class="pk-label">训练天数</span></div>
              <div class="pk-stat"><span class="pk-val">{{ formatKg(pkData.me.totalVolume||0) }}</span><span class="pk-label">总训练量</span></div>
              <div class="pk-stat"><span class="pk-val">{{ pkData.me.totalPoints||0 }}</span><span class="pk-label">积分</span></div>
              <div class="pk-stat"><span class="pk-val">{{ pkData.me.streakDays||0 }}天</span><span class="pk-label">连签</span></div>
            </el-col>
            <el-col :span="2" class="pk-vs"><div class="vs-circle">VS</div></el-col>
            <el-col :span="11" class="pk-side pk-friend">
              <h3 class="pk-name">🥈 {{ pkData.friend.nickName||'好友' }}</h3>
              <div class="pk-stat"><span class="pk-val">{{ pkData.friend.totalTrainDays||0 }}</span><span class="pk-label">训练天数</span></div>
              <div class="pk-stat"><span class="pk-val">{{ formatKg(pkData.friend.totalVolume||0) }}</span><span class="pk-label">总训练量</span></div>
              <div class="pk-stat"><span class="pk-val">{{ pkData.friend.totalPoints||0 }}</span><span class="pk-label">积分</span></div>
              <div class="pk-stat"><span class="pk-val">{{ pkData.friend.streakDays||0 }}天</span><span class="pk-label">连签</span></div>
            </el-col>
          </el-row>
          <div class="pk-comment" v-if="pkData.aiCompare">
            <p>🤖 {{ pkData.aiCompare }}</p>
          </div>
        </el-card>
        <el-empty v-else description="选择一个好友开始PK" :image-size="100"/>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import request from '@/utils/request'
export default {
  name:'SocialIndex', data(){return{searchKey:'',searchResults:[],friends:[],pkFriendId:null,pkData:null}},
  mounted(){this.loadFriends()},
  methods:{
    async loadFriends(){try{let r=await request({url:'/fitness/social/friends'});this.friends=r.data||[]}catch(e){}},
    async searchUsers(){if(!this.searchKey)return;try{let r=await request({url:'/fitness/social/search?keyword='+this.searchKey});this.searchResults=r.data||[]}catch(e){}},
    async addFriend(u){try{await request({url:'/fitness/social/friends',method:'post',data:{friendUserId:u.userId}});this.$message.success('已添加');this.loadFriends();this.searchResults=[]}catch(e){}},
    async doPK(fid){this.pkFriendId=fid;try{let r=await request({url:'/fitness/social/pk?friendId='+fid});this.pkData=r.data||r}catch(e){this.$message.error('PK数据加载失败')}},
    formatKg(v){return v>1000?(v/1000).toFixed(1)+'吨':v+'kg'}
  }
}
</script>
<style scoped>
.user-item,.friend-item{display:flex;align-items:center;justify-content:space-between;padding:8px;border-bottom:1px solid #f5f5f5;cursor:pointer}.friend-item:hover,.friend-item.active{background:#f5f5ff}
.f-avatar{font-size:24px;margin-right:8px}.f-info{flex:1}.f-role{font-size:11px;color:#999;margin-left:6px}
.pk-side{text-align:center;padding:16px;border-radius:10px}.pk-me{background:linear-gradient(135deg,#667eea15,#764ba215)}.pk-friend{background:linear-gradient(135deg,#f093fb15,#f5576c15)}
.pk-name{font-size:20px;margin:0 0 12px}.pk-stat{margin:8px 0}.pk-val{font-size:28px;font-weight:700;display:block;color:#333}
.pk-label{font-size:12px;color:#999}.pk-vs{display:flex;align-items:center;justify-content:center}.vs-circle{width:48px;height:48px;border-radius:50%;background:linear-gradient(135deg,#f093fb,#f5576c);color:#fff;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:14px}
.pk-comment{background:#fffbe6;border-radius:8px;padding:12px;margin-top:16px;text-align:center;color:#666;font-size:14px}
</style>
