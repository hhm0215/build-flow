# BuildFlow 개발 진행상황

> 이 파일은 매 작업 세션 시작/종료 시 업데이트합니다.
> Claude와 대화 시작할 때 "PROGRESS.md 읽어줘"라고 하면 빠르게 컨텍스트 복원 가능.

## 현재 브랜치·PR: 실행 시 `git status --short --branch`와 열린 GitHub PR을 실측 (문서에 HEAD를 고정하지 않음)

## 완료된 작업 — Codex 공통 규칙 동기화 (2026-12-04)

- 사용자 질문("코덱스에서 작업하면 너랑 똑같이 작업할 수 있게 다 위임된 거 아니야?")으로 점검: AGENTS.md 손익 공식이 아직 견적 기준(오늘 CLAUDE.md만 고침)·`tax.sales.*` 토픽 누락, 로컬 실데이터 규칙·Tailscale 기동 파일이 Claude 메모리에만 있음, HANDOFF에 12-01/12-02로 대체된 옛 제한이 표시 없이 남음 → AGENTS.md·HANDOFF 갱신.

## 완료된 작업 — 현장 매출을 매출 세금계산서 기준으로 (2026-12-04)

- 사용자 결정(12-04): 견적은 부정확 → 매출은 매출 세금계산서(공급가액)만 집계, 계산서 없는 현장은 '계산서 미발행'으로 손익 합계 제외. tax `tax.sales.*` outbox(계산서별 revision)→site 매출 projection·`total_sales_amount`, 마진 = 매출 − 매입. 기존 계산서 기동 시 보충 발행·기존 마진 재계산. 대시보드·현장 상세/목록·AI 요약·채팅 문구 전환.
- 로컬 실측(풀 Docker, 적용 전 site·tax mysqldump): 보충 32건 발행·소비 32건, 매출 있는 현장 25곳 합계 4.052억 = 매출 계산서 공급가액 합계, 마진 공식 불일치 0. 미연결 계산서 47행은 BACKLOG(사용자 매핑 결정 대기).

## 완료된 작업 — 휴대폰 화면 배치 수정·로컬 Tailscale 접속 (2026-12-04)

- 사용자가 휴대폰(Tailscale)으로 로컬 사이트 확인. 로컬 frontend만 Mac Tailscale 주소에 추가 바인딩(`.local/tailnet-frontend.yml`, 저장소 밖). 390px 점검: 견적 상단 버튼 세로 꺾임·목록 처리 열 고정이 금액 가림·필터 제목 열 낭비 → 767px 이하 CSS 수정. test 377/377·lint·build PASS.

## 완료된 작업 — 공개 소개 페이지·관리자 로그인 진입 (2026-12-04)

- 사용자 요청: 전체 기능 온보딩 페이지 + "관리자 로그인" 버튼으로 진입(포트폴리오 겸용). `/` 로그인 전 소개(흐름·기능·처음 쓰는 법·기술 구성, 정적 문구만), 로그인 후 `/dashboard`, `/guide`·사이드바 "사용 안내", 로그인 화면 소개로 돌아가기. 프론트 test 377/377·lint·build PASS, 로컬 preview 스크린샷 확인.

## 완료된 작업 — 견적 화면에서 현장 바로 만들기·자동 연결 (2026-12-04)

- 사용자 지적(12-04): 견적마다 현장을 먼저 따로 만들어야 하는 규칙은 사용자가 정한 적 없음(04-08 최초 구현 때 에이전트가 정함). 사용자 선택 1안.
- 견적 작성 현장 칸에서 새 이름 입력 → 수주 전 현장 즉시 생성·선택, 사진·공내역서 제목과 같은 현장 자동 선택(없으면 새 현장 제안), 수주 전 현장 견적 확정 시 시공 중 전환(기본 켬). 프론트만, test 373/373·lint·build PASS.

## 완료된 작업 — 견적서 회사 양식 엑셀 동기화 (2026-12-03, PR #319~#321)

- 사용자 결정(12-03 "a방식으로 ㄱㄱ"): 사이트 견적을 회사 양식 엑셀로 내려받고, 엑셀에서 고쳐 다시 올리면 갱신. USB 견적 구조 실측(읽기 전용): 2026 132개 중 130개·2025 144개 중 137개가 같은 회사 양식, 사이즈·비고 칸 사용.
- #319 품목 사이즈·비고(Flyway V4), 사진 초안 사이즈를 품명과 분리. #320 양식 등록(원본 SHA-256 보관·V5 이력, 저장소 공개라 실제 양식은 커밋 안 함)·엑셀 내려받기(머리글로 열 찾기, 금액·합계 수식, 행·인쇄 영역 확장, 문서 속성 표식). #321 다시 올리기 미리보기·반영, 확정 견적은 수정본 초안.
- 로컬 풀 Docker 실측(실데이터 읽기 전용): 실제 양식 등록 → 44품목 견적 내려받기 → 수정 → 미리보기(단가·이름 변경·빈 단위 경고 정확). 실측 중 수신처 빈칸 결함(companyName) 발견·수정. USB 이관 가능성 미리보기: 약 860개 중 대부분 도구 보강으로 가능(현장명 칸·합계 불일치·파일 열기 원인).

## 완료된 작업 — 사진으로 견적 초안 만들기 (2026-12-02, PR #310~#313)

- 사용자 요청: 사진을 찍어 올리면 과거 견적 기반으로 초안 작성. #310 `POST /api/v1/estimates/photo-drafts`(원본 SHA-256 보관·Flyway V3 `estimate_photo_drafts`, 판독기 Claude 키 있으면 Claude→로컬 Ollama `qwen2.5vl:3b`, 과거 견적 단가 사전·편집 거리 유사 품목), #311 화면(업로드 창·단가 근거 표시·작성 화면 채움, 모델 keep_alive 2분), #312 배포 전 백업에 사진 원본 volume 포함(로컬 리허설 복원 행 수·사진 체크섬 일치), #313 CI Maven Central 429 반복 → Google 미러 우선.
- 로컬 실데이터 실측: 합성 견적 사진 34초에 6/6 품목, 과거 단가 5개 자동 채움. 메모리 관리용 `.local/mac-memory.yml`(컨테이너 상한, 13개 약 3.5GB). 자동 재개 `autoContinueAtUsageLimit` 켬. 사용자 위임(12-02): main 병합·VPS 배포도 에이전트 판단.

## 완료된 작업 — Mac 이관 정비·main 릴리스 (2026-12-02, PR #306~#308)

- 작업 PC가 Mac으로 바뀜(Windows에서 11-22 이관). VPS SSH 접속 설정(`~/.ssh/config` Host `buildflow-vps`, 고정 known_hosts, 지문 런북 일치) 후 읽기 전용 `buildflow-release status`: HEAD `ddae48a`, 16개 Up, 공개 200·무인증 401. `buildflow-site`만 14시간 전 재시작(원인 미확인, deploy 계정 Docker 로그 권한 없음). 래퍼에 `schema` 모드 여전히 없음.
- #306 develop→main 릴리스(#290~#305, main `85b7a84`, VPS 미배포). #307 대시보드 AI 요약 사실 목록 섹션별 상한(11-04 PR 없이 남은 브랜치 마무리, site-service 112 테스트 PASS). #308 Node 25 내장 Web Storage가 jsdom을 가려 vitest 38개 실패 → 테스트 워커에만 `--no-experimental-webstorage`(341/341).

## 완료된 작업 — 배포 후 화면 캐시 오류·로컬 세금계산서/매입·2024 견적 적재 (2026-11-04, PR #302~#304)

- #302 프론트 재배포 뒤 옛 index.html이 없는 청크를 요청해 "문제가 생겼습니다"로 막히던 결함(로컬 실측): index.html no-cache, `/assets` immutable·없는 자산 404(text/plain), 청크 실패 1회 자동 새로고침. 로컬 curl·브라우저 재확인.
- #303 병합 가드 `--timeout`(GitHub 장애 중 푸시로 체크가 안 뜬 #301 무한 대기). #304 견적 가져오기 오독 방어(현장명·수신처가 숫자·단위·양식 제목·날짜만이면 ERROR), `--client-alias`, 회사 키 일치 활성 거래처 재사용 — 2024 실파일 오독 3건 ERROR 실측.
- 로컬 적재(건수만): 매출 세금계산서 누적 29건 연결, 매입 165건 현장 미배정(대시보드·매입 화면 안내 확인), 2024 견적 8건(오독 3건 삭제·보관, 중복 거래처 2개 정리), 오독 현장 1곳 이름 표시 정리. 보류: 매출 47행·음수 계산서 든 매입 4파일·2024 다른 양식 99건.

## 완료된 작업 — 매입 미배정·세금계산서 가져오기 (2026-11-04, PR #295·#296·#299·#300)

- 사용자 결정(2026-11-04): 현장 정보 없는 매입은 '미배정'으로 올리고 화면에서 현장 배정. #299 purchase `site_id` nullable(Flyway V3 + 기본 프로파일 기동 패치, 로컬 실사용 DB 적용 로그 확인·적용 전 백업), 미배정 중 손익 이벤트 없음·배정 시 `purchase.registered` 첫 발행, 다른 현장 이동 409, 목록 미배정 필터·일괄 배정·대시보드 안내. 전체 Gradle·프론트 lint/test/build PASS.
- #295 매출 세금계산서 가져오기(거래처+품목명 현장 정확히 1곳만 연결), #296 거래처 별칭·현장 지정·미연결 CSV, #300 매입 세금계산서→미배정 매입 가져오기(공급가액 기준, 세액 필드 없음). 도구 테스트 112개.
- 로컬 적재: 매출 76건 중 7건 연결(별칭 18행 적용 재계획 대기), 매입 165건 계획(음수 수정 계산서 든 파일 4개 보류). 적용은 로컬 로그인 후.

## 완료된 작업 — 매입 미입력 손익 표시·내역서형 양식·병합 가드 (2026-11-01, PR #289~#293)

- #289 main 릴리스 `ddae48a`(VPS 자동 배포 없음). #290 내역서형 견적 양식 해석(보류 4건 OK, 모두 현장 미상 공내역서라 미적재). 거래처 표기 중복 8쌍 로컬 정리.
- #291 화면: 매입 0원 현장은 '매입 미입력', 평균 마진율·흑자 판정은 매입 입력 현장만. #292 AI 요약도 같은 기준, "매입 입력 필요(N개)". 로컬 189개 현장 실화면·요약 확인.
- #291이 CI 실패 체크(러너 Maven 일시 장애) 상태로 병합된 사고 → 재실행 성공 확인, #293 `scripts/agents/merge_pr.py`(전 체크 성공+SHA 일치만 병합)·회고·CLAUDE.md 규칙.

## 완료된 작업 — 로컬 USB 견적 적재·가져오기 도구 실데이터 보강 (2026-11-01, PR #281~#287)

- 로컬 개발 DB에만 2025·2026 견적 적재(현장별 최신 견적 확정·현장 완료, 적재 전 mysqldump 백업, 기록은 저장소 밖 ledger). 운영 VPS DB에는 넣지 않음. 실데이터는 Git·PR·문서에 없음.
- #284 실데이터 양식 대응(병합 셀·수식 합계·현장명 별칭·폴더 현장명·브라우저 적용·결과 기록), #285 날짜 폴더 현장명·다른 거래처 같은 현장명 합침 차단, #287 수량 산출식 계산. 도구 테스트 61개.
- 적재 중 발견한 거래처 혼합 현장 3곳은 거래처별 현장으로 분리. 연도 넘어 같은 거래처·같은 이름 현장은 기존 현장에 붙이고 옛 견적은 미확정으로 둠.
- 보류: 합계 불일치·합계 빈칸 2026 4건, 내역서형 양식 2025 18건(양식 해석 작업 진행 중). 진행률은 운영 게이트 변동 없어 69/100 유지(2026-11-01 채점).

## 완료된 작업 — 경로·쿼리 타입 오류 400 처리 (2026-11-01, `claude/type-mismatch-400`)

- 7개 서비스 `GlobalExceptionHandler`에 `MethodArgumentTypeMismatchException`·`MissingServletRequestParameterException` → 400(파라미터명만 노출, 입력값 미반사), 서비스별 MockMvc 테스트 3건. 로컬 `./gradlew test` PASS, develop 대상 PR.

## 검증된 작업 — 404·거래처 관리·채팅 멈춤·AI 파싱·CI Kafka OOM, 진행률 69/100 (2026-11-01, PR #269~#276)

- #269 없는 주소·없는 현장 404 안내, #271 거래처 관리 화면, #273 현장 목록 거래처 필터, #272 main 릴리스 `287118e`.
- #274 채팅 자동 스크롤 effect가 scrollIntoView 반환 Promise를 정리 함수로 넘겨 앱 전체가 사라지던 결함 수리, 식 본문 effect lint 금지, 에러 바운더리. 실제 Ollama로 손익 답변 정확.
- #275 공내역서 AI 파싱 실측(5회 30품목 정확, 3.5~5.6초)과 엑셀 빈 셀 열 밀림 수리. 원본·모델 버전 이력 미보존은 설계 결정 대기.
- #276 CI 손익 복구 Kafka가 LogCleaner 128MiB 버퍼로 -Xmx256m 힙 OOM → 16MiB로 축소.

## 검증된 작업 — 세션 보강·모바일 화면·알림 문구, 진행률 67/100 (2026-11-01, PR #265~#268)

- #265 refresh 절대 상한·재사용 탐지(유예 409)·Lua 원자 회전, 탭 세대값, 로그아웃 고착 수리, CSP Report-Only·HSTS. 보안 재검토 CRITICAL·HIGH 0.
- #268 회전 Lua 실 Redis 통합 16건과 CI 잡 auth-redis PASS, 유예 10초·검증, nginx 보안 헤더(Caddy 중복 제거).
- #267 휴대폰·태블릿 Drawer·재배치(브라우저 재확인 PASS). #266 알림 문구 현장명·제목·거래처·금액(payload 선택 필드 추가, 하위 호환).
- 사용자 결정 대기: refresh 쿠키 전환, 기기별 세션.

## 검증된 작업 — 화면 실측·가족 일상 화면 수리·세션 갱신, 진행률 65/100 (2026-11-01, PR #261·#262·#263)

- #261 화면 실측용 로컬 격리 전체 스택(`bfqaui`, 프론트 127.0.0.1:13080). 브라우저로 현장→견적→매입→세금계산서→분할 입금→보관·복원 실측, 금액·손익 정확.
- #262 세액 10% 자동 계산, 매입·세금계산서 목록 현장 열·발행일 열, 매입일 기본 오늘, 빈 대시보드 배지 숨김, 현장 상세 탭별 추가 버튼(현장 미리 선택) — 브라우저 재확인 PASS.
- #263 로그인 응답 refreshToken을 버리고 401에서 바로 로그아웃하던 프론트 결함 수리(401→refresh 1회→재시도, 동시 401 단일 refresh). 보안 검토 CRITICAL 0·HIGH 1(후속 `claude/session-hardening`).

## 검증된 작업 — 합성 보증 PDF 업로드→OCR 로컬 실측, 진행률 64/100 (2026-11-01, PR #259)

- `scripts/qa/warranty_ocr_e2e.py`: 별도 Compose 프로젝트 `bfqaocr`(빈 볼륨, Gateway만 루프백)에서 합성 텍스트·이미지 PDF 업로드→OCR SUCCESS→MANUAL 확인→만료 목록→원본 체크섬 27/27 PASS. 운영 코드 결함 없음. #255 create-admin stdin BOM 수정, #258 자가 점검 로컬 스크립트 분류, #256 main 릴리스 `4b3d795`. 개발 범위는 가족 V1로 한정(사용자 지시).

## 검증된 작업 — 보증 업로드 경합·복원 DB 관리자 로그인·CI Kafka 진단, 진행률 63/100 (2026-10-31, PR #251·#252·#253)

- #252 보증 PDF 업로드 경합(보관 후 400·행/이력 0·저장 PDF 삭제·OCR 미예약) 로컬 2회·CI PASS — 보관 경합 17경로 완료.
- #253 합성 백업→격리 복원 DB에서 무작위 합성 관리자 로그인·로그아웃·오입력 401 로컬·CI PASS(자격 증명 미출력, PS 5.1 stdin BOM 수정). 실제 운영 백업은 미검증.
- #251 CI 손익 복구 Kafka `Error starting LogManager` 원인 줄 15줄 출력·재시도 시 재생성. develop 기준, main 미릴리스.

## 검증된 작업 — 삭제·증빙 연결/해제 경합과 시나리오 실패 격리, 진행률 62/100 (2026-10-31, PR #248·#249)

- 견적 초안 삭제(행 잠금), 세금계산서·보증 삭제(첫 SQL 테이블 잠금), 매입 증빙 연결·해제(보조 인덱스 갭 잠금 `index_gap_race`) 경합 CI PASS. 첫 실행의 증빙 대조군 FAIL은 기준선 위치 테스트 결함.
- 반복 실패 원인 분석: 서브에이전트 테스트를 로컬에서 돌리지 않아 CI가 첫 실행이었다. 로컬 Docker를 복구(남은 소켓 폴더 2곳 비켜두기, 볼륨 유지)하고 16개 시나리오 전체 로컬 PASS 후 #249로 시나리오별 실패 격리. develop 기준, main 미릴리스.

## 검증된 작업 — 기존 문서 변경 7경로와 현장 보관의 실제 경합, 진행률 61/100 (2026-10-31, PR #244·#245·#246)

- 변경 경로는 행 잠금 뒤 첫 보관 검사 직후의 첫 SQL 테이블(outbox_events·tax_payments·warranty_audit_events)을 잠가 순서를 만들고, 대상 행 X 잠금 보유로 대기를 증명했다. 견적 초안 수정은 FK 메타데이터 잠금 때문에 테이블 잠금이 불가해 InnoDB 행 잠금 + `data_lock_waits` 증명으로 별도 실측. 7경로 모두 보관 후 409·값 불변·대조군 PASS. #246은 쌓은 브랜치 SHA 불일치로 develop 병합 후 재대조(회고). develop 기준, main 미릴리스.

## 검증된 작업 — 세금계산서·보증 생성과 현장 보관의 실제 경합, 진행률 60/100 (2026-10-31, PR #240·#242)

- `scripts/db/test-archive-race-docker.py`에 tax·notification Compose override(공용 하네스 무변경)와 `exercise_tax`·`exercise_warranty` 추가. CI `손익 복구` job에서 보관 후 400·롤백(세금계산서·outbox / 보증·감사 이력 0건)과 활성 현장 대조군 PASS. 문서 생성 4경로 격리 실측 완료.
- #239 자가 점검이 실행 컨테이너 0개를 PASS로 오판하던 결함 수정. #241 VPS 컨테이너 0개는 사용자가 다른 프로젝트에 VPS를 쓰는 중이라 장애 아님으로 정정, 에이전트 VPS 접근 금지(HANDOFF 공통 지시). `docs/DELIVERY_PLAN.md` 재채점 59→60. develop 기준, main 미릴리스.

## 검증된 작업 — 견적 생성과 현장 보관의 실제 경합 (2026-10-29, PR #238)

