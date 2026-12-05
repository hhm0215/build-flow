# BuildFlow 백로그

> 요구사항 / 문제 / 다음 작업의 **단일 진실원**.
> 우선순위 그룹(P0/P1/P2) 안에서 위에서 아래 순으로 진행. 글로벌 번호 없음 — 추가/제거 시 재매김 불필요.
> 작업 시작 시 여기서 선택, 완료 시 PROGRESS.md "완료된 작업"으로 이동 후 여기서 제거.
> 첫 실데이터 현장 운영 V1의 범위·진행률·통과 게이트는 `docs/DELIVERY_PLAN.md`를 따른다. 사용자가 정하지 않은 사용 목표일은 없다.
>
> 새 항목 형식:
> - **제목** (헤딩)
>   - 배경/이유
>   - 산출물
>   - 관련 파일
>   - 예상 규모: S/M/L
>   - 상태: TODO / IN_PROGRESS / BLOCKED

---

## P0 — 다음 1~2 작업

### 사용 규칙 단순화 (최우선, 12-05 사용자 지적)

- 계획: `.claude/plans/2026-12-05-ux-rule-simplification.md` — 규칙 목록 1차본(서버 오류 코드 실측) 작성됨. 다음: 표 완성(미수집 코드·프론트 전용 제한) → 메뉴별 만들기·고치기·지우기 현황 → **사용자 결정** → 규칙별 작은 PR → 한 쪽 사용 안내.
- 이 결정 전에는 화면 동작 규칙을 바꾸는 기능(세금계산서 화면 합치기, 확정 견적 삭제 등)을 시작하지 않는다.

### 카톡·네이버 메일·USB 실데이터 정합성 점검·이관
- **배경**: 사용자(12-04) — 실제 운영 자료는 카톡방·네이버 메일에 많고 USB는 어느 정도 최신. 주말 동안 돌려 이번 주 안에 정합성 점검과 이관을 끝내고 싶다. 첨부는 톡서랍 보관.
- **산출물**: 원본 수집(메일 IMAP 읽기 전용·카톡 내보내기+톡서랍), 분류·첨부 추출, 로컬 DB 대조 차이 보고서·결정 목록, 결정 반영(로컬 DB), 게이트 통과 후 운영 이관
- **관련 파일**: `.claude/plans/2026-12-05-source-data-migration.md`, `scripts/import/`
- **예상 규모**: L
- **상태**: BLOCKED — 12-05(토) 오전 사용자 IMAP 설정·대화방 1개 시험 내보내기 대기

### 미연결 매출 세금계산서 47행 현장 연결
- **배경**: 사용자(12-04) — 현장 매출을 매출 세금계산서 기준으로만 집계하기로 결정(PR 진행). 로컬 매출 계산서 중 47행(공급가액 약 4.8억, 연결된 25개 현장 약 4.1억보다 큼)이 현장 미연결이라 그 현장들은 '계산서 미발행'으로 보인다. 사용자가 연결 방식을 정하겠다고 함.
- **원인 집계(건수만)**: 현장 없음 33행(거래처 11곳, 품목명이 현장명과 일치하지 않음, 10행은 품목명 4자 이하), 거래처 없음 13행(거래처 13곳 DB에 없음), 후보 여럿 1행. 2025년 37행·2026년 10행. 2026 신규 견적 31건 미적재도 일부 원인 후보.
- **산출물**: 사용자 결정에 따른 매핑(현장 지정 CSV·거래처 별칭·신규 현장 생성) 후 로컬 재적재, 계산서 기준 손익 재확인
- **관련 파일**: `scripts/import/taxes.py`, 저장소 밖 `build-flow-backups/tax-unmatched2.csv`
- **예상 규모**: M
- **상태**: BLOCKED — 사용자 매핑 방식 결정 대기

### 견적서 엑셀 동기화 화면 왕복 확인·사용 안내
- **배경**: #319~#321로 양식 등록·내려받기·다시 올리기를 구현하고 로컬 API 왕복은 확인했다. 로그인한 화면에서 반영까지의 왕복과 운영 사용은 사용자 세션이 필요하다.
- **산출물**: 로그인 화면에서 양식 등록 → 엑셀 → 수정 → 다시 올리기 → 반영 확인, 사용자 안내. 필요 시 품목 행 순서 기반 변경 표시(추가·삭제·변경 구분) 보강
- **관련 파일**: `frontend/src/pages/estimate/XlsxSyncModal.tsx`, `estimate-service/.../domain/export`
- **예상 규모**: S
- **상태**: TODO

