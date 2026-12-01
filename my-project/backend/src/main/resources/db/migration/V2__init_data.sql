-- =====================================================================
-- V2: 初始化数据（角色、菜单与按钮、角色权限、字典）
-- 依据: 需求文档 V1.2 第四章权限矩阵 + 评审确认单（Q-01~Q-24）
-- 账号: 不预置用户，管理员账号由部署脚本/初始化程序创建
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 角色（9 类角色 + 工厂子账号 + 系统管理员）
-- ---------------------------------------------------------------------
INSERT INTO `sys_role` (`id`, `role_code`, `role_name`, `data_scope`, `sort`, `remark`) VALUES
(1, 'store',     '门店',          'store',    1,  '仅本门店数据'),
(2, 'coach',     '教练',          'team',     2,  '所辖门店数据'),
(3, 'rmkt',      '区域市场部',    'region',   3,  '管辖区域数据'),
(4, 'gmkt',      '集团市场部',    'all',      4,  '全国数据'),
(5, 'design',    '设计部',        'all',      5,  '物料/公告/推荐包/文件'),
(6, 'media',     '媒介采购部',    'all',      6,  '物料审核/供应商/对账'),
(7, 'fin',       '财务共享中心',  'all',      7,  '对账只读/财务确认'),
(8, 'supplier',  '供应商',        'supplier', 8,  '本供应商数据'),
(9, 'factory',   '工厂',          'supplier', 9,  '供应商子账号：上传全家福/发货/添加物流'),
(10, 'admin',    '系统管理员',    'all',      99, '系统配置与全量数据');

