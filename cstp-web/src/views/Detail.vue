<template>
  <div class="detail-page" v-loading="loading">
    <el-page-header class="back" @back="$router.push('/list')" content="返回列表" />

    <el-empty v-if="notFound" :description="message || '商品不存在或已被删除'" />

    <template v-else-if="goods">
      <el-alert v-if="statusText" class="status-alert" :title="statusText" type="warning" :closable="false" />

      <el-row :gutter="20">
        <el-col :xs="24" :md="10">
          <el-card>
            <el-carousel v-if="images.length" height="320px" indicator-position="outside">
              <el-carousel-item v-for="(img, i) in images" :key="i">
                <img class="slide" :src="img" :alt="goods.title" loading="lazy" />
              </el-carousel-item>
            </el-carousel>
            <div v-else class="no-img"><el-icon><Picture /></el-icon></div>
          </el-card>
        </el-col>

        <el-col :xs="24" :md="14">
          <el-card>
            <h2 class="title">{{ goods.title }}</h2>
            <div class="price-row">
              <span class="price">¥{{ goods.price }}</span>
              <el-tag>{{ goods.conditionName }}</el-tag>
              <el-tag type="info">{{ goods.categoryName }}</el-tag>
            </div>
            <el-descriptions :column="1" border class="meta">
              <el-descriptions-item label="面交地点">{{ goods.landmarkName || goods.landmark }}</el-descriptions-item>
              <el-descriptions-item label="发布时间">{{ fmt(goods.listedAt) }}</el-descriptions-item>
              <el-descriptions-item label="预约截止">{{ fmt(goods.bookDeadline) }}</el-descriptions-item>
              <el-descriptions-item label="留言数">{{ messageCount }}</el-descriptions-item>
            </el-descriptions>

            <div class="seller">
              <el-divider>卖家信息</el-divider>
              <span>昵称：{{ seller.nickname }}</span>
              <span>信用分：{{ seller.credit }}</span>
              <span>成交次数：{{ seller.dealCount }}</span>
              <el-button link type="danger" size="small" @click="openReport(2)">举报卖家</el-button>
            </div>

            <div class="action">
              <el-button type="primary" size="large" :disabled="orderDisabled" @click="order">
                {{ isOwner ? '这是你发布的商品' : '预约面交' }}
              </el-button>
              <el-button size="large" :type="favorited ? 'danger' : 'default'" @click="toggleFavorite">
                {{ favorited ? '已收藏' : '收藏' }}
              </el-button>
              <el-button size="large" @click="openReport(1)">举报商品</el-button>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="20" class="lower">
        <el-col :xs="24" :md="12">
          <el-card>
            <template #header>物品描述</template>
            <p class="desc">{{ goods.description || '（卖家未填写描述）' }}</p>
            <el-divider>可面交时段</el-divider>
            <ul class="slot-list">
              <li v-for="(s, i) in slots" :key="i">
                {{ weekName(s.weekdayType) }} {{ s.startTime }} — {{ s.endTime }}
              </li>
              <li v-if="slots.length === 0">暂未设置时段</li>
            </ul>
          </el-card>

          <el-card class="msg-card">
            <template #header>留言（{{ messageTotal }}）</template>
            <div class="msg-list">
              <div v-for="m in messages" :key="m.msgId" class="msg-item">
                <div class="msg-head">
                  <span class="msg-nick">{{ m.nickname || '匿名用户' }}</span>
                  <span class="msg-time">{{ fmt(m.createdAt) }}</span>
                  <el-button v-if="m.parentId" link type="info" size="small">回复 {{ nickOf(m.parentId) }}</el-button>
                </div>
                <div class="msg-content">{{ m.content }}</div>
                <el-button link type="primary" size="small" @click="replyTo(m)">回复</el-button>
              </div>
              <el-empty v-if="messages.length === 0" description="暂无留言，来抢沙发" :image-size="60" />
            </div>

            <el-divider />
            <div v-if="replyToMsg" class="reply-tip">
              回复 {{ replyToMsg.nickname }}：
              <el-button link type="info" size="small" @click="cancelReply">取消</el-button>
            </div>
            <el-input v-model="draft" type="textarea" :rows="2" maxlength="300" show-word-limit
              :placeholder="replyToMsg ? '回复留言…' : '写下留言，请勿留联系方式'" />
            <div class="msg-submit">
              <el-button type="primary" :loading="posting" @click="submitMessage">发表留言</el-button>
            </div>
          </el-card>
        </el-col>

        <el-col :xs="24" :md="12">
          <el-card>
            <template #header>可预约日期（{{ candidates.length }} 天）</template>
            <div v-if="candidates.length === 0" class="desc">近期暂无可预约日期</div>
            <el-collapse v-else>
              <el-collapse-item v-for="c in candidates" :key="c.date" :title="c.date">
                <div v-for="(s, i) in c.slots" :key="i" class="cand-slot">
                  {{ weekName(s.weekdayType) }} {{ s.startTime }} — {{ s.endTime }}
                </div>
              </el-collapse-item>
            </el-collapse>
            <template v-if="blockDates.length">
              <el-divider>排除日期</el-divider>
              <div class="block">{{ blockDates.join('、') }}</div>
            </template>
          </el-card>

          <el-card class="msg-card">
            <template #header>卖家评价（{{ reviewTotal }}）</template>
            <div v-for="r in reviews" :key="r.reviewId" class="msg-item">
              <div class="msg-head">
                <span class="msg-nick">{{ r.nickname || '匿名用户' }}</span>
                <el-rate :model-value="r.rating" :max="5" disabled size="small" />
                <span class="msg-time">{{ fmt(r.createdAt) }}</span>
              </div>
              <div class="msg-content">{{ r.content || '（无文字评价）' }}</div>
            </div>
            <el-empty v-if="reviews.length === 0" description="暂无评价" :image-size="60" />
          </el-card>
        </el-col>
      </el-row>
    </template>

    <el-dialog v-model="orderVisible" title="预约面交" width="440px">
      <el-form label-width="90px">
        <el-form-item label="面交日期">
          <el-select v-model="orderDate" placeholder="选择可预约日期" style="width: 100%" @change="onOrderDate">
            <el-option v-for="c in candidates" :key="c.date" :label="c.date" :value="c.date" />
          </el-select>
        </el-form-item>
        <el-form-item label="面交时段">
          <el-select v-model="orderSlot" placeholder="选择时段" style="width: 100%">
            <el-option v-for="s in orderSlots" :key="s.seq" :label="`${s.startTime} — ${s.endTime}`" :value="s.seq" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="orderRemark" type="textarea" :rows="3" maxlength="100" show-word-limit
            placeholder="选填，至多100字，请勿留联系方式" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="orderVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitOrder">提交预约</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportVisible" :title="reportTargetType === 1 ? '举报商品' : '举报卖家'" width="440px">
      <el-form label-width="80px">
        <el-form-item label="举报原因">
          <el-select v-model="reportReason" placeholder="选择原因" style="width: 100%">
            <el-option v-for="d in reportReasons" :key="d.code" :label="d.name" :value="Number(d.code)" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportNote" type="textarea" :rows="3" maxlength="200" show-word-limit
            placeholder="选填，至多200字，联系方式将被屏蔽" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" :loading="reporting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Picture } from '@element-plus/icons-vue'
