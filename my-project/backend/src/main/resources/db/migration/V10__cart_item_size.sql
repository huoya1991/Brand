-- =====================================================================
-- V10: 购物车明细补充报货尺寸
-- 定制物料报货时填写的尺寸覆盖物料默认尺寸，购物车与订单快照优先使用
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE `cart_item`
  ADD COLUMN `width_mm` INT DEFAULT NULL COMMENT '报货填写尺寸-宽(mm)，空则取物料尺寸' AFTER `qty`,
  ADD COLUMN `height_mm` INT DEFAULT NULL COMMENT '报货填写尺寸-高(mm)，空则取物料尺寸' AFTER `width_mm`;
