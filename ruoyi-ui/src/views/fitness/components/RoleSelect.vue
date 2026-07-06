<template>
  <el-dialog
    title="选择您的健身身份"
    :visible.sync="visible"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
    width="500px"
    center
    class="role-select-dialog"
  >
    <div class="role-select-body">
      <p class="role-tip">请选择您在本系统的角色，以便为您提供个性化服务</p>
      <el-row :gutter="20">
        <el-col :span="12">
          <div
            class="role-card"
            :class="{ active: selectedRole === 'student' }"
            @click="selectedRole = 'student'"
          >
            <div class="role-icon student-icon">
              <i class="el-icon-user-solid"></i>
            </div>
            <h3>学员</h3>
            <p>管理个人健身数据</p>
            <p>获取AI分析报告</p>
            <p>获得个性化推荐</p>
          </div>
        </el-col>
        <el-col :span="12">
          <div
            class="role-card"
            :class="{ active: selectedRole === 'coach' }"
            @click="selectedRole = 'coach'"
          >
            <div class="role-icon coach-icon">
              <i class="el-icon-s-custom"></i>
            </div>
            <h3>教练</h3>
            <p>管理学员数据</p>
            <p>审核AI分析报告</p>
            <p>优化推荐方案</p>
          </div>
        </el-col>
      </el-row>
    </div>
    <span slot="footer" class="dialog-footer">
      <el-button type="primary" :disabled="!selectedRole" :loading="loading" @click="confirmRole">
        {{ loading ? '提交中...' : '确认选择' }}
      </el-button>
    </span>
  </el-dialog>
</template>

<script>
import { selectRole, getCurrentRole } from '@/api/fitness/role'

export default {
  name: 'FitnessRoleSelect',
  data() {
    return {
      visible: false,
      selectedRole: '',
      loading: false,
      roleChecked: false
    }
  },
  methods: {
    /** 检查是否需要弹窗 */
    async checkRole() {
      if (this.roleChecked) return
      try {
        const res = await getCurrentRole()
        if (res.data && !res.data.isSet) {
          this.visible = true
        } else {
          this.$emit('role-ready', res.data)
        }
      } catch (e) {
        this.visible = true
      }
      this.roleChecked = true
    },
    /** 确认角色选择 */
    async confirmRole() {
      if (!this.selectedRole) {
        this.$message.warning('请选择一个角色')
        return
      }
      this.loading = true
      try {
        const res = await selectRole(this.selectedRole)
        this.visible = false
        const roleName = this.selectedRole === 'student' ? '学员' : '教练'
        this.$message.success(`已选择「${roleName}」身份，即将跳转...`)
        this.$emit('role-ready', res.data)
        // 重新加载页面以刷新菜单
        setTimeout(() => {
          window.location.reload()
        }, 800)
      } catch (e) {
        this.$message.error('角色设置失败，请重试')
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.role-select-dialog >>> .el-dialog__header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}
.role-select-dialog >>> .el-dialog__title {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
}
.role-tip {
  text-align: center;
  color: #666;
  margin-bottom: 25px;
  font-size: 14px;
}
.role-card {
  border: 2px solid #e8e8e8;
  border-radius: 12px;
  padding: 25px 15px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
}
.role-card:hover {
  border-color: #667eea;
  transform: translateY(-3px);
  box-shadow: 0 8px 25px rgba(102, 126, 234, 0.2);
}
.role-card.active {
  border-color: #667eea;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.05), rgba(118, 75, 162, 0.05));
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);
}
.role-icon {
  width: 70px;
  height: 70px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 15px;
  font-size: 32px;
}
.student-icon {
  background: linear-gradient(135deg, #43e97b, #38f9d7);
  color: #fff;
}
.coach-icon {
  background: linear-gradient(135deg, #fa709a, #fee140);
  color: #fff;
}
.role-card h3 {
  margin: 0 0 10px;
  font-size: 18px;
  color: #333;
}
.role-card p {
  margin: 4px 0;
  font-size: 12px;
  color: #999;
}
</style>
