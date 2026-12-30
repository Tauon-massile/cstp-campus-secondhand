<template>
  <div class="wrap">
    <el-card class="card">
      <h2 class="title">注册 · 校园二手物品交易平台</h2>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="学号" prop="studentNo" :error="err.studentNo">
          <el-input v-model="form.studentNo" placeholder="10位数字，以2开头" maxlength="10" />
        </el-form-item>
        <el-form-item label="校园邮箱" prop="email" :error="err.email">
          <el-input v-model="form.email" placeholder="@stu.jxufe.edu.cn 等校园邮箱" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname" :error="err.nickname">
          <el-input v-model="form.nickname" placeholder="2-12字，不含敏感词" maxlength="12" />
        </el-form-item>
        <el-form-item label="口令" prop="password" :error="err.password">
          <el-input v-model="form.password" type="password" show-password placeholder="8-20位，字母加数字" />
        </el-form-item>
        <el-form-item label="确认口令" prop="confirmPassword" :error="err.confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password />
        </el-form-item>
        <el-button type="primary" :loading="loading" class="btn" @click="onSubmit">注册并登录</el-button>
        <div class="link">已有账号？<router-link to="/login">返回登录</router-link></div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api/auth'
import { useAuth } from '../composables/useAuth'

const router = useRouter()
const { setSession } = useAuth()
const formRef = ref()
const form = reactive({ studentNo: '', email: '', nickname: '', password: '', confirmPassword: '' })
const err = reactive({})
const loading = ref(false)

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^2\d{9}$/, message: '学号为10位数字，以2开头', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入校园邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 12, message: '昵称长度为2-12字', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入口令', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,20}$/, message: '8-20位，需同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入口令', trigger: 'blur' },
    { validator: (_rule, value, callback) => value === form.password ? callback() : callback(new Error('两次输入的口令不一致')), trigger: 'blur' }
  ]
}

async function onSubmit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  Object.keys(err).forEach(k => delete err[k])
  loading.value = true
  try {
    const res = await register(form)
    setSession(res.data.token, res.data.profile)
    ElMessage.success('注册成功')
    router.push('/')
  } catch (e) {
    if (e && typeof e.data === 'object') Object.assign(err, e.data)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.wrap { display: flex; justify-content: center; padding-top: 5vh; }
.card { width: 420px; }
.title { text-align: center; margin-bottom: 20px; }
.btn { width: 100%; }
.link { text-align: center; margin-top: 12px; font-size: 13px; }
</style>
