<template>
  <el-card class="card">
    <h2>{{ isEdit ? '编辑闲置物品' : '发布闲置物品' }}</h2>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" @submit.prevent>
      <el-form-item label="标题" prop="title" :error="serverErrors.title">
        <el-input v-model="form.title" maxlength="40" show-word-limit placeholder="1-40字" @input="clearErr('title')" />
      </el-form-item>
      <el-form-item label="描述" prop="description" :error="serverErrors.description">
        <el-input v-model="form.description" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="1-500字" @input="clearErr('description')" />
      </el-form-item>
      <el-form-item label="价格" prop="price" :error="serverErrors.price">
        <el-input v-model="form.price" placeholder="0.01-9999.00，两位小数" @input="clearErr('price')" />
      </el-form-item>
      <el-form-item label="成色" prop="condition" :error="serverErrors.condition">
        <el-select v-model="form.condition" placeholder="选择成色" @change="clearErr('condition')">
          <el-option v-for="d in conditions" :key="d.code" :label="d.name" :value="Number(d.code)" />
        </el-select>
      </el-form-item>
      <el-form-item label="分类" prop="category" :error="serverErrors.category">
        <el-select v-model="form.category" placeholder="选择分类" @change="clearErr('category')">
          <el-option v-for="d in categories" :key="d.code" :label="d.name" :value="Number(d.code)" />
        </el-select>
      </el-form-item>
      <el-form-item label="面交地点" prop="landmark" :error="serverErrors.landmark">
        <el-select v-model="form.landmark" placeholder="选择校园地标" :disabled="isEdit" @change="clearErr('landmark')">
          <el-option v-for="d in landmarks" :key="d.code" :label="d.name" :value="d.code" />
        </el-select>
      </el-form-item>

      <template v-if="!isEdit">
        <el-divider content-position="left">可面交时段</el-divider>
        <p class="rule-tip">至多 3 段，08:00-22:00，单段不超过 6 小时</p>
        <div v-for="(slot, i) in form.slots" :key="i" class="slot-row">
          <el-select v-model="slot.weekdayType" placeholder="星期" class="slot-weekday" @change="clearErr('slots')">
            <el-option label="工作日" :value="1" />
            <el-option label="周末" :value="2" />
            <el-option label="每天" :value="3" />
          </el-select>
          <el-time-picker v-model="slot.startTime" format="HH:mm" value-format="HH:mm" placeholder="开始" class="slot-time" @change="clearErr('slots')" />
          <el-time-picker v-model="slot.endTime" format="HH:mm" value-format="HH:mm" placeholder="结束" class="slot-time" @change="clearErr('slots')" />
          <el-button type="danger" link @click="removeSlot(i)">删除</el-button>
        </div>
        <el-button :disabled="form.slots.length >= 3" @click="addSlot">添加时段</el-button>
        <p v-if="serverErrors.slots" class="field-error">{{ serverErrors.slots }}</p>

        <el-divider content-position="left">不可面交日期</el-divider>
        <p class="rule-tip">至多 10 个，限今天起 14 天内，可多选</p>
        <el-date-picker v-model="form.blockDates" type="dates" range-separator="至"
          start-placeholder="选择排除日期" value-format="YYYY-MM-DD"
          :disabled-date="blockDateDisabled" @change="clearErr('blockDates')" />
        <p v-if="serverErrors.blockDates" class="field-error">{{ serverErrors.blockDates }}</p>

        <el-divider content-position="left">商品图片</el-divider>
        <p class="rule-tip">1-5 张，单张不超过 2MB，支持 JPEG/PNG</p>
        <el-upload class="goods-upload" :auto-upload="false" :on-change="onPick" :on-remove="onRemove"
          :file-list="fileList" list-type="picture-card" accept="image/jpeg,image/png">
          <el-icon><Plus /></el-icon>
        </el-upload>
        <p v-if="serverErrors.images" class="field-error">{{ serverErrors.images }}</p>
      </template>

      <el-form-item class="actions">
        <el-button type="primary" :loading="saving" @click="submit">{{ isEdit ? '保存修改' : '发布' }}</el-button>
        <el-button @click="router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref, computed, onMounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { publishGoods, editGoods, getGoodsDetail } from '../api/goods'
import { getDict } from '../api/dict'

const router = useRouter()
const route = useRoute()
const editId = ref(route.query.id ? Number(route.query.id) : null)
const isEdit = computed(() => editId.value != null)
const saving = ref(false)
const formRef = ref()
const fileList = ref([])
// 后端返回的字段级错误，键与后端 data 的字段名一致，值直接显示在对应位置
const serverErrors = ref({})

function clearErr(key) {
  if (!serverErrors.value[key]) return
  const next = { ...serverErrors.value }
  delete next[key]
  serverErrors.value = next
}