### 공개 파일럿 CRUD 실동선 검증·결함 수리
- **배경**: 사용자가 공개 테스트 사이트에서 일부 CRUD 실패와 AI 채팅 오류를 보고했다. 기존 단위 테스트와 현장 생성/삭제 스모크만으로 전체 업무 동선을 완료로 볼 수 없다.
- **산출물**: `docs/PILOT_QA.md`의 합성 데이터 기준 거래처→현장→견적→매입→세금계산서→보증보험 생성·조회·수정·삭제/확정·집계/PDF 순회, 재현 실패의 회귀 테스트·수리. 사용자 오류 화면·동작을 받으면 세부 결함을 즉시 분리한다.
- **현재 진행**: 현장·거래처는 보관·복원 UI로 연결됐고(하드 삭제는 ADR-021대로 일반 경로 금지), 거래처 삭제 API는 없다. 사용자가 종속 자료 보존 방식의 설계를 위임해 ADR-021의 복원 가능한 보관 우선·일반 하드 삭제 금지 정책을 정했다. 무조건 하드 삭제하던 현장 API는 PR #89의 409 fail-closed로 바꾸고 공개 테스트 VPS의 site-service에 반영했다. 서버 내부 health와 무인증 401은 PASS, 인증된 실제 DELETE 409/404는 PENDING이다. 이후 보관 필드의 버전 마이그레이션/복구 → 네 서비스의 새 `siteId` 참조 검증 및 보관 경합 방벽 → 보관·복원 UI 순서로 구현한다. 현재 견적·매입·세금계산서·보증보험 생성/OCR이 임의 `siteId`를 받아 고아 자료를 만들 수 있으므로 삭제 차단만으로 참조 무결성 완료로 표시하지 않는다. 공개 VPS `[QA]` 합성 거래처·현장·견적·매입·매출 세금계산서·보증보험의 생성/수정/재조회, 견적 확정, 입금 확인, 현장 상태 변경, 손익·미수금 집계 및 알림 수신은 실측 PASS다(`docs/PILOT_QA.md`). 삭제·PDF/OCR·실제 AI 답변은 PENDING. AI 모델 부재 시 채팅 전송 차단은 PASS. 업무 순서(견적→현장), 매입 원가/증빙 연결, 분할 입금은 사용자 판단 대기. 알림 이벤트 코드 노출과 견적 AI 파싱 버튼 오표기는 PR #86으로 병합하고 공개 VPS 프론트에 반영했으며, 2026-10-08 로그인 후 새로고침한 실제 화면에서도 각각 `견적/매입/세금계산서/입금/보증` 및 `공내역서 AI 파싱` 문구를 확인했다.
- **2026-10-13 PDF/OCR 보강**: 업로드 크기·서명/구조·암호화·페이지/렌더 면적 한도, 단일 OCR worker/대기열, 커밋 후 예약과 잠긴 `PENDING` 행만 결과 반영, 30분 초과 `PENDING`의 수동 보정 가능 `FAILED` 복구, 파일/로그 경로 비노출을 구현하고 합성/JPA 회귀를 로컬 통과했다. `main` CI 후 공개 테스트 VPS에는 notification-service만 새 이미지로 반영했고 기존 업로드 volume·HTTPS/401·health 유지 확인. 실제 합성 PDF OCR 성공은 2026-11-01 **로컬** 격리 Compose(`bfqaocr`, Gateway·JWT 경유, notification 896m·`-Xmx320m`)에서 `scripts/qa/warranty_ocr_e2e.py`로 실측 PASS(텍스트 층 PDF·텍스트 층 없는 이미지 PDF 모두 SUCCESS·4필드 정확 → MANUAL 확인 후 만료 목록 포함 → 원본 다운로드 SHA-256 동일, 27/27, `docs/PILOT_QA.md`). 공개 VPS 업로드/OCR은 계속 PENDING(VPS 접속 금지 기간). native 프로세스 시간/메모리 격리는 2026-10-17 로컬 실측, 삭제 동선·PDF+DB 복구는 계속 PENDING이다. 사용자 업무 PDF나 USB 원본은 시험에 쓰지 않는다.
- **OCR 후속 검증**: PDFBox 텍스트에 보증 필드가 없거나 필수 필드(보험사·시작일·종료일)가 부족한 PDF는 Tess4J로 재시도한다. 짧아도 유효한 텍스트 필드는 보존하고, 이미지 OCR이 실패하면 부분 추출값을 수동 보정용으로 남긴다. 혼합형 PDF에서 부분 텍스트 필드와 이미지 OCR 값을 병합하고 상충하면 추출값을 보존하되 `FAILED`로 수동 확인시키는 코드를 로컬 회귀로 준비했다(**main·VPS 미반영**). 필수 3필드·유효 기간이 없으면 `FAILED`, 완전한 `SUCCESS`도 `MANUAL` 확인·저장 전까지 만료 목록·알림에서 제외한다. 필수 3필드가 완전하면 선택 증권번호만을 위해 native OCR을 추가 실행하지 않는다(640 MiB 컨테이너 자원 경계). 합성 **혼합 PDF**는 2026-10-17 로컬 실측에서 증권번호 OCR 오인식 충돌·보험사 충돌 은폐 결함을 찾아 수정했다(`docs/PILOT_QA.md`). native hard timeout/격리는 2026-10-17 OCR을 페이지별 별도 프로세스·시간 제한으로 바꿔 로컬 실측했다(VPS 미배포). 최악 10페이지 스캔 OCR은 2026-10-17 로컬에서 약 20초·자연 최대 anon 약 707 MiB로 실측해 VPS 한도를 896m로 상향했다(미배포). 실제 VPS 업로드/OCR은 미실측이며 통과로 표시하지 않는다.
- **실데이터 전 확인 근거**: 업로드 PDF 사본을 앱에서 다운로드하고 Gateway 우회 직접 호출에도 관리자 토큰·로그아웃 폐기를 재검증하는 코드를 작업 분기에서 검증 중이다(**main·VPS 미반영**). 다운로드는 원본 대조 수단이다. 누가·언제 어떤 값을 확인·수정했는지는 2026-10-17 추가 전용 감사 이력(`/warranties/{id}/history`)으로 남기며(develop, 미배포), 이력·원본의 보존·삭제 정책은 아직 없다. 실데이터 승격 전에 이력·정책과 DB+파일 복원을 설계·검증한다.
- **알림 재조정·날짜 경계**: 과거 릴리스에서 생성한 미발행 `warranty.expiring` outbox는 새 MANUAL 자격 판정 없이 전송될 수 있다. PR #97(`main` `5dd9a67`)에서 nullable `expiry_confirmed_at`을 추가해 기존 MANUAL 기본값을 확정 증거로 쓰지 않고, 재저장 전에는 조회·스케줄러·소비·화면에서 미확정으로 취급한다. 새 이벤트의 확인 기준과 현재 행을 비교해 구 이벤트의 지연 소비를 무시하고, 재확인 전 구 이벤트의 ACK가 최초 유효 알림을 7일 억제하지 않도록 회귀를 추가했다. 구 이벤트가 PENDING/CLAIMED여도 새 확인본의 최초 이벤트는 enqueue되도록 만료 당일 회귀를 추가했다. 기존 수기 행도 재저장이 필요하며 공유 관리자 계정의 시각만으로 실제 확인자를 증명하지 못한다. 2026-10-15 로컬 후속으로 발행 직전 보증 행 재검증과 원본을 보존하는 `SUPPRESSED` 종결을 구현하고 H2/JPA·발행기 회귀를 통과했다. 새 상태·컬럼은 운영 MySQL 실제 DDL/구 큐·롤백 호환성 미확인이므로 **VPS 미배포**다. 실데이터 승격 전에 구 큐 감사, 명시적 MySQL 확장 마이그레이션·기존 행 NULL 유지·격리 복원과 롤백, 확인자/원본 대조 감사 이력을 검증한다. 삭제/수정 경합·DB 장애·재생과 실제 VPS 검증도 남아 있다. 만료 조회/응답·스케줄러의 KST 업무일 일치와 자정 회귀는 로컬·PR·병합 `main` CI PASS이며 공개 VPS 반영은 PENDING이다.
- **2026-10-17 현장 참조 후속**: 매입(PR #110)·견적·세금계산서 생성의 `siteId`를 site-service 조회로 검증하고 없는 현장 400/상류 장애 503의 실패-닫힘으로 처리한다(`develop` 통합, **main·VPS 미반영**; 2026-10-17 로컬 풀 Docker에서 실제 Feign/Eureka로 400/201/503 PASS — `docs/PILOT_QA.md`). 보증 직접 등록·PDF 업로드도 같은 검증을 파일 저장·OCR 예약 전에 수행한다(notification-service에 OpenFeign 추가, 640 MiB 컨테이너 메모리 영향은 VPS 미실측). 2026-10-17 현장 보관·복원 1차(`archived_at`, 보관 현장 수정 409·신규 등록 400, 목록 보관 필터·상세 보관/복원 버튼)를 `develop`에 반영했다(운영 DB 반영은 마이그레이션 게이트 이후). 보관 현장 기존 문서는 입금 확인만 허용하고 수정·삭제·확정은 409(2차, 에이전트 결정). 거래처 보관(3차)도 반영했다. 남은 것은 하드 삭제 전 쓰기 장벽(합성 자료 정리 절차와 함께)이다. 현장 하드 삭제는 현재 409로 차단되어 있지만 서비스 간 원자성이나 향후 보관 정책 완료를 뜻하지 않는다.
- **2026-10-20 거래처 경합 후속**: 거래처 보관과 현장 생성·거래처 변경은 같은 행 잠금으로 직렬화하고 H2/JPA의 보관 선행 경합을 검증했다(PR #152, `develop` 병합). 실제 MySQL 경합·현장 보관과 다른 서비스의 검증 후 생성 경합은 별도 검증/방벽이 필요하다. `main`·VPS 미반영.
- **2026-10-21 입력 검증 후속**: 현장·거래처 생성/수정 API의 DB 문자열 한도 초과와 현장 날짜 역전을 저장 전 400으로 거부하는 회귀를 준비했다. 로컬 서비스/전체 빌드·프론트 검증 PASS, 독립 리뷰 차단 결함 없음. PR·CI·공개 VPS 실측은 별도 확인하며 CRUD 전체 동선 완료로 보지 않는다.
- **2026-10-22 문자열 한도 확장**: 견적(제목 200·메모 1000·항목명 200·단위 20)·매입/세금계산서 메모(16,000)·보증(보험사 200·증권번호 100·메모 16,000) 등록/수정 API도 DB 컬럼 한도 초과를 저장 전 400으로 막고 프론트 입력 길이를 맞췄다. OCR 추출값은 보험사 고정 목록·증권번호 30자 이하라 한도 안이다. CRUD 전체 실동선 완료로 보지 않는다.
- **2026-10-23 분할 입금**: 에이전트 결정(위임)으로 매출 세금계산서 입금 내역 다건 기록·취소(삭제 아님)·잔액 기준 미수금, 초과 400, 보관 현장 기록 허용/취소 409를 `claude/tax-partial-payments`에 구현(단위·H2·MSW PASS). PR #193·업그레이드 리허설(`tax_payments` 자동 생성·이관 PASS) 후 main·VPS 반영 완료(2026-10-23, PROGRESS). 남은 것: Gateway 경유 S1 실측(로컬 주간 실측 스크립트, 로그인 대기).
- **2026-10-23 수주 전 현장(BIDDING)**: 업무 순서(견적→계약→현장) 해소를 위해 현장 상태 `BIDDING`을 추가했다(에이전트 결정, `docs/PILOT_QA.md`). 브랜치 `claude/site-bidding-status` 푸시, PR·`main`·VPS 미반영. PR #192·리허설 후 main·VPS 반영 완료(2026-10-23). 남은 것: 운영 `sites.status` enum 확인(root 래퍼 `schema` 필요), Gateway 경유 S2 실측(로그인 대기).
- **2026-10-23 매입↔증빙 세금계산서 연결**: 에이전트 결정(위임)으로 원가는 매입 항목만, 매입 계산서는 증빙 연결(`evidence_tax_invoice_id`)·현장별 대조 요약, 연결된 계산서 삭제/매출 전환 409를 `claude/purchase-evidence-link`에 구현(단위·MSW PASS). PR #196 main·VPS 반영 완료(2026-10-23). 남은 것: 운영 DDL↔Flyway V1 차이 반영(root 래퍼 `schema` 필요), Gateway 경유 S3 실측(로그인 대기).
- **2026-10-23 견적 수정본·추가공사(유효 버전 0..1 최소판)**: 에이전트 결정(위임)으로 `kind`·`revisionOfId`·`chainRootId`·SUPERSEDED, 수정본 확정 시 기존 확정본 대체(`estimate.deleted` reason=SUPERSEDED + `estimate.parsed`), 체인 루트 잠금, 수정본/추가공사 작성·이력 UI를 `claude/estimate-revisions`에 구현(단위·H2·MSW PASS). PR #201·격리 Kafka 리허설(enum 자동 확장·손익 수렴 PASS) 후 main·VPS 반영 완료(2026-10-23). 남은 것: 기존 이중 확정 데이터 사람 판단(실데이터 시), Gateway 경유 S4 실측(로그인 대기). 문서 코어 Stage 1 전면 구현은 선행조건 미충족으로 유지.
- **2026-10-28 주간 기능 Gateway 경유 로컬 실측**: `scripts/qa/local_e2e.py`(#193·#192·#196·#201·#203/#205 6개 시나리오, 브랜치 `claude/local-e2e-script`)를 준비했다. 2026-10-29 별도 Compose 프로젝트(빈 볼륨)로 실측 49/49 PASS(`docs/PILOT_QA.md`). 남은 것: 공개 VPS 동선 실측.
- **2026-10-28 현장 보관 ↔ 생성 경합 방벽(PR #218, main·VPS `38863fd`)**: 새 문서 생성의 커밋 직전 재확인·롤백 적용. 남은 것: 실제 MySQL·Feign 동시 경합 실측 — 매입·견적 격리 CI PASS(2026-10-29), 세금계산서 격리 CI PASS(2026-10-31, PR #240), 보증 직접 등록 격리 CI PASS(2026-10-31, PR #242), 매입 수정·견적 확정 변경 경로 경합 스크립트 추가(2026-10-31, PR #244 CI PASS — outbox 테이블 잠금 + 행 잠금 보유 증명), 매입 삭제·세금계산서 수정·입금 취소·보증 수정 경합(2026-10-31, PR #245 — 경로별 첫 SQL 테이블 잠금), 견적 초안 수정은 FK 메타데이터 잠금 때문에 테이블 잠금 방식 불가 → `estimate_items` 행 잠금+`data_lock_waits` 증명으로 재추가(2026-10-31, PR #246 CI PASS), 견적 초안·세금계산서·보증 삭제와 증빙 연결/해제 경합 추가(2026-10-31, PR #248 CI PASS — 견적 삭제 `estimate_items` 행 잠금, 세금계산서 삭제 `tax_payments`·보증 삭제 `warranty_audit_events` 테이블 잠금, 증빙 연결/해제는 `purchases` 보조 인덱스 갭 잠금), 보증 PDF 업로드 경합 추가(2026-10-31, 브랜치 `claude/warranty-upload-race` — `defect_warranties` 테이블 잠금, 보관 후 400·행/이력 0·저장 PDF 삭제·OCR 미예약, 대조군 202 PENDING·PDF 1개; 로컬 17개 시나리오 PASS, PR #252 CI PASS). 남은 것: 재확인 이후 커밋 전 구간(커밋 단계 예외 시 행 존재 재조회 분기)은 미실측. 리뷰 후속 후보 — (a) ~~변경·확정 경로 확장~~ 2026-10-29 PR #221로 완료(main·VPS `077ba71`), (b) ~~Feign GET 재시도로 잠금 보유 증가~~ 2026-10-29 문서 서비스 4곳 LB 재시도 비활성화(503 6.0→3.1초 실측), (c) ~~보증 업로드 커밋 결과 불확실 시 행 존재 재조회~~ 2026-10-29 PR #225로 완료(main·VPS `ae8be6c`).
- **관련 파일**: `docs/PILOT_QA.md`, `frontend/src/pages/`, `chat-service`, 각 업무 서비스
- **2026-10-28 복원 후 손익 수리(PR #205)**: PR #203 독립 검토에서 삭제 매입의 등록/삭제가 모두 미소비이면 재계산 후 지연 등록으로 원가가 부활하는 결함을 찾아, 삭제 행을 포함한 원천 outbox eventId를 손익과 함께 수신기록에 반영하도록 보강했다. 로컬 전체 Gradle·독립 보안 재검토와 격리 MySQL·Feign·Kafka CI PASS. 최종 SHA CI·develop 통합은 PR에서 확인한다. 실제 복원본·main·VPS 검증은 후속 게이트로 유지한다.
- **예상 규모**: M~L
- **상태**: IN_PROGRESS

---

## P1 — 중기

### 사진 견적 초안 — 운영 반영과 판독 품질
- **배경**: 기능은 #310·#311(백엔드·화면)·#312(배포 전 백업에 사진 원본 포함)로 develop 완료, 로컬 실측 PASS(2026-12-02)
- **남은 일**: VPS 배포(main 릴리스 후), VPS `.env`에 `CLAUDE_API_KEY` 설정(root·사용자 몫 — VPS는 메모리상 로컬 비전 모델 불가, 키 없으면 사진 판독 503으로 안내), 실제 휴대폰 사진(손글씨·기울기·그늘)으로 3B 로컬 모델과 Claude 정확도 비교, 견적 저장 시 사진 초안 id 연결(출처 추적)
- **관련 파일**: `estimate-service/.../domain/draft/`, `frontend/src/pages/estimate/PhotoDraftModal.tsx`
- **예상 규모**: S~M
- **상태**: TODO

### 로컬 USB 자료 적재 마무리

- **상태(2026-11-04)**: 2024~2026 견적·매출 세금계산서 일부·매입(미배정) 로컬 적재 완료
- **2026-12-02 Mac**: USB `견적서/2026` 187파일 미리보기 — 이미 적재 89, 새로 적재 31(로그인 세션 필요), 확인 필요 5, 오류 13. 합계 불일치 7파일은 할인·절사 표기가 없어 양식 해석(병합 품명 상속 등) 원인으로 추정 → 파일별 조사. 가져오기 도구는 Mac에서 `.local/venv`(openpyxl)로 실행
- **남은 일**: 2026 신규 31건 적재(로그인 탭 필요), 합계 불일치 7파일 조사, 가족이 매입 화면에서 현장 배정(사용자 몫), 매출 세금계산서 미연결 47행, 수정(음수) 세금계산서 처리 방식 결정(tax/purchase가 음수 미지원), 2024 다른 견적 양식 99건, 공내역서 단가 기입 4건 현장 미상, 2020~2023 자료, 보증 PDF
- **원칙**: 로컬 개발 DB만, 운영 VPS DB 금지, USB 읽기 전용, 실데이터 Git 금지

### 업무 시각 저장 기준 통일 (KST 원시값 +9h 불일치)
  - 배경: 컨테이너 JVM은 UTC, JDBC는 `serverTimezone=Asia/Seoul`이다. 최근 코드가 `LocalDateTime.now(Asia/Seoul)`로 저장하는 필드(site/client `archived_at`, 보증 감사 `occurred_at`, 보존 `deleted_at`/`purged_at`)는 DB 원시값이 같은 행의 `created_at`보다 +9시간으로 보인다(2026-10-21 Docker 실측). API 왕복 값은 일치해 사용자 화면 오류는 확인되지 않았다
  - 산출물: 서비스별 시각 생성 기준(JVM 기본 시간대 vs 명시 KST) 하나로 통일, 기존 행 보정 여부 판단, 원시값 대조 테스트
  - 관련 파일: site-service·notification-service 엔티티/서비스, `application-docker.yml`, `docs/PILOT_QA.md`
  - 2026-10-22 진행: 원인은 컨테이너 JVM 기본 시간대 UTC다. `@CreatedDate`·`LocalDateTime.now()`(알림·견적 작성일·outbox·대시보드 생성 시각 등)가 UTC 벽시계로 저장되고, API가 시간대 없는 값을 내려 브라우저가 KST로 해석한다 → 새 알림이 "9시간 전", 00~09시 작성일이 전날로 보일 수 있다(코드 대조, 화면 실측 PENDING). **에이전트 결정(추천안, 사용자 위임)**: 앱 이미지에 `ENV TZ=Asia/Seoul`을 넣어 모든 JVM(docker exec 포함)을 KST로 통일하고 CI 정적 테스트로 고정했다. 대안: 응답에 오프셋 포함(Instant/OffsetDateTime) — 변경 범위가 커서 보류.
  - 2026-10-22 실측: 같은 기반 이미지(`eclipse-temurin:17` jammy)에서 `TZ=Asia/Seoul`이면 JVM 기본 시간대 `Asia/Seoul`·`now()` KST, 없으면 `Etc/UTC`(원인 재현). OS zoneinfo도 포함됨.
  - 2026-10-22 로컬 풀 Docker 실측 PASS: 컨테이너 `TZ=Asia/Seoul`, 새 행 `created_at`·`archived_at` 원시값 동일 KST 기준, 새 알림 `createdAt` 현재 KST와 1분 이내(`docs/PILOT_QA.md`).
  - 2026-10-22 VPS `1d2497e` 반영 완료(처리 중 작업 0건 확인 후 배포). 남은 것: 서버 내부 컨테이너 TZ·새 행 원시값 실측(root 권한 필요). 전환 시점 주의 — 기존 테스트 행의 UTC 값은 9시간 이르게 보이며 보정하지 않는다(실데이터 없음). 배포 순간 처리 중인 outbox의 lease/재시도 시각이 9시간 지난 것으로 보여 즉시 재시도될 수 있고(eventId 멱등), 30분 넘은 것으로 보이는 OCR `PENDING`은 `FAILED`로 전환되어 수동 보정이 필요할 수 있다. VPS 반영 전 처리 중 작업이 없는지 확인한다.

### VPS 비공개 파일럿 배포
- **배경**: 기존 OpenClaw 템플릿 VPS를 초기화하고 BuildFlow를 올리되, 2 vCPU/8 GiB 용량과 주간 백업만으로 공개 실사용을 가정할 수 없다. 사용자가 현재 VPS에 보존할 데이터·서비스가 없다고 확인했다.
- **산출물**: Plain OS Ubuntu 24.04 전환, 새 SSH 지문·전용 계정 검증, Docker/Compose 설치, loopback+SSH 터널 파일럿, 순차 빌드·CRUD/PDF·재부팅 복구 검증, DB+업로드 파일 외부 백업·격리 복원 게이트
- **현재 진행**: Plain OS Ubuntu 24.04 LTS, 고정 host key·비root 키 접속, Docker/Compose, 서버 전용 비밀값(`0600`)과 앱 기동 완료. SSH 터널에서 관리자 로그인·UI 로그아웃, 임시 현장 생성/조회/삭제·동일 토큰 재사용 401을 확인했다. 커널 패치 후 재부팅·서비스 복귀를 검증했고 공개 HTTPS 테스트 파일럿은 별도 항목에서 관리한다. 전체 업무 CRUD/PDF와 DB+업로드 파일 외부 백업·격리 복원은 미완료다.
- **복구 선행 작업**: SQL-only v1을 전체 복구로 오인하지 않도록 경고하고, 업로드 파일 전용 오프라인 검사·합성 회귀를 추가했다. v2 합성 패키지와 격리 복원 DB 행의 ID·파일 경로 대조 준비 도구, `warranty_uploads` 읽기 전용 preflight를 마련했다. DB writer/연결 0 상태에서 SQL과 파일 볼륨을 함께 읽고 SHA·DB 참조를 대조하는 **진단용 v2 snapshot**을 준비했다. 출력은 `INCOMPLETE`로 유지하고 일반 검증·복원은 계속 거부한다. 합성 v2 SQL+PDF 패키지의 새 격리 볼륨 복사·해시·복원 DB 참조 대조와 기존 v1 SQL-only 복원을 로컬 Docker에서 실측했다. 이어 별도 무작위 Compose 프로젝트의 합성 MySQL·업로드 볼륨에서 실제 snapshot 스크립트→새 DB·볼륨 복원까지 실측했다. Windows 전용 ACL 차단을 플랫폼별 비공개 경로·umask·UID 검사로 교체한 PR #109는 Linux/Windows 포함 CI 5개 PASS 후 `develop`에 병합했다. 실제 Ubuntu Docker volume 소유권·VPS 실행은 미검증이다. 이는 운영 원본 snapshot이나 외부 복구의 통과 증거가 아니다. 다음은 실제 쓰기 중지/외부 writer 차단 확인(기본 DB가 다른 외부 writer는 현재 PROCESSLIST 필터만으로 증명 불가) → 운영 원본 snapshot·ACL 실측 → 격리 복원과 관리자 자격 증명 로그인 → 외부 암호화 사본의 빈 환경 복원이다. OCR `PENDING`과 Kafka 미소비 `SENT`의 복구/재조정도 별도로 통과해야 한다. 2026-10-23 읽기 전용 `scripts/db/restore-reconcile-check.ps1`(OCR PENDING·outbox 상태·미소비 SENT·손익 원천 불일치 분류)과 런북 "복원 후 재조정"을 추가하고 합성 격리 MySQL에서 실측했다. `UNEXPLAINED` 대응용 `POST /sites/{id}/profit/reconcile`(dry-run 기본·`apply=true` 반영, 현장 잠금 아래 원천 Feign 조회, 견적 eventId 수신기록·매입 revision으로 늦은 이벤트 무시)을 구현했다(main·VPS 미반영). 남은 것: 실제 복원본에서 점검·재계산 실행.
- **관련 파일**: `docker-compose.vps.yml`, `docs/VPS_PRIVATE_PILOT.md`, `.claude/plans/2026-10-01-vps-private-pilot.md`
- **예상 규모**: M~L
- **상태**: IN_PROGRESS

### 실데이터용 DB 스키마 마이그레이션 체계
- **배경**: 인증 서비스는 `schema.sql` + `ddl-auto: validate`, 나머지 DB 사용 6개 서비스는 `ddl-auto: update`이며 버전 관리형 마이그레이션 도구가 없다. 인증 스키마 전환과 실데이터 보존 전에 명시적 백업·복구·검증 경로가 필요하다.
- **단계**: A) 7개 스키마 백업·오프라인 무결성 검증 → B) 격리 임시 volume 복원·관리자 로그인 검증 → C) auth Flyway 파일럿 → D) chat/estimate → purchase/tax → site/notification 순차 전환 → E) runtime DB 사용자 최소 권한 분리
- **안전 기준**: 실제 MySQL `SHOW CREATE TABLE`/no-data dump 전에는 V1을 추정 작성하지 않음, 기존 DB는 백업·복원 성공 후 명시적 일회성 baseline, 상시 `baseline-on-migrate=true` 및 Flyway+Hibernate `update` 동시 사용 금지
- **현재 진행**: Phase A 완료. Phase B의 격리 임시 volume 실제 복원, manifest/행 수/digest/`CHECK TABLE`, auth `ddl-auto=validate`와 전후 DB 불변까지 통과했다. 백업 속 관리자 로그인 검증: 2026-10-31 합성 경로 로컬·PR #253 CI PASS — 합성 원본 DB에 실행 중 무작위 생성한 관리자를 auth-service `AdminBootstrapRunner`(BCrypt)로 만들고 백업→격리 복원 후 격리 auth-service에서 같은 자격 증명 로그인(토큰 발급)·로그아웃, 틀린 비밀번호 401을 단언(`test-v2-snapshot-docker.ps1` → `restore-test.ps1 -SyntheticAdminFromEnvironment`). 실제 운영 백업 속 기존 관리자 로그인(대화형 `-ValidateLogin`)은 여전히 PENDING. Phase C의 빈 DB 전용 opt-in auth Flyway V1과 Phase D의 chat/estimate/purchase/tax Flyway V1은 격리 MySQL 8 CI를 통과해 develop에 통합했다. 2026-10-22 site V1(5개 테이블)은 로컬 MySQL 8 `SHOW CREATE TABLE`로 작성해 격리 빈 DB에서 V1 적용·Hibernate validate PASS, CI `site-flyway` 작업 추가. notification V1(6개 테이블)도 같은 방식으로 PASS, CI `notification-flyway` 추가 — 7개 DB 서비스 모두 신규 DB 전용 V1을 갖췄다. 남은 것: 기존 DB 일회성 baseline(백업·복원 검증 후), 운영 프로파일 전환, runtime DB 사용자 최소 권한(Phase E). 기존 DB baseline·운영 프로파일 전환은 하지 않았다. 2026-10-23 Phase E1(서비스별 자기 스키마 전용 계정 `buildflow_<svc>`, DDL 포함·opt-in, 기본 root 유지): `scripts/db/service-accounts.ps1`·compose `<SVC>_DB_USERNAME/PASSWORD`·격리 MySQL 검증과 CI `db-service-accounts` 추가, 로컬 격리 PASS — 기존 로컬·VPS DB 미적용. E2(Flyway 운영 전환 후 DML 전용)는 후속. 2026-10-23 격리 리허설(`scripts/db/flyway-baseline-rehearsal.ps1`): 현재 코드의 ddl-auto 스키마와 V1이 7개 서비스 모두 의미 차이 0(charset 표기·컬럼 순서만 무해 차이), 일회성 baseline(1)→migrate 0·validate PASS. 운영 실제 DDL은 VPS 접근 불가로 미대조 — 운영 백업 격리 복원본과 같은 비교가 baseline 전 남은 게이트.
- **운영 DDL 대조 경로 (2026-10-23)**: root 래퍼 읽기 전용 `schema` 모드 + 리허설 `-ProdDdlPath`/`-V1DdlDirectory` 비교·합성 픽스처 테스트 준비(브랜치 `claude/prod-ddl-compare`). 남은 것: main 병합 후 root 래퍼 재설치 → `sudo buildflow-release schema > prod-ddl.sql` 실측 대조 → 차이 시 정렬 SQL 격리 검증.
- **산출물**: 서비스별 버전 마이그레이션 전략, 인증 스키마 전환 스크립트, 백업·격리 복구 검증, 운영 프로파일의 `ddl-auto` 정책
- **관련 파일**: 7개 서비스 `application*.yml`, 각 서비스 DB 스키마, 배포 문서
- **예상 규모**: M~L
- **상태**: IN_PROGRESS

