#!/usr/bin/env bash
# ログインして、セッションCookieとログイン後のCSRFトークンを用意する（動作確認用）。
#
# 使い方:
#   TOKEN=$(LOGIN_PASSWORD='パスワード' scripts/login.sh)
#   curl -b /tmp/scm-cookies.txt http://localhost:8080/api/customers
#   curl -b /tmp/scm-cookies.txt -H "X-CSRF-TOKEN: $TOKEN" -X DELETE http://localhost:8080/api/customers/1
#
# 環境変数:
#   LOGIN_PASSWORD  パスワード（必須）
#   LOGIN_ID        ログインID（既定値: admin）
#   API_BASE_URL    バックエンドのURL（既定値: http://localhost:8080）
#   COOKIE_JAR      Cookieの保存先（既定値: /tmp/scm-cookies.txt）
#
# 標準出力にはログイン後のCSRFトークンだけを出す。進み具合とエラーは標準エラー出力に出す。

set -euo pipefail

: "${LOGIN_PASSWORD:?環境変数 LOGIN_PASSWORD を設定してください}"
LOGIN_ID="${LOGIN_ID:-admin}"
API_BASE_URL="${API_BASE_URL:-http://localhost:8080}"
COOKIE_JAR="${COOKIE_JAR:-/tmp/scm-cookies.txt}"

# /api/csrf を呼び、応答のJSONからトークンを取り出す
fetch_csrf_token() {
    curl -sS -f -b "$COOKIE_JAR" -c "$COOKIE_JAR" "$API_BASE_URL/api/csrf" \
        | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'
}

# 前回のセッションを持ち越さないよう、Cookieを空にしてから始める
rm -f "$COOKIE_JAR"

echo "1/3 ログイン前のCSRFトークンを取得" >&2
token=$(fetch_csrf_token)

echo "2/3 ${LOGIN_ID} でログイン" >&2
# パスワードは標準入力から渡す。コマンドの引数に書くと、ps などで他から見えるため
status=$(printf '%s' "$LOGIN_PASSWORD" | curl -sS -o /dev/null -w '%{http_code}' \
    -b "$COOKIE_JAR" -c "$COOKIE_JAR" \
    -H "X-CSRF-TOKEN: $token" \
    --data-urlencode "id=$LOGIN_ID" \
    --data-urlencode "password@-" \
    "$API_BASE_URL/api/login")

if [ "$status" != "204" ]; then
    echo "ログインに失敗しました（HTTP $status）" >&2
    exit 1
fi

echo "3/3 ログイン後のCSRFトークンを取得（ログイン成功時に古いトークンは破棄されるため）" >&2
fetch_csrf_token

echo "完了。Cookie: $COOKIE_JAR" >&2
