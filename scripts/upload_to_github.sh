#!/usr/bin/env sh
# Загрузка всех файлов проекта в GitHub через Contents API.
#
# Использование (на ПК, нужны curl и base64):
#   GITHUB_TOKEN=ghp_xxx sh scripts/upload_to_github.sh
#
# Переменные:
#   GITHUB_TOKEN  — обязателен (классический PAT: scope repo + workflow,
#                   либо fine-grained: Contents write + Workflows write)
#   GITHUB_OWNER  — по умолчанию ogur4ik478-cyber
#   GITHUB_REPO   — по умолчанию GhastlyStore
#   GITHUB_BRANCH — по умолчанию default_branch репозитория
#
# Внимание: файл workflow (.github/workflows/build.yml) требует scope
# "workflow" у классического токена, иначе GitHub вернёт ошибку.

set -eu

OWNER="${GITHUB_OWNER:-ogur4ik478-cyber}"
REPO="${GITHUB_REPO:-GhastlyStore}"
TOKEN="${GITHUB_TOKEN:-}"
BRANCH="${GITHUB_BRANCH:-}"

if [ -z "$TOKEN" ]; then
    echo "Ошибка: задайте GITHUB_TOKEN" >&2
    exit 1
fi

API="https://api.github.com/repos/$OWNER/$REPO"
AUTH="Authorization: Bearer $TOKEN"
UA="User-Agent: GhastlyStore-uploader"
ACCEPT="Accept: application/vnd.github+json"
VER="X-GitHub-Api-Version: 2022-11-28"

cd "$(dirname "$0")/.."

if [ -z "$BRANCH" ]; then
    BRANCH=$(curl -sS -H "$AUTH" -H "$UA" -H "$ACCEPT" "$API" \
        | grep -o '"default_branch":[[:space:]]*"[^"]*"' \
        | head -n 1 | cut -d'"' -f4)
    [ -n "$BRANCH" ] || BRANCH="main"
fi

echo "Репозиторий: $OWNER/$REPO, ветка: $BRANCH"

find . -type f ! -path './.git/*' | sed 's|^\./||' | sort | while IFS= read -r file; do
    encoded=$(base64 < "$file" | tr -d '\n')
    urlpath=$(printf '%s' "$file" | sed 's/ /%20/g')

    sha=$(curl -sS -H "$AUTH" -H "$UA" -H "$ACCEPT" \
        "$API/contents/$urlpath?ref=$BRANCH" \
        | grep -o '"sha":[[:space:]]*"[0-9a-f]*"' \
        | head -n 1 | cut -d'"' -f4)

    if [ -n "$sha" ]; then
        payload=$(printf '{"message":"Update %s","content":"%s","sha":"%s","branch":"%s"}' \
            "$file" "$encoded" "$sha" "$BRANCH")
    else
        payload=$(printf '{"message":"Add %s","content":"%s","branch":"%s"}' \
            "$file" "$encoded" "$BRANCH")
    fi

    response=$(printf '%s' "$payload" | curl -sS -X PUT \
        -H "$AUTH" -H "$UA" -H "$ACCEPT" -H "$VER" \
        -H "Content-Type: application/json" \
        --data-binary @- "$API/contents/$urlpath" \
        -w '\n%{http_code}')
    code=$(printf '%s\n' "$response" | tail -n 1)
    body=$(printf '%s\n' "$response" | sed '$d')

    case "$code" in
        200|201) echo "OK  $code $file" ;;
        *)
            echo "ERR $code $file" >&2
            printf '%s\n' "$body" >&2
            ;;
    esac
done
