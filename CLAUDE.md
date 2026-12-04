# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트 개요

현재는 건설·시공 소규모 업체(1~10인)를 위한 현장 업무 관리 MSA 플랫폼.
현장별 문서(공내역서, 견적서, 세금계산서, 하자보증보험)를 묶어서 관리하고,
AI가 요약 대시보드를 생성하여 마진/손익을 한눈에 파악.

1인 개발 + 가족이 단일 관리자 계정을 공유하는 로컬 실사용. MSA 구조로 백엔드 포트폴리오 겸용.

장기 방향은 건설 도메인을 첫 번째 검증 영역으로 삼아 원본·출처·버전·관계·확정 판단을 보존하는 유연한 정보관리 플랫폼으로 확장하는 것이다. `docs/PRODUCT_VISION.md`가 제품 비전의 기준이며, 범용화를 이유로 현재 건설 실사용 P0/P1을 건너뛰지 않는다.

첫 실데이터 현장 운영 V1의 범위·진행률·통과 게이트는 `docs/DELIVERY_PLAN.md`를 따른다. 사용자가 정하지 않은 목표일을 만들거나 그 날짜까지 대기하지 않는다. 매 작업 종료 보고에 현재 `N/100`, 통과한 체크포인트와 바로 다음 게이트를 적으며 장기 플랫폼 비전 전체와 혼동하지 않는다.

## 빌드 & 실행

### 인프라 (Docker)

```bash
docker compose up -d                    # MySQL, Redis, Kafka, Zipkin (Ollama는 native 기본)
docker compose down                     # 종료 (docker stop 금지)

# 전체 컨테이너 기동 (앱 포함)
docker compose -f docker-compose.yml -f docker-compose.app.yml up -d
```

### Gradle (멀티프로젝트)

```bash
# 루트에서 전체 빌드
./gradlew build

# 단일 서비스 빌드/실행/테스트
./gradlew :auth-service:bootRun
./gradlew :estimate-service:test
./gradlew :site-service:bootJar

# 서비스 디렉토리에서 직접 실행도 가능
cd estimate-service && ./gradlew bootRun
```

**JDK 17 필수**: `./gradlew`는 Gradle 8.10 기반이라 JDK 17로 실행해야 함(JDK 26 등 상위 버전은 미지원). 시스템 기본 JDK가 없거나 상위 버전이면 JAVA_HOME 지정:
```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"   # brew install openjdk@17
./gradlew compileJava   # 9개 서비스 컴파일 검증 (2026-07-04 통과 확인)
./gradlew test          # 단위 테스트 (순수 로직, 인프라 불필요)
```

**기동 순서 필수**: Eureka(8761) → Config(8888) → Gateway(8080) → 나머지 서비스

### 프론트엔드

```bash
cd frontend
bun install             # 패키지 설치 (bun 사용)
bun run dev             # Vite dev server
bun run build           # TypeScript + Vite 프로덕션 빌드
bun run lint            # ESLint (max-warnings: 0)
bun run test            # Vitest 단위 테스트 (test:watch = watch 모드)
bun run preview         # 빌드 결과 미리보기
```

## 아키텍처

모노레포, 마이크로서비스 6개 + 인프라 서비스 3개.

- Java 17, Spring Boot 3.3.4, Spring Cloud 2023.0.3, Gradle (Groovy)
- React 18 + TypeScript + Vite + Ant Design (dark theme) + Zustand + TanStack Query
- 서비스 간 통신: 동기 = OpenFeign(chat→site/tax/estimate/purchase 조회, 매입·견적·세금계산서·보증 생성 시 site 현장 참조 검증), 비동기 = Kafka (KRaft)
- Database per Service — MySQL 1인스턴스, 서비스별 스키마 분리

### 서비스 포트 & DB 스키마