-- ---------------------------------------------------------------------
-- 2. 菜单（16 个，含「菜单管理」）
-- ---------------------------------------------------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`) VALUES
(1,  0, 'dashboard',  '数据看板',     'menu', '/dashboard', 'dashboard:view', 1),
(2,  0, 'todo',       '我的待办',     'menu', '/todo',      'todo:view',      2),
(3,  0, 'orders',     '订单中心',     'menu', '/orders',    'order:view',     3),
(4,  0, 'notice',     '公告管理',     'menu', '/notices',   'notice:view',    4),
(5,  0, 'shop',       '我要报货',     'menu', '/shop',      'shop:view',      5),
(6,  0, 'cart',       '购物车',       'menu', '/cart',      'cart:view',      6),
(7,  0, 'materials',  '商品中心管理', 'menu', '/materials', 'goods:view',     7),
(8,  0, 'packages',   '推荐包管理',   'menu', '/packages',  'package:view',   8),
(9,  0, 'suppliers',  '供应商管理',   'menu', '/suppliers', 'supplier:view',  9),
(10, 0, 'rating',     '供应商评价',   'menu', '/rating',    'rating:view',   10),
(11, 0, 'recon',      '对账单',       'menu', '/recon',     'recon:view',    11),
(12, 0, 'stores',     '门店数据',     'menu', '/stores',    'store:view',    12),
(13, 0, 'dishes',     '菜品管理',     'menu', '/dishes',    'dish:view',     13),
(14, 0, 'tags',       '标签管理',     'menu', '/tags',      'tag:view',      14),
(15, 0, 'files',      '文件中心',     'menu', '/files',     'file:view',     15),
(16, 0, 'menu-mgmt',  '菜单管理',     'menu', '/menus',     'menu:view',     16);

-- ---------------------------------------------------------------------
-- 3. 按钮权限（按钮挂在对应菜单下）
-- ---------------------------------------------------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_code`, `menu_name`, `menu_type`, `perm_code`, `sort`) VALUES
(101, 7,  'goods:create',        '新增物料',     'button', 'goods:create',        1),
(102, 7,  'goods:edit',          '编辑物料',     'button', 'goods:edit',          2),
(103, 7,  'goods:delete',        '删除物料',     'button', 'goods:delete',        3),
(104, 7,  'goods:audit',         '审核物料',     'button', 'goods:audit',         4),
(105, 7,  'goods:shelf',         '上架/下架',    'button', 'goods:shelf',         5),
(106, 7,  'goods:import',        '批量导入',     'button', 'goods:import',        6),
(107, 7,  'goods:relate-store',  '关联门店',     'button', 'goods:relate-store',  7),
(108, 7,  'goods:relate-sub',    '关联子物料',   'button', 'goods:relate-sub',    8),
(111, 8,  'package:create',      '新建推荐包',   'button', 'package:create',      1),
(112, 8,  'package:edit',        '编辑推荐包',   'button', 'package:edit',        2),
(113, 8,  'package:shelf',       '上下架',       'button', 'package:shelf',       3),
(121, 9,  'supplier:create',     '新增供应商',   'button', 'supplier:create',     1),
(122, 9,  'supplier:edit',       '编辑供应商',   'button', 'supplier:edit',       2),
(123, 9,  'supplier:enable',     '启用/停用',    'button', 'supplier:enable',     3),
(131, 11, 'recon:handle',        '对账处理',     'button', 'recon:handle',        1),
(132, 11, 'recon:feedback',      '标记反馈',     'button', 'recon:feedback',      2),
(133, 11, 'recon:invoice',       '上传发票',     'button', 'recon:invoice',       3),
(134, 11, 'recon:push',          '推送财务',     'button', 'recon:push',          4),
(141, 3,  'order:create',        '新建报货',     'button', 'order:create',        1),
(142, 3,  'order:edit',          '编辑订单',     'button', 'order:edit',          2),
(143, 3,  'order:delete',        '删除订单',     'button', 'order:delete',        3),
(144, 3,  'order:export',        '导出订单',     'button', 'order:export',        4),
(145, 3,  'order:accept',        '接单',         'button', 'order:accept',        5),
(146, 3,  'order:ship',          '确认发货',     'button', 'order:ship',          6),
(147, 3,  'order:add-logistics', '添加物流',     'button', 'order:add-logistics', 7),
(148, 3,  'order:upload-receipt','上传签收单',   'button', 'order:upload-receipt',8),
(149, 3,  'order:sign',          '门店签收',     'button', 'order:sign',          9),
(151, 12, 'store:create',        '新增门店',     'button', 'store:create',        1),
(152, 12, 'store:edit',          '编辑门店',     'button', 'store:edit',          2),
(153, 12, 'store:delete',        '删除门店',     'button', 'store:delete',        3),
(161, 4,  'notice:create',       '新增公告',     'button', 'notice:create',       1),
(162, 4,  'notice:edit',         '编辑公告',     'button', 'notice:edit',         2),
(163, 4,  'notice:shelf',        '上下架',       'button', 'notice:shelf',        3),
(171, 15, 'file:create',         '上传文件',     'button', 'file:create',         1),
(172, 15, 'file:shelf',          '上下架',       'button', 'file:shelf',          2),
(181, 14, 'tag:create',          '新增标签',     'button', 'tag:create',          1),
(191, 13, 'dish:create',         '新增菜品',     'button', 'dish:create',         1),
(201, 5,  'shop:cart',           '加入购物车',   'button', 'shop:cart',           1),
(202, 6,  'cart:order',          '生成订单',     'button', 'cart:order',          1),
(211, 10, 'rating:submit',       '提交评价',     'button', 'rating:submit',       1);

