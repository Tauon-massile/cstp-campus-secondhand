<template>
  <el-card class="card">
    <h2>个人资料</h2>
    <el-descriptions :column="1" border v-if="profile">
      <el-descriptions-item label="昵称">{{ profile.nickname }}</el-descriptions-item>
      <el-descriptions-item label="信用分">{{ profile.credit }}</el-descriptions-item>
      <el-descriptions-item label="默认地标">{{ markName || '未设置' }}</el-descriptions-item>
      <el-descriptions-item label="手机号">{{ profile.phoneBound ? '已绑定（不显示明文）' : '未绑定' }}</el-descriptions-item>
    </el-descriptions>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" class="form">
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="form.nickname" maxlength="12" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="form.phone" placeholder="11位，留空不变更" maxlength="11" />
      </el-form-item>
      <el-form-item label="默认地标">
        <el-select v-model="form.landMark" placeholder="选择面交地标">
          <el-option v-for="d in marks" :key="d.code" :label="d.name" :value="d.code" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
      <el-button @click="onLogout">退出登录</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile, logout } from '../api/auth'
import { getDict } from '../api/dict'
import { useAuth } from '../composables/useAuth'

const router = useRouter()
const { profile, token, setSession, clearSession } = useAuth()
const formRef = ref()
const saving = ref(false)
const marks = ref([])

// 地标编码翻成字典名称，字典未就绪时回退编码本身
const markName = computed(() => {
  const code = profile.value?.landMark
  if (!code) return ''
  const hit = marks.value.find(d => String(d.code) === String(code))
  return hit ? hit.name : String(code)
})

const rules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 12, message: '昵称长度为2-12字', trigger: 'blur' }
  ],
  phone: [
    { validator: (_r, v, cb) => (!v || /^1\d{10}$/.test(v)) ? cb() : cb(new Error('手机号格式不正确')), trigger: 'blur' }
  ]
}

async function loadDict() {
  try {
    const res = await getDict('landmark')
    marks.value = res.data
  } catch { /* 字典失败不阻断资料页 */ }
}
const form = reactive({ nickname: '', phone: '', landMark: '' })

onMounted(async () => {
  loadDict()
  const res = await getProfile()
  // 合并旧快照，保留资料接口未返回的角色等字段
  profile.value = { ...profile.value, ...res.data }
  setSession(token.value, profile.value)
  form.nickname = res.data.nickname
  form.landMark = res.data.landMark || ''
})

async function save() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    const fd = new FormData()
    fd.append('nickname', form.nickname)
    if (form.phone) fd.append('phone', form.phone)
    if (form.landMark) fd.append('landMark', form.landMark)
    const res = await updateProfile(fd)
    profile.value = { ...profile.value, ...res.data }
    setSession(token.value, profile.value)
    ElMessage.success('已保存')
  } finally {
    saving.value = false
  }
}

async function onLogout() {
  try {
    await logout()
  } catch { /* 接口异常不阻断本地退出 */ }
  clearSession()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.card { max-width: 520px; margin: 24px auto; }
.form { margin-top: 16px; }
</style>