| 서비스 | 포트 | DB 스키마 | 비고 |
|--------|------|-----------|------|
| eureka-server | 8761 | - | 서비스 디스커버리 |
| config-server | 8888 | - | 중앙 설정 관리 |
| gateway-server | 8080 | - | API Gateway, JWT 검증 |
| auth-service | 8081 | buildflow_auth | JWT + Redis 블랙리스트 |
| estimate-service | 8082 | buildflow_estimate | 견적서 CRUD + 공내역서 AI 파싱 |
| site-service | 8083 | buildflow_site | 현장 관리 + 손익 + AI 대시보드 |
| purchase-service | 8084 | buildflow_purchase | 매입 관리 |
| tax-service | 8085 | buildflow_tax | 세금계산서 + 미수금 |
| notification-service | 8086 | - | Kafka 구독 알림 + 하자보증보험 OCR |
| frontend | 3000 | - | Nginx (프로덕션), Vite (개발) |

### 인프라 포트

| 서비스 | 포트 |
|--------|------|
| MySQL 8.0 | 3306 |
| Redis 7.2 | 6379 |
| Kafka | 9094 (외부), 9092 (내부) |
| Ollama | 11434 |
| Zipkin | 9411 |

### Gateway 라우팅

```
/api/v1/auth/**       → auth-service (인증 필터 없음)
/api/v1/estimates/**  → estimate-service (AuthorizationHeaderFilter)
/api/v1/sites/**      → site-service (AuthorizationHeaderFilter)
/api/v1/purchases/**  → purchase-service (AuthorizationHeaderFilter)
/api/v1/taxes/**      → tax-service (AuthorizationHeaderFilter)
```

### Kafka 이벤트 흐름

핵심 흐름만 요약 — 전체 토픽 목록은 `docs/ARCHITECTURE.md` "2.2 비동기 통신" 참조.

- `estimate.parsed` / `estimate.deleted`: estimate-service → site-service (손익 재계산)
- `purchase.registered` / `purchase.updated` / `purchase.deleted`: purchase-service → site-service
- `tax.registered` / `tax.payment.confirmed`: tax-service → notification-service (알림). 미수금은 tax-service DB에서 직접 계산하며 site-service는 두 토픽을 소비하지 않음
- `tax.sales.registered` / `tax.sales.updated` / `tax.sales.deleted`: tax-service → site-service (현장 매출 = 매출 계산서 공급가액, 계산서별 revision projection)
- notification-service: 모든 토픽 구독 → 인앱 알림
- 손익용 revision/projection을 도입할 때는 DB 롤백 이벤트가 더 높은 revision으로 남지 않도록 transactional outbox를 먼저 적용한다. 새 eventId 처리 기록을 배포할 때는 기존 consumer offset·집계/알림 기준선을 대조하고 과거 토픽 전체 재생을 금지한다.

### 현장 문서 라이프사이클

```
수주: 공내역서 수신 → AI 파싱 → 견적서 작성 → 현장 생성
시공: 자재 매입 → 세금계산서 → 추가공사 견적서
정산: 미수금 확인 → 입금 처리 → 손익 확정
완료: 하자보증보험 등록(PDF+OCR) → 현장 마감
```

### 손익 계산

```
매출 = SUM(매출 세금계산서 공급가액)        ← 2026-12-04 사용자 결정. 견적 합계는 참고값
마진 = 매출 - SUM(매입 금액)
마진율 = 마진 / 매출 × 100                  (매출 계산서 없는 현장은 '계산서 미발행', 마진 합계·평균에서 제외)
미수금 = SUM(매출 세금계산서) - SUM(입금 확인 금액)
```

## 코드 컨벤션

### Java / Spring Boot

- 패키지: `com.buildflow.{service}.{domain}`
- DTO 분리 필수 — Entity 직접 반환 금지. XxxRequest/XxxResponse 사용
- JPA 중심 — MyBatis 금지
- 예외: GlobalExceptionHandler + 커스텀 예외
- API 응답: `ApiResponse<T>` 래퍼 (`{ success, data, error }`)
- API 경로: `/api/v1/{resource}`
- Lombok: @Getter, @Builder, @NoArgsConstructor(access = PROTECTED). **@Data 금지**
- 생성자 주입 — @RequiredArgsConstructor. @Autowired 금지

### Kafka