### VPS 외부 HTTPS 테스트 접속
- **배경**: 사용자가 모바일·외부 PC에서 앱 설치 없이 VPS를 확인하려 한다. 현재 앱 포트는 모두 loopback이며 VPS 기본 호스트명이 공인 IP를 가리킨다. 자체 도메인은 아직 없다.
- **범위**: 비공개 파일럿의 **테스트 데이터만** 외부 HTTPS에서 볼 수 있게 한다. 실데이터 운영 승격·CI/CD 자동 배포와 구분한다.
- **산출물**: 공식 이미지 기반 HTTPS reverse proxy, 80→443 리다이렉트, 로그인 시도 제한, Host/CORS·프록시 헤더 검증, 80/443 외 앱·DB 포트 차단 재확인, 공인 인증서·외부망 로그인/401 스모크. 기본 호스트명 인증서 발급이 불가하면 임의 우회 없이 사용자 소유 도메인을 준비한다.
- **현재 진행**: 공인 인증서·외부 HTTPS 로그인/대시보드, 정상 HTTP 308, 잘못된 Host 421, 무인증 API 401, 로그인 429·미허용 Origin 403, 외부 내부 포트 차단을 실측했다. 첫 Host 실패는 볼륨 보존 private 롤백으로 복구하고 PR #75 수정 뒤 재공개했다. 공개 경로의 로그아웃 전 동일 토큰 재사용 401과 파일럿 전체 CRUD/PDF는 남아 있다.
- **안전 기준**: `docs/SECURITY_OPERATIONS.md`의 공개 게이트를 적용한다. 특히 UI 로그아웃 전 토큰 재사용 401, 실제 TLS/Host/429/CORS·외부 포트 확인 전 개방 완료로 판정하지 않는다. 인증서/로그인/포트 중 하나라도 실패하면 공개를 중단하고 SSH 터널 파일럿으로 복귀한다. 실제 업무 데이터는 DB 마이그레이션·DB+업로드 파일 외부 백업/격리 복원 게이트 전 입력하지 않는다.
- **관련 파일**: 신규 공개 Compose override와 reverse proxy 설정, `frontend/nginx.conf`, `docs/VPS_PRIVATE_PILOT.md`
- **예상 규모**: M
- **상태**: IN_PROGRESS

