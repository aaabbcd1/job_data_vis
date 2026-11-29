<script setup>
import AppHeader from '@/components/layout/AppHeader.vue'
import { useUserStore } from '@/stores/user'
import { useFilterStore } from '@/stores/filter'

const userStore = useUserStore()
const filterStore = useFilterStore()
// 必须在子组件 onMounted 之前完成，保证首屏请求使用 URL 中的筛选条件
userStore.hydrate()
filterStore.hydrateFromUrl()
</script>

<template>
  <div class="app-shell">
    <AppHeader />
    <router-view />
  </div>
</template>
