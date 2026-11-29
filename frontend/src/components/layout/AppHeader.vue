<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loggedIn = computed(() => userStore.isLoggedIn)

function logout() {
  userStore.logout()
  router.push('/')
}
</script>

<template>
  <header class="app-header">
    <div class="brand">
      <span class="logo-mark">职</span>
      <div>
        <div class="brand-title">职数洞察</div>
        <div class="brand-sub">招聘信息数据可视化平台</div>
      </div>
    </div>
    <nav class="nav">
      <router-link to="/">数据大屏</router-link>
      <router-link to="/jobs">职位检索</router-link>
      <router-link v-if="userStore.isAdmin" to="/admin">后台管理</router-link>
    </nav>
    <div class="account">
      <template v-if="loggedIn">
        <span class="nickname">{{ userStore.nickname || userStore.role }}</span>
        <el-button link type="primary" @click="logout">退出</el-button>
      </template>
      <router-link v-else to="/login">登录</router-link>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  height: 64px;
  padding: 0 24px;
  background: linear-gradient(90deg, #1f3f6b, #2e5c9a);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.16);
  display: grid;
  place-items: center;
  font-weight: 700;
}
.brand-title {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 1px;
}
.brand-sub {
  font-size: 11px;
  opacity: 0.7;
}
.nav {
  display: flex;
  gap: 24px;
  flex: 1;
  padding-left: 24px;
}
.nav a {
  color: rgba(255, 255, 255, 0.78);
  font-size: 14px;
}
.nav a.router-link-active {
  color: #fff;
  font-weight: 600;
}
.account {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #fff;
}
.account a {
  color: #fff;
}
.nickname {
  font-size: 13px;
  opacity: 0.85;
}
</style>
