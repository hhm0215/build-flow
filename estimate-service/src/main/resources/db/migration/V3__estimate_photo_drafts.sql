-- 2026-12-02 사진 견적 초안: 올린 사진 원본(체크섬·저장 경로)과 AI 해석 결과(제공자·모델·원문 응답)를 분리 보존한다.
-- 운영(ddl-auto update)은 Hibernate가 같은 테이블을 먼저 만들 수 있으므로 IF NOT EXISTS로 둔다.
-- enum 값 순서는 Hibernate ddl-auto=update가 만드는 정의(알파벳 순)와 같게 둔다.
CREATE TABLE IF NOT EXISTS `estimate_photo_drafts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `completed_at` datetime(6) DEFAULT NULL,
  `content_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `error_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `item_count` int DEFAULT NULL,
  `model` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `original_filename` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `provider` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `raw_response` longtext COLLATE utf8mb4_unicode_ci,
  `sha256` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `size_bytes` bigint NOT NULL,
  `status` enum('FAILED','PROCESSING','SUCCESS') COLLATE utf8mb4_unicode_ci NOT NULL,
  `stored_path` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_estimate_photo_drafts_sha256` (`sha256`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