import { getGoodsDetail } from '../api/goods'
import { favoriteGoods, unfavoriteGoods, getMessages, postMessage, report } from '../api/interaction'
import { createOrder } from '../api/order'
import { getReviews } from '../api/review'
import { getDict } from '../api/dict'
import { useAuth } from '../composables/useAuth'

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()
const loading = ref(false)
const goods = ref(null)
const seller = ref({ nickname: '', userId: null, credit: null, dealCount: 0 })
const messageCount = ref(0)
const images = ref([])
const slots = ref([])
const blockDates = ref([])
const candidates = ref([])
const statusText = ref(null)
const orderDisabled = ref(false)
const isOwner = ref(false)
const favorited = ref(false)
const notFound = ref(false)
const message = ref('')

// 留言
const messages = ref([])
const messageTotal = ref(0)
const draft = ref('')
const posting = ref(false)
const replyToMsg = ref(null)

// 评价
const reviews = ref([])
const reviewTotal = ref(0)

// 下单预约
const orderVisible = ref(false)
const orderDate = ref(null)
const orderSlot = ref(null)
const orderSlots = ref([])
const orderRemark = ref('')
const submitting = ref(false)

// 举报
const reportVisible = ref(false)
const reportTargetType = ref(1)
const reportReason = ref(null)
const reportNote = ref('')
const reporting = ref(false)
const reportReasons = ref([])

async function loadDict() {
  try {
    const res = await getDict('report_reason')
    reportReasons.value = res.data
  } catch { /* 字典失败不阻断详情 */ }
}

const WEEK = { 1: '工作日', 2: '周末', 3: '每天' }
function weekName(t) { return WEEK[t] || '' }
function fmt(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '' }
function nickOf(msgId) {
  const m = messages.value.find(x => x.msgId === msgId)
  return m ? (m.nickname || '匿名用户') : ''
}
function needLogin() {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再操作')
    router.push('/login')
    return true
  }
  return false
}

async function fetchDetail() {
  loading.value = true
  try {
    const res = await getGoodsDetail(route.params.id)
    const d = res.data
    if (!d.goods) {
      notFound.value = true
      message.value = d.message
      orderDisabled.value = d.orderDisabled
      return
    }
    goods.value = d.goods
    seller.value = d.seller
    messageCount.value = d.messageCount
    images.value = d.images || []
    slots.value = d.slots || []
    blockDates.value = d.blockDates || []
    candidates.value = d.candidates || []
    statusText.value = d.statusText
    orderDisabled.value = d.orderDisabled
    isOwner.value = !!d.isOwner
    favorited.value = !!d.favorited
    fetchMessages()
    fetchReviews()
  } finally {
    loading.value = false
  }
}