- 격리 MySQL의 견적 테이블 잠금과 PROCESSLIST 대기로 첫 Feign 현장 확인 이후 저장을 보류한 뒤 현장을 보관했다. 잠금 해제 후 두 번째 확인의 400, 견적·항목·outbox 0건과 활성 현장 견적 생성 성공을 확인했다. 매입 경합도 함께 재검증했다.
- [CI 40876771175](https://github.com/hhm0215/build-flow/actions/runs/40876771175), SHA `b66daba`: 전체 검사 PASS. 세금계산서·보증 경합과 재확인 이후 커밋 전 구간은 여전히 미검증이다. V1 **59/100** 유지.

## 검증된 작업 — 매입 생성과 현장 보관의 실제 경합 (2026-10-29, PR #236)

- `scripts/db/test-archive-race-docker.py`: 무작위 Compose 프로젝트의 격리 MySQL·site·purchase·실제 Feign에서 매입 테이블 쓰기 잠금으로 첫 현장 확인 이후 INSERT를 보류했다. MySQL PROCESSLIST의 metadata lock 대기를 확인한 뒤 현장을 보관하고 잠금을 해제해 두 번째 확인의 400과 매입·outbox 롤백을 검증했다. 활성 현장 생성과 outbox 기록 대조도 통과했다.
- [CI 40872587199](https://github.com/hhm0215/build-flow/actions/runs/40872587199), SHA `59e16a5`: 전체 CI 및 위 격리 경합 PASS. 현장 확인 이후 INSERT 대기 구간을 검증하며 재확인 이후 커밋 전 경합의 원자성을 보장하지 않는다. 견적·세금계산서·보증의 실제 경합과 운영 VPS 실측은 PENDING. 최종 head CI·develop 통합 여부는 PR에서 확인한다. V1 **59/100** 유지.

## 완료된 작업 — 주간 기능 Gateway 경유 실측 49/49 PASS·진행률 59/100 (2026-10-29)

- 기존 스택을 볼륨 보존으로 내리고 별도 프로젝트 `bfqa`(빈 볼륨)를 같은 이미지로 띄워 QA 관리자 부트스트랩 후 `local_e2e.py` S0~S5 49/49 PASS. `bfqa` 컨테이너·볼륨만 이름 지정 삭제, 기존 스택 복구(현장 17·관리자 1 유지). 사용자 로그인 대기 게이트 해소.
- `docs/DELIVERY_PLAN.md` 재채점 57→59(업무 동선 25→27). #233 BACKLOG 배포 완료 항목 정정, #232 자가 점검 경로 분류, #231 CI 손익 복구 인프라 진단 출력.

## 완료된 작업 — 문서 서비스 Feign 재시도 비활성화를 main `4c4ca8c`로 VPS 반영 (2026-10-29)

- #228: estimate·purchase·tax·notification `spring.cloud.loadbalancer.retry.enabled=false`. site-service 일시정지 시 매입 생성 503 응답 6.0→3.1초(로컬 풀 Docker 실측).
- 릴리스 #229: 첫 CI에서 "손익 복구" job이 격리 인프라 기동 재시도까지 실패(코드 무관) → 실패 job 재실행 PASS·SHA 일치 → main `4c4ca8c` push CI PASS → `buildflow-release deploy`(공개 / 200, 무인증 API 401). 되돌리기: `rollback ae8be6c9b845b6b58b13df1169264d58cc897b70`.

## 완료된 작업 — 보증 업로드 커밋 불확실 시 원본 보존을 main `ae8be6c`로 VPS 반영 (2026-10-29)

- #225: 보증 PDF 업로드에서 콜백 완료 후 커밋 단계 예외면 새 읽기 트랜잭션으로 `existsByFilePath`를 재조회해 커밋된 행이 있으면 원본 보존, 재조회 실패 시에도 보존(깨진 참조보다 고아 파일이 덜 위험). 블록 안 예외는 기존처럼 즉시 삭제. 단위 테스트 4건, notification 164건 실패 0.
- #224: 채팅 모델 qwen2.5:7b ↔ qwen3:8b 로컬 비교 기록(정확도 동일, qwen3 잡음 없음·2~3배 느림, 기본값 유지).
- 릴리스 #226 CI·SHA 일치 → main `ae8be6c` push CI PASS → `buildflow-release deploy`(공개 / 200, 무인증 API 401). 되돌리기: `rollback 077ba71b49916ddee9c19b9a12bcbaa76b9b8aa7`.

## 완료된 작업 — 문서 변경·확정 경로 경합 재확인을 main `077ba71`로 VPS 반영 (2026-10-29)

- #221: 견적 수정·삭제·확정, 매입 수정·삭제, 세금계산서 수정·삭제, 입금 취소, 증빙 연결·해제, 보증 보정·삭제에 커밋 직전 현장 보관 재확인(보관 409·장애 503·롤백). 입금 기록(record·payRemaining·confirmPayment)은 보관 현장 허용 결정대로 제외. 독립 리뷰 차단 0, 후속 3건(입금 취소·증빙 연결 재확인, 원장 롤백 H2 테스트) 반영. 로컬 풀 Docker 보조 실측 11건 PASS(보관 후 확정·수정·삭제 409, 복원 후 삭제 200).
- 릴리스 #222 CI·SHA 일치 → main `077ba71` push CI PASS → `buildflow-release deploy`(공개 / 200, 무인증 API 401). 되돌리기: `rollback 38863fd612ac0fcd3b076c0dea21a1f1b1c2ba08`.

## 완료된 작업 — 현장 보관·문서 생성 경합 차단을 main `38863fd`로 VPS 반영 (2026-10-28)

- #218: 견적·매입·세금계산서·보증 생성에서 저장·flush 후 커밋 직전 현장 재확인, 보관/없음/장애면 문서·outbox 롤백(fail-closed). 보증 PDF 업로드는 PENDING 행·업로드 이력·재확인을 한 트랜잭션으로 묶고 실패 시 파일 정리. 서비스별 단위·H2 실제 롤백 테스트, 독립 리뷰 차단 결함 0. 로컬 풀 Docker 서비스 포트 직접 호출(보조)로 보관 전 생성 201·보관 후 생성 400(견적·매입·계산서) PASS. 실제 MySQL 동시 경합 실측은 PENDING.
- 릴리스 #219 CI·SHA 일치 → main `38863fd` push CI PASS → `buildflow-release deploy` 완료(공개 / 200, 무인증 API 401). 되돌리기: `rollback 898de04b943d5f757bca0f88940f1766dfba8644`.

## 완료된 작업 — 자가 점검 에이전트·결정적 점검 스크립트 (2026-10-28)

- 사용자 요청("계속 자가 점검하는 에이전트")으로 `.claude/agents/self-auditor.md`(읽기 전용 판단 점검)와 `scripts/agents/self_audit.py`(채점 7일 초과·main VPS 미반영·develop 미릴리스·PR 실패/방치·HANDOFF 방치·병합 후 작업 폴더, `--vps`로 HEAD·컨테이너·200/401)를 추가하고 CLAUDE.md 8단계·AGENTS.md §14에 세션 시작·사이클 종료·루프 사이 실행을 고정했다. 예약 heartbeat는 사용자 취소 결정대로 쓰지 않는다. 첫 실행 PASS 9·WARN 1(병합 후 남은 작업 폴더 24개) → 병합·무변경 Claude 작업 폴더 17개 정리(그중 Codex 소유 1개를 잘못 지워 같은 브랜치로 즉시 복구, 손실 없음). 후속 수정: `scripts/agents/`·`scripts/qa/`를 배포 불필요 경로로 분류, Git Bash 키 경로(`/c/...`) 정규화. 재실행 PASS 9·WARN 1(Codex 소유 폴더, 보고만).

## 완료된 작업 — 채팅 정확도·잘못된 본문 400을 main `898de04`로 VPS 반영 (2026-10-28)

- #210(auth·chat 잘못된 본문 400)·#211(요약 도구 결정적 통계)·#212(금액 사전 문자열화·현장 siteId 힌트·404 안내, 독립 리뷰 권고 반영)을 develop 병합 → 릴리스 PR #213 CI PASS·SHA 일치 → main `898de04` push CI PASS → `buildflow-release deploy` 완료(16개 컨테이너 Up, 공개 / 200, 무인증 API 401). 되돌리기: `rollback 98a9dd3e8d6ecdf108109839d865af81b8d9ba9e`.
- 로컬 Gateway 경유 깨진 로그인 본문 400 PASS(컨테이너 재생성 직후 Eureka 옛 주소로 수 초간 500/503 후 회복). VPS는 AI 모델 미기동이라 채팅 변경은 실제 답변 미실측. 공개 호스트명이 저장소에 없어 외부망 400 재실측은 생략.

## 완료된 작업 — 실제 Ollama 채팅 로컬 실측·잘못된 본문 400 (2026-10-28)

- 로컬 풀 Docker(`ed398c4`)와 네이티브 Ollama로 채팅 3문항 답변·조각 스트리밍 PASS, 요약 숫자는 site AI 요약 원본과 일치(`docs/PILOT_QA.md`). 실측 중 auth(로그인)·chat이 깨진 JSON 본문에 500을 주던 결함을 다른 서비스와 같은 400 처리기로 수리(`claude/unreadable-body-400`). 이어 요약 도구를 결정적 통계로 전환(PR #211, 44→6초)하고, 모델의 금액 단위 부풀림·현장 미식별을 금액 사전 문자열화·siteId 힌트·404 안내로 수리(`claude/chat-amount-unit`, 재실측 5문항 금액 일치).

## 완료된 작업 — 주간 기능 Gateway 경유 로컬 실측 스크립트 준비 (2026-10-28, 실측 아님)

- `scripts/qa/local_e2e.py`(표준 라이브러리, `python -I -X utf8`): 대상 URL을 127.0.0.1/localhost/::1 원점으로 제한하고, `AdminBootstrapRunner` 표준입력 방식으로 무작위 비밀번호 QA 관리자를 만들어 `.local/qa-admin.env`(gitignore)에만 저장한다. Gateway 로그인 후 S0 인증 401·S1 분할 입금(#193)·S2 BIDDING(#192)·S3 매입 증빙(#196)·S4 수정본 체인(#201)·S5 재계산 dry-run/apply(#203/#205)를 합성 `[QA-주간-…]` 데이터로 대조하고 PASS/FAIL 표·종료 코드를 낸다.
- 단위 테스트 `scripts/qa/test_local_e2e.py` 27건 PASS(호스트 검사·기대값·HTTP 스텁·자격 처리), CI `public-compose` job에 연결. **Docker 엔진이 꺼져 있어 스크립트 자체는 실행하지 않았다 — 실측 PENDING**. 결정·실행 방법은 `docs/PILOT_QA.md`.
- 브랜치 `claude/local-e2e-script` 푸시, PR 미생성. main/VPS/실데이터 변경 없음. V1 **40/100** 유지, 다음 게이트: Docker 복구 후 스크립트 실측.

## 검증된 작업 — 손익 재계산 삭제 매입 지연 이벤트 수리 (2026-10-28, PR #205)

- PR #203 head `588bdc1`/base `b6be146`와 CI 성공을 원격 재확인하고 별도 `codex/profit-reconcile-validation` worktree에서 검토했다. Claude 원본 브랜치·기존 checkout·`output/`·업무 원본은 보존했다.
- 독립 security/infrastructure 리뷰에서 매입 생성·삭제 이벤트가 모두 미소비이고 projection이 없으면 재계산 후 늦은 등록 이벤트만으로 원가가 부활하는 P1 결함을 확인했다. purchase 원천이 삭제 매입까지 포함한 보존 outbox eventId를 동일 REPEATABLE READ로 반환하고, site가 원천 합계·projection과 함께 미처리 견적·매입 eventId를 기록하도록 수리했다. 구버전/판별 불가 원천은 503, 수신기록 현장·유형 충돌과 고아 견적 apply는 409다.
- 로컬 전체 Gradle `test` 및 관련 bootJar PASS: 총 457 tests, 446 통과·11 조건부 skip, 실패 0. 체크포인트 합성 20·릴리스 후보 9·Compose 정적 회귀 27 PASS. 독립 보안 재검토 신규 Critical/High/P1 없음.
- 로컬 Docker는 시작 중 ingest socket 접근 오류로 엔진 연결 FAIL(초기화/볼륨 변경 없음). 별도 CI에서 무작위 프로젝트·tmpfs·비게시 포트로 실제 MySQL·Feign·Kafka API/지연 이벤트 회귀를 검증했다. 최종 SHA CI·develop 통합 여부는 PR에서 대조한다.
- 2026-10-28: 격리 CI `40279837507`에서 견적 원천 조회의 MySQL collation 충돌을 재현했다. 견적 id를 SQL에서 문자열과 비교하지 않고 같은 REPEATABLE READ 스냅샷에서 정확한 record_key로 분류하도록 수리했다. 손상된 키·현장 ID를 보수적으로 분류하는 회귀와 세 서비스 테스트 PASS. [CI 40623076273](https://github.com/hhm0215/build-flow/actions/runs/40623076273)의 SHA `dad73de`에서 실제 MySQL·Feign·Kafka dry-run/반영, 삭제 이벤트 없는 지연 재생, 새 매입, 원천 장애 503과 DB 불변 PASS. 보수적 현장 ID 판정을 포함한 SHA `8870ff5`도 [전체 CI PASS](https://github.com/hhm0215/build-flow/actions/runs/40623165069). 전체 최종 head CI 및 develop 통합 상태는 PR #205에서 확인한다.
- main/VPS/실데이터 변경 없음. 실제 복원본·외부 암호화 복원·운영 DDL/최소 권한 게이트는 남아 있고 V1 **40/100**, 실데이터 **NO-GO** 유지.

## 완료된 작업 — 손익 재계산 API를 main `98a9dd3`로 VPS 반영 (2026-10-28)

- 2026-10-28 Codex 마지막 작업을 추적했다.
  - PR #205(`codex/profit-reconcile-validation`)가 #203 전체와 독립 검토 결함 수정을 함께 develop에 병합했다(10-28 02:56Z). 고친 결함은 삭제 매입의 지연 등록·수정 이벤트가 재계산 뒤 원가를 되살리는 문제다.
  - 실제 MySQL·Feign·Kafka 격리 CI도 함께 들어갔다.
  - #205 헤드와 develop 병합 CI 모두 success, 작업 폴더 잔여 커밋 0.
- Claude가 다음 단계를 이어받았다.
  - 릴리스 PR #206을 병합했다(PR 체크 28 pass, SHA 대조 일치, main CI success).
  - `sudo buildflow-release deploy 98a9dd3…` EXIT 0. 스키마·Compose 변경은 없다.
- 실측:
  - 공개 `/` 200, 무인증 API 401
  - 새 `POST /sites/{id}/profit/reconcile`·`/estimates/profit-source`·`/purchases/profit-source` 무인증 401
  - 리스닝 포트 변화 없음
- 실제 복원본에서 재계산 dry-run/apply는 PENDING이다.
- 되돌리기: `sudo buildflow-release rollback 842fe82493de0c054fae2f33200b1cc928ceaa6f`.
- V1 **40/100** 유지.

## 완료된 작업 — 현장 손익 재계산 API (복원 후 UNEXPLAINED 조치, 2026-10-23)

- 2026-10-23 site-service `POST /api/v1/sites/{id}/profit/reconcile`(기본 dry-run, `?apply=true`만 반영, 프론트 미노출): 손익 소비자와 같은 현장 행 비관적 잠금 아래 estimate `GET /estimates/profit-source`(CONFIRMED 합계 + 그 현장 견적의 손익 outbox eventId, SUPERSEDED 제외)·purchase `GET /purchases/profit-source`(현재 매입 금액·revision)를 Feign(2s/5s) 조회해 `site_profits`를 원천으로 덮어쓰고, 미수신 견적 eventId를 수신기록에 남기고 매입 projection을 원천 revision으로 재작성(원천에 없는 활성 projection은 최대 revision 삭제 고정)해 늦게 온 이벤트 이중 반영을 막는다. 원천 실패·형식 이상 503, 범위 초과·projection 현장 충돌·견적 행 없는 손익 이벤트(과거 확정 삭제) 409, 일치 시 무변경. PR #203 리뷰 반영: 묘비 id에 삭제 아닌 매입 이벤트는 생략 대신 실패(복원 후 AUTO_INCREMENT 재사용 감지, 런북 사전 확인 SQL 추가). site 69(2 skip)·estimate 57(1 skip)·purchase 45(1 skip) PASS. `docs/DATABASE_OPERATIONS.md`·`docs/API_SPEC.md` 갱신. 풀 Docker·실제 복원본 실측 PENDING, **main·VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 공개 VPS를 main `842fe82`로 반영 (2026-10-23)

- 2026-10-23 `sudo buildflow-release deploy 842fe82…`(PR #202: 견적 수정본·추가공사 체인, 복원 후 재조정 점검)를 실행해 EXIT 0을 확인했다.
- 사전 운영형 리허설(구 `0fe8c9a` → 신, 실제 Kafka)에서 status enum의 SUPERSEDED 자동 확장, 수정본 확정 200, 손익 수렴을 실측했다.
- 반영 후 실측:
  - 공개 `/` 200, 무인증 API 401
  - loopback 프론트→Gateway 견적 API 401
  - 리스닝 포트 변화 없음
- UNVERIFIED(root 필요): DB 안의 status 정의.
- 되돌리기: `sudo buildflow-release rollback 0fe8c9a07197d9594b257853d6a9d38abddce5ca`. SUPERSEDED 행이 있으면 먼저 런북의 보관 절차를 따른다.
- V1 **40/100** 유지.

## 완료된 작업 — 견적 수정본 업그레이드·되돌리기 리허설 (격리 Kafka, 2026-10-23)

- 2026-10-23 `scripts/db/upgrade-rehearsal-estimate.ps1`(+compose: 격리 MySQL + KRaft Kafka, `bfupgest<난수>`, 포트 비게시·tmpfs): 이전 `0fe8c9a` → 새 `c2416ef`(PR #201) `ddl-auto update`에서 status enum `SUPERSEDED` 확장(SHOW CREATE 확인)·새 컬럼 4종·인덱스, 기존 행 kind NULL→ORIGINAL, 실제 Kafka로 손익 100만→120만(수정본)→150만(추가공사) 수렴, 같은 eventId 재전송 중복 0, 역순 이벤트 수렴, 대체됨 수정 409. PASS 24·WARN 1(이전 코드는 SUPERSEDED 행이 있으면 견적 목록 500 → 보관 테이블 절차를 `docs/RELEASE_RUNBOOK.md`에 기록, 재반영 복원 후 160만 수렴 확인). 잔여 리소스 0. 결함 없음(코드 무변경). **main·VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 견적 수정본·추가공사와 회계 유효 버전 0..1 (2026-10-23)

- 2026-10-23 PILOT_QA "견적 확정·추가공사" 행(에이전트 결정, 사용자 위임): 같은 공사의 수정본을 또 확정하면 손익에 이중 합산되던 문제를 견적 도메인 최소판으로 해소. estimate-service에 nullable `kind`·`revision_of_id`·`chain_root_id`(+인덱스)·`superseded_by_id`, status `SUPERSEDED`(Flyway V2 멱등). 수정본 확정 시 같은 체인의 기존 확정본을 SUPERSEDED로 남기고 `estimate.deleted`(reason=SUPERSEDED)+`estimate.parsed`를 한 트랜잭션 outbox로 발행(site 소비자 무변경, notification은 "대체되었습니다" 문구). 체인 루트 비관적 잠금으로 동시 확정 직렬화. 다른 현장·초안·없는 원 견적 400, 대체됨 수정·확정·삭제 409. 프론트 수정본(항목 복사)/추가공사 작성, 관계 열·대체됨 취소선, 이력 모달, 확정 경고, MSW 동기화. estimate 54(1 skip)·site 59(2 skip)·notification 147(4 skip)·Vitest 205 PASS, lint/build PASS. 풀 Docker·운영 MySQL 실측 PENDING, **main·VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 복원 후 재조정 점검 (OCR PENDING·outbox SENT·손익, 2026-10-23)

- 2026-10-23 `scripts/db/restore-reconcile-check.ps1`(읽기 전용 단일 스냅샷): OCR `PENDING`, 서비스별 outbox 상태 건수, 소비자 수신기록 없는 `SENT`, 원천(확정 견적·매입·revision)과 `site_profits`/projection 불일치 현장을 `PENDING_OUTBOX`/`UNCONSUMED_SENT`/`UNEXPLAINED`로 분류(exit 0/2/3). 코드 실측: OCR은 30분 경과 시 `FAILED` 자동 전환(재실행 없음), outbox `PENDING`/`CLAIMED`는 자동 재전송, `SENT` 미소비는 자동 복구 안 됨, 손익 재계산 경로 없음(제안만). `docs/DATABASE_OPERATIONS.md` "복원 후 재조정" 추가. `test-restore-reconcile-docker.ps1` 합성 격리 MySQL(`bfrecon<난수>`, Flyway 스키마) PASS 12, 잔여 리소스 0. 실제 복원본 실행 PENDING, **VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 공개 VPS를 main `0fe8c9a`로 반영 (2026-10-23)

- 2026-10-23 `sudo buildflow-release deploy 0fe8c9a…`(PR #198: 분할 입금·수주 전 상태·매입 증빙 연결·채팅 끊김 표시)가 처리 중 작업 0건과 백업·격리 복원 확인을 거쳐 EXIT 0으로 끝났다.
- 스키마는 ddl-auto update로 자동 반영했다. 사전 운영형 리허설(PR #197)은 PASS였다. 반영 후 실측:
  - 공개 `/` 200, 무인증 API 401
  - loopback 프론트→Gateway 세금계산서 API 401
  - 리스닝 포트 변화 없음(22/80/443, loopback 3000·3306·8080)
  - tax·site·purchase 재시작 없이 Up
- UNVERIFIED(root 권한 필요): DB 안의 `tax_payments` 생성·기존 입금 확인 이관 건수, `sites.status` BIDDING.
- 되돌리기: `sudo buildflow-release rollback d8f3b3dfa04b1073bc66bba715d32e845e205348`. BIDDING 행이 있으면 런북 절차를 먼저 따른다.
- V1 **40/100** 유지.

## 완료된 작업 — tax 분할 입금·site BIDDING 업그레이드 리허설 (2026-10-23)

- 2026-10-23 `scripts/db/upgrade-rehearsal-tax-site.ps1`: 격리 MySQL 8(`bfupg<난수>`, 포트 비게시·tmpfs)에서 운영 main `d8f3b3d` 코드로 스키마·합성 행을 만들고 develop `6ccb3e5`를 `ddl-auto update`로 올렸다. `tax_payments` 생성·입금 확인 건만 이관 1건·재기동 중복 0·미수금/부분 입금/초과 400/취소, enum `BIDDING`·생성·IN_PROGRESS 전환, 이전 코드 되돌리기(BIDDING 낮춘 뒤 정상) PASS 23. WARN 1: 되돌림 중 부분 입금 계산서를 입금 확인 후 재반영하면 PAID인데 입금액이 부분 합계(잔액 기록으로 정상화) → `docs/RELEASE_RUNBOOK.md` 되돌리기 주의. 잔여 리소스 0. **VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 매입 항목 ↔ 증빙 매입 세금계산서 연결 (2026-10-23)

- 2026-10-23 PILOT_QA 원가·세금계산서 행 해소(에이전트 결정, 사용자 위임): 원가 단일 진실원은 매입 항목 유지, 매입 계산서는 증빙으로만 연결. purchase-service에 nullable `evidence_tax_invoice_id`(+인덱스, Flyway V2 멱등)와 `PUT/DELETE /purchases/{id}/evidence`, `GET /purchases/evidence-summary?siteId`, `GET /purchases/evidence-links?taxInvoiceId`를 추가했다. 연결은 tax-service Feign 조회로 없는/매출/다른 현장 계산서 400, 장애 503, 보관 현장 409이며 손익 이벤트 없음. tax-service는 연결된 매입 계산서 삭제·매출 전환 409(purchase Feign, 장애 503). 프론트 매입 목록 증빙 열·연결 모달, 현장 상세 매입 탭 대조 요약(미연결 금액, 계산서−연결 매입 차이 공급가/합계 기준, 끊어진 연결·매입 없는 계산서 경고), MSW 동기화. purchase 43(1 skip)·tax 72(1 skip)·Vitest 199 PASS, lint/build PASS. 풀 Docker·운영 MySQL 실측 PENDING, **main·VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — AI 채팅 부분 답변 실패 표시 (2026-10-23)

- 2026-10-23 토큰 스트리밍(PR #186) 리뷰 잔여 위험 처리: 답변 조각을 일부 받은 뒤 오류·중단이 나면 받은 부분을 남기고 "답변이 중간에 끊겼습니다" 사유를 함께 표시한다(이전엔 부분 답변만 남아 완결 답변처럼 보였다). `ChatMessage.errorNote`, 테스트 1건, lint·build PASS. V1 **40/100** 유지.

## 완료된 작업 — 공개 VPS를 main `da012cd`·`d8f3b3d`로 반영 (2026-10-23)

- 2026-10-23 PC에서 `sudo buildflow-release deploy`로 두 번 반영했다. 두 번 모두 처리 중 작업 0건, 백업·격리 복원 확인, EXIT 0이었다.
  - `1d2497e → da012cd`(PR #184): 업무 서비스·Eureka·Config·Redis·Kafka·Zipkin 포트 비게시, AI 채팅 Phase 3.
  - `da012cd → d8f3b3d`(PR #191): 프록시 네트워크 분리, 채팅 토큰 스트리밍, 보안 후속, DB 계정 E1(env 미설정이라 root 유지).
- 실측(비root) 결과:
  - 호스트 리스닝은 22/80/443과 loopback 3000·3306·8080뿐이다.
  - 호스트 loopback 8081~8087·8761·8888·6379·9094·9411은 연결 불가다.
  - 외부망에서 3000·3306·8080·8081·8083·6379·9094는 연결 불가, IP 직접 HTTP는 421이다.
  - 공개 `/` 200, 무인증 API 401, loopback 프론트→Gateway 경로 401.
- 독립 검토: security-reviewer·infrastructure-reviewer 모두 FAIL 0. 배포 전 비root로 `/opt/buildflow`·`.git` root 소유, deploy 계정 쓰기 가능 파일 0, docker 그룹 없음을 확인했다.
- UNVERIFIED: 컨테이너 네트워크 소속(docker 권한 필요).
- 롤백 훈련(`rollback da012cd`)은 자동 권한 분류기가 운영 배포로 판단해 차단했고, 실측하지 않았다.
- 되돌리기: `sudo buildflow-release rollback da012cd62bd7f4447ea3d900cfe1b3e444494e6c`.
- V1 **40/100** 유지. 운영 반영 체크포인트의 롤백 실측·알림이 남아 있다.

## 완료된 작업 — 매출 세금계산서 분할 입금·입금 취소 (2026-10-23)

- 2026-10-23 PILOT_QA 업무 흐름 점검의 수금 2상태 한계 해소(에이전트 결정, 사용자 위임): tax-service에 `tax_payments` 원장(금액 DECIMAL(15,2)·입금일·메모 500자·`canceled_at`/취소 사유)과 `GET/POST /taxes/{id}/payments`, `PATCH /payments/{pid}/cancel`을 추가했다. 미수금 = 총액 − 유효 입금 합계, 합계 = 총액이면 `paymentConfirmed`, 초과 400, 재취소 409, 유효 입금이 있으면 수정·삭제 409. 계산서 행 비관적 잠금으로 동시 입금 초과 방지(H2 4스레드 경합 회귀). 보관 현장은 기록 허용·취소 409. `confirm-payment`는 잔액 전액 1건으로 하위 호환, `tax.payment.confirmed`는 완료 전이 때만 1회(notification 소비자 무변경). 기존 입금 확인 건은 기동 시 총액 1건 이관(+이관 전 조회 대체), Flyway V2는 IF NOT EXISTS·중복 이관 방지. 응답에 `paidAmount`/`remainingAmount`/`paymentStatus`(매입 null). 프론트 입금 관리 모달(기본값 = 잔액)·부분 입금 배지·잔액 기준 미수금, MSW 원장 동기화. tax 67(1 skip)·notification 146(4 skip)·Vitest 184 PASS, lint/build PASS. 풀 Docker·운영 MySQL 실측 PENDING, **main·VPS 미반영**. V1 **40/100** 유지.

## 완료된 작업 — 현장 상태 BIDDING(수주 전) 추가 (2026-10-23)

- 2026-10-23 PILOT_QA 업무 흐름 첫 행(견적이 현장보다 먼저): 에이전트 결정(사용자 위임)으로 `SiteStatus.BIDDING`을 추가했다. 생성 기본값 IN_PROGRESS 유지·BIDDING 선택 가능(그 밖의 시작 상태 400), BIDDING→IN_PROGRESS만 허용·수주 이후→BIDDING 400, AI 요약 프롬프트는 한국어 상태 라벨·상태별 건수, chat `listSites` 설명에 상태 라벨, 프론트 라벨·색·필터·생성 폼 단계 선택·상세 전환 옵션 비활성·대시보드 수주 전 건수, MSW 동기화. 격리 MySQL 8 실측: V1 enum 컬럼에 새 코드 `ddl-auto=update` 기동 시 Hibernate가 enum을 넓혀 BIDDING 저장 PASS(수동 ALTER 불필요) → Flyway 일관성을 위해 `V2__site_status_bidding.sql`·리허설 기대 history 계산·`SiteFlywayIntegrationTest` 갱신, 이전 코드는 BIDDING 행 조회 실패를 확인해 런북에 되돌리기 절차 추가. site 57(2 skip)·chat 42(1 skip) PASS, 프론트 lint·181 테스트·build PASS. 브랜치 `claude/site-bidding-status` 푸시, PR·`main`·VPS 미반영. V1 **40/100** 유지.

## 완료된 작업 — 운영 DDL ↔ V1 대조 경로 준비 (2026-10-23)

- 2026-10-23 root 래퍼 `buildflow-release`에 읽기 전용 `schema` 모드(하드코딩 7개 스키마, `information_schema.TABLES` 목록 → `SHOW CREATE TABLE`, `AUTO_INCREMENT=N` 제거, 데이터·계정·비밀값 미조회)를 추가하고, 리허설에 `-ProdDdlPath`(+Docker 없는 `-V1DdlDirectory`) 서비스별 차이 표를 붙였다. 비교 로직은 `scripts/db/flyway-ddl-compare.ps1`로 분리, 합성 픽스처(일치·컬럼 타입 차이·테이블 누락·빈 스키마·UTF-16 입력) 테스트를 CI windows-readiness에, 래퍼 `bash -n`을 public-compose에 연결. 직전 리허설 출력으로 오프라인 대조 7/7 MATCH 재현. 운영 실측은 main 병합·root 래퍼 재설치 후 PENDING. V1 **40/100** 유지.

## 완료된 작업 — Flyway 기존 DB baseline 격리 리허설 (2026-10-23)

- 2026-10-23 `scripts/db/flyway-baseline-rehearsal.ps1`(+ compose): 무작위 `bfbase<난수>` project의 포트 비게시·tmpfs MySQL 8에서 7개 DB 서비스를 운영 방식(ddl-auto update, auth schema.sql)으로 `*_legacy`, Flyway V1로 `*_v1`에 만들어 정규화 `SHOW CREATE TABLE`과 `information_schema`(컬럼·인덱스·FK·CHECK)를 비교했다. 의미 차이 0 — charset 표기(`CHARACTER SET` 중복 출력)와 site·notification 컬럼 순서만 무해 차이. legacy에 일회성 baseline(1) 후 일반 flyway 프로파일 재기동에서 migrate 0·Hibernate validate·history `1|1|BASELINE|1` 7/7 PASS, 정리 후 잔여 리소스 0. 운영 VPS 실제 DDL은 접근 권한이 없어 미대조(배포 전 덤프 19개 vs 현재 21개 테이블) — 운영 백업 격리 복원본 비교가 남은 게이트. CI는 무거워 미추가(`docs/DATABASE_OPERATIONS.md`). V1 **40/100** 유지.

## 완료된 작업 — 공개 스택 프록시 네트워크 분리 (2026-10-23)

- 2026-10-23 독립 보안 검토 후속(Low): 공개 override에서만 `buildflow-edge` 네트워크를 만들어 caddy·frontend는 edge에만, gateway-server는 edge와 `buildflow-net` 둘 다 붙였다(서비스마다 `networks: !override`, 별칭 없음). 로컬(app.yml)·LAN 구성은 불변. `verify_public_compose.py`가 caddy/frontend의 내부 서비스 네트워크 공유·`network_mode`·기본 네트워크와 gateway 양쪽 연결 누락을 거부한다(회귀 6건, 27개 PASS, 이전 구성은 거부 확인). 무작위 이름 네트워크 실측에서 edge 쪽은 `gateway-server`만 해석·HTTP 성공, `site-service`·`redis`는 해석 불가. VPS 미반영(배포 시 caddy·frontend·gateway 재생성). V1 **40/100** 유지.

## 완료된 작업 — 서비스별 DB 계정 E1 준비 (2026-10-23)

- 2026-10-23 DB 마이그레이션 Phase E1: 7개 DB 서비스가 공유하던 root 대신 `buildflow_<svc>`@'%' 계정에 자기 스키마 ALL(DDL 포함, `ddl-auto: update` 유지 때문)만 주는 `scripts/db/service-accounts.ps1`(비밀번호는 환경변수/`-EnvFile`→stdin, 재실행 시 권한 drift 제거)과 `docker-compose.app.yml`의 `<SVC>_DB_USERNAME/PASSWORD` opt-in(미설정 시 기존 root 경로)을 추가했다. 무작위 격리 project MySQL 8에서 7계정 생성·자기 스키마 DDL/DML·타 스키마/`mysql.user`/CREATE DATABASE/CREATE USER 거부·재실행 idempotent·site-service를 `buildflow_site`로 기동해 health UP까지 PASS, CI `db-service-accounts` job 추가. 기존 로컬·VPS DB에는 적용하지 않았다. E2(DML 전용)는 Flyway 운영 전환 후. V1 **40/100** 유지.

## 완료된 작업 — AI 채팅 모델 실시간 토큰 스트리밍 (2026-10-23)

- 2026-10-23 chat Phase 3 이관 항목: `OllamaToolService`가 도구 없이 새로 생성하는 최종 답변(규칙 폴백 후 재답변, 도구 라운드 상한 후 강제 답변)을 Ollama `stream:true`(NDJSON)로 받아 `message.content` 조각이 도착하는 대로 SSE token으로 넘기고 전체 연결 문자열을 반환한다. 바이트를 누적해 개행에서만 줄을 잘라 청크 경계·한글 중간 분할에 안전하고, 앞쪽 공백만 온 조각은 보류해 빈 답변이면 기존 안내 문구를 흘린다. 오류 줄·HTTP 오류·timeout(조각 간·전체 경과)은 `CHAT_LLM_FAILED`, 조각 소비자 예외(SSE 끊김)는 호출 스레드에서 그대로 전파. 도구 선택 라운드는 stream:false 유지, 첫 라운드 무도구 답변은 재생성 없이 기존 조각 relay(LLM 1회). 단위 테스트 7건 추가(chat 39개 중 38 PASS·Flyway 통합 1 skip). 실제 Ollama 스트리밍 실측은 PENDING. V1 **40/100** 유지.

## 완료된 작업 — 릴리스 보안 검토 후속 (2026-10-23)

- 2026-10-23 security-reviewer 독립 검토(`1d2497e..da012cd`)에서 Critical/High 코드 결함 없음. 후속: `buildflow-release`가 저장소·`.git` root 소유와 group/other 쓰기 불가를 확인하고 git을 `core.hooksPath=/dev/null`·`core.fsmonitor=false`로 실행, 런북 래퍼 설치 원본을 `origin/main`으로 변경. chat `ToolExecutor` 오류 JSON을 직렬화기로 감싸고(도구 이름 따옴표 회귀) 실패 로그는 예외 종류만 남긴다. 서버 비root 실측: 저장소 root 소유·쓰기 가능 파일 0·deploy 계정 docker 그룹 없음. 새 래퍼는 root 재설치 전 미적용. V1 **40/100** 유지.

## 완료된 작업 — AI 채팅 규칙 폴백 라우터 (2026-10-22)

- 2026-10-22 chat Phase 3 마지막 항목: 모델이 첫 라운드에서 도구 없이 답한 질문에 손익·미수·견적·매입·요약·현장 목록 키워드가 있으면 `IntentRouter`가 질문 속 현장 이름(공백 무시, 긴 이름 우선 최대 3개)으로 도구를 골라 실행하고, 그 결과를 넣어 도구 없이 다시 답하게 한다. 현장을 특정하지 못하면 전체 요약·현장 목록을 근거로 넣는다. 업무와 무관한 질문은 기존처럼 첫 답변(LLM 1회). 단위 테스트 9건 추가(chat 32개 PASS). 실제 7b 모델 실측은 PENDING. V1 **40/100** 유지.

## 완료된 작업 — AI 채팅 도구 결과 상관·스트리밍 리렌더 축소 (2026-10-22)

- 2026-10-22 chat Phase 3 일부: 도구 결과 메시지에 모델이 준 호출 `id`를 `tool_call_id`로, 도구명을 Ollama `tool_name`으로 넣어 다중 호출 결과가 섞이지 않게 했고, 이름 없는 호출도 실행 없이 오류 결과를 돌려 호출·결과 수를 맞춘다(단위 테스트 3건, chat 23개 PASS). 프론트는 `ChatMessageItem`을 memo로 분리해 스트리밍 조각마다 완료된 이전 메시지의 Markdown을 다시 그리지 않는다(테스트 2건, lint·174+2 테스트·build PASS). 실제 Ollama 답변은 VPS 모델 미기동으로 PENDING. V1 **40/100** 유지.

## 완료된 작업 — 공개 스택 업무 서비스 포트 비게시 (2026-10-22)

- 2026-10-22 Gateway 우회 차단: 공개 VPS override에서 auth·estimate·site·purchase·tax·notification·chat·Eureka·Config 포트를 호스트에 게시하지 않고(`ports: !reset []`, VPS Compose v5.5.1 실측), CI 검증기가 frontend·gateway·DB/메시징 외 게시를 거부한다(회귀 2건, 21개 PASS). `buildflow-release status`에 컨테이너 내부 health 점검을 추가했다(설치본은 root 갱신 전 미적용). 계획 `.claude/plans/2026-10-22-vps-internal-ports.md`. 후속으로 Redis·Kafka·Zipkin 포트도 비게시(호스트 게시는 Caddy 80/443 외 loopback frontend·gateway·mysql만). V1 **40/100** 유지 — 보안 게이트 보강이며 새 체크포인트 통과는 아니다.

## 완료된 작업 — 공개 VPS를 main `1d2497e`로 반영 (2026-10-22)

- 2026-10-22 VPS 반영: 사용자가 Web Console root로 `buildflow-release` 래퍼·`/etc/buildflow/public_host`·sudoers 1줄을 설치했고, 에이전트가 PC에서 `buildflow-deploy` SSH(IP, 호스트 키 일치)로 `sudo buildflow-release deploy 1d2497e…`를 실행했다. 처리 중 작업 0건 → 기존 이미지 `pre-4e565968db0b` 보존 → 11개 이미지 순차 빌드 → 앱 정지 → `predeploy_backup.sh`(테이블 19개 덤프, 보증 업로드 0개, 임시 MySQL 복원 행 수 일치, 서버 `/root/buildflow-backups/20261022T081904Z`) → 기동 순으로 성공(EXIT 0). HEAD `1d2497ee85bb498fbfbe5e165f3f1fced0e9c3b1`, 앱 컨테이너 전부 Up, 외부 HTTPS `/` 200·무인증 API 401. DB 새 컬럼·테이블과 컨테이너 TZ의 서버 내부 실측은 deploy 계정 권한 밖이라 UNVERIFIED(앱 정상 기동으로 간접 확인), 로그인 후 화면·합성 CRUD는 PENDING. 되돌리기: `sudo buildflow-release rollback 4e565968db0b2600238f0e05add9891277d2f2fd`. V1 **40/100** — 운영 반영 체크포인트의 일부(고정 SHA·순차 배포·health/401·되돌리기 경로)를 통과했으나 실패 롤백 실측·운영 알림은 남아 점수는 유지한다.

## 완료된 작업 — AI 채팅 현장별 견적·매입 조회 도구 (2026-10-22)

- chat-service에 estimate·purchase Feign 클라이언트와 `listEstimatesBySite`·`listPurchasesBySite` 도구를 추가했다. 목록은 요약 필드만 받고 30건까지만 모델에 넘기며 전체 건수·안내를 함께 준다. 도구 카탈로그·실행 테스트 갱신·추가, `chat-service:test` 21건 통과. 실제 모델 응답 품질은 VPS 모델 미기동으로 미검증. V1 **40/100** 변동 없음.

## 완료된 작업 — 대시보드 AI 요약 서비스 테스트 (2026-10-22)

- site `OllamaService` 3건: 모델 응답 content 반환, 빈 message·5xx·연결 오류를 모두 `OLLAMA_API_FAILED`로 수렴, 프롬프트 금액이 `1E+7` 같은 지수 표기 없이 원 단위로 들어감. WebClient 교환 함수 스텁 사용, 코드 변경 없음. V1 **40/100** 변동 없음.

## 완료된 작업 — 대시보드 손익 집계 테스트 (2026-10-22)

- `DashboardService` 3건: 현장별 손익 합산·상태별 개수·생성순 유지, 손익 기록 없는 현장 0 표시, 평균 마진율이 단순 평균이 아닌 총마진/총견적(가중)임을 고정, 현장 없음·견적 0일 때 마진율 0, 요약 생성 시각. 코드 변경 없음. V1 **40/100** 변동 없음.

## 완료된 작업 — develop → main 통합 (2026-10-22)

- 사용자 승인으로 [PR #99](https://github.com/hhm0215/build-flow/pull/99)(PR #100~#172, 커밋 175개)를 SHA 전체 대조(API 페이지네이션, 175/175 일치)·필수 CI 12개 통과 후 merge commit `1d2497ee85bb498fbfbe5e165f3f1fced0e9c3b1`로 `main`에 병합했다. 병합 `main` push CI 성공, `develop`을 같은 SHA로 fast-forward 동기화했다. **공개 VPS는 아직 `4e56596`** — `docs/RELEASE_RUNBOOK.md` 순서(처리 중 작업 0건 → 순차 빌드 → 앱 정지·`predeploy_backup.sh` → 기동 → 확인)로 서버 Web Console에서 적용해야 한다. V1 **40/100** 변동 없음.

## 완료된 작업 — VPS 반영 준비: 스키마 리허설·배포 직전 백업 스크립트·런북 (2026-10-22)

- VPS 실행 코드(`4e56596`) 대비 엔티티 변경은 site·notification뿐임을 확인했다. 구버전 notification 스키마를 격리 DB에 재현하고 새 이미지를 기동해 `ddl-auto=update`가 enum `SUPPRESSED`·nullable 컬럼·새 테이블 2개를 자동 반영하고 기존 행을 보존함을 실측했다(리허설 DB 삭제). `scripts/vps/predeploy_backup.sh`(앱 정지 확인→7개 스키마 덤프·행 수→보증 volume tar→체크섬→임시 MySQL 격리 복원 행 수 대조→임시 자원만 정리)를 로컬 스택에서 21개 테이블 PASS, 앱 실행 중 거부를 확인했다. `docs/RELEASE_RUNBOOK.md`에 사전 점검·빌드·백업·기동·확인·되돌리기 명령을 정리했다. VPS 실행은 사용자 승인 대기. V1 **40/100** 변동 없음.

## 완료된 작업 — 프론트 필터·디바운스 훅 테스트 (2026-10-22)

- `useFilterParams` 4건(스키마 타입 파싱, 잘못된 값 버림·URL 정리·스키마 밖 파라미터 유지, 빈 문자열 무시, setFilters 쓰기·삭제)과 `useDebouncedValue` 2건을 추가했다. 프론트 테스트 174건·lint 통과. V1 **40/100** 변동 없음.

## 완료된 작업 — 채팅 이력 최근 N개만 조회 (2026-10-22)

- `buildMessages`가 세션 전체 이력을 읽고 메모리에서 자르던 것을 `findBySessionIdOrderByCreatedAtDescIdDesc(Pageable)`로 최근 `history-limit`개만 조회하도록 바꿨다(같은 시각은 id로 순서 고정, 0이면 조회 생략). 단위 테스트 2건 추가, `chat-service:test` 통과. V1 **40/100** 변동 없음.

## 완료된 작업 — 알림·보증 DB opt-in Flyway 파일럿 (2026-10-22)

- 로컬 MySQL 8 실제 DDL 6개 테이블(알림·처리 이벤트·outbox·보증·감사·원본 보존) 기준 신규 격리 DB 전용 notification V1을 작성했다. 기본 Flyway disabled·`notification-flyway` 프로파일 `ddl-auto=validate`. 로컬 격리 DB 통합 테스트 PASS(테스트 DB 삭제), CI `notification-flyway` 필수 작업 추가. 이로써 7개 DB 서비스 모두 신규 DB V1 보유, 기존 DB baseline·운영 전환은 미실시. V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 현장 DB opt-in Flyway 파일럿 (2026-10-22)

- 로컬 MySQL 8 실제 DDL 5개 테이블 기준 신규 격리 DB 전용 site V1을 작성했다. 기본 Flyway disabled·`site-flyway` 프로파일 `ddl-auto=validate`, 기존 DB baseline/전환은 하지 않는다. 로컬 격리 DB에서 통합 테스트 PASS(테스트 DB 삭제), `site-service:test` 44건 통과, CI에 `site-flyway` 필수 작업·릴리스 증거 매핑 추가. V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 로컬 풀 Docker CRUD 삭제·재집계·시간대 실측 (2026-10-22)

- 최신 `develop`으로 전체 이미지를 순차 재빌드(기존 볼륨 유지)하고 합성 `[QA]` 자료로 견적 초안 삭제, 매입 삭제 후 손익 재집계, 미입금 세금계산서 삭제·입금 확인 건 삭제 409, 입력 길이 400, 새 알림·DB 원시값 KST 일치 18/18 PASS(서비스 포트 직접 호출). Gateway·화면·공개 VPS는 PENDING. V1 **40/100** 변동 없음.

## 완료된 작업 — 컨테이너 JVM 시간대 KST 통일 (2026-10-22)

- 앱 이미지 두 Dockerfile 런타임 단계에 `ENV TZ=Asia/Seoul`을 넣어 `@CreatedDate`·`now()` 저장 기준을 명시적 KST 기록·브라우저 해석과 맞췄다(알림 "9시간 전" 표시 원인). `scripts/ci/test_container_timezone.py`로 고정. 2026-10-22 기반 이미지 실측: `TZ` 지정 시 JVM `Asia/Seoul`, 미지정 시 `Etc/UTC`. 풀 스택 새 행 원시값·VPS 반영 PENDING(BACKLOG P1 항목에 전환 주의 기록). V1 **40/100** 변동 없음.

## 완료된 작업 — 공내역서 파싱 견적의 길이 초과 사전 표시 (2026-10-22)

- AI 파싱 결과로 견적 작성 폼을 채울 때 파일명 기본 제목을 서버 한도 200자(UTF-16, 서로게이트 쌍 보존)로 자르고, 제목·품목명·단위에 폼 `max` 규칙을 넣어 저장 전 필드 오류로 보이게 했다(#162 서버 400 전 단계). 프론트 테스트 168건·lint·build 통과. V1 **40/100** 변동 없음.

## 완료된 작업 — 견적·매입·세금계산서·보증 입력 길이 서버 검증 (2026-10-22)

- 현장·거래처(#161)와 같은 방식으로 나머지 네 서비스의 등록/수정 DTO에 DB 컬럼 한도 `@Size`를 추가했다(보증 수정의 3-state `Optional`은 값 있을 때만 검증, 명시적 null 비우기 유지). DTO 검증 테스트 6건(경계 허용·초과 거부·견적 항목 목록 중첩 검증), 프론트 입력 `maxLength` 동기화, 프론트 lint·테스트 166건 통과. V1 **40/100** 변동 없음.

## 완료된 작업 — 보증 삭제 후 원본 PDF 보존·기한 폐기 (2026-10-21)

- 보증 삭제 시 원본 PDF를 즉시 지우지 않고 보존 기록을 남겨 365일 뒤 폐기한다(이름·경로 검사로 업로드 폴더 밖 삭제 차단). develop 최신화 후 `notification-service:test` 137건 통과, 로컬 풀 Docker 합성 실측 PASS(`docs/PILOT_QA.md`). [PR #139](https://github.com/hhm0215/build-flow/pull/139). VPS 미반영, V1 **40/100** 변동 없음.

## 완료된 작업 — 현장·거래처 API 입력 검증 (2026-10-21)

- UI에만 있던 문자열 길이 제한을 생성·수정 DTO에 적용하고, 현장 종료일이 시작일보다 빠른 요청을 저장 전 400으로 거부한다. 메모는 MySQL TEXT 바이트 한도 아래로 제한하며 UI 입력 길이도 맞췄다. 로컬 `site-service:test`·전체 Gradle `build`, 프론트 166건·lint·build PASS, 독립 재검토 차단 결함 없음. 이모지 UTF-16 경계(16,000 허용/16,002 거부) 회귀도 PASS. Codex 세션 중단 후 Claude가 develop 최신화·`site-service:test` 재실행하고 [PR #161](https://github.com/hhm0215/build-flow/pull/161)로 병합했다. `develop` 병합·`main`/VPS 반영은 하지 않았으며 V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 공통 작업공간 자동 푸시 제거 (2026-10-21)

- Codex가 시작한 미커밋 안전 수정을 세션 중단 후 Claude가 이어받았다. Stop 훅·`--auto` 자동 커밋/푸시 제거, `checkpoint --path` 명시 파일만 커밋, 다른 도구 ACTIVE 잠금·브랜치 보호, fetch/gh 실패 UNVERIFIED 표시. 단위 테스트 20건(UTF-8·cp949) 통과, [PR #160](https://github.com/hhm0215/build-flow/pull/160) 필수 CI 통과. V1 **40/100** 변동 없음.

## 완료된 작업 — Codex↔Claude 공통 작업공간 (2026-10-21)

- `scripts/agents/workspace.py`(`status`: 잠금·열린 PR·모든 작업 폴더의 미커밋/미푸시/PR 없음 표시, `checkpoint`: 잠금 갱신→커밋→푸시→드래프트 PR)와 초기 단위 테스트 7건을 추가했다. [PR #159](https://github.com/hhm0215/build-flow/pull/159)은 `develop`에 병합됐다. 당시 Claude Stop 훅 자동 체크포인트와 Codex heartbeat 자동 실행을 기록했으나, 후속 검토에서 전체 작업 폴더 `git add -A`가 사용자 파일·비밀값을 올릴 수 있음을 발견해 **사용 금지**로 정정했다. 안전 수정 브랜치에서 명시 파일만 체크포인트하도록 변경 중이며 V1 **40/100** 변동 없음.

## 완료된 작업 — 세금계산서 DB opt-in Flyway 파일럿 (2026-10-21)

- 로컬 MySQL 8의 `SHOW CREATE TABLE` 2개 기준 신규 격리 DB 전용 V1을 작성했다. 기본 Flyway disabled·전용 프로파일 `ddl-auto=validate`이며 기존 DB baseline/전환은 하지 않는다. 로컬 `tax-service:test`와 릴리스 증거 생성기 7건 PASS, 독립 검토 차단 결함 없음. [PR #157](https://github.com/hhm0215/build-flow/pull/157) 최종 SHA `7f5a124`의 필수 CI 10개 PASS(신규 MySQL 통합 테스트 실제 실행), `develop` 병합 `2c508c1`. 기존 DB baseline·VPS 전환은 미실시, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 매입 DB opt-in Flyway 파일럿 (2026-10-20)

- 실제 로컬 MySQL 8 DDL 2개 기준 신규 격리 DB 전용 purchase V1을 만들었다. 첫 CI에서 문자열 포맷 단언이 실패해 `information_schema` 타입·NULL 제약 검사로 교정하고 독립 재검토했다. [PR #156](https://github.com/hhm0215/build-flow/pull/156) 최종 SHA `0bb094a`의 필수 CI 9개 PASS(신규 MySQL 통합 테스트 실제 실행), `develop` 병합 `013af0c`. 기존 DB baseline·VPS 전환은 미실시, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 견적 DB opt-in Flyway 파일럿 (2026-10-20)

- 실제 로컬 MySQL 8 DDL 3개 기준 신규 격리 DB 전용 estimate V1을 만들었다. 로컬 서비스 테스트·릴리스 증거 생성기 7건 PASS, 독립 리뷰 차단 결함 없음. [PR #155](https://github.com/hhm0215/build-flow/pull/155) 최종 SHA `3111103`의 필수 CI 8개 PASS(신규 MySQL 통합 테스트 실제 실행), `develop` 병합 `6aa9713`. 기존 DB baseline·VPS 전환은 미실시, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 채팅 DB opt-in Flyway 파일럿 (2026-10-20)

- 실제 로컬 MySQL 8 DDL을 기준으로 신규 격리 DB 전용 chat V1을 만들고 기본 Flyway를 비활성화했다. `chat-flyway` CI 격리 MySQL 및 릴리스 후보 의존성·결과 검증을 추가했다. 독립 리뷰 차단 결함 없음, [PR #154](https://github.com/hhm0215/build-flow/pull/154) 최종 SHA `f527aef`의 필수 7개 CI PASS, `develop` 병합 `bd6c21e`. 기존 DB baseline·VPS 전환은 미실시, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 거래처 보관과 현장 연결 경합 방벽 (2026-10-20)

- 현장 생성·거래처 변경에서 거래처 행을 `PESSIMISTIC_WRITE`로 잠가 거래처 보관과 직렬화했다. H2/JPA 격리 동시성 회귀에서 보관 트랜잭션이 먼저 잠금을 쥔 경우 현장 연결이 대기한 뒤 409로 거부되고 현장 0건임을 확인했다. 전체 Gradle `build` PASS, 독립 리뷰에서 확정적 결함 없음. [PR #152](https://github.com/hhm0215/build-flow/pull/152) 최종 SHA `810a2c3` CI 필수 6개 PASS, `develop` 병합 `8c17940`. H2는 운영 MySQL의 동시성 실측을 대체하지 않으며 `main`·VPS 미반영, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 합성 DB·보증 PDF 복원 CI 및 Windows/Unix 셸 경계 (2026-10-20)

- Windows PowerShell의 CRLF가 컨테이너 `sh` 옵션을 깨던 경로를 LF 정규화로 수정했다. 격리 복원 Linux CI에서 소유자 전용(0700) 백업 폴더를 읽지 못하던 문제는 원본 권한을 완화하지 않고 PDF 복사 helper에만 `DAC_READ_SEARCH`를 부여해 해결했다. 복사 전후 파일 개수, 해시·DB 참조와 auth `ddl-auto=validate` 기동을 합성 데이터로 확인했다. 독립 보안/인프라 리뷰 차단 결함 없음, [PR #150](https://github.com/hhm0215/build-flow/pull/150) 최종 SHA `3e07dec` CI 필수 6개 PASS, `develop` 병합 `0bee1eb`. 관리자 비밀번호 로그인·실제 VPS snapshot·외부 암호화 사본의 빈 환경 복원은 **PENDING/UNVERIFIED**이며 `main`·VPS 미반영, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — 견적 작성 실패 동선 보강 (2026-10-20)

- 견적 작성 요청의 중복 제출·오류 후 상태 복구 동선을 보강하고 회귀를 추가했다. 로컬 프론트 166건·lint·typecheck·build와 독립 재검토 통과, [PR #149](https://github.com/hhm0215/build-flow/pull/149) 최종 SHA `a496beb` CI 필수 5개 PASS, `develop` 병합 `628281e`. 공개 VPS UI 재검증은 PENDING, `main`·VPS 미반영.

## 완료된 작업 — 알림 미읽음 건수 조회 실패 표시 (2026-10-19)

- 미읽음 건수 API 실패 시 오래된 캐시 숫자를 알림 페이지·헤더 배지에서 숨기고 오류·재시도를 안내하며, 불확실한 `전체 읽음` 실행을 막았다. 독립 리뷰가 지적한 헤더 누락을 보완·재검토했다. 로컬 프론트 165건·ESLint·TypeScript·Vite 빌드 PASS, [PR #147](https://github.com/hhm0215/build-flow/pull/147) 최종 SHA `61fd3e8` CI 5개 PASS(릴리스 후보는 PR에서 정상 skip), `develop` 병합 `7fc1528`. 공개 VPS 장애·복구 화면과 로컬 Docker 통합 테스트는 PENDING, `main`·VPS 미반영, V1 40/100·실데이터 NO-GO 유지.

## 완료된 작업 — 현장 상세 문서 조회 실패 오표기 방지 (2026-10-19)

- 현장 상세의 견적·매입·세금계산서·보증보험 각 탭에서 조회 실패를 `0건`·빈 목록과 구분하고 재시도를 연결했다. 실패 후 캐시된 옛 문서도 현재 결과처럼 표시하지 않는다. 로컬 프론트 161건·ESLint·TypeScript·Vite 빌드 PASS, 독립 리뷰 차단 결함 없음. [PR #145](https://github.com/hhm0215/build-flow/pull/145) 최종 SHA `51a4acf` CI 5개 PASS(릴리스 후보는 PR에서 정상 skip), `develop` 병합 `eabb4c2`. 공개 VPS 화면은 PENDING, `main`·VPS 미반영, V1 40/100·실데이터 NO-GO 유지.

## 완료된 작업 — 대시보드 AI 요약 실패·빈 결과 구분 (2026-10-19)

- AI 요약 요청 실패와 정상 빈 결과를 구분해 실패 시 오류·재시도를 표시하고, 실패 후 남은 캐시 요약을 현재 결과처럼 보이지 않게 했다. 로컬 프론트 155건·ESLint·TypeScript·Vite 빌드 PASS, 독립 리뷰 차단 결함 없음. [PR #143](https://github.com/hhm0215/build-flow/pull/143) 최종 SHA `6986113` CI 5개 PASS(릴리스 후보는 PR에서 정상 skip), `develop` 병합 `92867b7`. 실제 Ollama 요약·공개 VPS 화면은 PENDING, `main`·VPS 미반영, V1 40/100·실데이터 NO-GO 유지.

## 완료된 작업 — 대시보드 현장 전체 보기 연결 (2026-10-19)

- 대시보드 현장별 손익의 무동작 `전체 보기`를 기존 `/sites` 보호 라우트로 연결하고 클릭·이동 회귀를 추가했다. 로컬 프론트 152건·lint·빌드, 독립 리뷰 차단 결함 없음, [PR #141](https://github.com/hhm0215/build-flow/pull/141) 최종 SHA `d3a9280` CI 5개 PASS(릴리스 후보 1개는 PR에서 정상 skip), `develop` 병합 `bd94cce`. `main`·VPS는 미반영, V1 40/100·실데이터 NO-GO 유지.

## 완료된 작업 — 현장 관계 조회 실패 금액 오표기 방지 (2026-10-19)

- 현장 목록의 견적·매입·세금계산서 조회 실패가 빈 목록·0원으로 표시되던 문제를 수정했다. 실패 항목별 오류/재시도와 마진 산출 차단, 세금계산서 실패 시 미수금 표시 차단을 구현했다. 로컬 프론트 151건·lint·빌드, 독립 리뷰, [PR #140](https://github.com/hhm0215/build-flow/pull/140) 최종 SHA `295c1d8`의 CI 5개 PASS 후 `develop` 병합 `22e89b7`. `main`·VPS는 미반영, V1 40/100·실데이터 NO-GO 유지.

## 완료된 작업 — 보증 확인 감사 이력 (2026-10-17)

- 보증 값이 바뀌는 6개 경로(직접 등록·업로드·OCR 반영/실패·수동 수정·삭제)를 추가 전용 `warranty_audit_events`로 같은 트랜잭션에 기록하고 `GET /api/v1/warranties/{id}/history`와 보증 수정 모달의 이력 목록을 추가했다. 테스트(백엔드 JPA 4건, 프론트 144건)와 로컬 Docker 실측 PASS. 보존·폐기 정책과 Gateway 실제 토큰 경로는 PENDING(`.claude/plans/2026-10-17-warranty-audit.md`).

## 완료된 작업 — OCR 별도 프로세스·강제 타임아웃 (2026-10-17)

- Tess4J(JNA) 대신 Tesseract CLI를 페이지마다 별도 프로세스로 실행하고 페이지 시간 제한(`app.ocr.page-timeout-seconds`, 기본 60)·강제 종료·임시 파일 정리를 넣었다. CLI 전환 중 생긴 인식률 회귀(기본 PSM이 빽빽한 페이지 누락)를 컨테이너 비교로 찾아 `--psm 6`으로 바로잡았다. 로컬 Docker에서 스캔·혼합 6종 기대 결과, 최대 742 MiB(896m 한도 내), 1초 제한 시 2초 내 종료·잔여 프로세스 0을 실측. Tess4J 의존성과 `libtesseract-dev` 제거.

## 완료된 작업 — 혼합 PDF OCR 충돌 판정 수정 (2026-10-17)

- 합성 혼합 PDF 실측에서 두 결함을 고쳤다: 페이지 전체 OCR이 텍스트 층 증권번호를 다르게 읽어(`QA`→`04`) 정상 문서가 FAILED로 떨어지던 문제(혼동 글자 정규화 비교), OCR이 텍스트 층·이미지 보험사를 함께 읽어 실제 충돌이 SUCCESS로 가려지던 문제(서로 다른 보험사 2개 이상이면 모호 처리). 회귀 테스트 추가, 로컬 Docker에서 보완형 SUCCESS·충돌형 FAILED·스캔 1/10페이지 SUCCESS 재확인. native timeout/격리·VPS 실측은 PENDING.

## 완료된 작업 — 삭제 동선·스캔 OCR 실측과 OCR 메모리 한도 조정 (2026-10-17)

- 로컬 풀 Docker에서 매입·세금계산서 삭제 후 Kafka 손익·미수금 재집계와 확정 견적 삭제 409를 실측했다. 합성 한글 스캔 PDF의 실제 Tesseract OCR이 1·10페이지 모두 SUCCESS(필수 3필드 정확, 증권번호 라벨 오인식은 선택 필드). VPS와 같은 640 MiB 제한에서 10페이지가 한도에 상시 접촉해, 흑백 렌더링·`OMP_THREAD_LIMIT=1`·`MALLOC_ARENA_MAX=2`를 적용하고 자연 최대 약 707 MiB 실측에 따라 VPS notification `mem_limit`을 896m로 올렸다(배포 시 적용). 근거는 `docs/PILOT_QA.md`.

## 완료된 작업 — Codex ↔ Claude 교대 검증 2차 (2026-10-17, Claude)

- Codex PR #129~#132(공동작업 가이드·기본 비공개 세션 요약·주입 지침 필터)를 검토했다. 새 Claude 세션이 `docs/AGENT_COLLABORATION.md`의 교대 질문에 출처와 함께 답했다: 잠금 IDLE·열린 PR #99 draft뿐(`gh pr list`), 다음 우선순위 P0 공개 파일럿 CRUD(BACKLOG), `develop` 4316b2d·`main` 579d542·VPS 저장소 4e56596 깨끗함(VPS `git -c safe.directory` 읽기 전용), V1 40/100·NO-GO(DELIVERY_PLAN). VPS 실행 이미지는 배포 계정 Docker 권한 부재로 **UNVERIFIED**.
- 발견: Claude 로그는 백그라운드 작업 알림(`<task-notification>`)·명령 메타데이터를 사용자 문자열로 남겨, 작업 완료 직후 끊긴 세션에서 "마지막 사용자 메시지"를 오인할 수 있었다. Claude 쪽에도 주입 메시지 필터와 합성 회귀를 추가했다.

## 완료된 작업 — Codex ↔ Claude 세션 인계 검증 1차 (2026-10-17)

- `scripts/agents/last_session.py`가 주입된 `AGENTS.md`를 사용자 요청으로 오인하거나 브라우저 맥락 뒤 실제 요청을 누락하던 문제를 수정했다. 기본 출력은 메시지 본문 비공개이며 명시적 로컬 `--show-excerpts`만 발췌를 출력한다. 원시 세션 로그는 저장소에 복사하지 않았다.
- 합성 회귀 5/5와 기본 비공개 실제 실행, 독립 보안 재검토 PASS. [PR #131](https://github.com/hhm0215/build-flow/pull/131)은 head `47c7f71`, 필수 CI 5개 PASS 후 `develop` 병합 `3ab1b8e`. 새 Claude 세션의 동일 상태 복원 시험과 원자적 동시 작업 잠금은 아직 **UNVERIFIED/미구현**이므로 완전 자동 기억 공유를 주장하지 않는다. `main`/VPS 미반영, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — Codex ↔ Claude Code 공동 인계 연결 (2026-10-17)

- Claude 마지막 세션의 LAN 하드닝 [PR #127](https://github.com/hhm0215/build-flow/pull/127)(병합 `4316d2d`)과 잠금 해제 [PR #128](https://github.com/hhm0215/build-flow/pull/128)(병합 `806c623`)을 세션 요약·Git·GitHub CI로 대조했다. 로컬 `develop`을 `origin/develop`으로 fast-forward하고 사용자 `output/`은 보존했다.
- `docs/AGENT_COLLABORATION.md`에 규칙·백로그·완료·운영 근거의 탐색 경로와 최신 잠금+열린 PR 교대 절차를 연결하고 `AGENTS.md`·`CLAUDE.md`·HANDOFF에서 이를 참조한다. [PR #129](https://github.com/hhm0215/build-flow/pull/129) head `bd3e0b8`, 필수 CI 5개 PASS, 독립 보안 검토 차단 결함 없음, `develop` 병합 `a38322b`. 도구별 비공개 기억·원시 세션 로그·비밀값은 저장소에 복사하지 않았다.
- 이 작업은 문서·절차만 변경했다. `main`/VPS는 미반영, 관리자 로그인 401·외부 백업/격리 복원·스키마 게이트는 그대로 PENDING. 첫 실데이터 V1 **40/100**, 실데이터 **NO-GO** 유지.

## 완료된 작업 — 로컬 서버(LAN) 노출 하드닝 (2026-10-17)

- `docker-compose.lan.yml`로 프론트만 지정 사설 IP:3000에 추가 노출하고 나머지는 127.0.0.1 유지, Gateway CORS를 LAN 출처+localhost로 제한했다. `verify_lan_compose.py`(0.0.0.0·공인·링크로컬 거부, 단일 바인딩, CORS)와 테스트·CI 단계를 추가하고 `docs/LOCAL_SERVER.md` 런북(방화벽 LocalSubnet·Private 규칙, HTTP 평문 한계)을 작성했다. 로컬 Docker에서 LAN 프론트 200·내부 포트 연결 거부·LAN 출처 로그인 CORS 통과·외부 출처 403 실측. 다른 기기 접속·방화벽 규칙 적용은 사용자 환경 PENDING.
- 마이그레이션 Phase B: 2026-10-17 사용자 실행 `restore-test.ps1 -ValidateLogin`에서 복원·행 수·digest·CHECK TABLE·validate 기동은 PASS, 관리자 로그인은 비밀번호 불일치 401로 미완료(사용자 재시도 필요).

## 완료된 작업 — 거래처 보관·복원 (2026-10-17)

- ADR-021 3차: 거래처 `archived_at`·보관/복원 API, 보관 거래처 수정 409·새 현장 연결 400(기존 연결 현장은 유지 수정 허용), 거래처 목록 보관 필터. 프론트는 현장 등록/수정 거래처 선택에서 보관 거래처 제외, 거래처 수정 모달에 보관/복원 버튼·보관 경고. 테스트(백엔드·프론트 143건)와 로컬 Docker 실측 PASS. 운영 DB 반영은 마이그레이션 게이트 이후.

## 완료된 작업 — 보관 현장 기존 문서 잠금 (2026-10-17)

- 사용자 위임에 따라 추천안으로 결정: 보관 현장 소속 견적 수정·확정·삭제, 매입·세금계산서·보증 수정·삭제는 409, 매출 입금 확인만 허용. 현장 서비스 장애 503, 고아 문서(현장 404)는 정정 허용. MSW에도 신규 등록 400·수정 409를 동기화했다(#116에서 빠진 MSW 생성 검사 포함). 백엔드 4개 서비스·프론트 140건 테스트, 로컬 풀 Docker 409/200 실측 PASS.

## 완료된 작업 — 공내역서 AI 응답 JSON 추출 보강 (2026-10-17)

- Ollama 응답 추출 테스트를 추가하며 두 결함을 고쳤다: 모델이 배열 앞에 `[참고]` 같은 대괄호 문구를 붙이면 첫 `[`부터 잘라 422가 나던 문제(각 `[` 후보를 순서대로 파싱), 응답 content가 비면 NPE로 500이 나던 문제(422 파싱 실패). 실제 VPS 모델 답변 검증은 모델 미기동으로 PENDING.

## 완료된 작업 — 손익·미수금 테스트와 마진율 저장 결함 수정 (2026-10-17)

- 테스트 확장 중 `site_profits.margin_rate`(DECIMAL(5,2))가 매입이 견적의 약 11배를 넘는 손실 현장에서 범위를 넘어 저장이 실패(H2 재현, MySQL strict 동일)하는 결함을 찾았다. 마진 금액은 그대로 두고 표시용 마진율만 −999.99로 하한 처리했다(컬럼 확장은 마이그레이션 게이트 대상). 마진·마진율, tax 미수금(부분 입금·소수 금액·빈 현장) 테스트를 추가했다.

## 완료된 작업 — ADR-003 v2 문서 정정 (2026-10-17)

- Redis 실사용(인증 refresh·블랙리스트, chat 보조 캐시)과 미구현(조회 캐시·Redisson 분산락 0건)을 실측해 ADR-003에 v2 정정을 추가하고 v1 면접 답변을 계획 기록으로 표시했다. 실제 동시성 제어(DB 비관적 잠금 + outbox 멱등)와 재도입 조건을 명시하고 CLAUDE.md·AGENTS.md의 Redis·OpenFeign 표기를 맞췄다. 선택지 (b) 캐시·분산락 구현은 필요가 실측될 때 재검토.

## 완료된 작업 — 프론트 번들 분할 (2026-10-17)

- 로그인 외 8개 페이지를 `React.lazy`로 분리하고 react·antd·markdown을 vendor 청크로 나눴다. 단일 1.42 MB(gzip 443 KB) → 앱 250 KB + vendor(react 162·antd 761·markdown 117 KB) + 페이지별 10~22 KB. antd는 단일 라이브러리라 임계값을 800 KB로 문서화했다. catch-all vendor는 개발 전용 msw를 첫 화면으로 끌어와 제외했고, 프로덕션 preview에서 페이지 청크 지연 로드·msw 미로드를 확인했다.

## 완료된 작업 — Config Server import 단일화 (2026-10-17)

- 7개 서비스의 Config import를 `application.yml`의 `${CONFIG_SERVER_URL:http://localhost:8888}` 한 곳으로 통합하고 Docker 프로필 중복 선언을 제거, compose는 `CONFIG_SERVER_URL`을 전달한다. 로컬 풀 Docker 재기동에서 7개 서비스 `localhost:8888` 시도 0건·Config Server 조회·8개 health UP. 현장 보관 뒤 기존 문서 수정/입금 확인 규칙은 `docs/PILOT_QA.md` 사용자 판단 대기로 기록.

## 완료된 작업 — 현장 보관·복원 1차 (2026-10-17)

- ADR-021 추천안대로 site-service `archived_at`·보관/복원 API, 보관 현장 수정 409와 네 생성 서비스 신규 등록 400, 프론트 목록 보관 필터(기본 보관 제외)·상세 보관/복원 버튼·등록 폼 현장 선택에서 보관 제외를 구현했다. 테스트·로컬 풀 Docker 실측 PASS(`.claude/plans/2026-10-17-site-archive.md`). 운영 DB·VPS 반영은 마이그레이션 게이트 이후, V1 **40/100**·실데이터 **NO-GO** 유지.

## 완료된 작업 — Codex↔Claude 인계 체계 (2026-10-17)

- 두 도구가 모두 읽는 `.claude/HANDOFF.md`(작업 잠금·공통 사용자 지시)와 끊긴 세션 요약 `scripts/agents/last_session.py`(읽기 전용, 출력 비커밋)를 추가하고 AGENTS.md·CLAUDE.md에 확인 규칙을 넣었다. Codex 자체 메모리 DB는 비어 있어 저장소 문서가 실질적인 공유 기억이다. 별도 `memory-bus` 프로젝트는 설계 단계라 현재 인계 수단으로 쓰지 않는다. Codex `buildflow` heartbeat는 ACTIVE 상태 그대로이며 잠금 규칙으로 충돌을 피한다.

## 완료된 작업 — 현장 참조 Feign 시간 한도·깨진 본문 400 (2026-10-17)

- 매입·견적·세금계산서·보증의 현장 참조 Feign 클라이언트에 connect 2s/read 3s를 명시하고, 현장·견적·보증 서비스에 깨진 요청 본문 400 처리(본문 비기록)를 추가했다. 5개 서비스 테스트 PASS, 로컬 풀 Docker 재실측에서 503 약 4초·깨진 JSON 400·거부 시 행 미생성 확인. 공개 VPS 반영 PENDING.

## 완료된 작업 — 현장 참조 검증 로컬 풀 Docker 실측 (2026-10-17)

- `develop` `7652cea` 이미지 5개를 순차 재빌드해 기존 볼륨 유지 상태로 기동하고, 매입·견적·세금계산서·보증 등록/업로드의 실제 Feign/Eureka 경로에서 없는 현장 400, 정상 현장 201, site-service 중지 503과 거부 시 행·파일 미생성을 확인했다(`docs/PILOT_QA.md`). Gateway·공개 VPS 실측과 배포는 PENDING. timeout·깨진 JSON 500은 후속 PR에서 수정.

## 진행 중 — 보증 등록·업로드 현장 참조 검증 (2026-10-17)

- notification-service에 OpenFeign을 추가하고 보증 직접 등록과 PDF 업로드에서 현장 ID를 site-service로 확인한다. 업로드는 검증 전 PDF 저장·DB 행·OCR 예약을 하지 않는다(없는 현장 400, 상류 장애 503). notification 테스트 119건 로컬 PASS, PR #112 CI 5개 PASS 후 `develop` 병합 `7652cea`. 이로써 매입·견적·세금계산서·보증 네 생성 경로의 현장 참조 검증이 모두 `develop` 대상이 됐다. 실제 Feign/Eureka·VPS 메모리 영향과 보관 경합 방벽, `main`/VPS 배포는 PENDING. V1 **40/100**, 실데이터 **NO-GO** 유지.

## 진행 중 — 견적·세금계산서 생성 현장 참조 검증 (2026-10-17)

- PR #110의 매입 패턴을 `estimate-service`·`tax-service` 생성 경로에 적용했다. site-service Feign 조회로 없는 현장 400, 상류 오류·응답 불일치 503으로 실패-닫힘 처리하고 저장/outbox 이전에 검증한다. 두 서비스 테스트(견적 36·세금계산서 31건) 로컬 PASS, PR #111 CI 5개 PASS 후 `develop` 병합 `5821506`. 실제 Feign/Eureka·Docker/VPS 실측과 `main`/VPS 배포는 PENDING. 보증 직접 등록·업로드 검증은 notification-service에 OpenFeign 도입이 필요해 다음 작업으로 분리했다. 첫 실데이터 현장 V1 **40/100**, 실데이터 **NO-GO** 유지.

## 진행 중 — 매입 생성 현장 참조 검증 (2026-10-17)

- `purchase-service` 생성 경로에 site-service Feign 조회를 추가해 없는 현장 400, 상류 오류·응답 불일치 503으로 실패-닫힘 처리하고 저장/outbox 이전에 검증한다. 매입 서비스 JPA·단위 회귀는 로컬 PASS, 독립 보안 리뷰에 신규 P0/P1 없음. PR #110 필수 CI 5개 PASS 후 `develop` 병합 `87381fc`. 실제 Feign/Eureka·Docker/VPS 실측과 `main`/VPS 배포는 PENDING이다. 첫 실데이터 현장 V1 **40/100**, 실데이터 **NO-GO** 유지.

## 진행 중 — Ubuntu 진단용 백업 비공개 경로 게이트 (2026-10-17)

- Windows 전용 ACL 때문에 Ubuntu에서 즉시 거부되던 SQL+보증 PDF v2 진단 snapshot에 Unix UID·mode·`umask 0077` 검사와 링크/공유 쓰기 조상 차단을 추가했다. Docker 파일 복사는 호스트 실행 UID/GID·컨테이너 `umask 077`로 제한하고, 권한 불일치는 중단한다. PR #109의 Linux/Windows 포함 필수 CI 5개 PASS 후 `develop` 병합 `50de5c6`; 실제 Docker volume 소유권·VPS snapshot은 PENDING이다. v2는 계속 `INCOMPLETE`이며 운영 복구 증거가 아니다. 외부 writer 차단·빈 환경 복원·관리자 로그인·암호화 오프사이트 사본은 미완료, 실데이터 NO-GO·V1 **40/100** 유지.

## 진행 중 — 합성 Docker 원본 snapshot→격리 복원 (2026-10-16)

- 실제 개발·운영 Compose의 고정 컨테이너명·공유 네트워크·기존 볼륨을 사용하지 않는 별도 합성 Compose와 무작위 프로젝트/nonce 경로를 마련했다. 합성 DB 7개·관리자 1행·보증 참조/NULL 행과 PDF 2개를 새 볼륨에 넣고 `backup.ps1 -IncludeWarrantyUploads`의 실제 Docker 경로로 `INCOMPLETE` v2 패키지를 생성했다. 이후 별도 새 DB·볼륨에 복원해 행/파일 해시·참조·auth 스키마를 확인했다. 격리 프로젝트의 컨테이너·볼륨·네트워크 정리도 확인했다.
- 이 근거는 **합성 데이터의 로컬 실행**이다. 운영 원본의 쓰기 중지/ACL·실제 관리자 로그인, 외부 암호화 사본의 빈 환경 복원, OCR/Kafka 재조정과 VPS 적용은 PENDING/UNVERIFIED다. 실데이터 NO-GO와 V1 **40/100**을 유지한다.

## 진행 중 — 진단용 v2 SQL+보증 파일 격리 복원 회귀 (2026-10-16)

- `INCOMPLETE` v2는 기본 복원에서 거부하고 명시적 진단 옵션에서만 새 무작위 Docker 프로젝트·빈 보증 볼륨으로 복사한다. 원본은 읽기 전용이며 복사 전후 해시, 복원 파일의 해시·크기, 복원 DB의 보증 ID·경로·NULL을 대조한다. 복사 helper는 witness 컨테이너의 실제 이미지 ID로 고정하고 네트워크·추가 권한을 차단한다.
- 합성 v2의 7개 DB·보증 파일 2개(참조 1개, 미참조 1개) 격리 복원과 기존 v1 SQL-only 회귀를 로컬 Docker에서 통과했다. 두 격리 프로젝트·임시 볼륨 정리를 확인했다. Windows PowerShell 5.1/7 도구 회귀와 독립 보안·인프라 정적 검토에서 신규 P0~P2 결함은 없었다. 실제 관리자 자격 증명 로그인, 실제 원본 snapshot, 외부 암호화 사본의 빈 환경 복원, OCR/Kafka 재조정 및 VPS 적용은 PENDING/UNVERIFIED다. V1 **40/100**, 실데이터 **NO-GO** 유지.

## 진행 중 — SQL+보증 파일 진단용 v2 snapshot (2026-10-16)

- `backup.ps1 -IncludeWarrantyUploads -OutputRoot <기존 비공개 폴더>` opt-in에서 DB writer·연결 중지, MySQL/업로드 볼륨 신원과 참조 행을 확인하고 SQL dump·읽기 전용 업로드 볼륨 사본의 파일 크기/SHA·참조를 대조하도록 준비했다. 출력은 `.partial-*`와 `INCOMPLETE`를 유지하고 일반 v2 검증·격리 복원은 계속 거부한다. 운영 복구 완료나 실데이터 승인으로 간주하지 않는다.
- Windows PowerShell 5.1·7 합성 검증과 독립 보안·인프라 정적 리뷰에서 새 차단 보안 결함은 없었고, 누락 `OutputRoot`와 빈 보증 파일 집합의 경계 오류를 수정했다. 실제 Docker snapshot/ACL 상속·격리 복원·외부 사본과 VPS 실측은 PENDING/UNVERIFIED다. V1 40/100, `main`/VPS 미반영, 실데이터 NO-GO 유지.

## 완료된 작업 — 날짜 없는 V1 완료선·격리 복원 참조 증거 (2026-10-16, develop 통합)

- [PR #103](https://github.com/hhm0215/build-flow/pull/103)의 필수 CI 5개 PASS와 정확한 단일 head SHA `f3675980b55ef9e60d92a41ea3ea48d31d415e1e` 대조 후 merge commit `c05d1beeb01d88a1d3da970df3690b91d684503d`로 `develop`에 병합했다. v1 SQL 격리 복원 DB의 보증 ID·파일 경로 opt-in 추출/해시·출처 기록은 Windows PowerShell 5.1·7 합성 테스트와 독립 인프라·보안 검토를 통과했다. 실제 Docker 격리 복원·SQL+업로드 통합 복원은 PENDING이며 `main`/VPS 미반영이다.
- [PR #104](https://github.com/hhm0215/build-flow/pull/104)의 필수 CI 5개 PASS와 단일 head SHA `39a025ed94a4962c8d64f786656fe1327099ff91` 대조 후 merge commit `d99f6e94eb37fb16f6eca148dbb6c7ea415030bd`로 `develop`에 병합했다. 사용자와 합의하지 않은 사용 목표일은 폐기하고 첫 현장 수동 입력의 안전한 운영을 V1 100%로 맞췄다. USB 가져오기는 후속 작업으로 남는다. V1 40/100과 실데이터 NO-GO는 유지한다.

## 진행 중 — 보증 파일 볼륨 읽기 전용 사전 검사 (2026-10-16)

- SQL-only v1과 실제 파일을 혼동하지 않도록 별도 `check-warranty-volume.ps1`을 추가했다. MySQL Compose 프로젝트·작업 디렉터리·DB 볼륨, 같은 프로젝트의 `warranty_uploads` local volume, 실행 중 파일 볼륨 사용자와 7개 DB writer 서비스를 검사해 불일치·활성 사용을 거부한다. 합성 PowerShell 5.1 회귀 PASS. 아직 파일 복사·DB 참조 추출·v2 백업 생성·격리 복원은 하지 않았고 외부 writer도 미검증이다. 실제 Docker 엔진이 없어 동작 실측은 PENDING; V1 40/100, 실데이터 NO-GO, `main`/VPS 미반영이다.

## 진행 중 — 날짜 없는 즉시 운영 게이트·격리 복원 행 출처 (2026-10-16)

- 사용자가 합의하지 않은 V1 사용 목표일을 폐기하고 `docs/DELIVERY_PLAN.md`를 통과 증거 순서로 바꿨다. 날짜를 기다리지 않고 첫 실데이터 현장에 필요한 복구·스키마·업무 동선·복귀를 병렬로 진행한다.
- v1 SQL 격리 복원의 인증/행 수 재검증 후 복원 DB에서 보증 ID·파일 경로를 고정 읽기 쿼리로 추출하는 opt-in 도구를 추가했다. UTF-8 hex를 엄격 복호화하고 행 수·ID 중복을 검사하며 보호된 기존 디렉터리에 새 파일과 SHA/복원 신원 증거를 덮어쓰기 없이 만든다. 원본 백업은 변경하지 않는다. PowerShell 5.1·7 합성 회귀 PASS. 독립 인프라/보안 검토를 반영해 v2는 계속 fail-closed이며 SQL+파일 통합 복원 PASS로 계산하지 않는다. Docker 실제 복원·관리자 로그인·외부 암호화 사본은 PENDING, 실데이터 NO-GO·V1 40/100 유지.

## 완료된 작업 — 복원 DB·보증 파일 참조 대조 (2026-10-16, develop 통합)

- v2 합성 패키지의 파일 SHA-256·manifest 참조와, 별도로 전달한 격리 복원 DB 행 JSON의 보증 ID·절대 파일 경로를 양방향 비교하는 오프라인 도구를 추가했다. 정상/경로 불일치/누락/추가/중복/행 형식 실패 회귀를 Windows PowerShell과 PowerShell 7에서 통과했다. 독립 보안·복구 리뷰의 P2 두 건을 수정했고 PR #102의 CI 5개 PASS 뒤 `develop` 병합 `4e83281`을 확인했다. JSON이 실제 복원 DB에서 나왔다는 출처는 도구가 증명하지 않으므로 v2 백업·복원은 계속 fail-closed다. 실제 통합 백업·격리 복원·관리자 로그인·외부 암호화 사본·OCR/Kafka 재조정은 PENDING, `main`/VPS 미반영·실데이터 NO-GO·V1 40/100 유지.

## 완료된 작업 — 보증보험 PDF 원본 확인 경로 (2026-10-16, develop 통합)

- 보증보험 업로드 사본을 파일명·경로 비노출로 내려받는 API와 확인 화면 버튼을 구현했다. 내부 notification 포트의 Gateway 우회를 막도록 서비스에서 JWT 서명·access/ADMIN/authVersion 2·Redis 로그아웃 블랙리스트를 다시 검사한다. PDF는 크기·매직·UUID 경로·symlink를 검사하고 2개 동시 스트림으로 제한한다. 없는 파일/수동 등록은 404, 무인증은 401이다.
- notification-service 테스트, 전체 백엔드 테스트, 프론트 40파일 136건·lint·build는 로컬 PASS. 독립 보안/코드 리뷰가 찾은 401→500 매핑과 응답 중 메모리 보유 문제를 수정하고 재검토에서 신규 P0~P2 차단 결함이 없었다. PR #101의 CI 5개 PASS 후 `develop` 병합 커밋 `e816d62`까지 확인했다. 실제 VPS 다운로드/401·복원은 **PENDING**이며 `main`/VPS 미반영이다. 확인자 감사·보존 정책·실데이터 백업/격리 복원도 PENDING, V1 40/100·실데이터 NO-GO 유지.

## 진행 중 — 보증 만료 구 outbox 발행 전 차단 (2026-10-15)

- `warranty.expiring`을 claim하기 직전에 원본 envelope·현장/보험사/종료일·확인 세대·현재 MANUAL·KST 알림 기간을 DB 행 잠금 아래 재검증한다. 부적격 행은 JSON/eventId를 바꾸지 않고 `SUPPRESSED`·사유 코드·시각으로 보존하며, 한 행씩 짧은 트랜잭션을 마친 뒤 다음 행으로 진행한다. lease 만료 후 이미 broker가 수락한 메시지는 consumer 재검증이 막으며 `SUPPRESSED`는 이후 재전송 금지의 의미다.
- notification-service 전체 테스트와 전체 백엔드 `gradlew test` 로컬 PASS, 독립 보안 리뷰에서 새 코드 P1 결함 없음. 실제 MySQL의 ENUM/nullable 컬럼·기존 큐·명시적 migration/구 이미지 롤백은 `UNVERIFIED`; 공개 VPS는 이전 코드 그대로이며 배포·실데이터 승격 **NO-GO**. 사용자 소유 `EstimateService.java`와 `output/`은 그대로 보존한다.

## 완료된 작업 — 보증보험 OCR·만료 알림 GitHub 통합 (2026-10-14)

- [PR #97](https://github.com/hhm0215/build-flow/pull/97)의 6개 커밋과 원격 `develop` SHA 일치, PR 전용 CI 5개 성공, 독립 리뷰 후 merge commit `5dd9a671bd19cc8ac802c23fd0051f0f6b5ebcc4`로 병합했다. 병합 `main` [CI run 38569829938](https://github.com/hhm0215/build-flow/actions/runs/38569829938)의 5개 검사와 릴리스 후보 증거 job이 성공했고 `develop`도 같은 SHA로 fast-forward했다. 릴리스 후보는 배포가 아니다.
- 공개 테스트 VPS는 이전 코드 SHA `4e565968db0b2600238f0e05add9891277d2f2fd` 그대로다. 새 nullable 컬럼의 실제 MySQL 마이그레이션·기존 행 NULL/롤백, 구 outbox 감사·종결, 합성 PDF OCR·복구 검증 전에는 배포하지 않는다. 실데이터는 계속 NO-GO이며 V1은 40/100이다. 사용자 소유 `EstimateService.java` 수정과 `output/`은 보존했다.

## 현재 진행 중 — 보증보험 PDF/OCR 공개 파일럿 검증 (2026-10-13)

- 2026-10-15 혼합 PDF 후속(별도 작업 분기, main·VPS 미반영): 텍스트 레이어의 필수 보증 필드가 부족하면 이미지 OCR까지 실행해 누락 필드를 보완한다. 짧은 유효 텍스트와 이미지 OCR 실패 전의 부분값도 보존한다. 양쪽 값이 상충하면 텍스트 값을 보존하되 `FAILED`로 수동 확인을 요구하고, 화면에는 원본과 모든 값의 대조를 안내한다. 완전한 추출도 관리자 저장 전에는 만료 알림에 넣지 않는다. 병합·엔티티·잠금 결과 반영·화면 회귀를 추가했다. 로컬 전체 Gradle 테스트, 프론트 lint·40파일 135건 테스트·빌드 PASS, 독립 보안/코드 리뷰에 신규 P0~P2 결함 없음. 실제 혼합 PDF 생성·VPS 합성 업로드/OCR, native 시간·메모리 격리와 실데이터 복구 게이트는 PENDING이다. V1은 40/100 유지한다.
- 2026-10-14 확인 출처 fail-closed 후속(로컬, 미배포): nullable `expiry_confirmed_at`이 없는 기존 수기/OCR 행은 MANUAL 상태여도 미확정으로 조회·표시·알림 제외한다. 최초 확인 또는 보험사/시작일/종료일 변경 때만 새 확인 시각과 알림 세대를 만들며, 메모만 수정하면 기존 cooldown을 유지한다. 새 outbox 이벤트의 확인 기준이 현재 행과 일치해야 소비한다. 독립 보안 리뷰가 발견한 구 이벤트 ACK의 7일 false suppression을 확인 변경 시 marker 초기화와 지연 ACK의 생성시각 재검증으로 보완했고, 재검토에서 발견된 구 PENDING의 새 확인 차단도 만료 당일 회귀로 수리했다. 전체 `gradlew test`, frontend 40파일 135건·lint·build는 로컬 PASS(프론트는 앞선 변경 기준); CI·실제 MySQL ALTER/기존 NULL/롤백·VPS QA는 PENDING. 구 outbox 발행 자체와 확인자/원본 대조 감사는 미완료이고 실데이터 NO-GO·V1 40/100 유지. 사용자 소유 `EstimateService.java` 수정과 `output/`은 건드리지 않았다.
- 2026-10-14 만료 Kafka 소비 경계의 1차 fail-closed 보완(로컬, 미배포): 현재 보증 행 잠금 후 MANUAL·필수 필드·KST 0~설정일 범위·이벤트의 현장/보험사/종료일 스냅샷을 재검증한다. 부적격/삭제 이벤트는 알림 없이 처리 영수증을 남겨 나중 재생으로 되살아나지 않게 하고, 적격 메시지의 남은 일수는 현재 행과 KST 날짜로 재계산한다. 수정·삭제도 같은 행 잠금을 사용한다. 관련 JPA/Kafka 테스트와 `notification-service:test` 전체·`gradlew test` PASS, 알림 쓰기 실패 시 영수증 롤백 회귀도 PASS. 독립 보안 리뷰에서 새 P0/P1 코드 결함은 없었다. 구 outbox 자체는 여전히 Kafka에 발행될 수 있고, 기존 OCR 행의 MANUAL 기본값은 실제 사용자 확인의 증거가 아니다. 구 큐 감사/종결·cooldown 재조정·MySQL 동시성/복구 게이트 전에는 공개 VPS에 반영하지 않는다. V1 40/100 유지.
- 2026-10-14 KST 만료일 경계 정렬(로컬, 미배포): 목록/만료 임박 조회·응답·엔티티·알림 스케줄러·outbox ACK가 공통 업무일을 사용한다. 다건 목록은 요청당 날짜를 한 번 캡처한다. UTC 15:00→KST 자정과 만료 당일/다음날 회귀 추가, `notification-service:test`와 전체 백엔드 `gradlew test` PASS. 독립 코드 리뷰에서 P1 이상 없고 제안한 다건 목록 경계도 보완했다. CI·PR·VPS 반영은 PENDING이며 V1은 40/100 유지한다.
- 회사 PC 작업 가시성을 위해 `docs/DELIVERY_PLAN.md`에 앱 `Scheduled`·현재 채팅, GitHub PR/Actions, BACKLOG/PROGRESS, VPS 반영 증거의 역할을 정리했다. 1시간 간격의 이 채팅 연속 개발 heartbeat는 앱에서 ACTIVE이며, 로컬 PC/앱이 켜져 있어야 한다. UX·업무 규칙 질문은 QA 문서에 모으고 독립 작업을 먼저 진행한다. 별도 Work Cloud 환경·회사 PC 원격 연결은 아직 구성하지 않았다.
- OCR 추가 보완(로컬, 미배포): PDFBox가 길지만 파서가 보증 필드 0개를 찾는 경우에는 텍스트 결과를 성공으로 확정하지 않고 제한된 Tess4J 경로로 재시도한다. 회귀 5건과 전체 백엔드 테스트 PASS, `git diff --check` PASS. 독립 리뷰에서 혼합형 PDF의 부분 필드 누락과 native OCR 자원/timeout 위험을 지적했으며, 병합 정책·실제 VPS OCR·메모리 실측은 PENDING으로 백로그에 남겼다. 이번 코드를 공개 VPS에서 작동 중이라고 표시하지 않는다.
- 2026-10-14 로컬 후속: 부분 OCR의 `SUCCESS` 오판을 막고 보험사·시작일·종료일/기간이 완전할 때만 추출 완료로 처리한다. 추출값은 보존하고, `SUCCESS`도 사용자 확인 전에는 만료 판단·알림에서 제외한다. 사용자가 원본 대조 후 수정/확인 저장한 `MANUAL` 행만 알림 후보로 삼고 발행 직전 잠금 후 재검증한다. 화면은 미확정 OCR에 유효/만료 대신 확인 필요를 표시한다. 전체 Gradle 테스트, 프론트 lint·40파일 134테스트·build 로컬 PASS. 공개 VPS 적용·합성 PDF 실측은 PENDING이며 V1 점수는 40/100 유지한다.
- 공개 파일럿 P0에서 PDF 업로드의 20 MiB/구조·암호화/10페이지/렌더 크기를 서버에서 검사하고 UUID `.pdf`만 저장한다. 실패한 복사·검증·DB 저장은 새 파일을 정리하고 응답의 내부 `filePath`를 제거했다. OCR은 단일 worker·2건 대기열과 추출 문자 한도를 적용하며 경로·보험사·원시 예외를 로그에 남기지 않는다.
- 업로드 오케스트레이션의 클래스 read-only 트랜잭션 상속을 해제해 DB 커밋 후 OCR을 예약한다. OCR 결과는 별도의 짧은 잠금 트랜잭션에서 `PENDING` 행에만 반영하여 삭제 후 재삽입을 막는다. 재시작으로 유실된 30분 초과 `PENDING`은 최대 100건씩 `FAILED`로 바꿔 수동 보정을 허용한다. 합성 PDF/JPA 테스트, 전체 `./gradlew test`, 프론트 lint·40파일 133테스트·build가 로컬 PASS다. 독립 보안 재검토에서 새 Critical/High 정적 회귀는 발견되지 않았다. [PR #94](https://github.com/hhm0215/build-flow/pull/94)의 단일 커밋·10개 CI와 병합 `main` SHA `7b333322a41d46553329af29146d979c7c547941`의 [CI 6개](https://github.com/hhm0215/build-flow/actions/runs/38328431685)가 통과했다. 후속 기록 [PR #95](https://github.com/hhm0215/build-flow/pull/95) 병합 SHA `4e565968db0b2600238f0e05add9891277d2f2fd`의 [CI 6개](https://github.com/hhm0215/build-flow/actions/runs/38329227578)도 PASS다.
- 2026-10-13 공개 **테스트 데이터 전용** VPS에 `4e565968db0b2600238f0e05add9891277d2f2fd`를 clean detached checkout으로 고정하고 notification-service 이미지만 빌드·재생성했다. 이전 실행 이미지와 `latest` ID 일치를 확인해 `pre-pr94-9435ae9` 태그로 보존했다. 재생성 후 새 이미지 실행, 기존 `warranty_uploads` named volume 유지, restart 0/OOM false, 16개 서비스 Up, 8080~8087/frontend 200, 무인증 보증 API 401, 외부 TLS 검증·HTTP 308, 비loopback 22/80/443만 확인했다. 실제 합성 PDF OCR 성공·실제 파일/DB 복구와 native hard timeout/격리는 PENDING이다. V1은 40/100 유지하며 실데이터 운영은 NO-GO다.

## 완료된 작업 — CD 릴리스 후보 증거 (2026-10-12)

- 기존 5개 CI 검사에 의존하는 `main` push 전용 읽기 권한 job과 후보 JSON 생성기를 추가했다. 정확한 checkout SHA, job 결과, 추적된 배포 파일 SHA-256을 검증하며 `deploy_authorized=false`·`real_data_ready=false`를 고정한다. PR에서도 생성기 회귀를 실행한다. 보안·인프라 독립 검토의 신규 차단 결함은 없었다. [PR #92](https://github.com/hhm0215/build-flow/pull/92) 병합 SHA `80165ce38b3a9063ea0e4b675a6b35efb3e63209`, `main` CI run `38245986008`의 6개 job PASS, artifact의 SHA·7개 Git blob hash 일치 확인. Windows 작업 폴더의 CRLF 4파일은 원본 Git blob과 달라 직접 파일 해시가 불일치했으나 artifact 자체의 검증 실패가 아니었다. VPS 배포·이미지 게시·운영 DB 자동 배포는 하지 않았다.

## 완료된 작업 — V1 납기·진행률 기준선 (2026-10-12)

- `docs/DELIVERY_PLAN.md`에 첫 실데이터 현장 운영을 V1의 100% 완료선으로 정했다. 2026-10-12 기준 추정 40/100점, 목표일 2026-12-11, 체크포인트·검증 근거·지연 시 재산정 규칙을 기록했다. 장기 범용 플랫폼 비전과 구분하며 보안/복구 게이트를 일정으로 대체하지 않는다.

## 완료된 작업 — 예약 점검을 프롬프트 종료 점검으로 전환 (2026-10-09)

- 사용자의 요청에 따라 Codex의 `BuildFlow 보안 점검`·`BuildFlow 인프라 점검` 일일 heartbeat 2건을 삭제했다. `AGENTS.md`·`CLAUDE.md`·보안 운영 문서·백로그에 BuildFlow 관련 요청마다 마지막 단계의 읽기 전용 보안/인프라 점검과 `PASS/FAIL/PENDING/UNVERIFIED` 구분을 명시했다. 프롬프트가 없을 때는 자동 감시가 돌지 않으며 사전 배포 게이트와 실데이터 운영 제한은 유지된다.

## 현재 진행 중 — 현장 삭제 fail-closed (2026-10-08)

- 사용자가 연계 자료 보존 방식을 위임해 ADR-021에서 현장·거래처는 복원 가능한 보관을 우선하고 일반 하드 삭제를 금지하기로 했다. 무조건 `siteRepository.delete`하던 현장 DELETE는 기존 ID 409·없는 ID 404로 바꾸고, 프론트 MSW 계약과 실제 UI에서 사용하지 않는 삭제 mutation을 정리했다. 관리자 검증 스크립트는 더 이상 임시 현장을 만들거나 지우지 않고 로그인→인증 목록 조회→로그아웃 후 같은 토큰 401을 점검하도록 변경했다. PR #89를 병합해 공개 테스트 VPS의 site-service에 반영했지만, 인증된 실제 DELETE 409와 보관/복원은 아직 PENDING이다.
- 독립 아키텍처 검토에서 삭제 차단은 타당하지만 네 업무 서비스의 임의 `siteId` 생성과 보관 경합이 남는다고 확인했다. 단순 Feign 조회→저장만으로 경합을 막을 수 없고, DB 마이그레이션·복원 및 서비스 간 쓰기 방벽을 마련한 뒤 보관 UI를 노출해야 한다.
- 전체 `./gradlew test`와 `:site-service:test`에서 기존/없는 ID의 서비스 및 HTTP 409/404 회귀 PASS, 프론트 lint·40파일 133테스트·build PASS, 관리자 스모크 mock 회귀 PASS. 독립 보안 검토가 관리자 스모크의 인증정보 리다이렉트 위험과 mock 누락을 지적하여 BaseUrl을 HTTPS/loopback HTTP로 제한하고 모든 요청의 자동 리다이렉트 차단 및 인자 전달 검증을 추가했다. 현재 검증은 로컬이며 공개 VPS의 409 응답은 아직 미검증이다. 전체 Gradle 실행에는 기존 Gradle 9 비호환 deprecated feature 경고가 남는다.
- [PR #89](https://github.com/hhm0215/build-flow/pull/89) 단일 커밋·10개 CI 및 병합 `main` SHA `9435ae98e037218fc145a980b24779dc9ae18bae`의 5개 CI PASS. 인프라 독립 점검 후 VPS 이전 site-service 실행 이미지와 `latest` 일치 확인, `pre-pr89` 태그 보존, clean checkout/4파일 Compose 검사 후 site-service만 빌드·재생성했다. 새 이미지로 running·restart 0·OOM false, 전체 16개 Up, Gateway·8081~8087/frontend 200, 내부/외부 무인증 현장 API 401, 외부 TLS 검증 0·HTTP 308 및 공개 포트 22/80/443을 확인했다. 상세 증거는 `docs/SECURITY_OPERATIONS.md`에 기록한다.

## 현재 진행 중 — 파싱 입력·로그 안전성 (2026-10-08)

- 공내역서 업로드 UI의 `.xls` 허용 표기가 실제 백엔드 `.xlsx` 전용 정책과 달라 일치시켰다. 파싱 시작/실패와 Ollama 오류에서 원본 파일명, 예외 상세, 모델 응답 원문을 서버 로그에 남기지 않도록 수정했다. 손상된 워크북의 POI 런타임 예외도 안전한 업무 오류로 변환한다.
- 독립 `security-reviewer` 재검토에서 변경 코드의 직접 민감정보 로그 차단과 형식·크기 일치는 PASS, 전 서비스 로그/운영 컨테이너·실제 AI 파싱은 PENDING/UNVERIFIED로 구분했다. `:estimate-service:test`, 프론트 lint·40파일 133테스트·build는 로컬 PASS(기존 대형 번들·테스트 환경 경고). [PR #88](https://github.com/hhm0215/build-flow/pull/88) 단일 커밋·10개 CI와 병합 `main` SHA `403014a`의 CI 5개 PASS 후 `develop`을 동기화했다. 독립 인프라 조건부 GO에 따라 VPS 기존 estimate/frontend 실행 이미지를 `pre-pr88`로 각각 보존하고 새 SHA clean checkout·4파일 Compose/노출 검증 뒤 두 이미지만 순차 빌드·재생성했다. 전체 16개 Up, 두 새 컨테이너 restart 0/OOM false, Gateway·8081~8087/frontend 200, 외부 TLS 검증 0·HTTP 308·무인증 현장/견적 401, 로그인된 UI의 `.xlsx` 안내를 확인했다. 상세 게이트는 `docs/SECURITY_OPERATIONS.md`. 실제 모델 파싱과 실데이터 운영 게이트는 PENDING이다.

## 현재 진행 중 — 공개 파일럿 업무 QA·AI 가용성 (2026-10-07)

- 2026-10-07 후속 실측: 새 `[QA]` 합성 현장(ID 4)에서 견적 초안 2,000→3,000원 수정·확정, 매입 600→800원 수정, 매출 세금계산서 1,100→1,320원 수정·전체 입금 확인, 보증보험 1,000→1,200원 수정, 현장 상태·메모 수정/재접속을 확인했다. 확정 견적만 매출에 반영되고 현장 손익 3,000/800/2,200원·미수금 0원이 대시보드와 상세에 일치했다. 알림 이벤트 수신도 확인했으나 내부 이벤트 코드가 배지로 노출돼 사용자용 분류로 수정했다. 견적 업로드 버튼의 실제 동작이 AI 파싱임을 명확히 표시했다. 프론트 lint·39파일 131테스트·build PASS(대형 번들 경고는 기존 P2). 삭제·PDF/OCR·모델 답변은 미실측이며 실제 USB 자료는 업로드하지 않았다. 자세한 범위와 업무 규칙 질문은 `docs/PILOT_QA.md`에 기록했다.
- 2026-10-08 관리자 로그인 후 공개 사이트 탭을 새로고침하여 견적 버튼 `공내역서 AI 파싱` 및 알림 배지 `견적/매입/세금계산서/입금/보증`을 실제 UI에서 읽기 전용으로 재확인했다. 새로고침 전 오래 열린 SPA 탭에는 이전 문구가 남아 있었으나 새 번들 적용 후 정상이다. 업무 레코드는 변경하지 않았다.
- [PR #86](https://github.com/hhm0215/build-flow/pull/86) 단일 커밋 `dfc8196`은 PR 10개·병합 `main` 5개 CI를 모두 통과하고 `9eb2bd0`으로 병합, `develop`도 동기화했다. 독립 인프라 사전 검토에서 이전 VPS 앱 SHA clean, HTTPS·포트·health 정상과 프론트만 변경됨을 확인했다. 권한 있는 Web Console에서 기존 실행 프론트 이미지 ID와 `latest` 일치 확인 후 `pre-pr86` 태그로 보존, VPS를 `9eb2bd0`에 고정하고 4파일 Compose·공개 포트 검증 뒤 프론트만 빌드·재생성했다. 새 프론트는 restart 0/OOM false, 16개 컨테이너 Up, 외부 HTTPS 200/TLS 검증 0·HTTP 308·무인증 API 401, 비loopback 22/80/443만 확인했다. 공개 HTML의 새 JS 번들에 변경 문구가 포함된 것도 확인했다. 관리자 로그인 후 새 UI 육안 재확인은 PENDING이며 실데이터 운영 게이트는 그대로 미완료다.
- 사용자의 공개 사이트 CRUD·채팅 오류 보고를 `docs/PILOT_QA.md` 동선별 표와 BACKLOG P0로 등록했다. 기존 단위 테스트를 VPS 전체 CRUD/PDF 완료로 해석하지 않는다. 정확한 CRUD 실패 화면·작업·오류는 사용자 재현 정보 대기 중이며 기존 테스트 기록은 수정/삭제하지 않았다.
- VPS의 Ollama 모델 미기동은 의도된 배포 구성이다. chat-service에 JWT 보호 `/api/v1/chat/availability`와 5초 탐침 캐시, 모델 부재 시 세션/질문 저장 전 거절을 추가했다. 프론트 채팅 패널은 모델 상태를 표시하고 미준비 시 전송을 막으며, 서버 스트림 오류는 내부 예외 대신 안전한 원인 메시지를 보여준다. AI 답변 모델 자체는 아직 가동하지 않는다.
- 로컬 `:chat-service:test`, 프론트 lint·122개 테스트·build 통과. `security-reviewer`는 Critical/High 없음, `infrastructure-reviewer`는 구 실행 이미지 보존·두 이미지 순차 배포를 권고했다. [PR #82](https://github.com/hhm0215/build-flow/pull/82)는 10개 CI와 병합 `main` CI 성공 후 SHA `df23c6d6c99fbfd27a8b73a30e319e3d25fec998`로 병합했고 `develop`도 동기화했다.
- 공개 테스트 VPS를 clean `main` SHA에 고정하고 실제 실행 chat/frontend 이미지를 `pre-pr82`로 보존한 뒤 두 이미지만 순차 빌드·재생성했다. 외부 HTTPS 200·TLS 신뢰, 새 API/현장 API 무인증 401, 전체 서비스 health 200, 로그인된 채팅 패널의 모델 미준비 안내·입력 차단, 포트 22/80/443 외부 노출 제한, 새 컨테이너 restart 0/OOM false를 확인했다. 외부 백업·격리 복원·DB 마이그레이션/최소 권한·전체 CRUD/PDF는 여전히 PENDING이며 실데이터 입력은 금지한다. 기존 사용자의 `EstimateService.java` 로컬 수정은 보존하며 이번 PR·배포에 포함하지 않았다.
- 배포 증거를 [PR #83](https://github.com/hhm0215/build-flow/pull/83) 문서 전용으로 기록했다. 10개 CI와 병합 `main` CI 성공 후 `main`/`develop` 병합 SHA `2243254b75e145d597c08f2833c19ca8a5569d1b`로 동기화했다. VPS 애플리케이션은 코드 SHA `df23c6d` 그대로이며 두 SHA의 차이는 이 문서 변경뿐이다.
- 다음 CRUD 공백으로 현장 상세의 거래처 수정 UI·기존 PUT 연동·연결 현장 캐시 갱신을 추가했다. 프론트 lint·38파일 129테스트·build 통과, 독립 보안·인프라 리뷰의 공유 거래처 영향 안내를 반영했다. [PR #84](https://github.com/hhm0215/build-flow/pull/84)의 10개 CI와 병합 `main` CI 성공 후 SHA `9b7ea8828ea722ab2ffcee02304d89020af024f9`를 VPS clean checkout에 고정하고 기존 실행 이미지 `pre-pr84` 태그 보존 뒤 frontend만 빌드·재기동했다. 외부 TLS/로그인 200·무인증 거래처 401·Gateway와 8081~8087 health 200·frontend restart 0/OOM false를 확인했다. 이후 공개 사이트에서 `[QA]` 합성 거래처를 만들고 새 현장(ID 4)에 연결하여 거래처명 수정 저장·새로고침 재조회를 실측 PASS했다. 기존 업무 레코드는 변경하지 않았다. 현장/거래처 삭제는 종속 문서 보존 규칙을 정하기 전 UI를 추가하지 않는다.

## 완료된 작업 — 인증 API 비지원 메서드 405 (2026-10-04)

- 공개 파일럿에서 관찰된 `GET /api/v1/auth/login` 500의 원인은 auth-service의 catch-all 예외 처리였다. `HttpRequestMethodNotSupportedException`을 405와 `Allow: POST` 및 기존 응답 형식으로 처리하고, 계정 정보·스택트레이스 대신 메서드명만 경고 로그에 남긴다.
- standalone MVC 회귀에서 405/Allow/서비스 미호출을 검증했다. 코드 수정은 PR/CI/보안 리뷰 후 병합하며, VPS에 아직 배포하지 않았으므로 공개 경로 재실측은 PENDING이다.

## 현재 진행 중 — SQL+업로드 파일 복구 게이트 (2026-10-04)

- 기존 SQL-only v1 백업/격리 복원의 성공 메시지에 업로드 파일·Kafka 미포함을 명시했다. 통합 v2 패키지는 실제 복원 DB의 `defect_warranties.file_path`와 파일을 대조하기 전까지 검증·복원을 거부한다.
- 업로드 파일만의 오프라인 무결성 진단과 합성 실패 회귀를 준비했다. 이 진단은 manifest 내부의 참조만 검사하며 SQL 참조는 검사하지 않는다. 보안 역할 검토에서 처음 발견한 잘못된 v2 전체 성공 판정을 fail-closed로 수정했다.
- 로컬 Docker Engine에 접속하지 못해 실제 volume snapshot/통합 복원은 아직 실행하지 않았다. 외부 암호화 사본, OCR `PENDING`, Kafka 미소비 이벤트의 복구/재조정도 실데이터 게이트 `PENDING`이다. USB 원본과 VPS는 변경하지 않았다.

## 현재 진행 중 — USB 견적 원본 목록화 (2026-10-04)

- USB 원본을 변경하거나 VPS에 전송하지 않는 로컬 읽기 전용 `견적서/2026` `.xlsx` 목록화 도구를 작성했다. PowerShell 5.1/7 합성 회귀에서 SHA 동일성, 한글 경로, 숨김 파일, 파일 수 제한, junction 거부, 출력 ACL, 기존 배치 비덮어쓰기를 확인했다. 보안 역할의 독립 재검토에서 지정 폴더 파일럿의 추가 차단 결함은 없었다.
- 실제 지정 폴더는 일반 목록 108개·숨김 포함 169개다. 두 독립 목록화 배치의 상대 경로·크기·수정 시각·SHA-256이 모두 일치했고 오류 0건, 로컬 출력 ACL 상속 차단·Git 제외를 확인했다. 숨김 61개는 관계/업무 가져오기에서 보류한다. 파일명·업체명·해시는 Git/채팅에 기록하지 않았다.
- DB-only 백업의 오프라인 검증은 통과했으나 업로드 파일을 묶은 외부 백업·격리 복원은 아직 없다. 따라서 본 목록을 실데이터 운영 게이트 통과, VPS 사본 보관 또는 손익 확정으로 간주하지 않는다. 후속 구현 순서는 DB+파일 통합 백업/복원과 마이그레이션, 불변 원본 저장, 검토/정정 이력이다.

## 최신 운영 상태 — 2026-10-04 05:55 UTC

- PR #75의 CI 5개 성공·독립 보안 검토 후 `main` merge SHA `e6f3f477928c66ed7088a6fb85446dcd70dc692d`를 VPS clean detached checkout에 적용했다. 실행 환경은 16개 컨테이너의 **공개 HTTPS 테스트 데이터 파일럿**이다. 후속 문서 PR로 `main` SHA가 진전되면 서버 SHA 차이는 문서 전용인지 재대조한다.
- 첫 공개에서 잘못된 Host의 빈 200/임의 호스트 리다이렉트를 발견해 볼륨 보존 private 롤백을 수행했다. 수정 재배포 뒤 공인 신뢰 HTTPS 200, 정상 HTTP 308, 잘못된 HTTP·HTTPS Host 421, 무인증 업무 API 401을 외부망에서 확인했다. 사용자 직접 로그인·대시보드 조회와 재배포 후 세션 새로고침도 성공했다.
- 서버 비loopback 리스닝은 SSH 22·웹 80/443뿐이고, 내부 서비스 외부 포트는 차단됐다. Gateway·8081~8087 health 모두 200, 16개 컨테이너 restart 0/OOM false, 디스크 14%·inode 2%, RAM 가용 약 3.4 GiB. SSH 비밀번호/kbd-interactive는 차단했으며 root 키·22는 복구/터널 때문에 유지한다.
- 남은 게이트: 공개 경로의 로그아웃 전 **동일 토큰** 재사용 401, 전체 CRUD/PDF, 외부 DB+업로드 파일 백업·격리 복원, 서비스별 버전 마이그레이션/최소 권한 DB 계정. 이 전에는 업무 원본을 VPS에 입력하지 않는다. 비지원 GET 로그인 500은 별도 백로그다. 과거 날짜의 아래 상태 기록은 당시 스냅샷이며 최신 상태를 대체하지 않는다.

## 현재 진행 중 — auth Flyway 격리 파일럿 (2026-10-03)

- 사용자의 추가 수동 실행 요청을 멈추고 P1 DB 마이그레이션의 독립 진행 가능 부분을 시작했다. 실제 2026-09-29 MySQL no-data dump의 `admin_accounts` DDL로 V1을 작성하고, 기본 Flyway 비활성화·전용 `auth-flyway` 프로파일·MySQL 8 CI 통합 검증을 준비했다. 기존 로컬·VPS DB, 관리자 데이터, 프로파일은 변경하지 않았다.
- auth-service 단위 테스트와 Flyway core/MySQL 모듈 10.10.0 의존성 확인 통과. 빈 DB CI 결과와 기존 DB 명시적 baseline은 별도 게이트다. Phase B 복원 관리자 로그인은 여전히 PENDING이며 새 파일럿으로 대체하지 않는다.

## 현재 진행 중 — CI와 SSH 접근 분리 (2026-10-03)

- PR #72의 8개 CI를 확인해 `main`·`develop`을 merge SHA `7f1b780`으로 동기화했다. API 명세 48개 실제 라우트 정렬과 알림 응답 계약 수정을 포함하지만 VPS는 아직 이전 SHA `5a372f2`이므로 해당 수정이 배포됐다고 보지 않는다.
- 현재 CI는 테스트·빌드만 실행하며 VPS 배포 job은 없다. ADR-020과 S08에 터널·일일 점검의 SSH 의존성, 온디맨드 22 차단의 선행조건, 공개 저장소의 운영 VPS self-hosted runner 위험을 기록했다. `main` 병합 후 정확한 SHA도 CI에서 재검증하고 토큰을 읽기 전용으로 제한하는 변경을 준비했다. SSH·방화벽·VPS 배포는 변경하지 않았다.
- 로컬 Docker의 격리 임시 volume 복원에서 7개 스키마·manifest/행 수/digest/`CHECK TABLE`·auth `ddl-auto=validate`·원본 DB 불변을 재확인했다. 관리자 비밀번호를 직접 입력하는 Phase B 로그인·로그아웃 검증은 사용자 실행 결과를 기다린다.

## 현재 진행 중 — VPS 비공개 인증 실측 (2026-10-03)

- 고정 host key·비root SSH로 서버 clean checkout `5a372f2`, `.env` `root:root 0600`, 비loopback SSH 22만 리스닝, 프론트 200, 무인증 현장 API 401, Gateway·8081~8087 health `UP`을 재확인했다. 당시 `main` `0c18b7e`와 차이는 문서 변경뿐이었고 서버에 공개 프록시는 없었다. 이후 코드 변경이 병합됐으므로 현재 SHA 차이는 위 기록을 따른다. 커널 `6.8.0-146` 업데이트와 재부팅은 여전히 대기 중이다.
- 사용자 직접 로그인한 SSH 터널 웹에서 대시보드·현장·견적·매입·세금계산서·보증보험·알림의 목록 화면을 확인했다. UI 로그아웃은 로그인 화면으로 이동했고 보호 대시보드 재진입을 막았다. 터널 API는 무인증 401, 공개 가입 403을 반환했다.
- `scripts/verify-admin.ps1`에 로그아웃 후 **동일 access token**의 보호 API 401 확인을 추가했다. 사용자 직접 대화형 실행에서 관리자 로그인·임시 현장 생성/조회/삭제·이전 토큰 401이 모두 통과했다. 모의 성공/실패 PowerShell 테스트와 인증·Gateway Gradle 테스트, 구문 검사가 통과했다. `security-reviewer` 독립 검토는 차단 결함 없음. S05는 private PASS, public 재확인은 대기 중이다.
- PR #70 문서 후속 작업은 8개 CI 통과 후 `main` merge SHA `0c18b7e`로 병합했고 `develop`도 fast-forward했다. 80/443 공개, SSH 정책 변경, 커널 패치·재부팅, 전체 업무 CRUD/PDF 및 DB+파일 외부 백업·복원은 아직 수행하지 않았다.

## 현재 진행 중 — 공개 전 보안·인프라 하네스 (2026-10-02)

- 공개 전 독립 보안·인프라 리뷰에서 UI 로그아웃이 서버 토큰을 폐기하지 않는 문제와 Compose 포트 검증의 host-network/권한 우회 가능성을 확인했다. `docs/SECURITY_OPERATIONS.md`에 `PASS/FAIL/PENDING/UNVERIFIED` 근거와 공개/실데이터 게이트를 분리하고, `AGENTS.md`·`CLAUDE.md`·`.claude/agents/`에 두 역할을 연결했다.
- 프론트 로그아웃은 서버 성공 확인 후에만 로컬 상태를 삭제하도록 수정했고 실패 시 토큰을 유지해 재시도한다. Compose 검증기에 host networking·privileged·Docker socket 마운트 차단을 추가했다. 로컬 lint, 프론트 34파일 118테스트/빌드, Python 11테스트, 4파일 Compose 검증 통과. 테스트·빌드는 Windows 샌드박스 상위 경로 접근 제약으로 권한 확장 재실행해 성공했다.
- 당시 Codex 앱의 일일 보안/인프라 읽기 전용 heartbeat 두 건을 등록했다(현지 09:00/09:15 의도). 이 두 예약은 2026-10-09 사용자 요청으로 삭제하고 프롬프트 종료 점검으로 바꿨다. 메일/Discord 수신 채널은 아직 연결되지 않았다.
- **80/443 공개는 여전히 미기동.** 이후 2026-10-03 비공개 경로의 로그아웃 전 토큰 재사용 401을 실측했다. 공인 TLS/포트, SSH root/password, 커널 업데이트·재부팅과 실데이터 운영 게이트는 별도 미해결 항목이다.
- [PR #69](https://github.com/hhm0215/build-flow/pull/69)은 8개 CI와 local/origin/PR head `0264eb8` 대조 후 merge commit `5a372f2`로 병합했고 `develop`도 fast-forward했다. VPS 서버는 clean checkout을 `5a372f2`에 고정하고 직전 **빌드된** frontend image(`buildflow-frontend:latest`)에 `pre-pr69` 태그를 남긴 뒤 frontend만 재빌드·재기동했다. 앞서 실행 중이던 더 오래된 image ID `542aedda26da`는 저장소에서 이미 제거되어 직접 태그할 수 없었으므로, 이 태그를 실제 직전 실행 이미지의 완전한 롤백 증거로 보지 않는다. private 15개 실행, frontend 200, 무인증 sites 401, 비loopback SSH 22만 확인했다. 공개 Caddy는 아직 기동하지 않았다.
- SSH 정책 변경은 원격 잠금 위험으로 자동 안전 검토가 중단했다. 서버 설정 파일은 생성되지 않았고 정책도 그대로다. Web Console root 경로와 비root 키 재접속은 확인했으며, 사용자에게 설정 범위·복구 절차를 명시해 승인을 요청했다. 커널 패치/재부팅도 아직 수행하지 않았다.

## 현재 진행 중 — VPS 공개 HTTPS 테스트 파일럿 (2026-10-01)

- 사용자가 Tailscale 대신 외부 브라우저의 공개 HTTPS를 선택했고, 자체 도메인 없이 VPS 기본 호스트명으로 공인 인증서 발급 가능성을 실측하기로 했다. ADR-019에 따라 **테스트 데이터만** 접속하며 실데이터 운영 게이트와 CI/CD 자동 배포는 아직 열지 않는다.
- 80/443 Caddy 프록시 override, Gateway HTTPS CORS, 프론트 로그인 API IP별 제한, Compose 공개 포트 검증기·CI 구문 검사와 운영/롤백 런북을 준비했다. 실제 VPS는 현재 기존 15개 컨테이너와 SSH 22만 공개된 상태다. Web Console 새 세션으로 root 접근을 확인했다.
- VPS 테스트 현장 1건 생성·수정에서 대시보드 수치가 SPA 이동 직후 갱신되지 않는 캐시 문제를 발견해 현장 변이 후 대시보드 캐시 무효화와 4개 회귀 테스트를 추가했다. 테스트 현장 삭제와 HTTPS 실측은 아직 남았다.
- 프론트 lint, 33파일 112테스트, 프로덕션 빌드, Python 검증기 5테스트, 4파일 Compose 병합·공개 포트 검증을 통과했다. Docker Engine이 꺼진 로컬에서는 Caddy/Nginx 이미지 구문 검사를 실행하지 못해 CI에 연결했다. 보안·배포 독립 리뷰에서 stale server checkout 위험을 발견해 `origin/main` 고정과 SHA 대조를 런북에 추가했다.
- [PR #68](https://github.com/hhm0215/build-flow/pull/68)은 공개 HTTPS 설정·검증·런북 및 대시보드 캐시 수정을 포함했고, push/PR 8개 CI 검사와 PR/원격 두 커밋 SHA 대조 후 merge commit `49f7274`로 병합했다. `develop`도 같은 커밋으로 fast-forward했다. VPS 공개 적용은 사용자 확인과 공인 인증서 실측 전이라 아직 수행하지 않았다.
- 2026-10-02 서버의 단일 `develop` clone은 일반 fetch 후 `origin/main`이 없어 명시적 refspec으로 `main`을 가져왔다. 작업 트리 청결·서버 `.env` `root:root 0600`·릴리스 `49f7274` SHA 일치 확인 후 detached checkout했다. 서버 Compose의 공개 포트/CORS 검증, 프론트 이미지 단일 빌드, 기존 15개 컨테이너 실행·Gateway health `UP`을 확인했다. **80/443은 아직 미기동**이며 공개 확인 답변을 기다린다.

## 현재 진행 중 — 실데이터용 DB 마이그레이션 기반 Phase B (2026-09-30)

- Phase A와 Phase B의 격리 실제 복원·무결성·auth `ddl-auto=validate` 기동·전후 DB 불변 검증을 완료했다.
- 2026-10-03 Docker Desktop 재기동 후 검증된 로컬 백업을 다시 임시 프로젝트·볼륨에 복원해 정확한 행 수·digest·`CHECK TABLE`·인증 서비스 기동·전후 불변을 재확인했다. 검증용 프로젝트와 볼륨만 제거했고 기존 앱 볼륨은 건드리지 않았다.
- Phase B는 관리자 비밀번호를 저장하지 않는 대화형 로그인·로그아웃 1건만 남았다. 통과 후 auth-service Flyway 파일럿으로 진행하며 실제 DDL 확인 전에는 V1을 추정 작성하지 않는다.

## 현재 진행 중 — VPS 비공개 파일럿 (2026-10-01)

- 사용자가 기존 VPS에 보존할 데이터·서비스가 없음을 확인했고, Hostinger 주간 백업 2026-09-27/20 두 건을 확인했다. 복원은 옛 Docker·Traefik 템플릿과 SSH 상태 전체로 돌아가는 임시 안전망이며 자동 순환된다.
- Ubuntu Plain OS용 비공개 SSH 터널 배포 override·런북·서버 전용 비밀값/관리자 초기화 도구를 준비했다. Compose 15개 서비스 정적 검증(외부 공개 포트 0), 독립 보안 리뷰, 전체 Gradle 41 tasks, 프론트 lint·108 tests·build를 통과했다.
- Hostinger에서 두 주간 백업을 다시 확인하고 사용자가 최종 삭제 경고 및 새 root 비밀번호 단계를 직접 완료해 Plain OS Ubuntu 24.04 LTS로 전환했다. Web Console은 Ubuntu 24.04.5 LTS와 새 ED25519 host key 지문을 확인했다. 기존 Docker·Traefik/OpenClaw 템플릿은 현재 OS가 아니다.
- `buildflow-deploy` 일반 계정에 기존 PC 공개키를 등록하고 서버·PC 지문, 소유권·권한, 고정 host key를 사용한 별도 SSH 키 로그인을 검증했다. sudo·Docker 그룹 권한은 주지 않았다. Docker 공식 apt 저장소의 Engine 29.8.2/Compose 5.5.1을 설치하고 공개 `develop` 코드를 root 소유 경로에 clone했다. 서버 전용 DB/JWT 비밀값을 `root:root 0600` `.env`에 생성하고 VPS Compose 설정에서 15개 published port 전부 loopback임을 검증했다. Compose의 `COMPOSE_PARALLEL_LIMIT=1`만으로는 이미지 빌드가 직렬화되지 않아 첫 병렬 빌드 작업만 중단하고, 서비스별 단일 빌드로 11개 앱 이미지를 성공시켰다. MySQL·Redis·Kafka 포함 15개 컨테이너가 실행되고 8081~8087/Gateway health `UP`, 프론트 200, 비인증 현장 API 401, 재시작/OOM 0, 비loopback published port 0을 확인했다. Gateway 초기 healthy까지 약 144초 소요. 사용자가 Web Console에서 대화형 관리자 계정을 직접 생성했고 성공 메시지를 확인했다. PC의 SSH 터널 URL에서 웹 로그인 후 대시보드·빈 현장 목록 표시를 확인했다. CRUD/PDF·재부팅 및 DB+파일 복구 검증은 남았다. 로컬 Docker Desktop Engine은 꺼져 있다. AI 모델/공개 도메인/업무 데이터 입력은 후속 게이트다. 공개 절차는 `docs/VPS_PRIVATE_PILOT.md`, 실제 식별자는 Git 제외 로컬 기록을 따른다.
- 사용자와 ADR-018로 로컬 개발(`develop`)·GitHub CI·단일 VPS 운영(`main` 릴리스) 분리를 확정했다. CI/CD 배포 자동화는 DB/파일 복원과 마이그레이션 게이트 뒤에 구현하며, 같은 VPS에 개발용 전체 스택을 상시 이중 기동하지 않는다.
- [PR #66](https://github.com/hhm0215/build-flow/pull/66)은 VPS 기동 실측 문서와 순차 빌드 스크립트를 포함했고, CI 6개 성공 및 PR/원격 3개 커밋 SHA 일치 확인 후 merge commit `0b5c931`으로 병합했다. `develop`도 같은 커밋으로 fast-forward했다. [PR #65](https://github.com/hhm0215/build-flow/pull/65)는 앞선 OS/SSH 기록을 병합했다.
- [PR #67](https://github.com/hhm0215/build-flow/pull/67)은 ADR-018 운영 경계와 VPS 로그인 확인 기록을 포함했다. CI 6개 통과·PR/원격 커밋 3개 SHA 일치 후 merge commit `c8306f5`로 병합했고 `develop`도 fast-forward했다. VPS에는 이 문서 전용 커밋을 재배포하지 않았다.

---

## 완료된 작업

### ✅ API 명세·알림 프론트 계약 동기화 (2026-10-03)

- Controller/DTO, Gateway 명시 라우트, 프론트 호출을 대조해 `docs/API_SPEC.md`의 구현 엔드포인트·요청/응답·인증을 다시 작성했다. 서버 페이징/파일 다운로드/채팅 세션 REST처럼 존재하지 않는 경로는 미구현 계획으로 분리했다.
- 서버 알림 JSON의 `eventType`·`read`와 미읽음 수 `data.count`를 프론트가 `type`·숫자로 정규화하도록 수정하고 MSW를 실제 서버 계약에 맞췄다. 백엔드 Jackson 직렬화 및 프론트 API 회귀 테스트를 추가했다. 프론트 lint·35파일 120테스트·빌드와 notification-service 직렬화 테스트를 통과했다. 번들 크기 경고는 기존 P2 과제다.

### ✅ VPS 비공개 파일럿 코드·런북 준비 (실제 배포는 진행 중, 2026-10-01)
- `docker-compose.vps.yml`에 SSH 터널용 loopback 공개 정책을 유지하며 재시작·메모리·JVM heap·로그 회전과 Linux AI 내부 주소를 추가했다. 서버 전용 랜덤 `.env` 생성, 일회성 비웹 관리자 초기화, Hostinger OS/SSH/복구 런북을 준비했다.
- 프론트 프록시의 업로드 한도·Host 포트 전달과 백엔드 multipart 여유를 맞추고 Gateway 터널 origin을 허용했다. Compose 15개 서비스 병합에서 공개 포트 0, 자원/재시작 누락 0을 확인했다. 독립 보안 리뷰와 전체 Gradle 41 tasks, 프론트 lint·108 tests·build를 통과했다. 컨테이너 실기동은 Docker Engine이 꺼져 있어 아직 미검증이다.
- [PR #64](https://github.com/hhm0215/build-flow/pull/64)는 CI 6개 성공과 로컬·원격·PR head 및 커밋 3개 SHA 일치 후 merge commit `ced4fca`로 병합했다. VPS OS/서비스는 변경하지 않았다.

### ✅ DB 마이그레이션 기반 Phase B — 격리 복원 핵심 검증 (로그인 제외, 2026-09-30)
- 기존 Compose의 고정 `container_name`·network name을 재사용하지 않는 전용 MySQL/Redis/auth Compose와 무작위 project·nonce 기반 복원 도구를 추가했다. 임시 MySQL은 호스트 포트를 열지 않으며 container·volume label과 원본 불일치를 확인한 뒤에만 복원·자동 정리를 허용한다.
- 기준 백업 `20260929T125754Z`를 실제 복원해 7개 스키마·19개 테이블·정확한 행 수·Flyway history 유무·관리자 비노출 digest·모든 `CHECK TABLE ... status OK`를 manifest와 대조했다.
- 복원 auth-service는 Config/Eureka를 끄고 SQL init 금지·Hibernate `ddl-auto=validate`로 기동해 health `UP`을 확인했다. 기동 후 동일 무결성 검사를 다시 수행해 DB 불변을 확인한다.
- 임시 project의 container·volume이 모두 제거되고 운영 환경은 15개 컨테이너 정상, 관리자 1행·견적/현장/매입/세금 0행 그대로임을 확인했다. 실제 관리자 로그인·로그아웃은 대화형 `-ValidateLogin` 실행만 남았다.
- Windows CI의 PowerShell 검사를 `scripts/` 전체 재귀로 확장하고 Docker 없는 백업 도구 회귀를 연결했다. Windows PowerShell 5.1의 빈 JSON 배열·배열 파이프라인 차이도 회귀에서 발견해 수정했다. 로컬 전체 Gradle 41 tasks, 프론트 lint·32파일 108테스트·프로덕션 빌드, 전체 PowerShell parser와 실제 격리 복원을 통과했다. 되돌릴 수 있는 UI 시현과 확정/입금/OCR 샌드박스 경계를 `docs/DEMO_GUIDE.md`에 기록했다. PR #63은 CI 6개 성공과 head SHA 일치를 확인한 뒤 main에 병합했다.

### ✅ Docker Desktop 런타임 복구 및 새 로컬 환경 기준선 (2026-09-29)
- Docker Desktop 4.91의 `sailor-ingest.sock`/`engine.sock` Windows 재분석 지점 오류를 DB·volume과 무관한 임시 런타임 소켓 장애로 확인했다. Docker 프로세스를 완전히 종료한 뒤 `%LOCALAPPDATA%`의 두 런타임 폴더만 삭제 없이 quarantine 이름으로 이동해 Engine 29.8.0을 복구했다.
- 공장 초기화 전 대응 절차를 `scripts/repair-docker-runtime.ps1`과 Windows 설정 문서에 고정했다. 스크립트는 Docker 실행 중 중단하고, 고정된 두 경로만 같은 상위 폴더로 이동하며 이미지·컨테이너·volume·WSL 데이터를 건드리지 않는다.
- 기존 DB를 먼저 백업한 뒤 BuildFlow Compose의 네 volume만 제거해 새 환경을 구축했으며, 다른 Compose 프로젝트의 컨테이너와 volume은 보존했다. 기존 관리자 계정 1명만 digest가 일치하도록 복원하고 견적·현장·매입·세금·알림·채팅 업무 데이터는 0행으로 시작했다.
- 새 기준 백업 `backups/db/20260929T125754Z`를 생성·재검증했다. auth 1행 외 estimate/site/purchase/tax/notification/chat은 모두 0행이며, 백업 파일은 Git 제외 상태다.
- 전체 15개 컨테이너를 재기동해 API 8081~8087 health `UP`과 프론트 3000 HTTP 200을 확인했다. 기존 `qwen2.5:7b-instruct`에 서비스가 요구하는 `qwen2.5:7b` 별칭을 추가했고 Ollama API도 정상이다. `buildflow.ps1 check`의 Ollama 확인은 멈출 수 있는 CLI 호출 대신 3초 제한 HTTP 조회로 전환했다.

### ✅ DB 마이그레이션 기반 Phase A — 백업·오프라인 검증 도구 (완료, 2026-09-29)
- 7개 BuildFlow 스키마 고정 allowlist, 실제 Compose mysql container/working directory/image/named volume label 검증, DB writer·외부 연결 차단 확인 후 `mysqldump`를 수행하는 PowerShell 도구를 추가했다.
- dump SHA-256·byte size·스키마/테이블별 exact row count·Flyway history 유무·단일 관리자 비노출 digest와 원본 volume 신원을 manifest로 기록한다. 백업 전후 inventory/digest가 달라지면 승인하지 않는다.
- stderr/stdout을 분리하고 정상 명령의 stderr도 실패 처리하며, `.partial-*` + `INCOMPLETE`에서 시작해 오프라인 검증 직전만 최종 디렉터리로 승격한다.
- 오프라인 검증은 7개 DB·테이블 정의·관리자 INSERT·mysqldump footer·manifest 교차 일치와 변조를 검사한다. 민감 평문 백업 보관 규칙과 Flyway 단계별 전환 가드레일을 `docs/DATABASE_OPERATIONS.md`에 기록했다.
- PowerShell 구문, 정상 fixture, dump 변조 거부, Windows 공백/따옴표/끝 역슬래시/빈 인자 전달 테스트를 통과했다. Docker 복구 후 기존 실제 DB `20260929T123815Z`와 새 관리자 전용 기준 DB `20260929T125754Z`의 실제 dump·오프라인 검증까지 완료했다. 격리 복원은 Phase B다. 계획: `.claude/plans/2026-09-24-db-migration-foundation.md`.
- [PR #61](https://github.com/hhm0215/build-flow/pull/61) CI 6개 성공과 로컬·원격·PR head `f8b087f` 일치를 확인한 뒤 merge commit `29319f5`로 병합했다.

### ✅ 실사용 UI 라이프사이클 — 세금계산서 금액 검증 및 수정·삭제 (2026-09-24)
- 생성·수정 DTO와 Entity가 공급가액·세액의 비음수, 정수 13자리/소수 2자리, 합계 `DECIMAL(15,2)` 범위를 반올림 없이 검증한다. 실패 시 생성 DB/outbox 및 수정 전 필드가 보존되며 HTTP 400/Jackson 계약도 고정했다.
- 입금 확인은 매출 세금계산서에만 허용한다. 매입 건 직접 호출은 409로 거부하고 DB/outbox를 유지하며, 기존 입금확정 건의 수정·삭제 409와 비관적 잠금 정책도 보존했다.
- 미입금 건 수정·삭제 모달, nullable 안전 표시·정렬, siteId 없는 수정 요청, 오류 후 입력 보존·재시도, 중복 요청·진행 중 닫기 방지와 tax prefix 캐시 무효화를 구현했다.
- MSW의 정적 outstanding 라우트 우선순위, 공급가·세액·미수금 exact cents 계산, 404/409 상태 불변을 실서버 계약과 맞췄다. 직전 매입 MSW의 큰 2자리 단가 오거절과 소수 총액 부동소수 오차도 함께 회귀 보정했다.
- 전체 Gradle 41 tasks, tax-service 26 tests, 프론트 Vitest 32파일 108개·lint·build와 독립 역할 재검토를 통과했다. Docker 컨테이너 스모크는 기존 Desktop stale socket 장애로 후속이다. 계획: `.claude/plans/2026-09-24-tax-edit-delete-ui.md`.
- [PR #60](https://github.com/hhm0215/build-flow/pull/60) CI 6개 성공과 로컬·원격·PR head `8181432` 일치를 확인한 뒤 merge commit `bed27c9`로 병합했다.

### ✅ 실사용 UI 라이프사이클 — 매입 금액 검증 및 수정·삭제 (2026-09-24)
- 생성·수정 DTO와 Entity에서 수량 1 이상 정수, 단가 0 이상·정수 10자리/소수 2자리, 계산 총액 DECIMAL(15,2) 범위를 강제한다. 소수 수량 JSON은 운영 ObjectMapper도 400으로 거부하며 invalid create/update의 DB·revision·outbox 불변을 검증했다.
- siteId 없는 전용 수정 요청 타입, 기존값 사전 채움 수정 모달, 삭제 확인 모달, 서버 오류 표시·입력 보존·재시도, 중복 제출 및 진행 중 닫기 방지를 구현했다. 등록 모달도 같은 중복 방지·오류 처리로 보강했다.
- nullable 매입 응답으로 인한 SiteList/SiteDetail 날짜 정렬 크래시를 막고, MSW PUT/DELETE 성공·404·금액 400 계약과 행별 대상 선택을 테스트했다. 변경 후 매입 목록, 해당 현장 손익, 대시보드 캐시를 올바르게 stale 처리한다.
- 독립 세 역할 리뷰가 큰 정상 2자리 단가의 부동소수 오거절을 발견해 BigInt cents 계산으로 수정했다. 전체 Gradle test, purchase-service 재실행, 프론트 Vitest 29파일 89개·lint·build를 통과했다. Docker 컨테이너 스모크는 기존 Desktop stale socket 장애로 후속이다. 계획: `.claude/plans/2026-09-24-purchase-edit-delete-ui.md`.
- [PR #59](https://github.com/hhm0215/build-flow/pull/59) CI 6개 성공과 로컬·원격·PR head `9285fe2` 일치를 확인한 뒤 merge commit `91d7868`로 병합했다.

### ✅ 회계 확정 상태 변경 보호 (2026-09-24)
- CONFIRMED 견적 삭제와 입금 확인된 세금계산서 수정·삭제를 전용 409로 거부한다. 견적 삭제와 세금계산서 update/delete/confirm은 비관적 행 잠금 뒤 상태를 판정하며, 거부 시 DB와 outbox가 변하지 않는다.
- DRAFT 견적 삭제와 미입금 세금계산서 수정·삭제 회귀, MockMvc 실제 HTTP 409 JSON 계약, H2의 실제 서비스 경합 및 차단 세션을 검증했다. 견적 MSW도 확정 삭제 409와 원본 유지를 모사한다.
- 전체 Gradle test, 프론트 Vitest 73개·lint·build, 독립 역할 재검토를 통과했다. 리뷰가 발견한 handler 직접 호출과 sleep 기반 경합 테스트를 실제 ControllerAdvice 및 `BLOCKER_ID` 확인으로 보강했다.
- Docker Desktop 4.91이 stale `sailor-ingest.sock` 접근 거부로 기동하지 않아 컨테이너 스모크는 후속으로 남겼다. 임시 소켓 외 이미지·볼륨·DB는 건드리지 않았고 공장 초기화도 하지 않았다. 계획: `.claude/plans/2026-09-23-accounting-finalization-guards.md`.
- [PR #58](https://github.com/hhm0215/build-flow/pull/58) CI 6개 성공과 로컬·원격·PR head `db5250b` 일치를 확인한 뒤 merge commit `b068f19`로 병합했다.

### ✅ Kafka 손익 집계 신뢰성 Phase 3 — 매입 revision/projection (2026-09-23)
- purchase-service에 생성 1부터 수정·삭제마다 증가하는 명시적 `eventRevision`을 추가하고 등록·수정·삭제 outbox payload에 revision과 전체 현재 상태를 저장했다.
- site-service에 purchase별 최신 상태·삭제 tombstone을 보존하는 `purchase_profit_projections`를 추가했다. 낮은 revision은 stale ledger 처리, 같은 revision의 동일 상태는 no-op, 상충 상태는 DLT, 높은 revision은 gap을 허용해 이전 기여분과의 delta만 손익에 반영한다. ledger·projection·손익은 현장 행 잠금 아래 한 트랜잭션으로 commit/rollback한다.
- 6개 생명주기 순열, update/delete 선도착, stale, 동일 revision 충돌, 유형별 잘못된 revision, 다중/동시 purchase, outbox revision/rollback을 검증했다. projection을 우회하던 공개 매입 증감 API는 독립 리뷰에서 발견해 제거했다. 캐시를 끈 purchase/site 테스트와 전체 Gradle test가 성공했다.
- Docker baseline에서 source purchase 0건·consumer lag 0·DLT 0을 확인했다. 과거 스모크로 남은 SENT outbox 1건은 이력으로 보존하고, 원본 0건과 불일치한 총매입 400,000원 한 행을 조건부 reconciliation해 0원으로 복구했다. 새 이미지의 두 서비스 health UP, `event_revision` NOT NULL·projection 테이블 생성을 확인했다.
- 격리 purchaseId로 `delete r3 → update r2 → register r1`을 실제 Kafka에 발행해 revision 3 삭제 tombstone, 처리 ledger 3건, 현장 총매입 0원으로 수렴함을 확인했다. tombstone/ledger는 재생 안전성을 위해 보존하며 손익 기여는 0이다. 혼합 버전 방지 배포 순서·기존 데이터 backfill/seed 조건·삭제 DLT 대조 절차를 운영 문서에 기록했다.
- 계획: `.claude/plans/2026-09-23-kafka-purchase-revision-projection.md`.
- [PR #57](https://github.com/hhm0215/build-flow/pull/57) 로컬·원격·PR head `aa41814` 일치와 CI 6개 성공을 확인한 뒤 merge commit `36508bf`로 병합했다.

### ✅ 제품 비전 v2 — 범용 정보관리 플랫폼 방향 정립 (2026-09-23)
- 건설 현장 관리를 첫 번째 수직 도메인으로 유지하면서 원본·출처·버전·관계·확정 판단을 보존하는 범용 정보관리 플랫폼으로 단계적으로 확장하는 비전을 `docs/PRODUCT_VISION.md`와 ADR-017에 확정했다.
- 범용 정보 코어 후보·도메인 팩·근거 기반 Assistant의 경계를 정의하고, 원본 불변성·확장 스키마·감사·데이터 이동성·사람의 최종 통제를 불변 원칙으로 기록했다. README·기획·아키텍처·AGENTS·CLAUDE를 같은 방향으로 동기화했다.
- 현재 P0 순서는 변경하지 않고, P1에 2026년 `.xlsx` 견적만 대상으로 하는 문서 코어 Stage 1을 등록했다. 독립 역할 검토에서 실제 업체명/절대경로 노출, 바이트·출처 모델 혼합, 보존/삭제·사례 격리·보안/복구 기준 누락을 찾아 같은 작업에서 보완했다. 객체 저장소·벡터 DB·멀티테넌시·신규 서비스 경계는 실데이터 검증 전까지 보류했다. 계획: `.claude/plans/2026-09-23-product-vision-information-platform.md`.
- [PR #56](https://github.com/hhm0215/build-flow/pull/56)에서 공개 develop의 초기 경로 포함 커밋을 정제된 단일 SHA로 교체하고, CI 6개 성공·PR/원격 SHA 일치 후 merge commit `92a828c`로 병합했다.

### ✅ Kafka 손익 집계 신뢰성 Phase 2 — 트랜잭셔널 outbox (2026-09-21)
- 견적·매입·세금계산서·보증보험 이벤트를 업무 DB 변경과 같은 트랜잭션에 저장하고, lease/claim token·원본 JSON 재전송·broker ACK 후 `SENT`를 구현했다. 매입 수정·삭제/세금 입금 확인 잠금과 보증보험 장기 장애 중복 방지·ACK 기준 쿨다운을 적용했다.
- 전체 Gradle test, 변경 4개 서비스 재검증, 독립 리뷰 보완 및 Docker 새 이미지·health/API 200, 4개 MySQL outbox 테이블, 격리 토픽 실제 ACK/SENT 4건을 확인했다. 임시 테스트 행·토픽은 모두 제거했고 네 outbox 행 수는 0이다. MySQL 다중 dispatcher 실경합/장애 재시도는 H2·Mockito로만 검증했다.
- [PR #55](https://github.com/hhm0215/build-flow/pull/55) 최신 CI 6개 성공·4개 커밋 SHA 일치 후 merge commit `504decf` 병합. 계획: `.claude/plans/2026-09-20-kafka-reliability-outbox.md`.

### ✅ Kafka 손익 집계 신뢰성 Phase 1 — 소비자 보호 (2026-09-20)
- site-service의 고유 eventId 처리 기록과 손익 갱신을 현장 행 잠금 아래 한 트랜잭션으로 묶고, notification-service의 알림·처리 기록도 원자적으로 저장했다. 두 소비자의 예외 삼키기를 제거하고 제한 재시도·원문 DLT를 설정했다. 실제 세금 이벤트 소비자/미수금 계산 계약을 문서에 맞췄다.
- 전체 Gradle test, 서비스별 H2 중복·동시성·롤백 테스트 통과. 독립 리뷰 CRITICAL/HIGH 0건. Docker 두 서비스 health·목록 GET 200 및 처리 기록 테이블 생성 확인. MySQL 실제 동시 잠금과 Kafka offset 보존은 아직 통합 검증하지 않았다. 계획: `.claude/plans/2026-09-20-kafka-reliability-phase1.md`.
- [PR #54](https://github.com/hhm0215/build-flow/pull/54) GitHub CI 6개 성공·2개 커밋 SHA 일치 후 merge commit `637ec5c` 병합.

### ✅ 실사용 UI 라이프사이클 — 세금계산서 입금 확인 계약·오류 처리 (2026-09-20)
- 프론트 PATCH에 실제 입금일 JSON 본문을 추가하고 대상·금액·입금일 확인 모달, 중복 제출 방지, 오류 표시·재시도를 연결했다. MSW는 빈/잘못된 본문 400, 없는 ID 404, 중복 확인 409를 처리한다. 백엔드의 읽을 수 없는 요청 본문도 400 래퍼로 응답한다.
- 전체 Gradle test 및 프론트 lint·Vitest 72개·build 통과. 정적 점검에서 서버 DTO·오류·캐시 무효화·UI 경합을 확인했다. Docker 엔진 복구 후 tax-service·프론트를 재빌드·재기동하고 health/화면 200, 본문 없는 PATCH 400, 없는 ID의 유효한 PATCH 404를 실서버에서 확인했다. 영속 데이터 변경 스모크는 수행하지 않았다. 계획: `.claude/plans/2026-09-20-tax-payment-confirm-contract.md`.
- [PR #53](https://github.com/hhm0215/build-flow/pull/53) GitHub CI 6개 성공·2개 커밋 SHA 일치 후 merge commit `e293e3b` 병합.

### ✅ 실사용 UI 라이프사이클 — 보증보험 OCR 실패 수동 보정·수정 (2026-09-20)
- OCR 실패·부분 추출 항목의 빈 필드를 보정하고 기존 보험을 수정하는 목록 동선을 추가했다. PENDING 수정은 UI/서버에서 차단하고 수동 수정 후 `MANUAL` 상태로 전환한다. 날짜 역전·음수 보증금액은 서버에서도 거절한다.
- 응답의 nullable 필드와 만료 필터·현장 상세 표시, MSW PUT 계약을 정렬했다. 독립 리뷰 MEDIUM 3건 수정·재검토 완료. 전체 Gradle 테스트, 프론트 Vitest 65개·lint·build 통과. Docker 재빌드 후 프론트·notification health/목록 GET 200, Gateway 미인증 보증보험 API 401 확인. 실제 보험 파일 업로드/보정 PUT 스모크는 수행하지 않았다.
- [PR #52](https://github.com/hhm0215/build-flow/pull/52) CI 6개 성공·2개 커밋 SHA 일치 후 merge commit `af4ad46` 병합. 계획: `.claude/plans/2026-09-20-warranty-manual-correction.md`.

### ✅ 실사용 UI 라이프사이클 — 작성 중 견적 수정·삭제 (2026-09-20)
- DRAFT 견적의 항목·제목·날짜·메모 수정과 삭제 확인 동선을 추가했다. 서버 금액 저장 정밀도·항목/총액 범위를 검증하고 수정·확정·삭제를 비관적 행 잠금으로 직렬화했다.
- 독립 리뷰 P1 2건을 수정·재검토했으며 전체 Gradle 테스트, 프론트 Vitest 55개·lint·build를 통과했다. Docker 프론트 200·견적 health 200·미인증 API 401 확인; 실사용 견적 변경/삭제 스모크는 생략했다.
- [PR #51](https://github.com/hhm0215/build-flow/pull/51) CI 6개 성공·2개 커밋 SHA 일치 후 merge commit `3429a88` 병합. 계획: `.claude/plans/2026-09-19-estimate-draft-edit-delete.md`.

### ✅ 실사용 UI 라이프사이클 — 현장 수정 (2026-09-19)
- 현장 상세의 수정 버튼·사전 채움 모달에서 현장명·거래처·주소·기간·메모를 전체 교체 PUT으로 수정한다. 선택 필드 비움은 null로 전송한다.
- 저장 중 중복 요청·닫기를 막고 실패 시 입력을 유지한다. MSW PUT→GET 및 404 계약 테스트, 프론트 Vitest 42개·lint·build, 독립 코드 리뷰를 통과했다. Docker 프론트 200·미인증 API 401 확인; 실사용 DB 변경 PUT 스모크는 생략했다.
- [PR #50](https://github.com/hhm0215/build-flow/pull/50) CI 6개 성공·2개 커밋 SHA 일치 후 merge commit `3e86833` 병합. 계획: `.claude/plans/2026-09-19-site-edit-ui.md`.

### ✅ GitHub 운영 위임 규칙·PR #49 병합 (2026-09-19)
- BuildFlow의 커밋·push·PR 생성·CI·SHA 검증 후 병합을 건별 확인 없이 수행하는 범위와 멈춤 조건을 CLAUDE/자동화 가이드/ADR-016에 일치시켰다.
- [PR #49](https://github.com/hhm0215/build-flow/pull/49): 독립 코드 리뷰 지적 수정, Gradle·프론트 검증, CI 6개 성공, PR/원격 7개 커밋 SHA 일치 후 merge commit `754dcf0`으로 병합.
- 계획: `.claude/plans/2026-09-19-github-delegation.md`.

### ✅ 실사용 UI 라이프사이클 — 거래처 등록 (2026-09-19)
- 현장 생성 모달 안에서 거래처를 등록하면 새 ID가 현장 폼에 자동 선택되도록 연결했다. 업체명 필수·선택 필드 길이/이메일 검사·서버 오류 표시·재시도를 구현했다.
- 백엔드 DTO에 맞춘 POST mutation과 nullable 거래처 응답 타입, MSW POST/GET 및 신규 거래처의 현장 연결을 추가했다. 계약 검토는 역할 분리 에이전트가 읽기 전용으로 수행했다.
- 독립 코드 리뷰에서 중복 제출·거래처 모달 경합, Kafka 손익 지연, 조회 오류 시 금액 오표시를 발견해 수정했다. 현장 상세 금액은 최신 확정 견적·매입 목록으로 계산하며 조회 실패·로딩 상태를 구분한다.
- 프론트 lint·Vitest 37개·production build 통과. 프론트 Docker 재빌드 후 HTTP 200, 미인증 거래처 API 401 확인. 영속 데이터가 남는 거래처 POST 실서비스 스모크와 브라우저 수동 E2E는 수행하지 않았다.
- 계획: `.claude/plans/2026-09-19-client-create-ui.md`.

### ✅ 실사용 UI 라이프사이클 — 견적 확정 동선 (2026-09-19)
- DRAFT 견적 행에만 확정 버튼을 표시하고, 확인 모달에서 기존 API mutation을 연결했다. 중복 요청·진행 중 닫기 방지, 서버 오류 표시·재시도를 추가했다.
- 현장 허브·상세의 프론트 손익 합계에서 초안 견적 금액을 제외하도록 통일했다.
- 프론트 lint·Vitest 27개·production build 통과. 프론트 Docker 컨테이너 재빌드·재기동 후 HTTP 200 확인. 실제 Kafka 손익 이벤트 스모크는 집계 신뢰성 P0 이후로 보류했다.
- 계획: `.claude/plans/2026-09-19-estimate-confirm-ui.md`.

### ✅ 단일 관리자 loginId 인증 전환 (2026-09-19)
- 실사용 데이터가 없음을 확인하고 관리자 1개를 가족이 공유하기로 결정. 공개 signup·VIEWER 역할을 제거하고 `admin_accounts` 고정 PK 1, 로컬 대화형 관리자 초기화, `loginId/password` 로그인을 구현했다.
- 최초 관리자 비밀번호 최소 길이를 사용자 요청에 따라 9자로 조정하고 서버·스크립트·테스트·문서를 일치시켰다. 계정 1개와 60자 BCrypt 해시를 DB에서 확인했다.
- JWT `authVersion=2` 및 Gateway access/ADMIN 검증, Discovery 자동 라우트 비활성화, 프론트·MSW·실서버 개발 모드·로그인 401 표시를 동기화했다.
- Gradle 전체 테스트, 프론트 lint·Vitest 20개·build, PowerShell 구문 검사 통과. 공개 signup 403, 잘못된 로그인 401, 미인증 현장 요청 401, Discovery 자동 경로 404를 확인했다.
- 로컬 대화형 `verify-admin.ps1`의 관리자 로그인·현장 생성/조회/삭제 API 스모크 통과. 임시 현장 제거 후 DB는 관리자 1명, 현장 0개, 현장 손익 0건. 기존 BuildFlow 데이터는 없었고 다른 프로젝트 컨테이너·볼륨은 건드리지 않았다.
- 계획: `.claude/plans/2026-09-19-single-admin-login-id.md`. 기존 실데이터 스키마 마이그레이션 체계는 P1 백로그로 분리했다.

### ✅ 실사용 UI 라이프사이클 — 현장 생성 첫 단계 (2026-09-19)
- 현장 추가 버튼을 생성 폼·기존 mutation에 연결하고 선택적 거래처 조회, 날짜 변환, 오류 표시, 성공 시 상세 이동을 구현했다. MSW 거래처 목록과 생성 응답도 맞췄다.
- UI 테스트 4개를 포함한 프론트 20개 테스트, lint, build 통과. 관리자 인증 후 현장 생성/조회/삭제 API 스모크도 통과했다. 브라우저 수동 E2E는 수행하지 않았고 나머지 UI 동선은 P0 백로그에 남는다.
- 계획: `.claude/plans/2026-09-19-ui-lifecycle-first-slice.md`.

### ✅ Windows fresh clone 개발 준비 (2026-09-18)
- PowerShell helper 3종: 안전한 `.env` 생성·전체 스택 관리, 서비스별 환경 로드, 대화형 관리자 생성
- README/Windows 가이드를 Bun 1.3.11, 루트 Gradle wrapper, 포트 3000, native/Compose Ollama 실제 경로에 맞게 전면 정렬
- 모든 개발 host publish를 `127.0.0.1`로 제한하고 컨테이너 Ollama를 선택 profile로 분리
- 루트 `.dockerignore`로 백엔드 context 약 366MB → 서비스별 약 12~89kB, `.env`·VCS·로컬 산출물 전송 차단
- Gradle wrapper 공식 SHA-256 고정, CI runner Ubuntu 24.04 고정, Windows PowerShell 5.1·`gradlew.bat` job 추가
- 검증: Gradle 전체 테스트, frontend lint·Vitest 7개·build, Compose/15개 컨테이너/HTTP 200, PR CI run `35340803038` 3개 job 통과
- 자동 리뷰 2회 CRITICAL/HIGH 0, 계획: `.claude/plans/2026-09-18-windows-fresh-clone-readiness.md`

### ✅ 실데이터 파일럿 선행 런타임 안정화 (2026-09-15)
- notification-service Docker DB 환경/MySQL health 의존성 추가, 보증보험 업로드를 `buildflow_warranty_uploads` named volume으로 영속화
- site-service Docker Ollama 주소를 호스트 네이티브 인스턴스로 정렬, AI summary 실제 호출 HTTP 200
- 트레이싱 앱 8개의 Zipkin endpoint를 서비스 DNS로 정렬 — Zipkin에서 8개 서비스 span 수집 확인
- 결합 Compose가 `buildflow-net`을 직접 생성·관리하도록 수정, clean host 단일 기동 경로 정렬
- Bun packageManager/Docker/CI를 1.3.11로 고정, GitHub Actions를 `checkout@v7`·`setup-java@v6`으로 갱신, `.dockerignore`로 frontend build context 약 266.69MB → 5.63kB 축소
- 서비스별 IDE `bin/` 산출물 ignore, 풀 Docker/계약 동기화/신규 서비스 편입 규칙을 CLAUDE.md에 고정
- 검증: Gradle 전체 테스트 29개, frontend lint·Vitest 7개·build, Compose config, 16개 컨테이너 기동, 핵심 health/API HTTP 200 모두 통과
- 계획: `.claude/plans/2026-09-15-pilot-runtime-stabilization.md`

### ✅ 인프라 서비스
- **eureka-server** — 서비스 디스커버리 완료
- **config-server** — 중앙 설정 서버 완료
- **gateway-server** — API Gateway, JWT 검증, 라우팅 완료
- **docker-compose.yml** — MySQL, Redis, Kafka(KRaft), Zipkin 로컬 환경 완료

### ✅ auth-service (Port 8081)
- 단일 관리자 로그인 / 토큰 갱신 / 로그아웃 (공개 회원가입 없음)
- JWT (access 30분, refresh 7일)
- Redis 블랙리스트 (로그아웃 시 access token 무효화)
- 역할: ADMIN 1개 계정 공유

### ✅ estimate-service (Port 8082) — CRUD + AI 파싱 완료
- 견적서 CRUD (생성/조회/수정/삭제)
- 견적 항목 자동 합계 계산
- 견적 확정(CONFIRM) — 확정 후 수정/삭제 불가
- `siteId`로 현장별 견적서 필터링
- Kafka 이벤트 구조 정의 (`KafkaEvent<T>`)
- 공내역서 AI 파싱: Ollama 기반 (qwen2.5:7b) — 엑셀 업로드 → POI 파싱 → Ollama JSON 구조화
  - 기술 전환: Claude API(claude-sonnet-4-6) → Ollama(로컬 LLM, 무료)
  - `58f6fa8` Ollama API 설정 (application.yml, OllamaConfig)
  - `3ac97b4` docker-compose에 Ollama 서비스 추가
  - `9128d2e` Ollama 기반 공내역서 AI 파싱 구현

### ✅ frontend — 관리자 로그인 + 현장관리 허브
- 관리자 아이디 로그인 화면 개편
- 현장관리 허브 화면 대규모 개편 (SiteListPage)
- `4b83125` feat(frontend): 관리자 아이디 로그인 및 현장관리 허브 화면 개편

### ✅ site-service (Port 8083) — CRUD 완료
- 거래처(Client) CRUD: `POST/GET/PUT /api/v1/clients`
- 현장(Site) CRUD: `POST/GET/PUT/DELETE /api/v1/sites` + 상태변경 `PATCH /api/v1/sites/{id}/status`
- SiteStatus: IN_PROGRESS, SETTLING, WARRANTY, COMPLETED
- JPA Auditing 활성화, ddl-auto: update
- `ed70866` chore(site-service): JPA Auditing 활성화, ddl-auto update 변경, global 패키지 구성
- `a6f986f` feat(site-service): 거래처(Client) CRUD 구현
- `efc75c7` feat(site-service): 현장(Site) CRUD 구현

### ✅ site-service — 손익 계산 + Kafka 연동
- SiteProfit 엔티티: 현장별 총견적액, 총매입액, 마진, 마진율 저장
- Kafka Consumer: `estimate.parsed`, `purchase.registered` 토픽 수신 → 손익 자동 갱신
- Profit API: `GET /api/v1/sites/{id}/profit` — 마진/마진율 조회
- ProfitService: 견적/매입 금액 누적 시 마진 자동 재계산

---

### ✅ purchase-service (Port 8084) — CRUD + Kafka 발행 완료
- 매입(Purchase) CRUD: `POST/GET/PUT/DELETE /api/v1/purchases` (siteId 필터 지원)
- Purchase 엔티티: siteId, 품목명, 수량, 단가, 총액(자동계산), 공급업체, 매입일
- Kafka 발행: `purchase.registered` 토픽 → site-service 소비하여 손익 재계산
- global 패키지: ApiResponse, ErrorCode, BusinessException, GlobalExceptionHandler, KafkaEvent
- `b6248f5` chore(purchase-service): JPA Auditing 활성화, ddl-auto update 변경, global 패키지 구성
- `076cfd9` feat(purchase-service): 매입(Purchase) CRUD + Kafka 발행 구현

---

### ✅ tax-service (Port 8085) — CRUD + 미수금 추적 완료
- 세금계산서(TaxInvoice) CRUD: `POST/GET/PUT/DELETE /api/v1/taxes` (siteId, type 필터)
- TaxInvoice 엔티티: siteId, 구분(SALES/PURCHASE), 공급가액, 세액, 총액(자동계산), 거래처, 입금여부
- 입금 확인: `PATCH /api/v1/taxes/{id}/confirm-payment`
- 미수금 조회: `GET /api/v1/taxes/outstanding?siteId={id}`
- 미수금 = 매출 세금계산서 총액 - 입금 확인 금액
- `98d49c3` chore(tax-service): JPA Auditing 활성화, ddl-auto update 변경, global 패키지 구성
- `2ca9b70` feat(tax-service): 세금계산서 CRUD + 미수금 추적 + 입금 확인 구현

---

### ✅ notification-service (Port 8086) — 인앱 알림 + 하자보증보험 완료
- build.gradle에 JPA, MySQL, Validation 의존성 추가
- Kafka Consumer: estimate.parsed, purchase.registered 수신 → 인앱 알림 자동 생성
- 알림 API: `GET /api/v1/notifications`, 미읽음 건수, 개별/전체 읽음 처리
- 하자보증보험 CRUD: `POST/GET/PUT/DELETE /api/v1/warranties` (siteId 필터)
- 만료 임박 조회: `GET /api/v1/warranties/expiring?days=30`
- 응답에 만료까지 남은 일수, 만료 여부 포함
- `c16e73e` chore: JPA/MySQL 추가, global 패키지 구성
- `c3109f2` feat: 인앱 알림 (Kafka Consumer + 조회/읽음)
- `1066213` feat: 하자보증보험 CRUD + 만료 임박 조회
- ⚠️ 미구현: PDF 업로드 + Tesseract OCR, 만료 경고 스케줄러 (다음 단계)

---

### ✅ site-service — AI 요약 대시보드 완료
- Ollama 기반 현장 종합 분석 (qwen2.5:7b)
- DashboardController: `/api/v1/dashboard/stats`, `/api/v1/dashboard/summary`
- `f8ba39b` feat(site-service): AI 요약 대시보드 구현

---

### ✅ frontend — API 연동 기반 구축 완료
- 도메인 타입 전면 재설계 (백엔드 DTO 1:1 대응)
- 전 서비스 CRUD API 모듈 + TanStack Query 훅 구현
- MSW 핸들러 전체 엔드포인트 커버 (GET/POST/PUT/DELETE)
- 신규 API: dashboard, notifications, warranties
- 페이지 컴포넌트 타입 적용 (Estimate/Purchase/Site/Tax ListPage)
- `0c11e87` refactor(frontend): 도메인 타입 재정의 + API/MSW CRUD 패턴 통일
- `1e32ebb` refactor(frontend): 페이지 컴포넌트 신규 타입 적용

---

### ✅ frontend — 알림 + 보증보험 페이지 + 대시보드 API 연동
- NotificationListPage: 알림 목록 (읽음/미읽음, 전체 읽음)
- WarrantyListPage: 하자보증보험 CRUD + 만료 임박 배너
- DashboardPage: 하드코딩 제거 → useDashboardStats/useDashboardSummary 연동
- 사이드바 메뉴에 알림/보증보험 추가, 라우트 등록

---

### ✅ frontend — CRUD 등록 모달 4종 완료
- 견적서 작성 / 매입 등록 / 세금계산서 등록 / 보증보험 등록 모달
- `3b2a919`, `21e708f`, `f2d9ed7`, `219d1e0`

---

### ✅ frontend — useListFilters 훅 추상화 (2026-07-04, P1 완료)
- 5페이지(estimate/purchase/tax/warranty/site) 필터 scaffolding을 `useListFilters` 훅으로 통합
- filterFn(검색+술어)만 페이지에 남기고 resetFilters·activeCount는 schema/groups에서 자동 도출
- 5.5 리뷰 자가 발견: `filtered` memo가 검색어 타이핑마다 재계산되던 디바운스 회귀 → `filterSig`+ref로 in-cycle fix
- 계획: `.claude/plans/2026-07-04-use-list-filters.md`

---

### ✅ chat-service Phase 2 — SSE 스트리밍 + 채팅 패널 UI (2026-07-15)
- 백엔드: `POST /api/v1/chat/stream`(SseEmitter 180s, 전용 executor) — 이벤트 session/status/token/done/error. 동기 API 유지
- 프론트: fetch+ReadableStream SSE 클라이언트(UTF-8 청크 경계 파서, 단위 테스트) + ChatPanel 플로팅 패널(전송/중단/새 대화) MainLayout 장착
- 설계 변경: 툴 선택 라운드 답변을 조각 relay(chunkAnswer) — 5.5 리뷰 HIGH(이중 LLM 생성) fix. 실시간 stream:true+tools는 Phase 3
- 5.5 리뷰(high) findings 10건 전부 in-cycle fix: emitter 생명주기/중단 INFO 분류/CHAT_BUSY 거부 처리/ErrorCode 보존/lombok.config/reader.cancel/uuid 폴백 등
- 런타임 검증(Gateway 경유): 툴콜 스트리밍·2라운드 체인·세션 연속성·중단(부분 미저장, ERROR 0)·DB 영속화 전부 ✅
- 환경 함정 4건 런북화(plan 문서): 11434 이중 리스너(네이티브/도커 Ollama), nginx 8080/8081 점유, DB_PASSWORD 필수, config-server 우회
- 계획: `.claude/plans/2026-07-04-chat-service.md` "Phase 2 결과"

### ✅ chat-service Phase 1 런타임 검증 + 잠복 버그 3건 fix (2026-07-04)
- Claude가 직접 실행: docker(mysql/redis/ollama+qwen2.5:7b) + bootRun(eureka→site→chat) → 툴콜 E2E 검증
- "등록된 현장 목록" → listSites 툴콜 → Feign 실데이터 답변 ✅ / 같은 세션 "마진 얼마?" → getSiteProfit 체인 ✅ / chat_messages 영속화 ✅
- 잠복 버그 fix: ① bitnami/kafka Docker Hub 소멸 → bitnamilegacy 교체 ② 전 서비스 JDBC `allowPublicKeyRetrieval=true` 추가(새 볼륨에서 기동 불가 버그) ③ init SQL에 buildflow_chat 추가
- 7b 토큰 잡음("마argin율") 실측 → Phase 3 견고화 근거. 검증 후 mariadb 복구·컨테이너 정리 완료

### ✅ 테스트 파운데이션 + CI (2026-07-04, ADR-015)
- **CI**: GitHub Actions `.github/workflows/ci.yml` — PR(→main)/push(develop)마다 백엔드 `./gradlew test`(JDK 17) + 프론트 `bun lint/test/build`
- **프론트**: Vitest + Testing Library + jsdom 셋업 + 파일럿 `useListFilters.test.tsx`(4개 통과)
- **백엔드**: 파일럿 `ToolExecutorTest`/`ToolCatalogTest`(chat-service, Mockito) + 기존 notification 3종 = `./gradlew test` green
- **워크플로우**: 5.6단계(순수 로직 변경 시 단위 테스트 동반) 신설, ADR-015. 수동 회귀 검증 토일 → CI 자동화
- 로컬 검증: `bun run test`(4 pass) + `./gradlew :chat-service:test :notification-service:test`(green)

### ✅ chat-service Phase 1 — 툴콜 에이전트 챗봇 (2026-07-04)
- 신규 마이크로서비스(포트 8087, buildflow_chat). 아키텍처 A(툴콜 에이전트) — 벡터스토어 없이 OpenFeign 실데이터 기반
- `OllamaToolService` 에이전트 루프(Ollama `/api/chat` 툴콜 왕복) + 도구 4종(listSites/getSiteProfit/getOutstandingTax/getDashboardSummary)
- Feign: SiteClient/TaxClient, 이력: MySQL(ChatSession/ChatMessage) + Redis 세션 TTL, API: `POST /api/v1/chat`
- Gateway `/api/v1/chat/**` 라우트 추가, settings.gradle 등록. compileJava 10모듈 통과(JDK 17), 5.5 리뷰 CRITICAL/HIGH 0
- 계획: `.claude/plans/2026-07-04-chat-service.md` (Phase 2 SSE+UI, Phase 3 확장 남음)

### ✅ 인프라 — Gradle wrapper 생성 + 백엔드 컴파일 검증 (2026-07-04)
- 루트에 `gradlew` + gradle 8.10 wrapper 생성·커밋 (멀티프로젝트 9개 서비스 공통)
- `brew install gradle`(9.6.1)로 호스트 gradle 확보 → `gradle wrapper --gradle-version 8.10`
- `brew install openjdk@17` + `JAVA_HOME` 지정 → `./gradlew compileJava` **9개 서비스 전부 BUILD SUCCESSFUL** (프로젝트 최초 백엔드 컴파일 검증)
- 실행법 CLAUDE.md "빌드 & 실행 > Gradle"에 JDK 17/JAVA_HOME 문서화

---

### ✅ frontend — 현장 상세 페이지 (SiteDetailPage)
- `/sites/:id` 라우트 신설, SiteListPage에서 진입 버튼 추가
- 헤더: 현장명/상태/거래처/공사기간/주소/메모 + 상태 변경 Select (Antd message 토스트)
- 손익 카드 4종: 매출(견적합계) / 매입 / 마진(마진율) / 미수금 — `useSiteProfit` 우선, 미응답 시 클라이언트 계산 폴백
- 탭 4개: 견적서 / 매입 / 세금계산서 / 보증보험 (각 도메인 API에 `siteId` 필터 전달)
- 잘못된 siteId 가드 + 목록 복귀 동작
- AI 요약 영역은 비용 검토 후 별도 진행 (이번 범위 제외)

---

### ✅ frontend — 헤더 알림 벨 + 브레드크럼 보정 (2026-06-07)
- NotificationBell: 헤더 우측 미읽음 뱃지(99+ 캡) + 최근 5건 드롭다운 + ESC/외부 클릭 닫기
- 알림 클릭 시 markAsRead + siteId 있으면 현장 상세로 이동
- `/sites/:id` 브레드크럼: matchPath + useSite로 siteName 동적 표시
- 비숫자 siteId NaN 가드
- `ddfddf1` feat(frontend): 헤더 알림 벨 + /sites/:id 브레드크럼 보정

---

### ✅ frontend — 공내역서 업로드 UI (2026-06-09)
- 엑셀 업로드 모달 신설: 드래그앤드롭 + .xlsx/.xls 검증 + 10MB 제한
- `POST /api/v1/estimates/parse` 호출 (multipart/form-data, timeout 120s)
- 파싱 결과 항목 테이블 미리보기 + 합계 표시
- "견적서로 만들기" → 견적서 작성 모달 열기 + items/title 자동 채움 (afterOpenChange + form.setFieldsValue)
- MSW 핸들러: 1.5초 지연 + 10개 더미 항목 (실서버 Ollama는 30초~1분 소요, 모달에 안내)
- 신규 타입: `ParseResult`, `ParsedItemResult`
- 신규 훅: `useParseEstimateFile`

---

### ✅ P2 LOW 2건 정리 (2026-06-26)
- `WarrantyOcrParser.findPeriod` — `if (!label.find())` 단발 → `while (label.find())` 다중 라벨 순회. 두 날짜 모두 추출되는 첫 라벨 채택, 못 찾으면 첫 라벨의 start만 fallback으로 반환 (테스트 1건 추가)
- `DefectWarranty.isExpiringSoon` — 호출자 0건 dead 메서드 제거. 만료 판정은 Repository의 BETWEEN 쿼리(`findExpiringSoon`/`findExpiringNotYetAlerted`)와 `isExpired()` 메서드가 담당
- 5.5단계 인라인 검토 (변경 양 작아 finder agent 생략) — HIGH/CRITICAL 없음

---

### ✅ P1 MEDIUM 6건 + 5.5단계 첫 적용 (2026-06-22)
- useMemo+setState 안티패턴 → React Query refetchInterval 함수 전달 (setState 제거)
- `useWarranties` refetchInterval 옵션 타입 확장 (`number | false | function`)
- `DefectWarranty.isExpiringSoon/isExpired` — boundary today 포함 (당일 임박, 다음날 만료)
- `SiteSelect` — AntD `SelectProps<number>` spread, Form.Item 주입 props forward
- `WarrantyOcrParser` — PERIOD_LABEL + DATE 분리 패턴 (단방 날짜 추출 가능, 테스트 2건 추가)
- `DefectWarranty.update` — null 인자 skip (partial update 시맨틱)
- `DefectWarrantyService.delete` — TransactionSynchronization.afterCommit으로 파일 cleanup 이동 (commit 전 inverse-orphan 방지)
- **5.5단계 자동 코드 리뷰** (ADR-013 첫 적용) — finder 2개 병렬, HIGH 1건 발견 즉시 같은 PR fix, MEDIUM 2건 + LOW 2건은 BACKLOG 분리 등록

---

### ✅ warranty 핫픽스 Phase 1.5 — /code-review CRITICAL+HIGH 7건 (2026-06-22)
- **@Async tx race 해소**: `createFromOcr`에서 `@Transactional` 제거 → save 자체 tx commit 후 processAsync 호출 (PENDING 영구 고착 사고 방지)
- **servlet.multipart YAML 위치 수정**: `spring.servlet.multipart.*`로 이동 → 20MB 한도 정상 적용
- **applyOcrResult 가드**: 1개 이상 추출 시 SUCCESS, 모두 null이면 FAILED (거짓 SUCCESS 뱃지 방지)
- **Tesseract bean prototype scope + ObjectProvider**: 동시 호출 시 native lib race 회피
- **Kafka send 동기 await**: `CompletableFuture.get(5s)` + 실패 시 markExpiringAlertSent skip → 다음 cron 재시도
- **timezone 명시**: `@Scheduled(zone="Asia/Seoul")` + `LocalDate.now(KST)` → UTC 컨테이너에서도 09:00 KST 정확 발사
- **ocrStatus 마이그레이션 안전**: `@ColumnDefault("'MANUAL'")` → 기존 운영 데이터 backfill
- 계획 문서: `.claude/plans/2026-06-22-warranty-hotfix.md`
- /code-review MEDIUM 7건은 P1 신규 등록

---

### ✅ 백엔드 DefectWarranty.coverageAmount 필드 추가 (2026-06-21)
- `DefectWarranty.coverageAmount BIGINT` 필드 + 빌더/update 메서드 인자 추가
- `WarrantyCreateRequest` / `WarrantyUpdateRequest`에 `Long coverageAmount` 옵션 필드
- `WarrantyResponse`에 `coverageAmount` 포함
- `DefectWarrantyService.create/update` 호출부 갱신
- `docs/ERD.md`: warranties → defect_warranties (실제 테이블명) + insurance_company/policy_number/coverage_amount 컬럼 반영, NOT NULL 표시
- `ddl-auto: update`로 컬럼 자동 마이그레이션 (NULL 허용)
- frontend는 이미 옵셔널 처리 완료 (사이클 2 짝 완성)

---

### ✅ 위임 모드 P1 일괄 처리 + 자동화 가이드 (2026-06-21)
- **사이클 1**: InputNumber `as 0`/`as any` 캐스트 정리 — 5개 InputNumber `<number>` 제네릭 명시 + createWarranty/updateWarranty 시그니처 좁힘. lint warning 4 → 0
- **사이클 2**: `Warranty.coverageAmount` optional 처리 + WarrantyListPage/SiteDetailPage null 가드. 백엔드 추가는 BACKLOG P2로 분리
- **사이클 3**: `SiteSelect` 컴포넌트 신설 + 4개 모달(estimate/purchase/tax/warranty) siteId 입력을 useSites 기반 검색 드롭다운으로 교체
- **사이클 4**: `useFilterParams` 함수 오버로드 + `InferFilters<S>` 타입 추론. Warranty 필터 `endStart/endEnd` → `expiryFrom/expiryTo` 명명. useListFilters 추상화는 위험 분리로 별도 P1 등록
- **사이클 5**: `docs/AUTOMATION_GUIDE.md` 신설 — 자동화 3모드 / 8단계 사이클 / 진입 키워드 / 멈춤 조건 / FAQ / 트러블슈팅 / 치트시트
- 위임 모드 진입 키워드 1회로 5 사이클 자동 처리 (ADR-012 본격 활용)

---

### ✅ frontend — 보증보험 PDF 업로드 모달 + OCR 상태 뱃지 + 폴링 (2026-06-18)
- 신규: `components/OcrStatusBadge.tsx`, `pages/warranty/WarrantyUploadModal.tsx`
- 갱신: `types/domain.types.ts`(OcrStatus + ocrStatus/filePath 추가), `api/warranties.api.ts`(uploadWarranty + useUploadWarranty + refetchInterval), `WarrantyListPage`(UploadCloud 버튼 + 보험사 셀 뱃지 + PENDING 5초 폴링), MSW 핸들러(/upload 202 + 10초 자동 SUCCESS 시뮬)
- `bun run lint` 0 errors / `bun run build` 통과
- 계획 문서: `.claude/plans/2026-06-18-warranty-upload-ui.md`

---

### ✅ notification-service — PDF OCR Phase 2 (2026-06-18)
- `notification-service/Dockerfile` 전용 신설 — debian jammy + Tesseract 4 + kor·eng traineddata (다른 8 서비스는 alpine 그대로)
- `docker-compose.app.yml` notification-service build.dockerfile 경로 변경
- `build.gradle`: `pdfbox:3.0.3` + `tess4j:5.13.0` 의존성
- `OcrStatus` enum (PENDING/SUCCESS/FAILED/MANUAL) + `DefectWarranty` 필드 추가, 기존 빌더는 default MANUAL
- `WarrantyOcrParser` 정규식 — 보험사 화이트리스트 12종 + 증권번호/날짜 추출, 6 단위 테스트
- `WarrantyOcrService.@Async` 하이브리드 파이프라인: PDFBox 텍스트 1차 → 50자 미만이면 Tess4J 2차 (300 DPI)
- `WarrantyOcrConfig.@EnableAsync` + Tesseract 빈 (`kor+eng`, datapath 외부화)
- `POST /api/v1/warranties/upload` (multipart, 202 Accepted) — 즉시 PENDING + 비동기 OCR
- `application.yml`: `app.upload-dir`, `app.ocr.{min-text-length,scan-dpi,tessdata-path,languages}`, multipart 20MB 한도
- `.gitignore`: `uploads/` 추가
- ⚠️ 빌드 검증 못함 (gradlew 부재, BACKLOG P2). 실제 PDF 샘플 정규식 튜닝은 첫 사용 후 보강
- 계획 문서: `.claude/plans/2026-06-18-warranty-ocr-phase2.md`

---

### ✅ notification-service — 만료 스케줄러 Phase 1 (2026-06-18)
- `@EnableScheduling` 도입 + `WarrantyExpirationScheduler` (매일 09:00 cron)
- `KafkaProducerService` 신설 — `warranty.expiring` 토픽 (notification-service 최초 발행자)
- `WarrantyExpiringPayload`: warrantyId/siteId/insuranceCompany/endDate/daysUntilExpiry
- `DefectWarranty.lastExpiringAlertSentAt` + `markExpiringAlertSent` 추가 — cooldown 7일 단일 컬럼 중복 방지
- `findExpiringNotYetAlerted(today, threshold, cooldownThreshold)` 쿼리
- `KafkaConsumerService`에 `warranty.expiring` 핸들러 → 인앱 알림 `WARRANTY_EXPIRING` 자동 생성
- application.yml: kafka producer 설정 + `app.warranty.{alert-threshold-days=30, alert-cooldown-days=7, scheduler-cron="0 0 9 * * *"}` 외부화
- 계획 문서: `.claude/plans/2026-06-18-warranty-ocr-scheduler.md`
- Phase 2 (OCR): BACKLOG P0 재등록
- ⚠️ 빌드 검증 못함 (gradlew 부재 BACKLOG P2) — 정적 정합성 점검만 수행, 머지 후 `docker compose up`으로 통합 검증 필요

---

### ✅ frontend — /review 후속 fix 2건 (2026-06-10) — 워크플로우 시범 사이클
- `estimates.api.ts`: 공내역서 parse 요청에서 `Content-Type: multipart/form-data` 수동 헤더 제거 (axios 자동 boundary에 위임)
- `UploadParseModal.tsx`: parse 실패 시 `isAxiosError` narrow 후 백엔드 `error.response?.data?.error?.message` 우선 노출
- 워크플로우 시스템(BACKLOG/RETROSPECTIVE/plans + CLAUDE.md 사이클) 도입 후 첫 시범 사이클로 완주
- 계획 문서: `.claude/plans/2026-06-10-review-fix-2.md`

---

### ✅ 잡다한 수정 누적 (~2026-06-08)
- `estimate-service/build.gradle` line 9 타이포(`boo,t`) 수정 (2026-04-09)
- tax-service `ddl-auto: update`로 변경
- ESLint v9 flat config 도입 (`66af734`, 2026-06-08)

> 미완 항목 "Gradle wrapper 설치"는 `BACKLOG.md` P2로 이관.

---

### ✅ warranty P1 MEDIUM 2건 정리 + 5.5 HIGH 2건 즉시 fix (2026-07-01)
- `WarrantyOcrParser.findPeriod` 거리 제약 강화: 라벨↔시작일 60자, 시작일↔종료일 15자. 발급일자 등 부가 날짜 오매칭 방지
- `DefectWarranty.update` 3-state 시맨틱: `Optional<T>` DTO로 skip/clear/update 구분 (memo/policyNumber/coverageAmount)
- 5.5단계 자동 리뷰 HIGH 2건 즉시 fix — PERIOD_LABEL greedy `[\s\S]{0,200}` 캡처가 다음 라벨을 삼키는 문제(라벨만 매칭+substring 방식으로 재작성) / START_TO_END_GAP=30이 오매칭 케이스 통과시켜 15로 조임
- 신규 테스트 3건 (parser 2건 + WarrantyUpdateRequest 3-state + DefectWarranty entity update)

---

### ✅ frontend — 검색/필터링 5페이지 일괄 패턴화 (2026-06-08)
- 공통 부품: FilterBar(children 패턴) + FilterSearch / FilterSelect / FilterDateRange / FilterAmountRange
- 공통 훅: useFilterParams(URL 동기화 + 스키마 검증 + 무효값 자동 정리) + useDebouncedValue(250ms)
- 5페이지 적용:
  - PurchaseListPage: 검색(품목/공급업체) · 매입일 · 금액 범위
  - EstimateListPage: 검색(제목) · 상태 · 견적일 · 총액 범위
  - WarrantyListPage: 검색(보험사/증권번호) · 유효/만료 · 만료일 범위
  - TaxListPage: 검색(거래처) · 구분 · 입금상태 · 발행일 · 총액 범위
  - SiteListPage: 사이드바 인라인 검색 + 상태
- /review 적용 fix (P1/P2): cleanupOnceRef 제거 + setFilters functional updater + AmountRange 0 잔류 방지 + Select/DateRange 메모이제이션 + motion 스태거 캡 + 날짜 ISO 정규화 + SiteListPage 4-dataset 메모이제이션
- 별도 PR 예정: useListFilters 추상화, useFilterParams 타입 추론, Warranty 필드 명명 일관성

---

### ✅ 풀 도커 실서비스 모드 전환 (2026-07-16, 커밋 4abbc7f + 23f35b8)
- 파일럿 온보딩 선행 작업: dev 서버는 MSW 전 도메인 목업이라 실사용 불가 → 프로덕션 빌드 풀 도커 스택으로 전환
- 잠복 갭 8건 발견·수정: chat-service 도커 편입 누락 / arm64 베이스 3종 / 로그인 loginId↔email 계약 불일치(MSW가 가림) / config-server git repo 요구 / 컨테이너 내 OLLAMA_URL localhost / 도커 Ollama OOM(VM 7.8GB) / Ollama 11434 이중 점유 / nginx SSE 버퍼링
- 스모크 전 구간 통과 (로그인→사이트/견적/매입/세금→chat SSE 툴콜 실DB 조회)
- 5.5 리뷰: CRITICAL/HIGH 0건, LOW 1건(nginx location 중복 — nonblocking)

---

## 다음 작업

→ **`.claude/BACKLOG.md`** 참조 (우선순위 단일 진실원).

---

## 서비스 포트 정리

| 서비스 | 포트 |
|--------|------|
| eureka-server | 8761 |
| config-server | 8888 |
| gateway-server | 8080 |
| auth-service | 8081 |
| estimate-service | 8082 |
| site-service | 8083 |
| purchase-service | 8084 |
| tax-service | 8085 |
| notification-service | 8086 |
| chat-service | 8087 |

## Kafka 토픽 현황

| 토픽 | 발행 서비스 | 소비 서비스 | 구현 여부 |
|------|-----------|-----------|---------|
| estimate.parsed | estimate-service | site-service | ✅ 발행+소비 구현 |
| purchase.registered | purchase-service | site-service | ✅ 발행+소비 구현 |

## 다음 세션 진입점 (2026-12-04 갱신)

**Git 상태**: `main`은 PR #336 병합 `bbc2e7a`(현장 매출 세금계산서 기준 #335 포함). `develop`과 main 동기화 후 기록 PR만 앞섬. PR 병합은 `scripts/agents/merge_pr.py <번호> --wait`로만. 작업은 `origin/develop` 기준 기능 브랜치→`develop` PR(CI·SHA 대조 후 병합)로 진행한다. main 병합은 CI만 돌고 VPS 자동 배포는 없다(배포는 에이전트 판단, 12-02 위임).

**작업 PC(2026-12-02~ Mac)**: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` 필요(시스템 java 없음). Node 25. RAM 16GB에 다른 에이전트가 함께 돌아 Docker 전체 스택은 여유 확인 후. VPS는 `ssh buildflow-vps`.

**로컬 실데이터**: (Windows 시절) `bf-audit` 폴더·`.local/local-gateway-port.yml` override로 기동했다. Mac에는 그 폴더·override가 없고 Docker 볼륨이 `build-flow_*`·`buildflow_*` 두 벌이라 실데이터 위치를 기동 전 확인한다. 적재 도구 `scripts/import/`, 백업·ledger는 저장소 밖 `Documents/Dev/build-flow-backups/`.

**VPS 상태**: 2026-12-04 배포 4회 EXIT 0 — 마지막 `51a575b→bbc2e7a`(현장 매출 = 매출 세금계산서, PR #335·#336, tax·site·chat·프론트, 운영 ddl-auto로 새 컬럼·테이블 추가, 격리 복원 24개 테이블 일치, 16개 Up, 공개 200·무인증 401, 되돌리기 `sudo buildflow-release rollback 51a575be0e675fbdc44a8673900512afbdd85864` — 되돌려도 추가 컬럼은 남지만 이전 코드는 무시). 그 전 `4244c70→51a575b`(휴대폰 화면 배치), `58ed87d→04b903d`(견적 화면 현장 바로 만들기) 후 `04b903d→4244c70`(공개 소개 페이지), 모두 프론트만·배포 전 백업 격리 복원 24개 테이블 행 수 일치. 그 전 12-03 `ff91f94→58ed87d`(엑셀 동기화, Flyway V4·V5). 견적서 양식은 서버별 보관이라 운영 화면에서 "견적서 양식"으로 1회 등록해야 엑셀 내려받기가 된다. Claude 키는 사용자가 12-03 root 스크립트로 넣음(운영 사진 판독 실사용 확인은 사용자). 사진 판독은 VPS에 Ollama 비전 모델이 없어 Claude 키가 있어야 동작 — root로 `sudo bash /opt/buildflow/scripts/vps/root/set_claude_key.sh` 1회(사용자). Caddy 컨테이너는 래퍼가 재생성하지 않아 #265 HSTS·중복 헤더 제거 Caddyfile 변경은 Caddy 재적재(root) 전까지 미반영. 운영 DB 실데이터 입력은 여전히 보류(로컬 개발 DB만).

**다음 작업**: `.claude/BACKLOG.md`. 실데이터 입력 전 게이트(실제 운영 백업 외부 복원, 운영 DDL 대조, 롤백 훈련, 보안 게이트)는 VPS 재연동(2026-12-01)으로 다시 진행 가능하나 백업 외부 반출·`schema` 래퍼 재설치는 root가 필요하다. 진행률 69/100(2026-11-04 채점).

**로컬 Docker**: 2026-10-31 남은 소켓 폴더(`%LOCALAPPDATA%\Docker
un`, `%LOCALAPPDATA%\docker-secrets-engine`)를 이름만 바꿔 비켜 두고 복구했다(볼륨 유지, 공장 초기화 금지). 격리 테스트 스크립트는 푸시 전에 로컬에서 먼저 실행한다.

## 능동 발의 로그 (실험 종료 — 2026-07-04 확정, 아카이브)

> **[TRIAL] 종료**: 2회차 회고(2026-07-04) 승인률 100%(3/3)·정합성 이탈 0으로 **확정(CONFIRMED)**. ADR-014 v1.0 정식화, 규칙 상시 적용. 아래는 실험 기간 계측 기록 (상시 축적은 중단).

- [2026-07-03] 회고/규칙 진화 발의 — 판단: 회고 트리거를 "다음 세션 시작"→"발의 5건/실사이클 3회"로 조정 / 근거: 도입 세션(PR #34) 직후 종료로 회고 시점 발의 0건 공회전 / 대안: 트리거 유지 시 매 세션 빈 회고 반복 / 응답: 승인(실험 연장)
- [2026-07-03] BACKLOG 발의 — 판단: 미추적 AGENTS.md를 버전 관리에 편입 / 근거: 세션 시작부터 `?? AGENTS.md` 방치, .gitignore에도 없어 매 세션 노이즈 + 크로스툴 지침 drift 위험 / 대안: gitignore 로컬전용(공유 포기) 또는 방치(노이즈 지속) / 응답: 승인(커밋)
- [2026-07-04] 설계 자문 발의 — 판단: useListFilters를 Approach A(콜백 기반, scaffolding만 흡수)로 구현 / 근거: 5페이지 차이는 검색필드+술어뿐, reset·activeCount는 schema 도출 가능, tax/warranty 특수 술어는 선언형에 안 접힘 / 대안: Approach B 완전 선언형(가독성 ↓ 반려), 1페이지 PoC 우선 / 응답: 승인(A 전면 구현)

## 회고

→ **`.claude/RETROSPECTIVE.md`** 참조.
