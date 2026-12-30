<template>
  <div class="home">
    <section class="hero">
      <div class="hero-inner">
        <h1 class="hero-title">校园二手物品交易平台</h1>
        <p class="hero-sub">教材数码、生活用品、出行代步……同校当面交易，闲置流转更省心。</p>
        <p class="hero-hello" v-if="isLoggedIn && profile">
          欢迎回来，{{ profile.nickname }}（信用分 {{ profile.credit }}）
        </p>
        <div class="hero-actions">
          <el-button type="primary" size="large" @click="$router.push('/list')">浏览闲置</el-button>
          <el-button v-if="isLoggedIn" size="large" @click="$router.push('/publish')">发布闲置</el-button>
          <el-button v-else size="large" @click="$router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </section>

    <el-row :gutter="16" class="features">
      <el-col :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover">
          <div class="feature-icon">🤝</div>
          <h3>校园面交</h3>
          <p>按教学楼、图书馆、体育馆等地标约定面交，信息透明，避免异地邮寄风险。</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover">
          <div class="feature-icon">⭐</div>
          <h3>信用评价</h3>
          <p>成交后双方互评，信用分累计展示，交易记录可追溯，降低沟通成本。</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover">
          <div class="feature-icon">🛡️</div>
          <h3>举报与处置</h3>
          <p>违规商品或用户可一键举报，管理员审核后强制下架，维护平台环境。</p>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="quick" shadow="never">
      <h3>快捷入口</h3>
      <div class="quick-links">
        <router-link to="/list">逛一逛</router-link>
        <template v-if="isLoggedIn">
          <router-link to="/mine">我的闲置</router-link>
          <router-link to="/favorites">我的收藏</router-link>
          <router-link to="/orders">我的订单</router-link>
          <router-link to="/profile">个人资料</router-link>
        </template>
        <router-link v-if="isAdmin" to="/admin">管理后台</router-link>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { useAuth } from '../composables/useAuth'

const { profile, isLoggedIn, isAdmin } = useAuth()
</script>

<style scoped>
.home {
  max-width: 1100px;
  margin: 0 auto;
  padding: 16px;
}

.hero {
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  border-radius: var(--cstp-radius);
  color: #fff;
  padding: 48px 24px;
}

.hero-inner {
  max-width: 640px;
}

.hero-title {
  margin: 0 0 12px;
  font-size: 30px;
  font-weight: 700;
}

.hero-sub {
  margin: 0 0 8px;
  font-size: 16px;
  opacity: 0.92;
}

.hero-hello {
  margin: 0 0 20px;
  font-size: 14px;
  opacity: 0.9;
}

.hero-actions {
  margin-top: 24px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.features {
  margin-top: 16px;
}

.feature-card {
  text-align: center;
  height: 100%;
}

.feature-icon {
  font-size: 32px;
  margin-bottom: 8px;
}

.feature-card h3 {
  margin: 8px 0;
}

.feature-card p {
  color: var(--cstp-text-sub);
  font-size: 14px;
  line-height: 1.6;
}

.quick {
  margin-top: 16px;
}

.quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.quick-links a {
  color: var(--cstp-primary);
  text-decoration: none;
}

.quick-links a:hover {
  text-decoration: underline;
}
</style>
