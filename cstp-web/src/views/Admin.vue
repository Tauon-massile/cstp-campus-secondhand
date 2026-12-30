<template>
  <div class="admin-page">
    <!-- 统计看板 -->
    <el-card class="stats-card">
      <div class="stats-head">
        <h2>后台概览</h2>
        <el-radio-group v-model="period" @change="fetchStats">
          <el-radio-button value="day">今日</el-radio-button>
          <el-radio-button value="week">近 7 天</el-radio-button>
          <el-radio-button value="month">近 30 天</el-radio-button>
        </el-radio-group>
      </div>
      <el-row :gutter="16">
        <el-col :xs="24" :md="8">
          <el-statistic title="成交量（已完成订单）" :value="stats.completedCount ?? 0" />
        </el-col>
        <el-col :xs="24" :md="8">
          <el-statistic title="在售商品量" :value="stats.onSaleCount ?? 0" />
        </el-col>
        <el-col :xs="24" :md="8">
          <el-statistic :title="`举报处置率（${stats.reportHandled ?? 0}/${stats.reportTotal ?? 0}）`"
            :value="Number(stats.handleRate ?? 0)" :precision="2" suffix="%" />
        </el-col>
      </el-row>
    </el-card>

    <el-tabs v-model="tab">
      <!-- 举报队列 -->
      <el-tab-pane label="举报处置" name="reports">
        <el-table :data="reports" v-loading="reportsLoading" stripe>
          <el-table-column label="编号" prop="reportId" width="70" />
          <el-table-column label="对象" width="180">
            <template #default="{ row }">
              <el-tag :type="row.targetType === 1 ? 'primary' : 'warning'" size="small">
                {{ row.targetType === 1 ? '商品' : '用户' }}
              </el-tag>
              <span class="target-desc">{{ row.targetDesc }}</span>
            </template>
          </el-table-column>
          <el-table-column label="举报原因" prop="reasonName" width="150" />
          <el-table-column label="举报人" prop="reporterNickname" width="110" />
          <el-table-column label="说明" prop="note" min-width="160" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 0 ? 'warning' : 'success'" size="small">{{ row.statusName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="受理时间" width="150">
            <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 0">
                <el-button type="success" size="small" :loading="acting" @click="passReport(row)">通过</el-button>
                <el-button type="info" size="small" :loading="acting" @click="rejectReport(row)">驳回</el-button>
                <el-button v-if="row.targetType === 1" size="small" @click="openOffline(row.targetId)">强制下架</el-button>
              </template>
              <span v-else class="muted">已处置</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 商品管理 -->
      <el-tab-pane label="商品管理" name="goods">
        <el-table :data="goods" v-loading="goodsLoading" stripe>
          <el-table-column label="编号" prop="goodsId" width="70" />
          <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
          <el-table-column label="卖家" prop="sellerNickname" width="110" />
          <el-table-column label="分类" prop="categoryName" width="100" />
          <el-table-column label="成色" prop="conditionName" width="100" />
          <el-table-column label="地标" prop="landmarkName" width="110" />
          <el-table-column label="价格" prop="price" width="90" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 0 ? 'success' : 'info'" size="small">{{ row.statusName }}</el-tag>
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
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status !== 2" type="danger" size="small" :loading="acting"
                @click="openOffline(row.goodsId)">强制下架</el-button>
              <span v-else class="muted">已下架</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 用户管理 -->
      <el-tab-pane label="用户管理" name="users">
        <el-table :data="users" v-loading="usersLoading" stripe>
          <el-table-column label="编号" prop="userId" width="70" />
          <el-table-column label="昵称" prop="nickname" width="140" />
          <el-table-column label="学号" prop="studentNo" width="130" />
          <el-table-column label="角色" width="100">
            <template #default="{ row }">
              <el-tag :type="row.role === 1 ? 'danger' : 'info'" size="small">{{ row.roleName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="信用分" prop="credit" width="90" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 0 && row.role !== 1">
                <el-button type="warning" size="small" :loading="acting" @click="banUser(row)">封禁</el-button>
                <el-button type="danger" size="small" :loading="acting" @click="closeUser(row)">注销</el-button>
              </template>
              <span v-else class="muted">不可处置</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 强制下架理由弹窗 -->
    <el-dialog v-model="offlineVisible" title="强制下架商品" width="420px">
      <el-alert type="warning" :closable="false" show-icon
        title="下架后商品不可由卖家重新上架，其未完结订单将一并关闭。" class="tip" />
      <el-form label-width="90px" class="form">
        <el-form-item label="处置理由">
          <el-input v-model="offlineReason" type="textarea" :rows="3" maxlength="200" show-word-limit
            placeholder="写明强制下架理由（必填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="offlineVisible = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="submitOffline">确认下架</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getReports, handleReport, offlineGoods, handleUser, getUsers, getStats, getAdminGoods } from '../api/admin'

const tab = ref('reports')
const acting = ref(false)

// 统计
const period = ref('day')
const stats = ref({})

// 举报队列
const reports = ref([])
const reportsLoading = ref(false)

// 商品列表
const goods = ref([])
const goodsLoading = ref(false)

// 用户列表
const users = ref([])
const usersLoading = ref(false)

// 下架弹窗
const offlineVisible = ref(false)
const offlineTargetId = ref(null)
const offlineReason = ref('')

function fmt(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '' }
function statusTagType(s) { return { 0: 'success', 1: 'warning', 2: 'info', 4: 'warning' }[s] || 'info' }

async function fetchStats() {
  try {
    const res = await getStats(period.value)
    stats.value = res.data
  } catch { /* 拦截器已提示 */ }
}

async function fetchReports() {
  reportsLoading.value = true
  try {
    const res = await getReports()
    reports.value = res.data
  } catch { /* 拦截器已提示 */ } finally { reportsLoading.value = false }
}

async function fetchUsers() {
  usersLoading.value = true
  try {
    const res = await getUsers()
    users.value = res.data
  } catch { /* 拦截器已提示 */ } finally { usersLoading.value = false }
}

async function fetchGoods() {
  goodsLoading.value = true
  try {
    const res = await getAdminGoods()
    goods.value = res.data
  } catch { /* 拦截器已提示 */ } finally { goodsLoading.value = false }
}

async function refreshAll() {
  await Promise.all([fetchReports(), fetchGoods(), fetchUsers(), fetchStats()])
}

async function passReport(row) {
  const target = row.targetType === 1
    ? `商品「${row.targetDesc}」，下架并关闭其未完结订单。`
    : `用户「${row.targetDesc}」，账号将被封禁。`
  try {
    await ElMessageBox.confirm(`举报成立，将处置${target}`, '通过举报', { type: 'warning' })
  } catch { return }
  acting.value = true
  try {
    await handleReport(row.reportId, 'pass')
    ElMessage.success('举报成立，已处置')
    await refreshAll()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

async function rejectReport(row) {
  try {
    await ElMessageBox.confirm('驳回后该举报仅作记录，不影响对应对象。', '驳回举报', { type: 'info' })
  } catch { return }
  acting.value = true
  try {
    await handleReport(row.reportId, 'reject')
    ElMessage.success('举报已驳回')
    await refreshAll()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

function openOffline(goodsId) {
  offlineTargetId.value = goodsId
  offlineReason.value = ''
  offlineVisible.value = true
}

async function submitOffline() {
  if (!offlineReason.value.trim()) {
    ElMessage.warning('请填写处置理由')
    return
  }
  acting.value = true
  try {
    await offlineGoods(offlineTargetId.value, offlineReason.value.trim())
    ElMessage.success('商品已强制下架')
    offlineVisible.value = false
    await refreshAll()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

async function banUser(row) {
  try {
    await ElMessageBox.confirm(`封禁后账号「${row.nickname}」将无法登录与访问，确定封禁？`, '封禁账号', { type: 'warning' })
  } catch { return }
  acting.value = true
  try {
    await handleUser(row.userId, 'ban')
    ElMessage.success('账号已封禁')
    await refreshAll()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

async function closeUser(row) {
  try {
    await ElMessageBox.confirm(`注销将清空「${row.nickname}」的联系方式与头像并匿名化，操作不可逆，确定注销？`, '注销账号', { type: 'danger' })
  } catch { return }
  acting.value = true
  try {
    await handleUser(row.userId, 'close')
    ElMessage.success('账号已注销')
    await refreshAll()
  } catch { /* 拦截器已提示 */ } finally { acting.value = false }
}

onMounted(refreshAll)
</script>

<style scoped>
.stats-card { margin-bottom: 16px; }
.stats-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.target-desc { margin-left: 8px; }
.muted { color: #909399; font-size: 13px; }
.tip { margin-bottom: 16px; }
.form { margin-top: 8px; }
</style>
