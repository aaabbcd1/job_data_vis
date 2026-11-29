<template>
  <div class="page center">
    <el-result icon="info" title="404" sub-title="页面不存在">
      <template #extra>
        <el-button type="primary" @click="$router.push('/')">返回大屏</el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.center {
  display: grid;
  place-items: center;
  min-height: 60vh;
}
</style>
