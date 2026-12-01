-- =====================================================================
-- V6: 系统管理（用户 / 组织 / 角色 / 菜单）
-- 1) 新增部门表，用户归属部门
-- 2) 新增「系统管理」父菜单及用户/组织/角色/菜单页面与按钮权限
-- 3) 权限矩阵：管理员可操作；设计部、区域市场部、集团市场部仅可只读查看菜单管理
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 部门（组织）
-- ---------------------------------------------------------------------
CREATE TABLE `sys_dept` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级部门，0 为根',
  `dept_code` VARCHAR(64) DEFAULT NULL COMMENT '部门编码',
  `dept_name` VARCHAR(64) NOT NULL COMMENT '部门名称',
  `leader` VARCHAR(64) DEFAULT NULL COMMENT '负责人',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '联系电话',
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled' COMMENT 'enabled/disabled',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_code` (`dept_code`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门（组织）';

ALTER TABLE `sys_user`
  ADD COLUMN `dept_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '所属部门' AFTER `role_code`,
  ADD KEY `idx_dept_id` (`dept_id`);

-- ---------------------------------------------------------------------
-- 2. 系统管理菜单
-- ---------------------------------------------------------------------
INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`)
VALUES (0, 'system', '系统管理', 'menu', NULL, 'system:view', 90);
SET @system_id = LAST_INSERT_ID();

INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`)
VALUES
(@system_id, 'user-mgmt', '用户管理', 'menu', '/system/users', 'user:view', 91),
(@system_id, 'dept-mgmt', '组织管理', 'menu', '/system/depts', 'dept:view', 92),
(@system_id, 'role-mgmt', '角色管理', 'menu', '/system/roles', 'role:view', 93);

-- 原有菜单管理迁移到系统管理下
UPDATE `sys_menu` SET `parent_id` = @system_id, `path` = '/system/menus', `sort` = 94
WHERE `menu_code` = 'menu-mgmt';

SET @user_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'user-mgmt');
SET @dept_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'dept-mgmt');
SET @role_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'role-mgmt');
SET @menu_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'menu-mgmt');

-- 按钮权限
INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`)
VALUES
(@user_menu, 'user:create', '新增用户', 'button', 'user:create', 'user:create', 1),
(@user_menu, 'user:edit', '编辑用户', 'button', 'user:edit', 'user:edit', 2),
(@user_menu, 'user:delete', '删除用户', 'button', 'user:delete', 'user:delete', 3),
(@user_menu, 'user:reset', '重置密码', 'button', 'user:reset', 'user:reset', 4),
(@user_menu, 'user:status', '启用/停用', 'button', 'user:status', 'user:status', 5),
(@dept_menu, 'dept:create', '新增部门', 'button', 'dept:create', 'dept:create', 1),
(@dept_menu, 'dept:edit', '编辑部门', 'button', 'dept:edit', 'dept:edit', 2),
(@dept_menu, 'dept:delete', '删除部门', 'button', 'dept:delete', 'dept:delete', 3),
(@role_menu, 'role:create', '新增角色', 'button', 'role:create', 'role:create', 1),
(@role_menu, 'role:edit', '编辑角色', 'button', 'role:edit', 'role:edit', 2),
(@role_menu, 'role:delete', '删除角色', 'button', 'role:delete', 'role:delete', 3),
(@role_menu, 'role:assign', '配置权限', 'button', 'role:assign', 'role:assign', 4),
(@menu_menu, 'menu:create', '新增菜单', 'button', 'menu:create', 'menu:create', 1),
(@menu_menu, 'menu:edit', '编辑菜单', 'button', 'menu:edit', 'menu:edit', 2),
(@menu_menu, 'menu:delete', '删除菜单', 'button', 'menu:delete', 'menu:delete', 3);

-- ---------------------------------------------------------------------
-- 3. 角色授权
-- ---------------------------------------------------------------------
-- 管理员：系统管理全部菜单与按钮
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` IN (
  'system', 'user-mgmt', 'dept-mgmt', 'role-mgmt', 'menu-mgmt',
  'user:create', 'user:edit', 'user:delete', 'user:reset', 'user:status',
  'dept:create', 'dept:edit', 'dept:delete',
  'role:create', 'role:edit', 'role:delete', 'role:assign',
  'menu:create', 'menu:edit', 'menu:delete')
WHERE r.`role_code` = 'admin';

-- 设计部 / 区域市场部 / 集团市场部：仅「系统管理 > 菜单管理」只读
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'view'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` IN ('system', 'menu-mgmt')
WHERE r.`role_code` IN ('design', 'rmkt', 'gmkt');
