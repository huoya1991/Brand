-- =====================================================================
-- V8: 供应商评价模块支撑
-- 1) evaluation 增加「已修改次数」，用于「可修改一次」规则
-- 2) 新增「供应商回复」按钮权限 rating:reply，授权供应商与管理员
--    - rating 菜单(id=10) 与 rating:submit(id=211) 已在 V2 种子
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 评价修改次数
-- ---------------------------------------------------------------------
ALTER TABLE `evaluation`
  ADD COLUMN `modify_count` TINYINT NOT NULL DEFAULT 0 COMMENT '已修改次数（最多 1 次）' AFTER `status`;

-- ---------------------------------------------------------------------
-- 2. 供应商回复按钮权限
-- ---------------------------------------------------------------------
SET @rating_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'rating');

INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `perm_code`, `sort`)
VALUES (@rating_menu, 'rating:reply', '供应商回复', 'button', 'rating:reply', 2);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` = 'rating:reply'
WHERE r.`role_code` IN ('supplier', 'admin');
