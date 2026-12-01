-- M16 标签管理：补充按钮权限与标准标签类型
INSERT INTO `sys_menu` (`parent_id`, `menu_code`, `menu_name`, `menu_type`, `path`, `perm_code`, `sort`)
VALUES (14, 'tag:edit', '编辑标签', 'button', 'tag:edit', 'tag:edit', 2),
       (14, 'tag:delete', '删除标签', 'button', 'tag:delete', 'tag:delete', 3);

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `perm_level`)
SELECT r.`id`, m.`id`, 'edit'
FROM `sys_role` r
JOIN `sys_menu` m ON m.`menu_code` IN ('tag:edit', 'tag:delete')
WHERE r.`role_code` IN ('rmkt', 'gmkt', 'design', 'supplier', 'admin');

INSERT INTO `tag_type` (`type_code`, `type_name`, `owner_role`, `sort`, `status`)
VALUES ('goods_tag', '物料标签', NULL, 1, 'enabled'),
       ('store_type', '门店类型', NULL, 2, 'enabled'),
       ('open_stage', '开业阶段', NULL, 3, 'enabled'),
       ('preference', '物料偏好', NULL, 4, 'enabled');
