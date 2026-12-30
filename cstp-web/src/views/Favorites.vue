<template>
  <div class="fav-page">
    <el-card class="head">
      <h2>我的收藏</h2>
    </el-card>

    <el-empty v-if="!loading && rows.length === 0" description="还没有收藏商品">
      <el-button type="primary" @click="$router.push('/list')">去逛逛</el-button>
    </el-empty>

    <el-row v-else :gutter="16" v-loading="loading">
      <el-col v-for="g in rows" :key="g.goodsId" :xs="24" :sm="12" :md="8" :lg="6" class="col">
        <el-card class="goods-card" :class="{ inactive: g.status !== 0 }" shadow="hover" @click="open(g.goodsId)">
          <div class="cover">
            <img v-if="g.cover" :src="g.cover" :alt="g.title" loading="lazy" />
            <el-icon v-else class="no-img"><Picture /></el-icon>
            <el-tag v-if="g.status !== 0" class="status-tag" type="warning">{{ statusText(g.status) }}</el-tag>
          </div>
          <div class="title">{{ g.title }}</div>
          <div class="meta">
            <span class="price">¥{{ g.price }}</span>
            <span class="tag">{{ g.conditionName }}</span>
          </div>
          <div class="meta sub">
            <span>{{ g.categoryName }}</span>
            <span>{{ g.landmarkName || g.landmark }}</span>
          </div>
          <div class="fav-actions" @click.stop>
            <el-button link type="danger" size="small" @click="remove(g)">取消收藏</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total"
        :page-size="20" :current-page="page" @current-change="onPage" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Picture } from '@element-plus/icons-vue'
import { getFavorites, unfavoriteGoods } from '../api/interaction'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)

const STATUS = { 0: '在售', 1: '已售出', 2: '已下架', 3: '已过期', 4: '已预订' }
function statusText(s) { return STATUS[s] || '' }

async function fetchList() {
  loading.value = true
  try {
    const res = await getFavorites({ page: page.value })
    rows.value = res.data.list
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function onPage(p) {
  page.value = p
  fetchList()
}

function open(id) {
  router.push(`/goods/${id}`)
}

async function remove(g) {
  try {
    await unfavoriteGoods(g.goodsId)
    ElMessage.success('已取消收藏')
    fetchList()
  } catch { /* 拦截器已提示 */ }
}

onMounted(fetchList)
</script>

<style scoped>
.col { margin-bottom: 16px; }
.head { margin-bottom: 16px; }
.goods-card { cursor: pointer; }
.goods-card.inactive { opacity: 0.55; }
.cover { position: relative; height: 150px; display: flex; align-items: center; justify-content: center; background: #f5f7fa; border-radius: 6px; overflow: hidden; }
.cover img { width: 100%; height: 100%; object-fit: cover; }
.no-img { font-size: 40px; color: #c0c4cc; }
.status-tag { position: absolute; top: 8px; left: 8px; }
.title { margin: 10px 0 6px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.meta { display: flex; justify-content: space-between; align-items: center; }
.meta.sub { margin-top: 4px; color: #909399; font-size: 13px; }
.price { color: #f56c6c; font-weight: 700; font-size: 16px; }
.tag { color: #909399; font-size: 12px; }
.fav-actions { margin-top: 6px; text-align: right; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>