### 보안·인프라 반복 점검 및 공개 전 하드닝
- **배경**: 사용자가 공개 전 체크리스트와 역할별 반복 유지보수를 요청했다. UI 로그아웃 토큰 미폐기와 Compose 검증 우회는 수정·비공개 실측했다. SSH 비밀번호·keyboard-interactive를 차단하고 커널 패치/재부팅 복구를 검증했으며 root 키·외부 22는 터널·복구 경로 때문에 유지한다.
- **산출물**: `AGENTS.md` 하네스·역할 지침·`docs/SECURITY_OPERATIONS.md`, 코드/CI 회귀, 사용자 프롬프트마다 마지막 단계의 읽기 전용 보안·인프라 점검과 변화 시 보고. 기존 일일 예약 heartbeat 2건은 2026-10-09 사용자 요청으로 삭제했다. SSH 정책 변경·패치/재부팅은 Web Console 및 별도 키 재접속 복구 확인 후 수행.
- **경계**: 모니터가 서버 변경·백업 복원·포트 개방·운영 배포를 무인 실행하지 않는다. 이메일/Discord 연동은 수신 채널·secret 설정 후 별도 실측.
- **2026-10-22 발견(Gateway 우회 신뢰 경계)**: 로컬 풀 Docker에서 site·estimate·purchase·tax·notification 서비스 포트(`127.0.0.1:8082~8086`)를 토큰 없이 직접 호출해도 생성·삭제가 성공했다. 외부 공개 포트는 없고(VPS도 127.0.0.1 바인딩) 인증은 Gateway에서만 한다. 서버 안의 다른 프로세스·SSH 터널 사용자가 인증과 감사 기록(`X-User-Id` 임의 지정)을 우회할 수 있다. 추천: 실데이터 전 VPS에서 서비스 포트 게시 제거(내부 네트워크만) 또는 서비스 측 토큰 재검증. 대안: 현 상태 유지(단일 관리자·호스트 신뢰 전제를 문서화). **2026-10-22 에이전트 결정·구현**: 공개 스택에서 업무 서비스·Eureka·Config 포트 비게시(`ports: !reset []`)와 CI 검증기 허용 목록. 이어서 Redis(비밀번호 없음·토큰 블랙리스트)·Kafka(임의 이벤트 주입)·Zipkin도 비게시. 남은 것: MySQL loopback(비밀번호 보호, 운영 접속 경로)은 유지, 서비스 측 토큰 재검증은 보류. 2026-10-23 독립 보안 검토 후속: 프록시용 네트워크(caddy↔frontend↔gateway)와 업무 내부 네트워크 분리(caddy/frontend 컨테이너 침해 시 업무 서비스 직접 호출 차단, Low) — 2026-10-23 저장소 완료(`docker-compose.public.yml`의 `buildflow-edge`, CI 검사), VPS 미반영. 릴리스 래퍼는 저장소 root 소유·git 훅 비활성 검사를 추가했고 서버 설치본 재설치(root)는 사용자 몫, `buildflow-release` 설치본 갱신(root, status 내부 health).
- **관련 파일**: `AGENTS.md`, `.claude/agents/`, `frontend`, `scripts/vps/`, `docs/SECURITY_OPERATIONS.md`
- **예상 규모**: M
- **상태**: IN_PROGRESS

