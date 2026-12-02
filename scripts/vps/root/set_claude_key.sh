#!/usr/bin/env bash
# 사진 견적 판독용 Claude API 키를 운영 .env에 넣고 견적 서비스만 다시 띄운다(root 1회 실행).
#
#   sudo bash /opt/buildflow/scripts/vps/root/set_claude_key.sh
#
# - 키는 화면에 표시하지 않고 입력받으며(read -s), 명령행·로그·셸 기록에 남기지 않는다.
# - .env의 소유자·권한(root 0600)을 유지한 채 CLAUDE_API_KEY 한 줄만 바꾼다(없으면 추가).
# - 빈 값을 입력하면 키를 지워 사진 판독에서 Claude를 끈다.
# - estimate-service만 새 환경변수로 재생성하고(이미지 재빌드 없음), 컨테이너 안 키 길이로 반영을 확인한다.
# 키를 넣으면 올린 견적 사진(거래처·금액 포함)이 Anthropic API로 전송된다.
set -euo pipefail
umask 077

REPO=/opt/buildflow
ENV_FILE=$REPO/.env
HOST_FILE=/etc/buildflow/public_host

fail() { echo "중단: $*" >&2; exit 1; }
[ "$(id -u)" = 0 ] || fail "root(sudo)로 실행한다"
[ -f "$ENV_FILE" ] || fail "$ENV_FILE 이 없다"
[ -r "$HOST_FILE" ] || fail "$HOST_FILE 이 없다"
PUBLIC_HOST=$(tr -d '[:space:]' < "$HOST_FILE")
export PUBLIC_HOST

printf 'Claude API 키를 붙여 넣고 Enter (입력은 보이지 않음, 빈 값이면 키 삭제): '
IFS= read -rs KEY
echo
KEY=$(printf '%s' "$KEY" | tr -d '[:space:]')
if [ -n "$KEY" ] && [[ ! "$KEY" =~ ^sk-ant-[A-Za-z0-9_-]+$ ]]; then
  fail "sk-ant- 로 시작하는 키 형식이 아니다"
fi

# 원래 소유자·권한을 유지하며 같은 디렉터리의 임시 파일에 쓴 뒤 교체한다.
OWNER=$(stat -c '%u:%g' "$ENV_FILE")
MODE=$(stat -c '%a' "$ENV_FILE")
TMP=$(mktemp "$REPO/.env.tmp.XXXXXX")
trap 'rm -f "$TMP"' EXIT
grep -v '^CLAUDE_API_KEY=' "$ENV_FILE" > "$TMP" || true
printf 'CLAUDE_API_KEY=%s\n' "$KEY" >> "$TMP"
chown "$OWNER" "$TMP"
chmod "$MODE" "$TMP"
mv "$TMP" "$ENV_FILE"
trap - EXIT
unset KEY

cd "$REPO"
C=(docker compose -f docker-compose.yml -f docker-compose.app.yml -f docker-compose.vps.yml -f docker-compose.public.yml)
"${C[@]}" up -d --no-build --no-deps estimate-service
for _ in $(seq 1 60); do
  docker logs buildflow-estimate 2>&1 | grep -q 'Started EstimateServiceApplication' && break
  sleep 2
done
LEN=$(docker exec buildflow-estimate sh -c 'printf %s "${CLAUDE_API_KEY:-}" | wc -c')
echo "estimate-service 재기동 완료. 컨테이너의 키 길이: ${LEN}자 (0이면 Claude 사용 안 함)"
