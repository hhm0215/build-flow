-- 현장 미배정 계산서 허용. 기존 행은 변경하지 않는다.
ALTER TABLE tax_invoices MODIFY COLUMN site_id BIGINT NULL;
