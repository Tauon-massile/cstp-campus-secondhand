<template>
  <div class="wrap">
    <el-card class="card">
      <h2 class="title">登录 · 校园二手物品交易平台</h2>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="70px" @submit.prevent>
        <el-form-item label="账号" prop="account">
          <el-input v-model="form.account" placeholder="学号或校园邮箱" />
        </el-form-item>
        <el-form-item label="口令" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="8-20位，字母加数字" />
        </el-form-item>
        <el-button type="primary" :loading="loading" class="btn" @click="onSubmit">登录</el-button>
        <div class="link">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api/auth'
import { useAuth } from '../composables/useAuth'

const router = useRouter()
const { setSession } = useAuth()
const formRef = ref()
const form = reactive({ account: '', password: '' })
const loading = ref(false)

const rules = {
  account: [{ required: true, message: '请输入学号或校园邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入口令', trigger: 'blur' }]
}

async function onSubmit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const res = await login(form)
    setSession(res.data.token, res.data.profile)
    ElMessage.success('登录成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.wrap { display: flex; justify-content: center; padding-top: 8vh; }
.card { width: 380px; }
.title { text-align: center; margin-bottom: 20px; }
.btn { width: 100%; }
.link { text-align: center; margin-top: 12px; font-size: 13px; }
</style>
