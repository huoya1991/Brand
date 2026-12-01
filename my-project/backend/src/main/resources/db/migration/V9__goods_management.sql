-- =====================================================================
-- V9: 商品中心（物料）字段补齐
-- goods 表已在 V1 创建；本迁移补充原型所需字段：
--   tags 物料标签、belong 归属、rejected/reject_note 驳回标记与原因
-- 按钮权限 goods:create/edit/delete/audit/shelf/import/relate-store/relate-sub
-- 已在 V2 种子并按角色授权，无需重复授权
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE `goods`
  ADD COLUMN `tags` VARCHAR(255) DEFAULT NULL COMMENT '物料标签（名称，多个用逗号分隔）' AFTER `area`,
  ADD COLUMN `belong` VARCHAR(32) DEFAULT '国内' COMMENT '归属' AFTER `check_code`,
  ADD COLUMN `rejected` TINYINT NOT NULL DEFAULT 0 COMMENT '是否被驳回' AFTER `audit_at`,
  ADD COLUMN `reject_note` VARCHAR(500) DEFAULT NULL COMMENT '驳回原因' AFTER `rejected`;
