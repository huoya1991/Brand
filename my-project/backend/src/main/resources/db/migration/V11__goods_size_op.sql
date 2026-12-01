-- =====================================================================
-- V11: 物料尺寸比较方式
-- 常规物料直接填宽度/高度（EQ）；定制物料可设置 等于/大于/大于等于 要求
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE `goods`
  ADD COLUMN `width_op` VARCHAR(8) NOT NULL DEFAULT 'EQ' COMMENT '宽度比较方式：EQ等于/GT大于/GE大于等于' AFTER `width_mm`,
  ADD COLUMN `height_op` VARCHAR(8) NOT NULL DEFAULT 'EQ' COMMENT '高度比较方式：EQ等于/GT大于/GE大于等于' AFTER `height_mm`;
