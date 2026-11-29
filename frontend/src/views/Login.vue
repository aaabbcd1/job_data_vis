<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名与密码')
    return
  }
  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    router.replace(String(route.query.redirect || '/'))
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <h1>职数洞察</h1>
      <p class="sub">管理员登录后可触发采集、管理职位与查看质量看板</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="admin" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password autocomplete="current-password" @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" :loading="loading" style="width: 100%" @click="submit">登录</el-button>
      </el-form>
      <p class="hint">演示账号：admin / Abc12345（首次登录后请修改）</p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: calc(100vh - 64px);
  display: grid;
  place-items: center;
  background: radial-gradient(circle at 20% 20%, #dce7f5, #f4f6fa 60%);
}
.login-card {
  width: 360px;
  background: #fff;
  padding: 28px;
  border-radius: 16px;
  box-shadow: 0 12px 32px rgba(31, 63, 107, 0.12);
}
h1 {
  margin: 0 0 6px;
  font-size: 22px;
  color: var(--color-primary);
}
.sub {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin: 0 0 20px;
  line-height: 1.6;
}
.hint {
  margin: 16px 0 0;
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
