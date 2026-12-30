<template>
  <el-container style="min-height:100vh">
    <el-header class="bar" height="56px">
      <div class="bar-left">
        <span class="brand" @click="router.push('/')">校园二手物品交易平台</span>
        <span class="brand-sub">CSTP</span>
      </div>

      <nav class="nav desktop">
        <router-link v-for="item in navItems" :key="item.to" :to="item.to" class="nav-link">
          {{ item.label }}
        </router-link>
      </nav>

      <div class="account desktop">
        <template v-if="isLoggedIn">
          <span class="nick">{{ profile?.nickname || '我的' }}</span>
          <el-button link class="logout" @click="onLogout">退出</el-button>
        </template>
        <template v-else>
          <router-link to="/login" class="nav-link">登录</router-link>
          <router-link to="/register" class="nav-link">注册</router-link>
        </template>
      </div>

      <el-button class="menu-btn" text @click="drawer = true">
        <el-icon><Menu /></el-icon>
      </el-button>
    </el-header>

    <el-drawer v-model="drawer" title="导航菜单" direction="rtl" size="260px">
      <div class="drawer-links">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="drawer-link"
          @click="drawer = false"
        >
          {{ item.label }}
        </router-link>
        <template v-if="isLoggedIn">
          <div class="drawer-divider" />
          <span class="drawer-nick">{{ profile?.nickname || '我的' }}</span>
          <el-button link type="primary" @click="onLogout">退出登录</el-button>
        </template>
        <template v-else>
          <router-link to="/login" class="drawer-link" @click="drawer = false">登录</router-link>
          <router-link to="/register" class="drawer-link" @click="drawer = false">注册</router-link>
        </template>
      </div>
    </el-drawer>

    <el-main class="page-container">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Menu } from '@element-plus/icons-vue'
import { useAuth } from './composables/useAuth'
import { logout } from './api/auth'

const router = useRouter()
const { profile, isLoggedIn, isAdmin, clearSession } = useAuth()
const drawer = ref(false)

const navItems = computed(() => {
  const items = [
    { to: '/', label: '首页' },
    { to: '/list', label: '逛商品' }
  ]
  if (isLoggedIn.value) {
    items.push(
      { to: '/mine', label: '我的闲置' },
      { to: '/favorites', label: '我的收藏' },
      { to: '/orders', label: '我的订单' },
      { to: '/profile', label: '个人资料' }
    )
    if (isAdmin.value) items.push({ to: '/admin', label: '管理后台' })
  }
  return items
})

async function onLogout() {
  try {
    await logout()
  } catch {
    /* 接口异常不阻断本地退出 */
  }
  clearSession()
  ElMessage.success('已退出登录')
  drawer.value = false
  router.push('/login')
}
</script>

<style scoped>
.bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--cstp-primary);
  color: #fff;
  padding: 0 16px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.bar-left {
  display: flex;
  align-items: baseline;
  gap: 8px;
  cursor: pointer;
}

.brand {
  font-weight: 700;
  font-size: 16px;
}

.brand-sub {
  font-size: 12px;
  opacity: 0.8;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
}

.nav-link {
  color: #fff;
  margin-left: 14px;
  text-decoration: none;
  font-size: 14px;
  padding: 6px 2px;
  opacity: 0.9;
}

.nav-link:hover {
  opacity: 1;
}

/* 当前路由精确高亮 */
.nav-link.router-link-exact-active {
  opacity: 1;
  font-weight: 700;
  border-bottom: 2px solid #fff;
}

.account {
  display: flex;
  align-items: center;
  gap: 10px;
}

.nick {
  font-size: 14px;
}

.logout {
  color: #fff;
}

.menu-btn {
  display: none;
  color: #fff;
}

.drawer-links {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.drawer-link {
  color: var(--cstp-text);
  text-decoration: none;
  font-size: 15px;
}

.drawer-link.router-link-exact-active {
  color: var(--cstp-primary);
  font-weight: 700;
}

.drawer-divider {
  height: 1px;
  background: #ebeef5;
}

.drawer-nick {
  font-weight: 600;
}

@media (max-width: 820px) {
  .desktop {
    display: none;
  }
  .menu-btn {
    display: inline-flex;
  }
}
</style>