// 把 {code:1001, data:{字段:提示}} 里的字段提示回填到表单，避免只弹一句笼统的"字段校验失败"
function applyServerErrors(err) {
  const data = err?.data
  if (!data || typeof data !== 'object' || Array.isArray(data)) return
  const next = {}
  Object.keys(data).forEach(k => { if (data[k]) next[k] = data[k] })
  if (!Object.keys(next).length) return
  serverErrors.value = next
  nextTick(() => {
    const el = formRef.value?.$el?.querySelector('.el-form-item.is-error') ||
      formRef.value?.$el?.querySelector('.field-error')
    el?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  })
}

// 不可面交日期只允许"今天起 14 天内"，把非法日期直接在日历里置灰，从源头避免报错
function blockDateDisabled(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const max = new Date(today)
  max.setDate(max.getDate() + 13)
  return date < today || date > max
}

const conditions = ref([])
const categories = ref([])
const landmarks = ref([])

async function loadDict() {
  try {
    const [c, cat, lm] = await Promise.all([getDict('condition'), getDict('category'), getDict('landmark')])
    conditions.value = c.data
    categories.value = cat.data
    landmarks.value = lm.data
  } catch { /* 字典失败时下拉为空，不阻断页面 */ }
}

async function loadDetail() {
  try {
    const res = await getGoodsDetail(editId.value)
    const g = res.data.goods
    if (!g) { ElMessage.error('商品不存在或已被删除'); return }
    form.title = g.title
    form.description = g.description
    form.price = String(g.price)
    form.condition = g.condition
    form.category = g.category
    form.landmark = g.landmark
  } catch { /* 拦截器已提示 */ }
}

onMounted(() => { loadDict(); if (isEdit.value) loadDetail() })

const form = reactive({
  title: '',
  description: '',
  price: '',
  condition: null,
  category: null,
  landmark: '',
  slots: [{ weekdayType: 1, startTime: '08:00', endTime: '10:00' }],
  blockDates: []
})

const rules = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { min: 1, max: 40, message: '标题长度为1-40字', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请输入描述', trigger: 'blur' },
    { min: 1, max: 500, message: '描述长度为1-500字', trigger: 'blur' }
  ],
  price: [
    { required: true, message: '请输入价格', trigger: 'blur' },
    { validator: (_r, v, cb) => {
        const n = Number(v)
        if (!/^\d+(\.\d{1,2})?$/.test(v)) return cb(new Error('价格需为数字，最多两位小数'))
        if (n < 0.01 || n > 9999) return cb(new Error('价格范围为 0.01-9999.00'))
        cb()
      }, trigger: 'blur' }
  ],
  condition: [{ required: true, message: '请选择成色', trigger: 'change' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  landmark: [{ validator: (_r, v, cb) => (!isEdit.value && !v) ? cb(new Error('请选择面交地点')) : cb(), trigger: 'change' }]
}

function addSlot() {
  form.slots.push({ weekdayType: 1, startTime: '08:00', endTime: '10:00' })
  clearErr('slots')
}
function removeSlot(i) {
  form.slots.splice(i, 1)
  clearErr('slots')
}
function onPick(file, list) {
  clearErr('images')
  if (list.length > 5) {
    ElMessage.warning('至多5张图片')
    fileList.value = list.slice(0, 5)
    return
  }
  fileList.value = list
}
function onRemove(file, list) {
  fileList.value = list
  clearErr('images')
}

async function submit() {
  serverErrors.value = {}
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await editGoods(editId.value, {
        title: form.title, description: form.description, price: form.price,
        condition: form.condition, category: form.category
      })
      ElMessage.success('保存成功')
      router.push('/mine')
      return
    }
    const fd = new FormData()
    fd.append('title', form.title)
    fd.append('description', form.description)
    fd.append('price', form.price)
    fd.append('condition', form.condition)
    fd.append('category', form.category)
    fd.append('landmark', form.landmark)
    fd.append('slots', JSON.stringify(form.slots))
    fd.append('blockDates', JSON.stringify(form.blockDates))
    fileList.value.forEach(f => fd.append('images', f.raw))
    const res = await publishGoods(fd)
    ElMessage.success('发布成功')
    router.push('/list')
  } catch (e) {
    applyServerErrors(e)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.card { max-width: 680px; margin: 24px auto; }
.card :deep(.el-card__body) { padding: 24px; }
.rule-tip { margin: -4px 0 12px; color: var(--cstp-text-sub); font-size: 12px; }
.field-error { margin: 4px 0 12px; color: var(--el-color-danger); font-size: 12px; line-height: 1.4; }
.slot-row { display: flex; gap: 12px; align-items: center; margin-bottom: 12px; }
.slot-weekday { flex: 1 1 auto; min-width: 120px; }
:deep(.slot-time) { flex: 0 0 130px; width: 130px; }
.goods-upload { margin-bottom: 20px; }
.actions { margin-top: 4px; }
@media (max-width: 560px) {
  .slot-row { flex-wrap: wrap; }
  :deep(.slot-time) { flex: 0 0 110px; width: 110px; }
}
</style>
