<template>
  <div class="page center">
    <el-result icon="warning" title="403" sub-title="当前账号无权访问该页面">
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
