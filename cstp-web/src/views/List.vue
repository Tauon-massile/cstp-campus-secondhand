<template>
  <div class="list-page">
    <el-card class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" maxlength="20" clearable placeholder="标题或描述" style="width: 180px" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.category" clearable placeholder="全部分类" style="width: 130px">
            <el-option v-for="d in categories" :key="d.code" :label="d.name" :value="Number(d.code)" />
          </el-select>
        </el-form-item>
        <el-form-item label="成色">
          <el-select v-model="query.condition" clearable placeholder="全部成色" style="width: 120px">
            <el-option v-for="d in conditions" :key="d.code" :label="d.name" :value="Number(d.code)" />
          </el-select>
        </el-form-item>
        <el-form-item label="价格">
          <el-input v-model="query.priceMin" placeholder="下限" style="width: 90px" />
          <span class="sep">—</span>
          <el-input v-model="query.priceMax" placeholder="上限" style="width: 90px" />
        </el-form-item>
        <el-form-item label="排序">
          <el-select v-model="query.sort" style="width: 150px">
            <el-option label="最新发布" value="publish_desc" />
            <el-option label="最早发布" value="publish_asc" />
            <el-option label="价格从低到高" value="price_asc" />
            <el-option label="价格从高到低" value="price_desc" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button type="success" @click="$router.push('/publish')">发布闲置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="!loading && rows.length === 0" class="empty">
      <el-empty :description="suggestion || '暂无在售商品'">
        <el-button type="primary" @click="$router.push('/publish')">发布闲置</el-button>
      </el-empty>
    </el-card>

    <el-row v-else :gutter="16" v-loading="loading">
      <el-col v-for="g in rows" :key="g.goodsId" :xs="24" :sm="12" :md="8" :lg="6" class="col">
        <el-card class="goods-card" shadow="hover" @click="open(g.goodsId)">
          <div class="cover">
            <img v-if="g.cover" :src="g.cover" :alt="g.title" loading="lazy" />
            <el-icon v-else class="no-img"><Picture /></el-icon>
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
        </el-card>
      </el-col>
    </el-row>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total"
        :page-size="query.size" :current-page="query.page" @current-change="onPage" />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Picture } from '@element-plus/icons-vue'
import { getGoodsList } from '../api/goods'
import { getDict } from '../api/dict'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const suggestion = ref(null)

const conditions = ref([])
const categories = ref([])

async function loadDict() {
  try {
    const [c, cat] = await Promise.all([getDict('condition'), getDict('category')])
    conditions.value = c.data
    categories.value = cat.data
  } catch { /* 字典失败不阻断列表 */ }
}

const query = reactive({
  keyword: '',
  category: null,
  condition: null,
  priceMin: '',
  priceMax: '',
  sort: 'publish_desc',
  page: 1,
  size: 20
})

async function fetchList() {
  loading.value = true
  try {
    const params = {
      keyword: query.keyword || null,
      category: query.category,
      condition: query.condition,
      priceMin: query.priceMin === '' ? null : query.priceMin,
      priceMax: query.priceMax === '' ? null : query.priceMax,
      sort: query.sort,
      page: query.page,
      size: query.size
    }
    const res = await getGoodsList(params)
    rows.value = res.data.list
    total.value = res.data.total
    suggestion.value = res.data.suggestion
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  fetchList()
}
function reset() {
  Object.assign(query, { keyword: '', category: null, condition: null, priceMin: '', priceMax: '', sort: 'publish_desc', page: 1 })
  fetchList()
}
function onPage(p) {
  query.page = p
  fetchList()
}
function open(id) {
  router.push(`/goods/${id}`)
}

onMounted(() => { loadDict(); fetchList() })
</script>

<style scoped>
.col { margin-bottom: 16px; }
.filter-card { margin-bottom: 16px; }
.sep { margin: 0 6px; }
.goods-card { cursor: pointer; }
.cover { height: 150px; display: flex; align-items: center; justify-content: center; background: #f5f7fa; border-radius: 6px; overflow: hidden; }
.cover img { width: 100%; height: 100%; object-fit: cover; }
.no-img { font-size: 40px; color: #c0c4cc; }
.title { margin: 10px 0 6px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.meta { display: flex; justify-content: space-between; align-items: center; }
.meta.sub { margin-top: 4px; color: #909399; font-size: 13px; }
.price { color: #f56c6c; font-weight: 700; font-size: 16px; }
.tag { color: #909399; font-size: 12px; }
.empty { margin-top: 24px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }

/* 窄屏下筛选项纵向堆叠，输入框占满宽度 */
@media (max-width: 768px) {
  .filter-card :deep(.el-form-item) {
    width: 100%;
    margin-right: 0;
  }
  .filter-card :deep(.el-input),
  .filter-card :deep(.el-select) {
    width: 100% !important;
  }
}
</style>