### 단일 VPS 운영 릴리스 CI/CD
- **배경**: ADR-018에 따라 로컬 `develop` 개발·GitHub CI와 VPS의 `main` 운영 릴리스를 분리한다. 현재 CI는 테스트·빌드를 검증하지만 VPS 자동 배포와 안전한 승격 경로는 없다.
- **선행조건**: VPS 파일럿 CRUD/PDF·재부팅 회귀, 버전 관리형 DB 마이그레이션, DB+업로드 파일 외부 백업·격리 복원 및 최소 권한 DB 계정 완료. 그 전에는 운영 DB 대상 자동 배포를 켜지 않는다.
- **산출물**: CI 성공·PR/SHA 검증 후 릴리스 고정, 배포 전 백업/복원 가능성·마이그레이션 점검, 순차 배포·헬스/스모크·실패 시 중단과 복귀 절차. GitHub에서 VPS로의 배포 인증은 최소 권한과 비밀값 관리 기준을 별도 설계한다. 사용자가 빌드·테스트 실패와 운영 배포 성공/실패를 실제 알림으로 받도록 구성한다. 1인 운영 기본안은 GitHub Actions 실패 메일 + Discord 전용 채널 웹훅이며 Slack은 보류한다. 웹훅 URL은 GitHub Environment secret에만 저장하고 알림에는 상태·커밋·실행 링크만 포함한다.
- **접근 정책**: ADR-020. 현재는 SSH 터널·읽기 전용 점검에 22가 필요하다. 장래 외부 22를 평소 차단하려면 공개 사용자 접속, 독립 점검·알림, Web Console 복구·원격 재개방을 실측한다. outbound 릴리스 pull은 고정 SHA/image digest·출처/무결성·최소 실행 권한·승인/롤백을 검증할 **후보 설계**다. 현재 PUBLIC 저장소의 일반 self-hosted runner를 운영 VPS에 직접 두지 않는다. CI에는 병합된 `main` SHA 재검증과 read-only `GITHUB_TOKEN`만 먼저 적용한다.
- **현재 진행**: PR #92 병합 후 `main` CI 5개와 후속 릴리스 후보 job이 통과했고, SHA·7개 Git 원본 파일 해시가 일치하는 JSON artifact를 확인했다. 이는 이미지 게시·VPS 적용·실데이터 승격이 아니다. `main` 브랜치의 required status checks가 비어 있어 변경 승인과 설정 검증이 별도 필요하다.
- **관련 파일**: `.github/workflows/`, `docker-compose.vps.yml`, `docs/VPS_PRIVATE_PILOT.md`, `docs/DECISIONS.md`
- **예상 규모**: M
- **상태**: IN_PROGRESS