-- ---------------------------------------------------------------------
-- 4. 角色-菜单权限（按需求文档 §4.2 矩阵）
--    edit = 可操作；view = 只读
-- ---------------------------------------------------------------------
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`) VALUES
-- 门店
(1, 1, 'edit'), (1, 2, 'edit'), (1, 3, 'edit'), (1, 5, 'edit'), (1, 6, 'edit'),
(1, 8, 'view'), (1, 10, 'edit'), (1, 12, 'view'), (1, 15, 'view'),
-- 教练
(2, 1, 'edit'), (2, 2, 'edit'), (2, 3, 'edit'), (2, 10, 'edit'), (2, 12, 'view'), (2, 15, 'view'),
-- 区域市场部
(3, 1, 'edit'), (3, 2, 'edit'), (3, 3, 'edit'), (3, 5, 'edit'), (3, 6, 'edit'),
(3, 7, 'view'), (3, 8, 'edit'), (3, 10, 'edit'), (3, 11, 'view'), (3, 12, 'edit'),
(3, 13, 'edit'), (3, 14, 'edit'), (3, 15, 'view'), (3, 16, 'view'),
-- 集团市场部
(4, 1, 'edit'), (4, 2, 'edit'), (4, 3, 'edit'), (4, 5, 'edit'), (4, 6, 'edit'),
(4, 7, 'view'), (4, 8, 'edit'), (4, 10, 'edit'), (4, 11, 'view'), (4, 12, 'edit'),
(4, 13, 'edit'), (4, 14, 'edit'), (4, 15, 'view'), (4, 16, 'view'),
-- 设计部
(5, 1, 'edit'), (5, 2, 'edit'), (5, 3, 'edit'), (5, 4, 'edit'), (5, 7, 'edit'),
(5, 8, 'edit'), (5, 9, 'view'), (5, 10, 'edit'), (5, 11, 'edit'), (5, 12, 'edit'),
(5, 13, 'edit'), (5, 14, 'view'), (5, 15, 'edit'), (5, 16, 'view'),
-- 媒介采购部
(6, 1, 'edit'), (6, 2, 'edit'), (6, 3, 'edit'), (6, 7, 'edit'), (6, 9, 'edit'),
(6, 10, 'edit'), (6, 11, 'edit'), (6, 12, 'view'), (6, 15, 'view'),
-- 财务共享中心
(7, 1, 'edit'), (7, 2, 'edit'), (7, 3, 'edit'), (7, 10, 'edit'), (7, 11, 'view'),
(7, 12, 'view'), (7, 15, 'view'),
-- 供应商
(8, 1, 'edit'), (8, 2, 'edit'), (8, 3, 'edit'), (8, 7, 'edit'), (8, 11, 'edit'),
(8, 12, 'edit'), (8, 14, 'edit'), (8, 15, 'view'),
-- 工厂（供应商子账号）
(9, 1, 'edit'), (9, 2, 'edit'), (9, 3, 'edit'),
-- 系统管理员
(10, 1, 'edit'), (10, 2, 'edit'), (10, 3, 'edit'), (10, 4, 'edit'), (10, 5, 'edit'),
(10, 6, 'edit'), (10, 7, 'edit'), (10, 8, 'edit'), (10, 9, 'edit'), (10, 10, 'edit'),
(10, 11, 'edit'), (10, 12, 'edit'), (10, 13, 'edit'), (10, 14, 'edit'), (10, 15, 'edit'),
(10, 16, 'edit');

-- 按钮权限按角色精确授予（避免「菜单可编辑」导致审核/上下架等越权）
-- 报货与购物车
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('shop:cart', 'cart:order')
WHERE r.`role_code` IN ('store', 'rmkt', 'gmkt', 'admin');

-- 订单创建/编辑/删除
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('order:create', 'order:edit', 'order:delete')
WHERE r.`role_code` IN ('store', 'rmkt', 'gmkt', 'admin');

-- 订单导出
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` = 'order:export'
WHERE r.`role_code` IN ('store', 'coach', 'rmkt', 'gmkt', 'design', 'media', 'fin', 'supplier', 'admin');

