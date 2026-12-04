-- 2026-12-04 현장 매출을 매출 세금계산서 공급가액 기준으로 집계한다(사용자 결정).
-- site_profits.total_sales_amount(기존 행 0)와 계산서별 매출 projection을 추가한다.
-- 운영(ddl-auto update)은 Hibernate가 같은 컬럼·테이블을 먼저 만들 수 있으므로 존재 여부를 확인한다.
-- 기존 행의 마진·마진율은 site-service 기동 시 ProfitFormulaBackfill이 새 공식으로 다시 계산한다.
SET @sales_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'site_profits' AND COLUMN_NAME = 'total_sales_amount');
SET @sales_sql := IF(@sales_exists = 0,
  'ALTER TABLE `site_profits` ADD COLUMN `total_sales_amount` decimal(15,2) NOT NULL DEFAULT 0',
  'SELECT 1');
PREPARE sales_stmt FROM @sales_sql;
EXECUTE sales_stmt;
DEALLOCATE PREPARE sales_stmt;

CREATE TABLE IF NOT EXISTS `sales_profit_projections` (
  `tax_invoice_id` bigint NOT NULL,
  `current_amount` decimal(15,2) NOT NULL,
  `deleted` bit(1) NOT NULL,
  `last_event_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `last_revision` bigint NOT NULL,
  `site_id` bigint NOT NULL,
  PRIMARY KEY (`tax_invoice_id`),
  KEY `idx_sales_profit_projection_site` (`site_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