### 문서 코어 Stage 1 — 원본 보존·가져오기·관계 검토 기반
- **배경**: USB 실제 자료는 폴더·파일명·날짜만으로 수정본, 추가공사, 다른 현장을 안전하게 구분할 수 없다. 실데이터 입력 전에 원본과 해석을 분리하고 사용자의 확정 판단을 축적할 기반이 필요하다. 장기 원칙은 `docs/PRODUCT_VISION.md`와 ADR-017을 따른다.
- **선행조건**: 실데이터용 DB 마이그레이션·백업/복구 체계를 먼저 완료하고 파일 저장소와 DB를 함께 복원할 수 있어야 한다.
- **현재 진행**: 2026년 견적 `.xlsx`의 로컬 읽기 전용 SHA-256 목록화 도구와 합성 실패 회귀를 준비했다. 실제 폴더는 일반 목록 108개, 숨김 포함 169개이며 두 배치의 관찰값이 일치했다. 숨김 61개는 별도 검토 대상으로 보류한다. 이는 관리 저장소 사본, VPS 이전 또는 관계 확정이 아니다. 임금·계좌 등 민감 자료는 별도 보관·앱 노출 보류로 두고, 확정 사례와 정정 이력을 쌓으며 견적 규칙을 점진 보정한다.
- **산출물**: `DocumentBlob`·`DocumentSource`·`ImportBatch/Observation`·`ExtractionRun` 분리, 읽기 전용 가져오기 배치, 임시 복사→원본/사본 SHA-256 대조→원자적 승격, 견적 작업/버전/관계 후보, append-only 검토 결정, `수정본/추가공사/다른 현장/보류` 검토함, 작업별 회계 유효 버전 0..1 제약
- **보존·복구**: 완료된 배치 checkpoint 기준으로 가져오기·관계 확정을 동결하고 DB가 참조하는 Blob을 함께 백업. 내부 `storageKey` 기반 백업 manifest와 휴대용 `packageRelativePath` 기반 내보내기를 분리하며, 원본·출처·추출 이력·관계 후보·확정/번복 결정·스키마 버전·감사 이력을 다른 물리 대상과 빈 환경에 복원해 체크섬·참조 ID·회계 유효 버전을 검증
- **보안 기준**: 허용 형식·크기 제한, path traversal·symlink 차단, 매크로/실행 파일 비실행, 원문·추출 결과의 민감정보 로그 금지, 관리 저장소 로컬 ACL과 백업 보호
- **범위 제한**: 첫 파일럿은 로컬 설정으로 지정한 읽기 전용 소스의 `견적서/2026` `.xlsx`로 제한. 실제 절대경로와 업체명은 Git 추적 파일에 기록하지 않는다. `.xls`·PDF·범용 스키마 편집기·벡터 DB·멀티테넌시는 후속 단계에서 필요를 검증한 뒤 결정
- **필수 회귀**: 동일 바이트/다른 출처, 같은 이름/다른 바이트, 복사 중 변경·중단, 수정본 3개/유효 버전 1개, 추가공사 별도 반영, 제안 거절·결정 번복, 빈 환경 체크섬·참조 무결성 복원
- **관련 파일**: `estimate-service`, `frontend`, 신규 파일 저장/가져오기 모듈, `docs/ERD.md`, `docs/API_SPEC.md`
- **예상 규모**: L (원본 카탈로그 → 관계 검토 → Assistant 연동으로 분할)
- **상태**: TODO

