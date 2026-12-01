-- =====================================================================
-- V7: 菜品管理按钮权限补齐
-- dish 表已在 V1 创建，/dishes 菜单与 dish:create 按钮已在 V2 种子
-- 本迁移补充 dish:edit / dish:delete 按钮权限并按需求矩阵授权
-- =====================================================================

SET NAMES utf8mb4;

SET @dish_menu = (SELECT id FROM `sys_menu` WHERE `menu_code` = 'dishes');

INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `perm_code`, `sort`)
VALUES
(@dish_menu, 'dish:edit',   '编辑菜品', 'button', 'dish:edit',   2),
(@dish_menu, 'dish:delete', '删除菜品', 'button', 'dish:delete', 3);

-- 授权：设计部、区域市场部、集团市场部、管理员（与 dish:create 一致）
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` IN ('dish:edit', 'dish:delete')
WHERE r.`role_code` IN ('design', 'rmkt', 'gmkt', 'admin');
