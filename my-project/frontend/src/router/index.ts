import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '登录' }
    },
    {
      path: '/',
      component: () => import('@/layout/AppLayout.vue'),
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('@/views/DashboardView.vue'),
          meta: { title: '数据看板' }
        },
        {
          path: 'stores',
          name: 'stores',
          component: () => import('@/views/stores/StoreListView.vue'),
          meta: { title: '门店数据' }
        },
        {
          path: 'tags',
          name: 'tags',
          component: () => import('@/views/tags/TagListView.vue'),
          meta: { title: '标签管理' }
        },
        {
          path: 'suppliers',
          name: 'suppliers',
          component: () => import('@/views/suppliers/SupplierListView.vue'),
          meta: { title: '供应商管理' }
        },
        {
          path: 'materials',
          name: 'materials',
          component: () => import('@/views/goods/GoodsListView.vue'),
          meta: { title: '商品中心管理' }
        },
        {
          path: 'packages',
          name: 'packages',
          component: () => import('@/views/packages/PackageListView.vue'),
          meta: { title: '推荐包管理' }
        },
        {
          path: 'shop',
          name: 'shop',
          component: () => import('@/views/shop/ShopView.vue'),
          meta: { title: '我要报货' }
        },
        {
          path: 'cart',
          name: 'cart',
          component: () => import('@/views/shop/ShopCartView.vue'),
          meta: { title: '购物车' }
        },
        {
          path: 'orders',
          name: 'orders',
          component: () => import('@/views/orders/OrderListView.vue'),
          meta: { title: '订单中心' }
        },
        {
          path: 'dishes',
          name: 'dishes',
          component: () => import('@/views/dishes/DishListView.vue'),
          meta: { title: '菜品管理' }
        },
        {
          path: 'rating',
          name: 'rating',
          component: () => import('@/views/rating/RatingView.vue'),
          meta: { title: '供应商评价' }
        },
        {
          path: 'system/users',
          name: 'system-users',
          component: () => import('@/views/system/UserListView.vue'),
          meta: { title: '用户管理' }
        },
        {
          path: 'system/depts',
          name: 'system-depts',
          component: () => import('@/views/system/DeptView.vue'),
          meta: { title: '组织管理' }
        },
        {
          path: 'system/roles',
          name: 'system-roles',
          component: () => import('@/views/system/RoleView.vue'),
          meta: { title: '角色管理' }
        },
        {
          path: 'system/menus',
          name: 'system-menus',
          component: () => import('@/views/system/MenuView.vue'),
          meta: { title: '菜单管理' }
        },
        {
          // 业务页面按菜单动态落地，后续逐个替换为真实页面
          path: ':pathMatch(.*)*',
          name: 'placeholder',
          component: () => import('@/views/PlaceholderView.vue')
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { public: true, title: '页面不存在' }
    }
  ]
})

router.beforeEach(async to => {
  const auth = useAuthStore()
  document.title = to.meta.title ? `${to.meta.title} - 品牌物料管理系统` : '品牌物料管理系统'

  if (to.meta.public) {
    if (to.name === 'login' && auth.isLoggedIn) {
      return { path: '/dashboard' }
    }
    return true
  }

  if (!auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  try {
    await auth.ensureProfile()
  } catch {
    auth.logout()
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.name === 'placeholder') {
    const menu = auth.menus.find(item => item.path === to.path)
    to.meta.title = menu?.menuName ?? '功能页面'
    document.title = `${to.meta.title} - 品牌物料管理系统`
  }
  return true
})

export default router