### 실데이터 파일럿 온보딩 (현장 1개 끝까지 입력)
- **배경**: 실사용 UI 동선과 금액 집계 신뢰성을 먼저 보강한 뒤, 추측 대신 실데이터에서 다음 요구사항 도출 — USB의 실제 현장 자료 1개를 원본 보존·관계 검토부터 거래처→현장→견적(공내역서 파싱)→매입→세금계산서→보증보험까지 실제로 입력
- **산출물**: 온보딩 중 드러난 갭 목록(입력 필드 부족, 현장별 문서함(원본 파일 보관 — 현재 warranty PDF만 저장됨) 필요성, 과거 현장 일괄 입력 UX 등)을 BACKLOG 신규 항목으로 전환
- **예상 규모**: S~M (사용자 참여 필요 — USB 자료 준비)
- **상태**: TODO

---

## P2 — 인프라/툴링

### chat-service Phase 3 (Phase 1·2 완료, 견고화/확장)
- **Phase 3**: 도구 확장·tool_call_id 견고화·C 폴백 라우터 2026-10-22 모두 완료(`IntentRouter`: 첫 라운드에 도구를 고르지 않은 업무 질문을 키워드·현장 이름으로 도구에 매핑해 근거를 넣고 다시 답함). 2026-10-28 로컬 실제 Ollama로 목록·요약·인사 3문항 답변과 조각 스트리밍 PASS(`docs/PILOT_QA.md`). 요약 도구 결정적 통계 전환(44→6초)·금액/비율 사전 문자열화·현장 siteId 힌트·404 재탐색 안내로 금액 오독과 현장 미식별 수리. 다국어 토큰 잡음은 2026-10-29 qwen3:8b 비교로 해소 가능 확인(정확도 동일·잡음 없음·2~3배 느림, `docs/PILOT_QA.md`). 남은 것: VPS 모델 기동 시 하드웨어 속도 기준으로 기본 모델 선택
- **추가(Phase 2 리뷰/검증에서 이관)**: ~~모델 실시간 토큰 스트리밍~~ 2026-10-23 완료(도구 없이 새로 생성하는 답변 — 폴백 재답변·라운드 상한 강제 답변 — 은 Ollama stream:true NDJSON 조각을 도착 즉시 전달. 도구 선택 라운드는 stream:false 유지, 첫 라운드 무도구 답변은 재생성 없이 조각 relay). 실제 Ollama 스트리밍 로컬 실측 PASS(2026-10-28). ~~프론트 per-token 전체 리스트 리렌더 최적화~~ 2026-10-22 완료(`ChatMessageItem` memo — 조각마다 마지막 답변만 다시 그림)
- 2026-10-22: 대화 이력은 최근 `chat.history-limit`개만 DB에서 조회(시각·id 역순 Pageable 후 시간순 복원)하도록 변경 완료
- 7b 토큰 잡음("마argin율") 2026-07-04·07-15 반복 실측 → 견고화 근거

### CI 손익 복구 job 격리 인프라 기동 불안정
- **배경**: `손익 복구 (MySQL · Feign · Kafka)` job이 "Infrastructure startup failed once; retrying" 후에도 실패하는 일이 #208(2026-10-28)·#229(2026-10-29)에서 반복됐다. 둘 다 재실행으로 통과해 코드 결함은 아니지만 릴리스를 지연시킨다. 스크립트가 하위 출력(`subprocess output withheld`)을 숨겨 원인이 보이지 않는다.
- **산출물**: 실패 시 비밀값을 제외한 컨테이너 상태·마지막 로그 일부를 남기는 진단 출력, 기동 대기 조건(health 대기 시간·포트 경합) 점검, 필요 시 재시도 간격 조정
- **2026-10-31 진행**: #231 진단 출력으로 원인 단서 확보 — Kafka가 기동 3초 만에 `Error starting LogManager`로 종료, 같은 컨테이너 재시작도 동일 실패(PR #250 CI). 로컬은 같은 설정 5/5 정상이라 재현 불가. 치명 오류 뒤 원인 줄 15줄을 남기고 재시도 때 컨테이너를 재생성하도록 보강(로컬 손익 복구 PASS). 다음 실패 때 원인 줄로 근본 조치를 정한다.
- **2026-11-01 원인 확정·수리**: #251의 원인 줄 출력으로 Kafka `OutOfMemoryError: Java heap space`(LogCleaner `SkimpyOffsetMap`이 기본 128MiB 중복 제거 버퍼를 -Xmx256m 힙에서 할당) 확인. 격리 테스트 Kafka에 `KAFKA_CFG_LOG_CLEANER_DEDUPE_BUFFER_SIZE=16MiB` 지정. VPS(-Xmx384m)·로컬 기본 Compose는 영향 범위 밖이라 유지.
- **관련 파일**: `scripts/db/test-profit-reconcile-docker.py`, `.github/workflows/ci.yml`
- **예상 규모**: S
- **상태**: TODO

### 테스트 커버리지 확장 (파운데이션은 2026-07-04 완료)
- 파일럿(chat ToolExecutor/ToolCatalog, useListFilters) 완료 → 나머지 순수 로직으로 확장
- 2026-10-17: 현장 마진·마진율과 tax 미수금 계산 테스트 추가(마진율 DECIMAL(5,2) 초과 저장 실패 결함 발견·수정)
- 2026-10-17: estimate Ollama 응답 JSON 추출 테스트 추가(대괄호 설명 앞붙임 파싱 실패·빈 응답 NPE 결함 발견·수정)
- 2026-10-22: `useFilterParams`(타입별 파싱·잘못된 값 URL 정리·비운 값 삭제)·`useDebouncedValue` 테스트 추가 — 프론트 훅 3개 모두 테스트 보유
- 2026-10-22: 보증 만료 알림 발행 직전 판정(`WarrantyOutboxEligibility`)·대시보드 손익 집계(`DashboardService`) 테스트 추가
- 2026-10-22: site `OllamaService`(응답 content 반환, 빈 본문·5xx·연결 오류의 OLLAMA_API_FAILED 수렴, 프롬프트 금액 지수 표기 금지) 테스트 추가
- 남은 후보: 없음(신규 순수 로직 추가 시 동반)
- **예상 규모**: S~M (점진적)

---

## 보류 / 결정 대기

(없음)

---

## 변경 이력

