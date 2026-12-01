-- =====================================================================
-- 老乡鸡品牌物料管理系统 - 通用物料报货
-- V1: 表结构初始化（MySQL 8.0.x）
-- 依据: docs/数据库设计方案.md（v1.0，已按 2026-11-28 评审确认修订）
-- 约定: utf8mb4 / InnoDB / 逻辑删除 / 金额 decimal(12,2) / 时间 datetime(3)
-- 说明: 不建物理外键，关联字段均建索引；业务编号建唯一索引
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 一、系统与权限域（9 张）
-- ---------------------------------------------------------------------

CREATE TABLE `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  `real_name` VARCHAR(64) NOT NULL COMMENT '姓名',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `avatar_key` VARCHAR(255) DEFAULT NULL COMMENT '头像对象键',
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `parent_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '上级账号（工厂子账号指向供应商主账号）',
  `supplier_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '所属供应商',
  `store_no` VARCHAR(32) DEFAULT NULL COMMENT '所属门店（门店账号）',
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled' COMMENT 'enabled/disabled',
  `last_login_at` DATETIME(3) DEFAULT NULL COMMENT '最后登录时间',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role_code` (`role_code`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_store_no` (`store_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户（含工厂子账号）';

CREATE TABLE `sys_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(64) NOT NULL COMMENT '角色名称',
  `data_scope` VARCHAR(16) NOT NULL COMMENT 'all/region/team/store/supplier',
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';

CREATE TABLE `sys_user_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `role_id` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户-角色';

CREATE TABLE `sys_menu` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父级，0 为根',
  `menu_code` VARCHAR(64) NOT NULL COMMENT '菜单/按钮编码',
  `menu_name` VARCHAR(64) NOT NULL,
  `menu_type` VARCHAR(16) NOT NULL COMMENT 'menu/button',
  `path` VARCHAR(128) DEFAULT NULL COMMENT '前端路由',
  `perm_code` VARCHAR(64) DEFAULT NULL COMMENT '权限标识，如 goods:audit',
  `icon` VARCHAR(64) DEFAULT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `visible` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_menu_code` (`menu_code`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单与按钮';

CREATE TABLE `sys_role_menu` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role_id` BIGINT UNSIGNED NOT NULL,
  `menu_id` BIGINT UNSIGNED NOT NULL,
  `perm_level` VARCHAR(8) NOT NULL DEFAULT 'edit' COMMENT 'edit 可操作 / view 只读',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-菜单权限';

CREATE TABLE `sys_dict_type` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `type_code` VARCHAR(64) NOT NULL,
  `type_name` VARCHAR(64) NOT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='字典类型';

CREATE TABLE `sys_dict_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `type_id` BIGINT UNSIGNED NOT NULL,
  `item_value` VARCHAR(64) NOT NULL,
  `item_label` VARCHAR(128) NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_value` (`type_id`, `item_value`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='字典项';

CREATE TABLE `sys_operation_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `operator_id` BIGINT UNSIGNED DEFAULT NULL,
  `operator_name` VARCHAR(64) DEFAULT NULL,
  `module` VARCHAR(64) NOT NULL COMMENT '模块',
  `action` VARCHAR(64) NOT NULL COMMENT '动作',
  `biz_type` VARCHAR(32) DEFAULT NULL,
  `biz_id` VARCHAR(64) DEFAULT NULL,
  `before_json` JSON DEFAULT NULL,
  `after_json` JSON DEFAULT NULL,
  `ip` VARCHAR(45) DEFAULT NULL,
  `user_agent` VARCHAR(255) DEFAULT NULL,
  `trace_id` VARCHAR(64) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_operator_created` (`operator_id`, `created_at`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作审计日志';

CREATE TABLE `sys_attachment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `biz_type` VARCHAR(32) NOT NULL COMMENT '业务类型',
  `biz_id` VARCHAR(64) NOT NULL COMMENT '业务主键',
  `bucket` VARCHAR(64) DEFAULT NULL,
  `object_key` VARCHAR(255) NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `file_size` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '字节',
  `mime` VARCHAR(128) DEFAULT NULL,
  `uploader_id` BIGINT UNSIGNED DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  KEY `idx_object_key` (`object_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通用附件登记';

-- ---------------------------------------------------------------------
-- 二、主数据域（15 张）
-- ---------------------------------------------------------------------

CREATE TABLE `store` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL COMMENT '店铺编号',
  `store_name` VARCHAR(128) NOT NULL COMMENT '店铺名称',
  `province` VARCHAR(32) DEFAULT NULL,
  `city` VARCHAR(32) DEFAULT NULL,
  `district` VARCHAR(32) DEFAULT NULL,
  `store_status` VARCHAR(32) NOT NULL COMMENT '营业中/新店待开/筹备中/重装中/已闭店',
  `store_mode` VARCHAR(32) NOT NULL COMMENT '常规/极速/团餐',
  `store_type` VARCHAR(32) DEFAULT NULL COMMENT '超级会员店/标准店/旗舰店',
  `team` VARCHAR(64) DEFAULT NULL COMMENT '战队',
  `op_area` VARCHAR(64) DEFAULT NULL COMMENT '营运区域',
  `owner_name` VARCHAR(64) DEFAULT NULL COMMENT '店铺负责人',
  `owner_phone` VARCHAR(20) DEFAULT NULL,
  `evaluator_name` VARCHAR(64) DEFAULT NULL COMMENT '评估员',
  `evaluator_phone` VARCHAR(20) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `supplier_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '负责供应商',
  `renovation_days` INT DEFAULT NULL COMMENT '装修总工期（天）',
  `enter_at` DATE DEFAULT NULL COMMENT '进场时间',
  `handover_at` DATE DEFAULT NULL COMMENT '完工交接时间',
  `open_at` DATE DEFAULT NULL COMMENT '开业时间',
  `point_image_key` VARCHAR(255) DEFAULT NULL COMMENT '店铺点位图对象键',
  `source` VARCHAR(32) DEFAULT NULL COMMENT '数据来源：manual/store_center',
  `synced_at` DATETIME(3) DEFAULT NULL COMMENT '最近同步时间',
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_no` (`store_no`),
  KEY `idx_team` (`team`),
  KEY `idx_store_status` (`store_status`),
  KEY `idx_supplier_id` (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店档案';

CREATE TABLE `store_tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL,
  `tag_id` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_tag` (`store_no`, `tag_id`),
  KEY `idx_tag_id` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店-标签';

CREATE TABLE `store_special_size` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL,
  `size_name` VARCHAR(64) NOT NULL COMMENT '价格牌/门贴/海报等',
  `width_mm` INT DEFAULT NULL,
  `height_mm` INT DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_store_no` (`store_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店特殊尺寸';

CREATE TABLE `store_goods_rel` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `source` VARCHAR(16) NOT NULL DEFAULT 'goods' COMMENT 'goods 物料侧维护 / store 门店侧维护',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_goods` (`store_no`, `goods_id`),
  KEY `idx_goods_id` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店-物料关联（并集口径）';

CREATE TABLE `tag_type` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `type_code` VARCHAR(32) NOT NULL COMMENT 'goods_tag/store_type/open_stage/preference',
  `type_name` VARCHAR(64) NOT NULL,
  `owner_role` VARCHAR(64) DEFAULT NULL COMMENT '维护角色',
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签类型';

CREATE TABLE `tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `type_id` BIGINT UNSIGNED NOT NULL,
  `tag_name` VARCHAR(64) NOT NULL,
  `created_by` BIGINT UNSIGNED DEFAULT NULL COMMENT '谁配置谁能编辑',
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_name` (`type_id`, `tag_name`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签值';

CREATE TABLE `dish` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL,
  `name_cn` VARCHAR(128) NOT NULL COMMENT '菜品中文名',
  `name_en` VARCHAR(128) DEFAULT NULL,
  `price` DECIMAL(12,2) DEFAULT NULL,
  `archive_key` VARCHAR(255) DEFAULT NULL COMMENT '制作档案卡对象键',
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_store_no` (`store_no`),
  KEY `idx_name_cn` (`name_cn`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜品';

CREATE TABLE `supplier` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `supplier_no` VARCHAR(32) NOT NULL COMMENT '供应商编号 GYS-XXXX',
  `full_name` VARCHAR(255) NOT NULL COMMENT '全称',
  `short_name` VARCHAR(64) DEFAULT NULL COMMENT '简称',
  `category` VARCHAR(64) DEFAULT NULL COMMENT '品类',
  `contact_name` VARCHAR(64) DEFAULT NULL,
  `contact_phone` VARCHAR(20) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `coop_status` VARCHAR(16) NOT NULL DEFAULT 'cooperating' COMMENT 'cooperating/expired',
  `coop_start` DATE DEFAULT NULL,
  `coop_end` DATE DEFAULT NULL,
  `enabled` TINYINT NOT NULL DEFAULT 1,
  `score` DECIMAL(3,1) DEFAULT NULL COMMENT '加权评分',
  `grade` VARCHAR(16) DEFAULT NULL COMMENT 'excellent/good/normal/improve',
  `license_key` VARCHAR(255) DEFAULT NULL COMMENT '营业执照对象键',
  `remark` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_no` (`supplier_no`),
  KEY `idx_enabled` (`enabled`),
  KEY `idx_coop_status` (`coop_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商';

CREATE TABLE `goods` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `goods_no` VARCHAR(32) NOT NULL COMMENT '物料编码（自动生成）',
  `goods_name` VARCHAR(128) NOT NULL,
  `mode` VARCHAR(64) DEFAULT NULL COMMENT '模式',
  `area` VARCHAR(64) DEFAULT NULL COMMENT '使用区域',
  `material` VARCHAR(64) DEFAULT NULL COMMENT '材质',
  `craft` VARCHAR(64) DEFAULT NULL COMMENT '工艺',
  `factory_material` VARCHAR(64) DEFAULT NULL,
  `factory_craft` VARCHAR(64) DEFAULT NULL,
  `goods_type` VARCHAR(16) NOT NULL DEFAULT 'regular' COMMENT 'regular/custom',
  `width_mm` INT DEFAULT NULL,
  `height_mm` INT DEFAULT NULL,
  `weight_g` INT DEFAULT NULL,
  `price` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `unit` VARCHAR(16) NOT NULL,
  `need_install` TINYINT NOT NULL DEFAULT 0,
  `arrive_extend_days` INT NOT NULL DEFAULT 0 COMMENT '到店延长天数',
  `min_qty` DECIMAL(12,3) NOT NULL DEFAULT 1.000 COMMENT '起订量',
  `super_member` TINYINT NOT NULL DEFAULT 0,
  `discount_rate` DECIMAL(5,2) DEFAULT NULL,
  `special_color` VARCHAR(128) DEFAULT NULL COMMENT '专用色',
  `product_params` VARCHAR(500) DEFAULT NULL,
  `check_code` VARCHAR(64) DEFAULT NULL COMMENT '门店报货检查码',
  `custom_text` VARCHAR(255) DEFAULT NULL COMMENT '定制文案',
  `need_upload` TINYINT NOT NULL DEFAULT 0 COMMENT '是否上传文件（定制）',
  `remark` VARCHAR(500) DEFAULT NULL,
  `audit_status` VARCHAR(16) NOT NULL DEFAULT 'unaudited' COMMENT 'unaudited/audited',
  `audit_by` BIGINT UNSIGNED DEFAULT NULL,
  `audit_at` DATETIME(3) DEFAULT NULL,
  `shelf_status` VARCHAR(16) NOT NULL DEFAULT 'offshelf' COMMENT 'onshelf/offshelf',
  `supplier_id` BIGINT UNSIGNED DEFAULT NULL,
  `version` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_no` (`goods_no`),
  KEY `idx_audit_shelf` (`audit_status`, `shelf_status`),
  KEY `idx_mode_area` (`mode`, `area`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_goods_name` (`goods_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物料';

CREATE TABLE `goods_tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `tag_id` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_tag` (`goods_id`, `tag_id`),
  KEY `idx_tag_id` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物料-标签';

CREATE TABLE `goods_sub_rel` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT UNSIGNED NOT NULL,
  `child_id` BIGINT UNSIGNED NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_parent_child` (`parent_id`, `child_id`),
  KEY `idx_child_id` (`child_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='父子物料';

CREATE TABLE `goods_image` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `object_key` VARCHAR(255) NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_goods_id` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物料样图';

CREATE TABLE `package` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `package_name` VARCHAR(128) NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'offshelf' COMMENT 'onshelf/offshelf',
  `team_codes` JSON DEFAULT NULL COMMENT '适配战队（空=全员可见）',
  `store_modes` JSON DEFAULT NULL COMMENT '适配店模式（空=全员可见）',
  `creator_id` BIGINT UNSIGNED DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_creator_id` (`creator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='推荐包';

CREATE TABLE `package_tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `package_id` BIGINT UNSIGNED NOT NULL,
  `tag_id` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_package_tag` (`package_id`, `tag_id`),
  KEY `idx_tag_id` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='推荐包-适用标签';

CREATE TABLE `package_goods` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `package_id` BIGINT UNSIGNED NOT NULL,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_package_goods` (`package_id`, `goods_id`),
  KEY `idx_goods_id` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='推荐包-商品（扁平化）';

-- ---------------------------------------------------------------------
-- 三、报货与订单域（10 张）
-- ---------------------------------------------------------------------

CREATE TABLE `cart` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `store_no` VARCHAR(32) NOT NULL,
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_store` (`user_id`, `store_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车';

CREATE TABLE `cart_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `cart_id` BIGINT UNSIGNED NOT NULL,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `qty` DECIMAL(12,3) NOT NULL DEFAULT 1.000,
  `unit_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '加入时单价',
  `custom_text` VARCHAR(255) DEFAULT NULL COMMENT '定制内容',
  `remark` VARCHAR(255) DEFAULT NULL,
  `file_key` VARCHAR(255) DEFAULT NULL COMMENT '定制文件对象键',
  `goods_snapshot` JSON DEFAULT NULL COMMENT '物料快照',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_cart_id` (`cart_id`),
  KEY `idx_goods_id` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车明细';

CREATE TABLE `orders` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(40) NOT NULL COMMENT '订单号',
  `order_name` VARCHAR(255) NOT NULL COMMENT '日期-店号-店名-通用物料报货',
  `store_no` VARCHAR(32) NOT NULL COMMENT '报货门店',
  `orderer_id` BIGINT UNSIGNED NOT NULL COMMENT '下单人',
  `req_store_no` VARCHAR(32) DEFAULT NULL COMMENT '需求门店',
  `req_name` VARCHAR(64) DEFAULT NULL COMMENT '需求人',
  `arrive_date` DATE DEFAULT NULL COMMENT '要求到店日期',
  `project_type` VARCHAR(64) NOT NULL COMMENT '项目类型（13 类字典）',
  `project_name` VARCHAR(255) DEFAULT NULL COMMENT '项目名称（详情页签展示）',
  `order_kind` VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal/after_sale/overtime',
  `need_install` TINYINT NOT NULL DEFAULT 0,
  `supplier_id` BIGINT UNSIGNED DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING_ACCEPT' COMMENT '16 态订单状态',
  `order_stage` VARCHAR(16) NOT NULL DEFAULT 'requisition' COMMENT 'requisition/fulfillment/recon/completed',
  `material_fee` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `ship_fee` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `total_fee` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `remark` VARCHAR(500) DEFAULT NULL,
  `idempotency_key` VARCHAR(64) DEFAULT NULL COMMENT '幂等键',
  `version` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_idempotency_key` (`idempotency_key`),
  KEY `idx_store_status` (`store_no`, `status`),
  KEY `idx_supplier_status` (`supplier_id`, `status`),
  KEY `idx_created_at` (`created_at`),
  KEY `idx_arrive_date` (`arrive_date`),
  KEY `idx_order_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';

CREATE TABLE `order_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `goods_id` BIGINT UNSIGNED NOT NULL,
  `goods_snapshot` JSON NOT NULL COMMENT '物料快照：名称/编码/价格/单位/尺寸/样图',
  `qty` DECIMAL(12,3) NOT NULL,
  `unit_price` DECIMAL(12,2) NOT NULL,
  `subtotal` DECIMAL(12,2) NOT NULL,
  `custom_text` VARCHAR(255) DEFAULT NULL,
  `file_key` VARCHAR(255) DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_goods_id` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';

CREATE TABLE `order_status_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `from_status` VARCHAR(32) DEFAULT NULL,
  `to_status` VARCHAR(32) NOT NULL,
  `action` VARCHAR(64) DEFAULT NULL COMMENT '接单/发货/签收/售后等',
  `operator_id` BIGINT UNSIGNED DEFAULT NULL,
  `operator_name` VARCHAR(64) DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_created` (`order_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单状态流水';

CREATE TABLE `order_logistics` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `ship_mode` VARCHAR(16) NOT NULL COMMENT 'self/express',
  `express_company` VARCHAR(64) DEFAULT NULL COMMENT '快递公司（聚合接口编码）',
  `tracking_no` VARCHAR(64) DEFAULT NULL,
  `pickup_time` DATETIME(3) DEFAULT NULL COMMENT '上门取件时间',
  `merge_group` VARCHAR(64) DEFAULT NULL COMMENT '合并发货标识',
  `status` VARCHAR(32) DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_tracking_no` (`tracking_no`),
  KEY `idx_merge_group` (`merge_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物流单';

CREATE TABLE `logistics_trace` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `logistics_id` BIGINT UNSIGNED NOT NULL,
  `trace_time` DATETIME(3) NOT NULL,
  `content` VARCHAR(500) NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_logistics_time` (`logistics_id`, `trace_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物流轨迹';

CREATE TABLE `shipping_doc` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `logistics_id` BIGINT UNSIGNED DEFAULT NULL,
  `doc_type` VARCHAR(16) NOT NULL COMMENT 'packing 装箱单 / box_mark 箱唛',
  `object_key` VARCHAR(255) NOT NULL,
  `generated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_logistics_id` (`logistics_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='装箱单/箱唛';

CREATE TABLE `sign_receipt` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `source` VARCHAR(16) NOT NULL COMMENT 'self/express',
  `file_key` VARCHAR(255) DEFAULT NULL,
  `signed_at` DATETIME(3) DEFAULT NULL,
  `is_latest` TINYINT NOT NULL DEFAULT 1 COMMENT '是否最新签收单（售后补发可多次）',
  `uploader_id` BIGINT UNSIGNED DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_latest` (`order_id`, `is_latest`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='签收单';

CREATE TABLE `after_sale` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `reason` VARCHAR(255) NOT NULL,
  `description` VARCHAR(500) DEFAULT NULL,
  `images` JSON DEFAULT NULL COMMENT '问题图片对象键数组',
  `status` VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT 'pending/handled',
  `handler_id` BIGINT UNSIGNED DEFAULT NULL,
  `resolved_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='售后记录';

-- ---------------------------------------------------------------------
-- 四、对账与结算域（5 张）
-- ---------------------------------------------------------------------

CREATE TABLE `recon` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recon_no` VARCHAR(40) NOT NULL,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `store_no` VARCHAR(32) NOT NULL,
  `supplier_id` BIGINT UNSIGNED NOT NULL,
  `amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '对账金额（生成时锁定）',
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING_SUPPLIER' COMMENT '6 态对账状态',
  `rounds` INT NOT NULL DEFAULT 0 COMMENT '反馈轮次',
  `invoice_status` VARCHAR(16) NOT NULL DEFAULT 'none' COMMENT 'none/uploaded/confirmed/rejected',
  `pushed_at` DATETIME(3) DEFAULT NULL COMMENT '推送财务时间',
  `remark` VARCHAR(500) DEFAULT NULL,
  `version` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recon_no` (`recon_no`),
  UNIQUE KEY `uk_order_id` (`order_id`),
  KEY `idx_status` (`status`),
  KEY `idx_supplier_status` (`supplier_id`, `status`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对账工单';

CREATE TABLE `recon_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recon_id` BIGINT UNSIGNED NOT NULL,
  `order_item_id` BIGINT UNSIGNED NOT NULL,
  `amount` DECIMAL(12,2) NOT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_recon_id` (`recon_id`),
  KEY `idx_order_item_id` (`order_item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对账明细';

CREATE TABLE `recon_feedback` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recon_id` BIGINT UNSIGNED NOT NULL,
  `round_no` INT NOT NULL DEFAULT 1,
  `from_role` VARCHAR(32) NOT NULL,
  `to_role` VARCHAR(32) NOT NULL,
  `content` VARCHAR(500) NOT NULL,
  `attachment_key` VARCHAR(255) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/handled',
  `handled_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_recon_round` (`recon_id`, `round_no`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对账标记反馈';

CREATE TABLE `recon_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recon_id` BIGINT UNSIGNED NOT NULL,
  `from_status` VARCHAR(32) DEFAULT NULL,
  `to_status` VARCHAR(32) NOT NULL,
  `operator_id` BIGINT UNSIGNED DEFAULT NULL,
  `operator_name` VARCHAR(64) DEFAULT NULL,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_recon_created` (`recon_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对账状态流水';

CREATE TABLE `invoice` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recon_id` BIGINT UNSIGNED NOT NULL,
  `invoice_no` VARCHAR(64) DEFAULT NULL,
  `amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `tax_rate` DECIMAL(5,2) DEFAULT NULL,
  `file_key` VARCHAR(255) DEFAULT NULL,
  `uploaded_by` BIGINT UNSIGNED DEFAULT NULL,
  `uploaded_at` DATETIME(3) DEFAULT NULL,
  `verify_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/confirmed/rejected',
  `verify_remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_recon_id` (`recon_id`),
  KEY `idx_invoice_no` (`invoice_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='发票';

-- ---------------------------------------------------------------------
-- 五、评价域（3 张）
-- ---------------------------------------------------------------------

CREATE TABLE `evaluation` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `supplier_id` BIGINT UNSIGNED NOT NULL,
  `evaluator_id` BIGINT UNSIGNED NOT NULL,
  `evaluator_role` VARCHAR(32) NOT NULL,
  `overall_score` DECIMAL(2,1) NOT NULL COMMENT '总体评分 1-5',
  `delivery_score` DECIMAL(2,1) DEFAULT NULL COMMENT '交付及时性',
  `quality_score` DECIMAL(2,1) DEFAULT NULL COMMENT '物料质量',
  `content` VARCHAR(1000) NOT NULL,
  `signed_at` DATETIME(3) DEFAULT NULL COMMENT '关联订单签收时间',
  `weight` DECIMAL(3,2) NOT NULL DEFAULT 1.00 COMMENT '加权权重',
  `status` VARCHAR(16) NOT NULL DEFAULT 'published',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_evaluator` (`order_id`, `evaluator_id`),
  KEY `idx_supplier_signed` (`supplier_id`, `signed_at`),
  KEY `idx_evaluator_id` (`evaluator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单评价';

CREATE TABLE `evaluation_participant` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT UNSIGNED NOT NULL,
  `participant_type` VARCHAR(32) NOT NULL COMMENT 'orderer/requester/buyer/installer',
  `participant_name` VARCHAR(64) DEFAULT NULL,
  `score` DECIMAL(2,1) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评价参与人评分';

CREATE TABLE `evaluation_reply` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `evaluation_id` BIGINT UNSIGNED NOT NULL,
  `supplier_id` BIGINT UNSIGNED NOT NULL,
  `content` VARCHAR(1000) NOT NULL,
  `replied_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_evaluation_id` (`evaluation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商回复';

-- ---------------------------------------------------------------------
-- 六、支撑域（5 张）
-- ---------------------------------------------------------------------

CREATE TABLE `notice` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(255) NOT NULL,
  `content` TEXT NOT NULL,
  `dept` VARCHAR(64) DEFAULT NULL COMMENT '发布部门',
  `status` VARCHAR(16) NOT NULL DEFAULT 'off' COMMENT 'on/off',
  `publish_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_status_publish` (`status`, `publish_at`),
  KEY `idx_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告（全员可见）';

CREATE TABLE `file_category` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `category_name` VARCHAR(64) NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件分类';

CREATE TABLE `file` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category1_id` BIGINT UNSIGNED DEFAULT NULL,
  `category2_id` BIGINT UNSIGNED DEFAULT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `preview_key` VARCHAR(255) DEFAULT NULL COMMENT '预览图对象键',
  `prod_key` VARCHAR(255) NOT NULL COMMENT '生产文件对象键',
  `status` VARCHAR(16) NOT NULL DEFAULT 'offshelf' COMMENT 'onshelf/offshelf',
  `uploader_id` BIGINT UNSIGNED DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `created_by` BIGINT UNSIGNED DEFAULT NULL,
  `updated_by` BIGINT UNSIGNED DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_category1` (`category1_id`),
  KEY `idx_category2` (`category2_id`),
  KEY `idx_status` (`status`),
  KEY `idx_file_name` (`file_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件中心';

CREATE TABLE `todo` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `biz_type` VARCHAR(32) NOT NULL COMMENT 'goods/order/recon',
  `biz_id` BIGINT UNSIGNED NOT NULL,
  `flow_domain` VARCHAR(32) NOT NULL COMMENT 'goods/order/recon',
  `title` VARCHAR(255) NOT NULL,
  `description` VARCHAR(500) DEFAULT NULL,
  `current_node` VARCHAR(64) DEFAULT NULL,
  `role_code` VARCHAR(32) NOT NULL,
  `assignee_id` BIGINT UNSIGNED DEFAULT NULL,
  `overdue` TINYINT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/done/canceled',
  `handled_by` BIGINT UNSIGNED DEFAULT NULL,
  `handled_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_role_status` (`role_code`, `status`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  KEY `idx_overdue_created` (`overdue`, `created_at`),
  KEY `idx_assignee` (`assignee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='待办工单';

CREATE TABLE `idempotency_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `idempotency_key` VARCHAR(64) NOT NULL,
  `biz_type` VARCHAR(32) NOT NULL,
  `result_json` JSON DEFAULT NULL,
  `expire_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_idempotency_key` (`idempotency_key`),
  KEY `idx_expire_at` (`expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='幂等记录';

SET FOREIGN_KEY_CHECKS = 1;
