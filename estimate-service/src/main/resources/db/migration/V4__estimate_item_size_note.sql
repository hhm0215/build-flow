-- 2026-12-03 회사 견적서 양식의 "사이즈"·"비고" 칸을 품목에 보존한다(엑셀 내려받기·다시 올리기 왕복에서 잃지 않게).
-- 두 컬럼 모두 nullable이며 기존 행은 NULL로 둔다.
-- 운영(ddl-auto update)은 Hibernate가 같은 컬럼을 먼저 만들 수 있으므로 존재 여부를 확인한다.
SET @size_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'estimate_items' AND COLUMN_NAME = 'size');
SET @size_sql := IF(@size_exists = 0,
  'ALTER TABLE `estimate_items` ADD COLUMN `size` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL',
  'SELECT 1');
PREPARE size_stmt FROM @size_sql;
EXECUTE size_stmt;
DEALLOCATE PREPARE size_stmt;

SET @note_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'estimate_items' AND COLUMN_NAME = 'note');
SET @note_sql := IF(@note_exists = 0,
  'ALTER TABLE `estimate_items` ADD COLUMN `note` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL',
  'SELECT 1');
PREPARE note_stmt FROM @note_sql;
EXECUTE note_stmt;
DEALLOCATE PREPARE note_stmt;
