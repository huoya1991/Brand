-- M06 供应商管理：补充删除按钮权限
-- 权限矩阵：设计部只读、媒介采购部可操作、管理员可操作
INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`)
VALUES (9, 'supplier:delete', '删除供应商', 'button', 'supplier:delete', 'supplier:delete', 4);

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` = 'supplier:delete'
WHERE r.`role_code` IN ('media', 'admin');
