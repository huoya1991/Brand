-- =====================================================================
-- V13: 门店新增「门店类型」（直营 / 加盟）
-- 1) 门店数据菜单维护该字段
-- 2) 订单中心门店类型筛选以门店数据为数据源
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE `store`
  ADD COLUMN `franchise_type` VARCHAR(16) DEFAULT NULL COMMENT '门店类型：DIRECT 直营 / FRANCHISE 加盟' AFTER `store_type`;
