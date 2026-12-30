<template>
  <div class="mine-page">
    <el-card class="head">
      <div class="head-row">
        <h2>我的闲置</h2>
        <el-button type="primary" @click="router.push('/publish')">发布闲置</el-button>
      </div>
    </el-card>

    <el-empty v-if="!loading && rows.length === 0" description="暂无发布的商品" :image-size="80">
      <el-button type="primary" @click="router.push('/publish')">发布闲置</el-button>
    </el-empty>

    <el-table v-else :data="rows" v-loading="loading" stripe>
      <el-table-column label="编号" prop="goodsId" width="70" />
      <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
      <el-table-column label="分类" prop="categoryName" width="100" />
      <el-table-column label="成色" prop="conditionName" width="100" />
      <el-table-column label="地标" prop="landmarkName" width="110" />
      <el-table-column label="价格" prop="price" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="下架来源" width="130">
        <template #default="{ row }">
          <el-tag v-if="row.status === 2" size="small" :type="row.offlineSource === 1 ? 'danger' : 'info'">
            {{ row.offlineSourceName }}
          </el-tag>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="发布时间" width="150">
        <template #default="{ row }">{{ fmt(row.listedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canEdit(row)" type="primary" link size="small" @click="goEdit(row)">编辑</el-button>
          <el-button v-if="canOff(row)" type="warning" size="small" :loading="acting"
            @click="offShelf(row)">下架</el-button>
          <el-button v-if="canOn(row)" type="success" size="small" :loading="acting"
            @click="onShelf(row)">重新上架</el-button>
          <el-tag v-if="isAdminOffline(row)" type="danger" size="small" disable-transitions>
            管理员强制下架，不可上架
          </el-tag>
          <el-button v-if="canRemove(row)" type="danger" link size="small" :loading="acting"
            @click="remove(row)">删除</el-button>
          <span v-if="!canOff(row) && !canOn(row) && !canRemove(row)" class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyGoods, changeGoodsStatus, removeGoods } from '../api/goods'

const router = useRouter()
const loading = ref(false)
const acting = ref(false)
const rows = ref([])

function fmt(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '' }
function statusTag(s) { return { 0: 'success', 1: 'info', 2: 'info', 3: 'warning', 4: 'warning' }[s] || 'info' }

const canOff = (row) => row.status === 0
const canEdit = (row) => row.status === 0
const canOn = (row) => row.status === 2 && row.offlineSource === 0
const isAdminOffline = (row) => row.status === 2 && row.offlineSource === 1
const canRemove = (row) => row.status === 0 || (row.status === 2 && row.offlineSource === 0)

function goEdit(row) { router.push(`/publish?id=${row.goodsId}`) }

async function fetchList() {
  loading.value = true
  try {
    const res = await getMyGoods()
    rows.value = res.data
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

async function offShelf(row) {
  try {
    await ElMessageBox.confirm(`确定下架「${row.title}」吗？下架后买家将看不到该商品。`, '下架商品', { type: 'warning' })
  } catch { return }
  acting.value = true
  try {
    await changeGoodsStatus(row.goodsId, 'off')
    ElMessage.success('商品已下架')
    await fetchList()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

async function onShelf(row) {
  acting.value = true
  try {
    await changeGoodsStatus(row.goodsId, 'on')
    ElMessage.success('商品已重新上架')
    await fetchList()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除后不可恢复，确定删除「${row.title}」吗？`, '删除商品', { type: 'danger' })
  } catch { return }
  acting.value = true
  try {
    await removeGoods(row.goodsId)
    ElMessage.success('商品已删除')
    await fetchList()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

onMounted(fetchList)
</script>

<style scoped>
.head { margin-bottom: 16px; }
.head-row { display: flex; justify-content: space-between; align-items: center; }
.head-row h2 { margin: 0; font-size: 18px; }
.muted { color: #909399; font-size: 13px; }
:deep(.el-table) { font-size: 14px; }
</style>
