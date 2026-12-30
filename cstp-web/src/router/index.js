import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import Profile from '../views/Profile.vue'
import Publish from '../views/Publish.vue'
import MyGoods from '../views/MyGoods.vue'
import List from '../views/List.vue'
import Detail from '../views/Detail.vue'
import Favorites from '../views/Favorites.vue'
import Orders from '../views/Orders.vue'
import NotFound from '../views/NotFound.vue'

const routes = [
  { path: '/', name: 'home', component: Home, meta: { title: '首页' } },
  { path: '/list', name: 'list', component: List, meta: { title: '逛商品' } },
  { path: '/goods/:id', name: 'detail', component: Detail, meta: { title: '商品详情' } },
  { path: '/mine', name: 'mine', component: MyGoods, meta: { auth: true, title: '我的闲置' } },
  { path: '/favorites', name: 'favorites', component: Favorites, meta: { auth: true, title: '我的收藏' } },
  { path: '/orders', name: 'orders', component: Orders, meta: { auth: true, title: '我的订单' } },
  { path: '/login', name: 'login', component: Login, meta: { title: '登录' } },
  { path: '/register', name: 'register', component: Register, meta: { title: '注册' } },
  { path: '/profile', name: 'profile', component: Profile, meta: { auth: true, title: '个人资料' } },
  { path: '/publish', name: 'publish', component: Publish, meta: { auth: true, title: '发布闲置' } },
  { path: '/admin', name: 'admin', component: () => import('../views/Admin.vue'), meta: { auth: true, admin: true, title: '管理后台' } },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: NotFound, meta: { title: '页面不存在' } }
]

const router = createRouter({ history: createWebHistory(), routes })

// 路由守卫：受保护页面未登录跳登录页；后台页仅管理员可进入
router.beforeEach(to => {
  const token = localStorage.getItem('cstp_token')
  if (to.meta.auth && !token) return { name: 'login' }
  const profile = JSON.parse(localStorage.getItem('cstp_profile') || 'null')
  if (to.meta.admin && (!profile || profile.role !== 1)) return { name: 'home' }
  if ((to.name === 'login' || to.name === 'register') && token) return { name: 'home' }
  return true
})

// 切换路由后：设置页面标题、回到顶部
router.afterEach(to => {
  document.title = to.meta.title ? `${to.meta.title} · CSTP` : '校园二手物品交易平台'
  window.scrollTo({ top: 0 })
})

export default router