-- 履约操作：接单 / 发货 / 添加物流 / 上传签收单 / 门店签收
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'order:accept'
WHERE r.`role_code` IN ('supplier', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('order:ship', 'order:add-logistics')
WHERE r.`role_code` IN ('supplier', 'factory', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'order:upload-receipt'
WHERE r.`role_code` IN ('supplier', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'order:sign'
WHERE r.`role_code` IN ('store', 'admin');

-- 物料维护 / 审核 / 上下架
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('goods:create', 'goods:edit', 'goods:import', 'goods:relate-store', 'goods:relate-sub')
WHERE r.`role_code` IN ('design', 'media', 'supplier', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'goods:audit'
WHERE r.`role_code` IN ('media', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'goods:delete'
WHERE r.`role_code` IN ('design', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'goods:shelf'
WHERE r.`role_code` IN ('design', 'admin');

-- 推荐包
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('package:create', 'package:edit', 'package:shelf')
WHERE r.`role_code` IN ('design', 'rmkt', 'gmkt', 'admin');

-- 供应商
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('supplier:create', 'supplier:edit', 'supplier:enable')
WHERE r.`role_code` IN ('media', 'admin');

-- 对账
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'recon:handle'
WHERE r.`role_code` IN ('supplier', 'design', 'media', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'recon:feedback'
WHERE r.`role_code` IN ('supplier', 'design', 'media', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'recon:invoice'
WHERE r.`role_code` IN ('supplier', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'recon:push'
WHERE r.`role_code` IN ('media', 'admin');

-- 门店维护
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('store:create', 'store:edit', 'store:delete')
WHERE r.`role_code` IN ('rmkt', 'gmkt', 'design', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'store:edit'
WHERE r.`role_code` IN ('supplier');

-- 公告
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m
  ON m.`menu_code` IN ('notice:create', 'notice:edit', 'notice:shelf')
WHERE r.`role_code` IN ('design', 'admin');

-- 文件
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'file:create'
WHERE r.`role_code` IN ('design', 'supplier', 'rmkt', 'gmkt', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'file:shelf'
WHERE r.`role_code` IN ('design', 'admin');

-- 标签 / 菜品
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'tag:create'
WHERE r.`role_code` IN ('rmkt', 'gmkt', 'design', 'supplier', 'admin');
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'dish:create'
WHERE r.`role_code` IN ('design', 'rmkt', 'gmkt', 'admin');

-- 评价
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'rating:submit'
WHERE r.`role_code` IN ('store', 'coach', 'rmkt', 'gmkt', 'design', 'media', 'fin', 'admin');

-- ---------------------------------------------------------------------
-- 5. 字典
-- ---------------------------------------------------------------------
INSERT INTO `sys_dict_type` (`type_code`, `type_name`, `remark`) VALUES
('project_type',  '项目类型',       '13 类，不含售后补发'),
('order_status',  '订单状态',       '16 态'),
('order_kind',    '订单类型',       '正常单/售后单/超时单'),
('order_stage',   '订单阶段',       '报货/履约/对账/完结'),
('store_status',  '门店状态',       NULL),
('store_mode',    '门店模式',       NULL),
('store_type',    '门店类型',       NULL),
('recon_status',  '对账状态',       '6 态 + 反馈处理中'),
('invoice_status','发票状态',       NULL),
('goods_type',    '物料类型',       NULL),
('audit_status',  '物料审核状态',   NULL),
('shelf_status',  '上下架状态',     NULL),
('ship_mode',     '物流方式',       NULL),
('evaluate_grade','评价等级',       NULL);

SET @t_project := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'project_type');
SET @t_ostatus := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'order_status');
SET @t_okind   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'order_kind');
SET @t_ostage  := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'order_stage');
SET @t_sstatus := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'store_status');
SET @t_smode   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'store_mode');
SET @t_stype   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'store_type');
SET @t_recon   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'recon_status');
SET @t_invoice := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'invoice_status');
SET @t_gtype   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'goods_type');
SET @t_audit   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'audit_status');
SET @t_shelf   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'shelf_status');
SET @t_ship    := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'ship_mode');
SET @t_grade   := (SELECT `id` FROM `sys_dict_type` WHERE `type_code` = 'evaluate_grade');

-- 项目类型（13 类）
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_project, 'REGION_MKT',       '区域营销活动', 1),
(@t_project, 'NATIONAL_MKT',     '全国营销活动', 2),
(@t_project, 'TRIAL_OPENING',    '试营业物料',   3),
(@t_project, 'OPENING',          '开业物料',     4),
(@t_project, 'SINGLE_STORE_MKT', '单店营销活动', 5),
(@t_project, 'REGION',           '区域',         6),
(@t_project, 'SPECIAL',          '特殊需求',     7),
(@t_project, 'NATIONAL_DISH',    '全国菜品上新', 8),
(@t_project, 'REGION_DISH',      '区域菜品上新', 9),
(@t_project, 'STORE_ORDER',      '店铺订购',     10),
(@t_project, 'NEW_STORE_ORDER',  '新店订购',     11),
(@t_project, 'EVENT_MATERIAL',   '活动物料',     12),
(@t_project, 'REGION_EVENT',     '区域活动',     13);