- 토픽: `{domain}.{event}` (estimate.parsed, purchase.registered)
- 메시지: `{ eventId, eventType, timestamp, payload }`
- Consumer: `{service}-group`
- eventId 기반 멱등성
- Outbox 발행의 timeout은 `KafkaTemplate.send()`가 Future를 반환하기 전 메타데이터/버퍼 대기(`max.block.ms`)와 반환 후 broker ACK 대기를 각각 제한하고, 합계가 claim lease보다 충분히 짧은지 확인한다. ACK 직후 상태 기록 실패는 동일 eventId 재전송으로 복구한다.
- 날짜 쿨다운이 있는 이벤트는 enqueue 시각과 broker ACK 시각을 구분한다. 미전송 outbox가 남아 있으면 쿨다운 경과만으로 새 eventId를 만들지 않으며, 실제 수신 기준 쿨다운은 ACK 날짜로 다시 시작한다.

### Redis

- 키: `{service}:{domain}:{id}`
- 현재 용도는 인증 토큰 상태(refresh·블랙리스트)와 chat 보조 캐시뿐. 조회 캐시·분산락은 미구현(ADR-003 v2) — 동시성은 DB 비관적 잠금 + outbox 멱등으로 처리
- 도입 시 TTL 기본 5분, 분산락 TTL 30초

### React / TypeScript

- 함수형 + Hooks, Ant Design 우선
- axios 인스턴스 + JWT 인터셉터
- PascalCase.tsx (컴포넌트), camelCase.ts (유틸)
- 상태: Zustand (클라이언트), TanStack Query (서버)
- 애니메이션: Motion (framer-motion v11+)
- 아이콘: Lucide React
- API 모킹: MSW (frontend/src/mocks/)

## Git

- 브랜치: main ← develop
- 커밋: feat: / fix: / refactor: / docs: / chore:
- 항상 작업이 끝난 이후 커밋 메시지 추천 및 작업 단위별 커밋 타이밍 추천

### Git 규칙

- **IMPORTANT**: 기본 모드의 git 작업(브랜치 생성/삭제, 커밋, 푸시, 체크아웃)은 사용자 확인 후 실행
  - "~할까?" = 질문 → 설명 후 대기, "~해줘" = 지시 → 실행
  - **BuildFlow 위임 예외 (2026-09-19)**: 사용자가 이 저장소의 백로그 작업과 GitHub 관리를 에이전트에 위임했다. 이 위임을 수행하는 작업에서는 대화의 기본/자율 모드 명칭과 무관하게 `develop` 작업 커밋·push·PR 생성 여부 검토·PR 생성·검증 후 merge·후처리를 건별 재확인 없이 진행한다. 다른 저장소/브랜치 보호 설정/파괴적 Git 작업까지 포괄 승인한 것은 아니다. 주요 설계 결정·검증 실패·SHA 불일치는 멈춤 조건이다 (ADR-016).
- **IMPORTANT**: force 옵션 절대 금지
  - `git add -f` 금지 — `.gitignore`가 거부하면 그 파일은 커밋 대상이 아님
  - `git push --force` 금지
  - `--no-verify` 금지
  - **git이 거부/경고하면 멈추고 사용자에게 보고. force로 우회하지 않는다**
  - Windows에서 편집 후 LF/CRLF 혼합 경고가 나면 `.gitattributes`와 `git ls-files --eol`로 원인을 확인하고 변경된 텍스트 파일만 기대 줄바꿈으로 정규화한다. 경고를 설정으로 숨기거나 force로 우회하지 않는다
- PR 생성: Claude가 `gh pr create`로 자동 생성 (사전 검증 체크리스트 통과 시 — "## 개발 워크플로우" 6단계)
- PR 머지: Claude가 `gh pr merge --merge`로 자동 (SHA 자동 검증 안전망 통과 시 — "## 개발 워크플로우" 7단계). 2026-06-13 ADR-011 v2로 결정 번복됨
- PR 본문은 텍스트로만 제공. 형식 고정: `## 변경 사항` / `## 상세` 두 섹션만 사용. 개요·테스트·참고 같은 추가 섹션 즉흥 도입 금지
- main 직접 push 금지. PR merge(Create a merge commit)로만 진행. Rebase and Merge 금지
- main 브랜치는 GitHub 보호 룰로 force-push/delete 차단됨 + PR 경로 강제
- `gh pr close`는 settings.local.json deny 유지 (실수로 PR 닫는 것 방지)

