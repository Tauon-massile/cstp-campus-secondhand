<template>
  <div class="order-page">
    <el-card class="head">
      <div class="head-row">
        <h2>我的订单</h2>
        <el-radio-group v-model="role" @change="onRoleChange">
          <el-radio-button value="buyer">我是买家</el-radio-button>
          <el-radio-button value="seller">我是卖家</el-radio-button>
        </el-radio-group>
      </div>
      <div class="filter-row">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="onFilterChange">
          <el-option v-for="(name, v) in STATUS_NAMES" :key="v" :label="name" :value="Number(v)" />
        </el-select>
      </div>
    </el-card>

    <el-empty v-if="!loading && rows.length === 0" description="暂无相关订单" :image-size="80">
      <el-button type="primary" @click="$router.push('/list')">去逛逛</el-button>
    </el-empty>

    <el-row v-else :gutter="16" v-loading="loading">
      <el-col v-for="o in rows" :key="o.orderId" :xs="24" :md="12" class="col">
        <el-card shadow="hover" class="order-card" @click="open(o.orderId)">
          <div class="card-top">
            <div class="title">{{ o.title }}</div>
            <el-tag :type="tagType(o.status)">{{ o.statusName }}</el-tag>
          </div>
          <div class="meta">
            <span class="price">¥{{ o.price }}</span>
            <span>{{ o.conditionName }} · {{ o.categoryName }}</span>
          </div>
          <div class="meta sub">
            <span>面交：{{ o.meetDate }} 时段{{ o.slotSeq }}</span>
            <span>{{ o.landmarkName || o.landmark }}</span>
          </div>
          <div class="meta sub">
            <span>下单：{{ fmt(o.createdAt) }}</span>
            <span v-if="o.closeReasonName" class="reason">原因：{{ o.closeReasonName }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total"
        :page-size="20" :current-page="page" @current-change="onPage" />
    </div>

    <!-- 订单详情抽屉 -->
    <el-drawer v-model="detailVisible" :title="`订单 #${detail.orderId}`" size="460px" @close="onDrawerClose">
      <template v-if="detail.orderId">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="商品">
            <div class="d-goods">
              <img v-if="detail.images && detail.images[0]" :src="detail.images[0]" class="d-img" loading="lazy" />
              <div>
                <div>{{ detail.title }}</div>
                <div class="price">¥{{ detail.price }} · {{ detail.conditionName }} · {{ detail.categoryName }}</div>
              </div>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="tagType(detail.status)">{{ detail.statusName }}</el-tag>
            <span v-if="detail.closeReasonName" class="reason">（{{ detail.closeReasonName }}）</span>
          </el-descriptions-item>
          <el-descriptions-item label="约定面交">
            {{ detail.meetDate }} {{ detail.startTime }} — {{ detail.endTime || `时段${detail.slotSeq}` }}
          </el-descriptions-item>
          <el-descriptions-item label="面交地点">{{ detail.landmarkName || detail.landmark }}</el-descriptions-item>
          <el-descriptions-item label="买家备注">{{ detail.remark || '（无）' }}</el-descriptions-item>
          <el-descriptions-item label="对方">
            {{ detail.counterparty?.nickname || '匿名用户' }}
            <div class="contact">
              <template v-if="detail.status === 2">
                邮箱：{{ detail.counterparty?.email || '—' }}
              </template>
              <span v-else class="muted">{{ contactHint }}</span>
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <el-divider>变更与处置记录</el-divider>
        <el-timeline v-if="detail.logs && detail.logs.length">
          <el-timeline-item v-for="(log, i) in detail.logs" :key="i" :timestamp="fmt(log.createdAt)">
            <span class="log-change" v-if="log.changeType === 1">改约：</span>
            <span class="log-close" v-else>处置：</span>
            {{ log.beforeValue }} → {{ log.afterValue }}
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无记录" :image-size="50" />

        <div class="actions" v-if="actionButtons.length">
          <el-button v-for="a in actionButtons" :key="a.action" :type="a.type"
            :loading="acting" @click="doAction(a)">{{ a.label }}</el-button>
        </div>

        <!-- 评价入口：仅已完成订单；窗口内未评价可提交，已评价置为状态 -->
        <div class="actions" v-if="detail.status === 3">
          <el-button v-if="detail.reviewable" type="primary" @click="openReview">评价对方</el-button>
          <el-tag v-else-if="detail.reviewed" type="success">已评价</el-tag>
          <span v-else class="muted">评价窗口已关闭</span>
        </div>
      </template>
    </el-drawer>

    <!-- 评价提交弹窗 -->
    <el-dialog v-model="reviewVisible" title="评价交易对方" width="420px">
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="reviewRating" :max="5" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="reviewContent" type="textarea" :rows="4" maxlength="200" show-word-limit
            placeholder="说说本次交易体验（选填，至多 200 字）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitReviewAction">提交评价</el-button>
      </template>
    </el-dialog>

    <!-- 改约弹窗 -->
    <el-dialog v-model="changeVisible" title="改约（全流程限 1 次）" width="420px">
      <el-form label-width="90px">
        <el-form-item label="新日期">
          <el-select v-model="changeDate" placeholder="选择候选日期" style="width: 100%" @change="onChangeDate">
            <el-option v-for="c in candidates" :key="c.date" :label="c.date" :value="c.date" />
          </el-select>
        </el-form-item>
        <el-form-item label="新时段">
          <el-select v-model="changeSlot" placeholder="选择时段" style="width: 100%">
            <el-option v-for="s in changeSlots" :key="s.seq"
              :label="`${s.startTime} — ${s.endTime}`" :value="s.seq" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changeVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitChange">提交改约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrders, getOrderDetail, respondOrder, confirmOrder, finishOrder } from '../api/order'
import { getCandidates } from '../api/goods'
import { submitReview as submitReviewApi } from '../api/review'

const STATUS_NAMES = {
  0: '待确认', 1: '待买家确认', 2: '待面交', 3: '已完成',
  4: '已取消', 5: '已失效', 6: '已关闭'
}

const loading = ref(false)
const acting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const role = ref('buyer')
const status = ref(null)

const detailVisible = ref(false)
const detail = ref({ orderId: null, logs: [], counterparty: {}, images: [] })

const changeVisible = ref(false)
const candidates = ref([])
const changeDate = ref(null)
const changeSlot = ref(null)
const changeSlots = ref([])

const reviewVisible = ref(false)
const reviewRating = ref(0)
const reviewContent = ref('')

function fmt(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '' }
function tagType(s) {
  return { 0: 'warning', 1: 'primary', 2: 'success', 3: 'info', 4: 'danger', 5: 'danger', 6: 'danger' }[s] || 'info'
}

// 联系方式提示：仅待面交(2)解锁邮箱，其余状态按阶段给出可读说明
const contactHint = computed(() => {
  const s = detail.value.status
  if (s === 3) return '交易完成，不再展示联系方式'
  if ([4, 5, 6].includes(s)) return '订单已结束，不再展示联系方式'
  return '约定确认后展示对方联系方式'
})

async function fetchList() {
  loading.value = true
  try {
    const res = await getOrders({ role: role.value, status: status.value || undefined, page: page.value })
    rows.value = res.data.list
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function onRoleChange() { page.value = 1; fetchList() }
function onFilterChange() { page.value = 1; fetchList() }
function onPage(p) { page.value = p; fetchList() }

// 根据状态与当前角色推导可执行动作（后端会二次校验）
const actionButtons = computed(() => {
  const d = detail.value
  if (!d.orderId || [3, 4, 5, 6].includes(d.status)) return []
  const r = d.role
  const btns = []
  if (d.status === 0) {
    if (r === 'seller') {
      btns.push({ action: 'accept', label: '接受约定', type: 'primary', endpoint: 'respond' })
      btns.push({ action: 'reject', label: '拒绝', type: 'danger', endpoint: 'respond' })
      btns.push({ action: 'change', label: '改约', type: 'warning', endpoint: 'change' })
    } else {
      btns.push({ action: 'cancel', label: '取消订单', type: 'danger', endpoint: 'confirm' })
    }
  } else if (d.status === 1) {
    if (r === 'buyer') {
      btns.push({ action: 'confirm', label: '确认约定', type: 'primary', endpoint: 'confirm' })
      btns.push({ action: 'rejectChange', label: '拒绝改约', type: 'info', endpoint: 'confirm' })
      btns.push({ action: 'cancel', label: '取消订单', type: 'danger', endpoint: 'confirm' })
    }
  } else if (d.status === 2) {
    btns.push({ action: 'finish', label: '确认完成', type: 'success', endpoint: 'finish' })
    btns.push({ action: 'unreach', label: '标记未达成', type: 'danger', endpoint: 'finish' })
  }
  return btns
})

async function open(id) {
  try {
    const res = await getOrderDetail(id)
    detail.value = res.data
    detailVisible.value = true
  } catch { /* 拦截器已提示 */ }
}

function onDrawerClose() {
  detail.value = { orderId: null, logs: [], counterparty: {}, images: [] }
}

const CONFIRM_TEXT = {
  reject: '确定拒绝该订单吗？拒绝后商品将恢复在售。',
  cancel: '确定取消该订单吗？取消后商品将恢复在售。',
  unreach: '确认面交未达成吗？商品将恢复在售，双方可另行沟通。'
}

async function doAction(a) {
  if (CONFIRM_TEXT[a.action]) {
    try {
      await ElMessageBox.confirm(CONFIRM_TEXT[a.action], '操作确认', { type: 'warning' })
    } catch { return }
  }
  acting.value = true
  try {
    if (a.endpoint === 'change') {
      openChange()
      return
    }
    const payload = { action: a.action }
    if (a.endpoint === 'respond') await respondOrder(detail.value.orderId, payload)
    else if (a.endpoint === 'confirm') await confirmOrder(detail.value.orderId, payload)
    else await finishOrder(detail.value.orderId, payload)
    ElMessage.success('操作成功')
    await open(detail.value.orderId)
    fetchList()
  } catch { /* 拦截器已提示 */ } finally {
    acting.value = false
  }
}

async function openChange() {
  changeDate.value = null
  changeSlot.value = null
  changeSlots.value = []
  try {
    const res = await getCandidates(detail.value.goodsId)
    candidates.value = res.data.list || []
  } catch { candidates.value = [] }
  changeVisible.value = true
}

function onChangeDate(date) {
  const c = candidates.value.find(x => x.date === date)
  changeSlots.value = c ? c.slots : []
  changeSlot.value = null
}

async function submitChange() {
  if (!changeDate.value || changeSlot.value == null) {
    ElMessage.warning('请选择新日期与新时段')
    return
  }
  acting.value = true
  try {
    await respondOrder(detail.value.orderId, {
      action: 'change', meetDate: changeDate.value, slotSeq: changeSlot.value
    })
    ElMessage.success('改约已提交，等待买家确认')
    changeVisible.value = false
    await open(detail.value.orderId)
    fetchList()
  } catch { /* 拦截器已提示 */ } finally {
    acting.value = false
  }
}

function openReview() {
  reviewRating.value = 0
  reviewContent.value = ''
  reviewVisible.value = true
}

async function submitReviewAction() {
  if (!reviewRating.value) {
    ElMessage.warning('请先选择评分')
    return
  }
  acting.value = true
  try {
    await submitReviewApi({
      orderId: detail.value.orderId,
      rating: reviewRating.value,
      content: reviewContent.value.trim()
    })
    ElMessage.success('评价提交成功')
    reviewVisible.value = false
    await open(detail.value.orderId)
    fetchList()
  } catch { /* 拦截器已提示 */ } finally {
    acting.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped>
.head { margin-bottom: 16px; }
.head-row { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; }
.head-row h2 { margin: 0; font-size: 18px; }
.filter-row { margin-top: 10px; }
.col { margin-bottom: 16px; }
.order-card { cursor: pointer; }
.order-card :deep(.el-card__body) { padding: 16px; }
.card-top { display: flex; justify-content: space-between; align-items: center; gap: 10px; }
.title { font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.meta { display: flex; justify-content: space-between; align-items: center; margin-top: 6px; }
.meta.sub { color: #909399; font-size: 13px; margin-top: 4px; }
.price { color: #f56c6c; font-weight: 700; }
.reason { color: #f56c6c; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.d-goods { display: flex; gap: 10px; }
.d-img { width: 72px; height: 72px; object-fit: cover; border-radius: 6px; }
.contact { margin-top: 4px; color: #606266; }
.muted { color: #909399; font-size: 13px; }
.log-change { color: #e6a23c; }
.log-close { color: #f56c6c; }
.actions { margin-top: 20px; display: flex; flex-wrap: wrap; gap: 10px; }
</style>