| 날짜 | 작업 |
|------|------|
| 2026-06-10 | 초기 작성 — PROGRESS.md "다음 작업" 섹션에서 이관 |
| 2026-06-10 | /review 후속 fix 2건 완료 → 제거 |
| 2026-06-10 | PR 생성 자동화 + main 보호 룰 도입 (BACKLOG 항목 외 메타 작업) |
| 2026-06-10 | 글로벌 번호 제거 (#1, #2 같은 번호 매김 폐기, 헤딩만 사용) — drift 정렬 |
| 2026-06-13 | PR 머지 자동화 도입 (BACKLOG 항목 외 메타 작업) — ADR-011 v2 |
| 2026-06-14 | docker-compose obsolete `version:` 제거 + `.env.example` 신설 (윈도우 이동 전 정리) |
| 2026-06-18 | warranty 만료 스케줄러 + Kafka 발행 Phase 1 완료 → P0 항목을 Phase 2(OCR)로 갱신 |
| 2026-06-18 | warranty PDF OCR Phase 2 완료 → P0 항목을 프론트 업로드/상태 표시로 갱신 |
| 2026-06-18 | ADR-012 위임 모드 정식 도입 (BACKLOG 항목 외 메타 작업) |
| 2026-06-18 | 프론트 PDF 업로드 + OCR 상태 표시 완료 → P0 비움. P1에 Warranty 타입 일치 신규 등록 |
| 2026-06-21 | 위임 모드 5 사이클 일괄 처리 — P1 4건 완료(InputNumber/Warranty optional/SiteSelect/필터 명명+추론), useListFilters는 별도 분리 |
| 2026-06-21 | 백엔드 DefectWarranty.coverageAmount 필드 추가 완료 — 사이클 2 짝 완성 (frontend↔backend 일치) |
| 2026-06-22 | /code-review로 critical+high 7건 발견 → 사이클 A 핫픽스 완료. MEDIUM 7건은 P1 신규 등록 |
| 2026-06-22 | ADR-013 자동 코드 리뷰 5.5단계 정식 도입 (BACKLOG 항목 외 메타 작업) |
| 2026-06-22 | P1 MEDIUM 6건 fix 완료 + 5.5단계 자동 리뷰 HIGH 1건 즉시 fix. MEDIUM 2건/LOW 2건 분리 등록 |
| 2026-06-26 | P2 LOW 2건 정리 — parser 다중 라벨 순회 + isExpiringSoon dead 메서드 제거 |
| 2026-07-01 | P1 MEDIUM 2건(parser 거리 제약 + update Optional 3-state) 완료 + 5.5 리뷰 HIGH 2건(greedy group 캡처 + gap 임계값) 즉시 fix |
| 2026-07-01 | ADR-014 [TRIAL] 능동 발의 실험 도입 — 다음 세션 회고 대상, P0에 피드백 항목 등록 |
| 2026-07-03 | ADR-014 [TRIAL] 1회차 회고(발의 0건) → 실험 연장, 회고 트리거 조정 (PR #35) |
| 2026-07-03 | BACKLOG 발의(실험 데이터 #2) → 미추적 AGENTS.md 버전 관리 편입 완료 |
| 2026-07-04 | P1 useListFilters 추상화 완료 — 5페이지 필터 훅 통합, 5.5 리뷰 회귀 1건 자가 fix (설계 자문 발의 #3) |
| 2026-07-04 | Gradle wrapper(8.10) 생성·커밋 완료 — 컴파일 검증은 JDK 17 필요로 후속 분리 |
| 2026-07-04 | openjdk@17 설치 + `./gradlew compileJava` 9개 서비스 컴파일 통과 — 백엔드 컴파일 검증 최초 성공, P2 닫음 |
| 2026-07-04 | 능동 발의 실험 2회차 회고 → **확정(CONFIRMED)** — ADR-014 v1.0 정식화, [TRIAL] 종료, P0 회고 항목 제거 |
| 2026-07-04 | chat-service Phase 1 완료 — 툴콜 에이전트(아키텍처 A), 도구 4종, 이력 저장. P2를 Phase 2~3로 갱신 |
| 2026-07-04 | 테스트 파운데이션 완료 — CI(GitHub Actions) + Vitest(프론트) + 백엔드 파일럿 단위 테스트, ADR-015. chat Phase 2를 P0로 |
| 2026-07-04 | chat Phase 1 런타임 검증 통과(툴콜+Feign+세션 실동작) + 잠복 버그 3건 fix(kafka 이미지 소멸/JDBC PublicKeyRetrieval/init chat 스키마) |
| 2026-07-15 | chat Phase 2 완료(SSE 스트리밍+채팅 패널) — 5.5 리뷰 10건 전부 fix, Gateway 경유 런타임 검증 통과. P0 비움, P1에 실데이터 파일럿 온보딩 등록, Phase 3에 실시간 스트리밍 이관 |
| 2026-07-22 | 외부 서류 작업 중 근거 실측에서 문서↔실구현 drift 발견 → P2에 "ADR-003 / 아키텍처 문서 drift 정정" 등록 |
| 2026-09-15 | 실데이터 파일럿 선행 런타임 안정화 완료 → notification DB/volume, site Ollama, Zipkin, managed network, Bun/context, ignore/검증 규칙 정렬 |
| 2026-09-18 | Windows fresh clone 개발 준비 완료 → PowerShell helper, 비밀값 로컬 생성, README/셋업, loopback Compose, Windows CI 정렬 |
| 2026-09-19 | 코드·문서 재점검: 실사용 UI, Kafka 집계 신뢰성, DB 마이그레이션, API 명세 정합성을 신규 작업으로 등록 |
| 2026-09-19 | 단일 관리자 인증 전환 및 현장 생성 첫 단계 검증 완료 — 인증 항목 제거, UI 후속은 P0 유지 |
| 2026-09-19 | 견적 확정 UI·초안 손익 제외 기준 완료 — UI 후속과 Kafka 집계 신뢰성 P0 유지 |
| 2026-09-19 | 거래처 생성→현장 자동 선택 동선 완료 — UI 수정/삭제 후속 P0 유지 |
| 2026-09-19 | GitHub 위임 규칙 정렬 및 PR #49 CI/SHA 검증 후 merge 완료 — 운영 메타 작업 제거 |
| 2026-09-19 | 현장 수정 UI PR #50 CI/SHA 검증 후 merge 완료 — 견적 후속 P0 유지 |
| 2026-09-20 | DRAFT 견적 수정/삭제 PR #51 CI/SHA 검증 후 merge 완료 — 확정본 삭제 정책 및 매입/Kafka 선후 결정 대기 |
| 2026-09-20 | 보증보험 OCR 실패 수동 보정/수정 PR #52 CI/SHA 검증 후 merge 완료 — UI 라이프사이클 P0의 매입·세금계산서 후속 유지 |
| 2026-09-20 | 세금계산서 입금 확인의 필수 요청 본문·오류 처리 PR #53 CI/SHA 검증 후 merge 완료 — 매입·세금계산서 수정/삭제와 Kafka 신뢰성 P0 유지 |
| 2026-09-20 | 사용자 결정: Kafka 신뢰성 우선, 확정 견적 삭제 금지, 입금 확인된 세금계산서 수정·삭제 금지. Kafka를 소비자 보호/outbox/순서 안전 3단계로 분할 |
| 2026-09-20 | Kafka 소비자 보호 Phase 1 PR #54 CI/SHA 검증 후 merge 완료 — outbox/매입 순서 안전 P0 유지 |
| 2026-09-23 | 제품 비전 v2 및 ADR-017 PR #56 병합 — 건설 실사용을 첫 도메인으로 유지하고 P1에 원본 보존·가져오기·관계 검토 기반 등록 |
| 2026-09-24 | 세금계산서 금액 검증·수정/삭제 UI까지 완료해 실사용 UI 라이프사이클 P0 종료 — 다음은 DB 마이그레이션 체계 |
| 2026-10-04 | 공개 HTTPS 테스트 파일럿 기동, Host 실패 발견·볼륨 보존 롤백, PR #75 수정 재배포 후 공인 인증서·Host 421·내부 포트 차단 실측 — 공개 동일 토큰 로그아웃/실데이터 게이트는 미완료 |
| 2026-10-12 | V1 납기·진행률 관리 기준선 마련 — 첫 실데이터 현장 운영을 100%로 고정, 40/100점 추정·2026-12-11 목표·검증 기반 갱신 규칙을 `docs/DELIVERY_PLAN.md`에 기록 |
| 2026-11-01 | 경로·쿼리 타입 오류 400 처리 P1 추가 → 7개 서비스 핸들러 반영 후 같은 작업에서 제거 |
