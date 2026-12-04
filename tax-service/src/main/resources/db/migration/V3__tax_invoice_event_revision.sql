-- 2026-12-04 현장 매출을 매출 세금계산서 공급가액 기준으로 집계한다(사용자 결정).
-- 계산서별 손익 이벤트 순서(event_revision)를 둔다. 기존 행은 1로 시작한다.
-- 운영(ddl-auto update)은 Hibernate가 같은 컬럼을 먼저 만들 수 있으므로 존재 여부를 확인한다.
SET @rev_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tax_invoices' AND COLUMN_NAME = 'event_revision');
SET @rev_sql := IF(@rev_exists = 0,
  'ALTER TABLE `tax_invoices` ADD COLUMN `event_revision` bigint NOT NULL DEFAULT 1',
  'SELECT 1');
PREPARE rev_stmt FROM @rev_sql;
EXECUTE rev_stmt;
DEALLOCATE PREPARE rev_stmt;