async function fetchReviews() {
  if (!seller.value.userId || !isLoggedIn.value) return
  try {
    const res = await getReviews({ revieweeId: seller.value.userId })
    reviews.value = res.data.list
    reviewTotal.value = res.data.total
  } catch {
    reviews.value = []
  }
}

async function fetchMessages() {
  const res = await getMessages(route.params.id)
  messages.value = res.data.list
  messageTotal.value = res.data.total
  messageCount.value = res.data.total
}

async function toggleFavorite() {
  if (needLogin()) return
  try {
    const res = favorited.value
      ? await unfavoriteGoods(goods.value.goodsId)
      : await favoriteGoods(goods.value.goodsId)
    favorited.value = res.data.favorited
    ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
  } catch { /* 拦截器已提示 */ }
}

function replyTo(m) {
  replyToMsg.value = m
}
function cancelReply() {
  replyToMsg.value = null
}

async function submitMessage() {
  if (needLogin()) return
  if (!draft.value.trim()) { ElMessage.warning('留言内容不能为空'); return }
  posting.value = true
  try {
    const payload = { content: draft.value.trim() }
    if (replyToMsg.value) payload.parentId = replyToMsg.value.msgId
    const res = await postMessage(goods.value.goodsId, payload)
    if (res.data.message) ElMessage.info(res.data.message)
    else ElMessage.success('留言发表成功')
    draft.value = ''
    cancelReply()
    await fetchMessages()
  } catch { /* 拦截器已提示 */ } finally {
    posting.value = false
  }
}

function openReport(type) {
  if (needLogin()) return
  reportTargetType.value = type
  reportReason.value = null
  reportNote.value = ''
  reportVisible.value = true
}

async function submitReport() {
  if (!reportReason.value) { ElMessage.warning('请选择举报原因'); return }
  reporting.value = true
  try {
    const targetId = reportTargetType.value === 1 ? goods.value.goodsId : seller.value.userId
    await report({ targetType: reportTargetType.value, targetId, reason: reportReason.value, note: reportNote.value.trim() })
    ElMessage.success('举报已受理，将于24小时内处置')
    reportVisible.value = false
  } catch { /* 拦截器已提示 */ } finally {
    reporting.value = false
  }
}

function order() {
  if (needLogin()) return
  if (isOwner.value) { ElMessage.warning('不能预约自己发布的商品'); return }
  orderDate.value = null
  orderSlot.value = null
  orderSlots.value = []
  orderRemark.value = ''
  orderVisible.value = true
}

function onOrderDate(date) {
  const c = candidates.value.find(x => x.date === date)
  orderSlots.value = c ? c.slots : []
  orderSlot.value = null
}

async function submitOrder() {
  if (!orderDate.value) { ElMessage.warning('请选择面交日期'); return }
  if (orderSlot.value == null) { ElMessage.warning('请选择面交时段'); return }
  submitting.value = true
  try {
    const res = await createOrder({
      goodsId: goods.value.goodsId,
      meetDate: orderDate.value,
      slotSeq: orderSlot.value,
      remark: orderRemark.value.trim()
    })
    ElMessage.success(res.data.message || '下单成功，等待卖家确认')
    orderVisible.value = false
    router.push('/orders')
  } catch (err) {
    // 2006 已有未完结订单：引导跳转订单中心
    if (err?.data?.orderId) router.push('/orders')
  } finally {
    submitting.value = false
  }
}

onMounted(() => { loadDict(); fetchDetail() })
</script>

<style scoped>
.back { margin-bottom: 16px; }
.status-alert { margin-bottom: 16px; }
.slide { width: 100%; height: 100%; object-fit: cover; }
.no-img { height: 320px; display: flex; align-items: center; justify-content: center; font-size: 48px; color: #c0c4cc; background: #f5f7fa; }
.title { margin: 0 0 12px; }
.price-row { display: flex; align-items: center; gap: 10px; margin-bottom: 16px; }
.price { color: #f56c6c; font-size: 24px; font-weight: 700; }
.meta { margin-bottom: 12px; }
.seller { display: flex; gap: 20px; }
.action { margin-top: 20px; display: flex; gap: 12px; }
.lower { margin-top: 16px; }
.desc { white-space: pre-wrap; color: #606266; }
.slot-list { list-style: none; padding: 0; margin: 0; }
.slot-list li { padding: 4px 0; }
.cand-slot { padding: 2px 0; }
.block { color: #909399; }
.msg-card { margin-top: 16px; }
.msg-item { padding: 10px 0; border-bottom: 1px solid #f2f6fc; }
.msg-head { display: flex; align-items: center; gap: 12px; }
.msg-nick { font-weight: 600; }
.msg-time { color: #909399; font-size: 12px; }
.msg-content { margin: 6px 0; color: #303133; }
.reply-tip { margin-bottom: 8px; color: #606266; }
.msg-submit { margin-top: 10px; text-align: right; }
</style>
