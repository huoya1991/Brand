-- =====================================================================
-- V14: 订单中心操作权限补充
-- 生产环节（开始生产 / 完成生产）独立授权，超级管理员与供应商、工厂可用
-- =====================================================================

SET NAMES utf8mb4;

INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_code`, `menu_name`, `menu_type`, `perm_code`, `sort`) VALUES
  (150, 3, 'order:produce', '生产/完成生产', 'button', 'order:produce', 10);

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit' FROM `sys_role` r JOIN `sys_menu` m ON m.`menu_code` = 'order:produce'
WHERE r.`role_code` IN ('supplier', 'factory', 'admin');
