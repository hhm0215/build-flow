-- 2026-12-03 회사 견적서 양식(xlsx) 원본 등록 이력. 원본은 내용 SHA-256 이름으로 파일 보관소에 그대로 두고 여기에는 체크섬·경로만 남긴다.
-- 운영(ddl-auto update)은 Hibernate가 같은 테이블을 먼저 만들 수 있으므로 IF NOT EXISTS로 둔다.
CREATE TABLE IF NOT EXISTS `estimate_export_templates` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `file_size` bigint NOT NULL,
  `item_capacity` int NOT NULL,
  `original_file_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `sha256` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `stored_path` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
