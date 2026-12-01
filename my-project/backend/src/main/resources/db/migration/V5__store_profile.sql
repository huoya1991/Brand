-- =====================================================================
-- V5: 门店档案对齐原型 v3.2
-- 1) 门店表补充特殊尺寸与「与时消息」字段
-- 2) 新增门店点位图多文件登记表
-- 说明：原 store_special_size 表保留以兼容历史数据，新版本改为门店表固定尺寸字段
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE `store`
  ADD COLUMN `dim_price` VARCHAR(64) DEFAULT NULL COMMENT '价格牌尺寸(mm)' AFTER `point_image_key`,
  ADD COLUMN `dim_door` VARCHAR(64) DEFAULT NULL COMMENT '门贴尺寸(mm)' AFTER `dim_price`,
  ADD COLUMN `dim_poster` VARCHAR(64) DEFAULT NULL COMMENT '海报尺寸(mm)' AFTER `dim_door`,
  ADD COLUMN `dim_note` VARCHAR(500) DEFAULT NULL COMMENT '其他特殊备注' AFTER `dim_poster`,
  ADD COLUMN `info_msg` VARCHAR(500) DEFAULT NULL COMMENT '与时消息' AFTER `dim_note`;

CREATE TABLE `store_point_image` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `store_no` VARCHAR(32) NOT NULL COMMENT '店铺编号',
  `object_key` VARCHAR(255) NOT NULL COMMENT '对象键',
  `file_name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
  `file_size` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '字节',
  `mime` VARCHAR(128) DEFAULT NULL COMMENT 'MIME 类型',
  `created_by` BIGINT UNSIGNED DEFAULT NULL COMMENT '上传人',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_store_no` (`store_no`),
  KEY `idx_object_key` (`object_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店点位图';