-- 订单状态（16 态）
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_ostatus, 'PENDING_ACCEPT',        '待接单',           1),
(@t_ostatus, 'ACCEPTED',              '已接单',           2),
(@t_ostatus, 'PRODUCING',             '生产中',           3),
(@t_ostatus, 'PENDING_SHIP',          '待发货',           4),
(@t_ostatus, 'SHIPPED',               '已发货',           5),
(@t_ostatus, 'PENDING_SIGN',          '待签收',           6),
(@t_ostatus, 'PENDING_AFTER_CONFIRM', '待售后确认',       7),
(@t_ostatus, 'PENDING_AFTER_HANDLE',  '待售后处理',       8),
(@t_ostatus, 'PENDING_SIGN_RECEIPT',  '待上传签收单',     9),
(@t_ostatus, 'PENDING_SUPPLIER_RECON','待供应商对账',     10),
(@t_ostatus, 'PENDING_DESIGN_RECON',  '待设计部对账',     11),
(@t_ostatus, 'PENDING_MEDIA_RECON',   '待媒介采购部对账', 12),
(@t_ostatus, 'PENDING_INVOICE',       '待供应商开票（确认）', 13),
(@t_ostatus, 'PENDING_PUSH_FIN',      '待媒介采购部推送财务', 14),
(@t_ostatus, 'PENDING_SUPPLIER_HANDLE','待供应商处理',    15),
(@t_ostatus, 'COMPLETED',              '已完成',           16);

-- 订单类型（3 值，确认保留）
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_okind, 'normal',    '正常单', 1),
(@t_okind, 'after_sale','售后单', 2),
(@t_okind, 'overtime',  '超时单', 3);

-- 订单阶段
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_ostage, 'requisition', '报货', 1),
(@t_ostage, 'fulfillment', '履约', 2),
(@t_ostage, 'recon',       '对账', 3),
(@t_ostage, 'completed',   '完结', 4);

-- 门店状态
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_sstatus, 'OPEN',        '营业中',   1),
(@t_sstatus, 'PENDING_OPEN','新店待开', 2),
(@t_sstatus, 'PREPARING',   '筹备中',   3),
(@t_sstatus, 'RENOVATING',  '重装中',   4),
(@t_sstatus, 'CLOSED',      '已闭店',   5);

-- 门店模式
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_smode, 'NORMAL',  '常规', 1),
(@t_smode, 'EXPRESS', '极速', 2),
(@t_smode, 'GROUP',   '团餐', 3);

-- 门店类型
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_stype, 'SUPER_MEMBER', '超级会员店', 1),
(@t_stype, 'STANDARD',     '标准店',     2),
(@t_stype, 'FLAGSHIP',     '旗舰店',     3);

-- 对账状态（6 态 + 反馈处理中）
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_recon, 'PENDING_SUPPLIER', '待供应商对账',       1),
(@t_recon, 'PENDING_DESIGN',   '待设计部对账',       2),
(@t_recon, 'PENDING_MEDIA',    '待媒介采购部对账',   3),
(@t_recon, 'PENDING_INVOICE',  '待供应商开票（确认）', 4),
(@t_recon, 'PENDING_PUSH',     '待媒介采购部推送财务', 5),
(@t_recon, 'COMPLETED',        '已完成',             6),
(@t_recon, 'FEEDBACK',         '反馈处理中',         7);

-- 发票状态
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_invoice, 'none',      '未开票', 1),
(@t_invoice, 'uploaded',  '已上传', 2),
(@t_invoice, 'confirmed', '已确认', 3),
(@t_invoice, 'rejected',  '已驳回', 4);

-- 物料类型
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_gtype, 'regular', '常规物料', 1),
(@t_gtype, 'custom',  '定制物料', 2);

-- 审核状态
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_audit, 'unaudited', '待审核', 1),
(@t_audit, 'audited',   '已审核', 2);

-- 上下架状态
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_shelf, 'onshelf',  '已上架', 1),
(@t_shelf, 'offshelf', '已下架', 2);

-- 物流方式
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_ship, 'self',    '自配送', 1),
(@t_ship, 'express', '快递',   2);

-- 评价等级
INSERT INTO `sys_dict_item` (`type_id`, `item_value`, `item_label`, `sort`) VALUES
(@t_grade, 'excellent', '优秀',   1),
(@t_grade, 'good',      '良好',   2),
(@t_grade, 'normal',    '一般',   3),
(@t_grade, 'improve',   '待改进', 4);
