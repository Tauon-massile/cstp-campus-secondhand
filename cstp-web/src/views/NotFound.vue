<template>
  <div class="not-found">
    <el-empty description="页面不存在或已被移动">
      <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.not-found {
  max-width: 1100px;
  margin: 60px auto;
  padding: 16px;
}
</style>