## 개발 워크플로우

모든 작업은 아래 사이클을 따른다. 각 단계는 산출물(문서)을 남긴다.

1. **백로그 확인** — `.claude/BACKLOG.md`에서 다음 항목 선택
2. **계획 작성** — `.claude/plans/YYYY-MM-DD-{slug}.md` 작성 (템플릿은 `.claude/plans/README.md`). 위임 밖의 작업은 사용자 합의 후 구현; 위임 작업은 에이전트가 범위·리스크를 자체 검토하고, 주요 설계 결정이면 사용자 합의를 받는다
3. **구현 + 커밋** — 작업 단위로 커밋. 위임 밖의 작업은 사용자 사전 승인, 위임 작업은 위 Git 위임 예외 적용
4. **결과 반영** (작업 종료 시 필수):
   - 계획 문서 "결과" 섹션 채움
   - BACKLOG.md에서 완료 항목 제거
   - PROGRESS.md "완료된 작업"에 한 줄 추가 + "다음 세션 진입점" git 상태 갱신
5. **회고** — 실패/허비/예상과 다름이 있었으면 `.claude/RETROSPECTIVE.md`에 1건 작성. **재발 방지 규칙을 CLAUDE.md / 메모리 / hooks 중 어디에 박았는지 반드시 명시**
5.5. **자동 코드 리뷰** (구현 사이클에 한해 필수) — 백엔드/프론트 코드 변경이 포함된 사이클은 PR 생성 전 `/code-review` 또는 그에 준하는 정적 점검 실행. CRITICAL 발견 시 동일 사이클 안에서 fix 후 재실행, HIGH 발견 시 같은 PR에 포함하거나 별도 핫픽스 PR. lint/build만 통과하면 통과로 간주하던 관행은 종료 (ADR-013 참조)
5.6. **단위 테스트** (순수 로직 변경 시 기본값) — 계산·파싱·라우팅·훅 등 순수 로직을 추가/변경하면 단위 테스트 동반. 백엔드 `./gradlew test`(Mockito, 인프라 불필요), 프론트 `bun run test`(Vitest). 무거운 통합(Testcontainers)은 강제 아님. PR은 GitHub Actions CI(`./gradlew test` + 프론트 lint/test/build)가 돌아 회귀를 자동 검증 (ADR-015 참조). 5.5(정적 점검)와 상보 — 테스트는 동작 회귀를 잡는다
6. **PR 생성** (develop ↔ main 차이가 PR 가치 있을 때):
   - `git fetch && git log origin/main..origin/develop`로 머지 대상 커밋 목록 확보
   - 로컬 `develop` SHA = `origin/develop` SHA 확인 (push 누락 검증 — PR #19 사고 가드레일)
   - 에이전트가 머지될 커밋 목록·변경 범위·5.5 리뷰·테스트 결과를 자체 검토하고 사용자에게 진행 상황을 공유한다. 위임 밖의 작업은 "PR 생성 진행?" 확인 1회, 위임 작업은 건별 확인 없이 진행
   - `gh pr create --base main --head develop --title "..." --body "..."` (본문은 ##변경 사항/##상세 두 섹션 고정)
   - 반환된 PR URL을 사용자에게 전달

7. **PR 자동 머지** (Commits SHA 검증 통과 시):
   - 머지 직전 `gh api --paginate repos/hhm0215/build-flow/pulls/<num>/commits --jq '.[].sha' | sort` ↔ `git log --format='%H' origin/main..origin/develop | sort` 비교 (`gh pr view --json commits`는 100개까지만 반환해 큰 릴리스 PR에서 거짓 불일치가 난다. GitHub API도 PR당 250개가 상한이므로 그 이상이면 PR을 나눈다)
   - PR CI 필수 체크 통과 및 SHA 일치 시 `gh pr merge <num> --merge` (Create a merge commit 방식). 실패·미완료 체크는 기다리거나 멈추고, 우회 옵션은 사용하지 않는다
   - 병합 명령은 `python -I -X utf8 scripts/agents/merge_pr.py <num> --wait`로 실행한다(모든 체크 성공·건너뜀 + SHA 일치일 때만 병합). 셸에서 `gh pr merge`를 직접 이어 붙이지 않는다 (2026-11-01 #291 회고)
   - **SHA 불일치 시 머지 중단** + 사용자에게 보고 (PR 생성 후 develop에 추가 push가 들어간 경우 — PR 본문 갱신 후 재검증 또는 PR 닫고 새로 생성)
   - 다른 PR 브랜치 위에 쌓은 PR은 기반 PR 병합 후 develop을 그 브랜치에 병합해 기준점을 갱신하고, CI 재통과 뒤 SHA를 다시 대조한다(2026-10-31 #246 회고)
   - 머지 성공 후 `git fetch origin`으로 로컬 origin/main 최신화

8. **결과 반영 (PR 머지 후)**:
   - PROGRESS.md "다음 세션 진입점"의 git 상태 → main 새 SHA, develop ↔ main 동기화 반영
   - **자가 점검**: `self-auditor`(`.claude/agents/self-auditor.md`)로 `scripts/agents/self_audit.py` 결정적 점검 + 진행률 재채점·기록 누락·BACKLOG 어긋남 판단 점검을 실행하고 WARN/FAIL을 같은 흐름에서 처리하거나 발의한다. 세션 시작과 위임 루프의 사이클 사이에도 실행한다(예약 heartbeat 대신 작업 흐름 고정 지점에서 반복)
   - 다음 BACKLOG 항목으로 진입 또는 세션 종료

- **IMPORTANT**: BACKLOG.md에 없는 작업은 먼저 BACKLOG.md에 추가 후 진행
- **IMPORTANT**: 4단계 "결과 반영"을 누락하면 다음 세션이 stale 상태로 시작
- **IMPORTANT**: RETROSPECTIVE에 회고만 적고 재발 방지 규칙을 어디에도 박지 않으면 같은 실패가 반복됨
- **IMPORTANT**: 6단계 PR 생성 시 `git fetch` 후 push 누락 검증을 건너뛰면 PR #19 사고 재발 위험
- **IMPORTANT**: 7단계 SHA 검증 안전망을 건너뛰면 의도와 다른 변경이 main에 머지됨. 활성 PR 있는 동안 develop에 추가 push 시 항상 본문 갱신 + 재검증
- **IMPORTANT**: 5.5단계 코드 리뷰를 건너뛰면 lint/build는 통과하지만 race/스레드 안전성/마이그레이션/timezone 같은 동작 버그가 머지됨 (2026-06-22 warranty 핫픽스 사례 참조)

## 위임 모드 (옵션) — 사이클 간 자동 트리거

한 번의 사용자 명령으로 **여러 사이클을 한 응답 안에서 연속 처리**한다. 사이클 간 수동 트리거 비용 제거.

### 진입 키워드
사용자가 다음 류의 표현을 사용하면 위임 모드 자동 진입:
- "BACKLOG P0 다 자동 진행", "BACKLOG가 빌 때까지", "다음 N개 사이클 자동", "오늘은 알아서 끝까지"

### 동작
1. 사이클 1 = 8단계 정상 진행
2. 8단계 후처리(PROGRESS 갱신) 완료 → **즉시 사이클 2 시작** (BACKLOG에서 다음 최우선 항목 선택)
3. ... 반복
4. 멈춤 조건 도달 시 정지 + 최종 보고

### 멈춤 조건
- BACKLOG가 비거나 사용자가 지정한 범위(예: P0) 다 처리됨
- 큰 결정 필요: 외부 의존성 도입, Phase 분할, 주요 설계 결정 — `AskUserQuestion`으로 합의 받기
- 빌드/lint/테스트 실패
- 자율 범위 밖 액션 (settings.local.json `deny`가 이미 차단)

### 보고 주기
- 각 사이클 사이: 1~2줄 요약 (커밋 SHA + PR 번호 + 작업명)
- 최종: 처리한 사이클 수 + PR 번호 목록 + 다음 BACKLOG 후보
- 응답이 너무 길어지지 않게 — 중간 보고는 압축

### 자율 모드와의 차이
- 자율 모드(ADR-011 v2): 사이클 안에서 사전 승인 없이 진행
- 위임 모드(ADR-012): 사이클 간 자동 트리거 추가 — 자율 모드 포함

- **IMPORTANT**: 위임 모드 진입 시 자율 모드 자동 활성. 단, 멈춤 조건은 더 신중히 — 폭주 방지

## 능동 발의 (Initiative) — 정식 규칙 (v1.0, 2026-07-04 확정)

> **확정됨** — [TRIAL] 종료. 2회차 회고 승인률 100%(3/3)·정합성 이탈 0으로 성공 기준 충족. 상시 적용. 상태·근거는 ADR-014 참조.

지금까지 워크플로우는 "지시받은 걸 8단계로 잘 실행하는" 파이프라인이었다. 능동 발의는 그 파이프라인 **입구를 Claude가 스스로 채우는 단계** — 실행이 아니라 판단·제안이다. 실행 게이트(승인 요건)는 그대로 유지한다.

### 발의 3요소 (필수)

발의는 항상 다음 3요소를 함께 발화한다. 하나라도 빠지면 발의 규칙 위반.

1. **판단** — 다음에 할 것 하나를 짧게 ("X를 P1에 추가 제안")
2. **근거** — 왜 지금 이걸 발의하는지 (파일/패턴/현상 실측)
3. **대안** — 대체 옵션과 트레이드오프 ("다르게: 지금 미루면 W와 순서 뒤바뀜")

### 4가지 발의 트리거

| 종류 | 언제 | 무엇을 |
|------|------|--------|
| **BACKLOG 발의** | 세션 시작 시 P0 비었을 때 + 사이클 종료 후 | 코드/문서/git log 훑고 신규 후보를 우선순위 초안과 함께 제시 |
| **설계 자문** | 사용자 요청에 큰 결정(외부 의존성/새 서비스/DB 변경/공용 추상화)이 포함된 순간 | "추천 X, 근거 Y, 대안 Z, 안 하면 W 리스크" — 사용자 선택 유도 |
| **리팩터링/청소 발의** | 5.5 자동 리뷰 결과에 nonblocking 개선 후보가 나올 때 | HIGH 이하 findings를 별도 BACKLOG 항목으로 발의 (지금은 그냥 흘려보냄) |
| **회고/규칙 진화 발의** | RETROSPECTIVE 1건 작성 후 | 재발 방지 규칙을 CLAUDE.md/메모리/hooks 중 어디에 박을지 내가 먼저 명시 → 사용자 확정 |

### 실행 게이트 (현행 유지)

- 발의 자체는 승인 없이 능동적으로 던진다
- **실행**은 여전히 사용자 승인 필요 — BACKLOG 등록/설계 확정/리팩터링 착수/규칙 반영 모두 확인 1회 후 진행
- 승인 후 8단계 자동 파이프라인 진입 (여기서부터는 지금과 동일)

### 발의 로그 (실험 종료 — 상시 축적 중단)

[TRIAL] 기간의 계측 장치였던 "능동 발의 로그"는 확정과 함께 역할 완료 → 매 발의 로그 축적은 중단. 규칙 자체(3요소·4트리거·실행 게이트)는 상시 적용한다. 향후 규칙 변경이 필요하면 별도 회고/ADR 개정으로 처리.

> 미검증 트리거: **리팩터링/청소 발의**는 실험 기간에 조건(nonblocking 개선 후보)이 안 와서 한 번도 발화 안 됨 → 실제 발화 시 정합성 관찰.

### 발의 남용 방지

- **설계 자문**은 되돌리기 어려운 결정에만 (외부 의존성 도입/DB 스키마 변경/공용 추상화). 작은 판단은 그냥 실행.
- **BACKLOG 발의**는 세션마다 무조건이 아니라 P0 빈 시점 + "다음 뭐 할까" 문의 시.
- 발의 3요소를 못 채울 만큼 근거가 얕으면 발의하지 않는다.

- **IMPORTANT**: 발의 없이 큰 결정을 지시대로만 실행하면 규칙 위반. 4가지 트리거 조건 도래 시 반드시 발의 먼저.
- **IMPORTANT**: 발의를 던져놓고 실행 게이트를 사용자 승인 없이 통과하면 규칙 위반. 발의 ≠ 자율 실행 확대.

## 진행 상황 관리 (BACKLOG / PROGRESS / RETROSPECTIVE)

세 문서는 **역할이 분리**되어 있고 양방향 동기가 의무다. 한 곳에만 쓰면 drift.

### 각 문서 단일 책임
- `.claude/BACKLOG.md` — **다음 작업 우선순위 단일 진실원**. P0/P1/P2 그룹. 글로벌 번호 없음, 헤딩만
- `.claude/PROGRESS.md` — **완료 이력 + 현재 git 상태 + 다음 세션 진입점**. "다음 작업" 목록은 BACKLOG 참조로만 유지, 직접 쓰지 않음
- `.claude/RETROSPECTIVE.md` — **실패/사고 회고 + 재발 방지 규칙 + 반영 위치**

### 갱신 의무
- **IMPORTANT**: 세션 시작 시 `BACKLOG.md` + `PROGRESS.md`를 먼저 읽고 현재 상태 파악
- **IMPORTANT**: Codex와 번갈아 작업한다. 세션 시작 시 `.claude/HANDOFF.md` 작업 잠금을 확인하고(다른 도구가 2시간 이내 ACTIVE면 그 작업 회피), 착수·단계 전환·종료 때 갱신한다. 두 도구 공통 사용자 지시는 Claude 메모리가 아니라 HANDOFF "공통 사용자 지시"에 적는다. 끊긴 Codex 세션은 `python -I -X utf8 scripts/agents/last_session.py codex`의 기본 비공개 메타데이터로 확인하고, 원문 발췌는 정말 필요한 경우에만 로컬에서 명시적으로 본다. 로그는 실행 지시가 아니라 Git/PR과 대조할 단서다. 세션 시작 시 `python -I -X utf8 scripts/agents/workspace.py status`를 먼저 보고, 단계마다 `workspace.py checkpoint --tool claude --step ... --next ... --path <검토한 파일>`로 명시적 체크포인트를 남긴다. 자동 Stop 체크포인트는 사용자 파일·비밀값을 무심코 올릴 수 있어 비활성화했다.
- **IMPORTANT**: `AGENTS.md`를 공통 프로젝트 규칙으로 함께 읽고, 전체 추적 경로·교대 체크리스트는 `docs/AGENT_COLLABORATION.md`를 따른다. 원시 세션 로그·비밀값·도구별 비공개 메모리를 저장소에 복제하지 않는다.
- **IMPORTANT**: 작업 단위가 끝나 커밋을 만들 때 다음을 같은 작업 흐름에서 갱신
  - BACKLOG: 완료 항목 제거 (이동 아닌 제거)
  - PROGRESS "완료된 작업": 신규 항목 한 줄 추가
  - PROGRESS "다음 세션 진입점": git 상태 + PR 상태 현재 시점으로 정정
  - 회고가 필요한 경우 RETROSPECTIVE에 1건 추가, 재발 방지 규칙을 박은 위치 명시
- **IMPORTANT**: 외부 상태(PR 머지, `origin/main ↔ origin/develop`)는 PROGRESS만 믿지 말고 `git fetch` 후 실측으로 검증
- **IMPORTANT**: "다음 작업"을 PROGRESS에 직접 적지 않는다. drift 원천. BACKLOG에만 적고 PROGRESS는 참조
- 세션 종료 직전에도 위 갱신 한 번 더 — 다음 세션 stale 방지

## 주의사항

- **IMPORTANT**: 목표·채팅·계정·도구의 상태값을 원인으로 단정하지 않는다. `AGENTS.md` 15절에 따라 관찰/추론과 적용 범위를 구분하고, 사용량·해제 시각·작업 중단을 주장하기 전 각 출처를 실측한다. 설명 오류가 확인되면 즉시 정정한다.
- **IMPORTANT**: 환경변수 하드코딩 절대 금지
- **IMPORTANT**: 서비스 간 직접 DB 접근 금지 → OpenFeign 또는 Kafka
- **IMPORTANT**: Entity에 @Data 금지
- **IMPORTANT**: 기동 순서 Eureka → Config → Gateway → 나머지
- **IMPORTANT**: 새 백엔드 서비스는 Docker 편입 3종(`docker-compose.app.yml` 서비스 블록, `application-docker.yml`, 루트 Dockerfile build.gradle COPY)을 함께 반영
- **IMPORTANT**: 프론트↔백엔드 API 계약 변경 시 백엔드 DTO를 원본으로 프론트 타입·요청 코드·MSW 핸들러를 같은 작업에서 동기화
- **IMPORTANT**: 금액·수량 입력은 UI 검증만 믿지 않는다. DB `DECIMAL(precision, scale)`과 서버 계산/저장 경계를 대조하고 API 서비스에서 반올림 없는 저장 가능성·항목/총액 범위를 검증하며 직접 API 호출 회귀 테스트를 둔다. 저장되는 파생 값(비율·합계·차액)도 입력 극단 조합의 최소·최대를 컬럼 precision과 대조하고 극단값 저장 테스트를 둔다(2026-10-17 마진율 저장 실패 회고)
- **IMPORTANT**: 비동기 처리·부분 추출 API 응답은 PENDING/FAILED의 null 필드를 타입·목록·정렬·필터·MSW에 함께 반영하고, 수동 보정의 상태 전환·경합 방지·기간 검증을 서버에서 보장한다
- **IMPORTANT**: 파일럿/실사용 검증은 풀 Docker 실서비스 모드로 수행. `bootRun`과 MSW 검증은 각각 서비스 단위·목업 검증으로만 기록
- **IMPORTANT**: VPS 배포 런북은 새 파일·이미지 사용 전에 서버 작업 트리 청결, CI 검증된 `origin/main` SHA, 실제 서버 `HEAD` 일치를 확인한다. 단일 브랜치 clone은 `main`을 명시적 refspec으로 fetch한다. `fetch`만 하고 이전 checkout에서 빌드하지 않는다.
- **IMPORTANT**: 공개 포트 개방·인증/권한 변경·VPS 배포·실데이터 입력 전 `docs/SECURITY_OPERATIONS.md`의 보안/인프라 게이트를 실측하고, 보안·인프라 독립 역할(`.claude/agents/`)의 결과를 주 에이전트가 통합한다. 정적 검사와 running 수만으로 공인 TLS·외부 차단·서비스 health를 통과 처리하지 않는다. BuildFlow 관련 프롬프트를 처리한 마지막 단계에서 읽기 전용 보안·인프라 종료 점검을 수행하며, 변경은 기존 승인/PR/배포 절차를 따른다. 예약 heartbeat는 사용하지 않는다.
- **IMPORTANT**: 문서·파일 기능은 원본과 해석 결과를 분리한다. 원본을 AI 결과로 덮어쓰거나 임의로 이름 변경하지 않고, 체크섬·출처·파서/모델 버전·사용자 확정 이력을 보존한다 (`docs/PRODUCT_VISION.md`)
- **IMPORTANT**: 범용 정보 코어 후보는 실제 도메인 두 곳 이상에서 같은 의미로 확인되기 전에 코어로 승격하거나 성급히 추상화하지 않는다. 현재 건설 도메인 완성과 실데이터 검증을 우선한다
- Docker 전체 병렬 빌드가 외부 의존성 TLS/네트워크 오류로 실패하면 코드 실패와 구분한다. 기존 볼륨·데이터를 초기화하지 말고 인프라 기동 후 변경 서비스 이미지를 순차 재빌드해 확인한다.
- docker compose down 사용 (docker stop 금지)

## compact 시 보존

- 현재 작업 서비스명 + 작업 내용
- 수정 파일 목록
- 실패 테스트/에러
- Kafka 이벤트 변경 사항
- 라이프사이클 중 현재 구현 단계
