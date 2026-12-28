# 0001. 接続方式：CORSではなくプロキシ（Vite Proxy）を採用する
- ステータス：マージ済み（決定日 2026-12-17）／ 関連Issue：#9

## コンテキスト
- 現状は、フロント（`localhost:5173`）からバックエンド（`localhost:8080`）へ、CORSで直接アクセスしている（詳細は #9 の現状確認コメント）。
- CORS越しにCookieセッションとCSRFトークンのヘッダーを扱うには、`credentials`・`allowCredentials`・プリフライトの許可がすべて必要になる。
- MISSION 5では、NginxがReactを配信し、VMのIP 1つからアクセスする構成になる予定。

## 決定
- Vite開発サーバーの `server.proxy` で `/api` を `localhost:8080` に転送し、同一オリジンにする。CORS設定（`WebConfig`）は削除する。
- Nginxは、MISSION 2では導入しない。

## 理由
- 最終構成（Nginxのリバースプロキシ）と同じ同一オリジンの形にでき、MISSION 5での変更が小さくなる。
- CORSで直接接続する案は、上記の設定が増えるうえ、MISSION 5で作り直しになるため採用しない。
- Nginxを今入れる案は、開発工数の都合で見送る。同一オリジンという目的は、設定だけで済むVite Proxyで達成できる。

## 結果・影響
- Vite Proxyは開発サーバーでしか動かない。`npm run build` の成果物を配信するには、別途リバースプロキシが必要になる。
- フロントのAPIベースURLは相対パス `/api` に変わる（#10・#11で対応）。

## 見直しのタイミングと変更手順
- ビルド済みのフロントを配信する構成になった時点で見直す（遅くともMISSION 5のNginx導入時）。Nginxに `/api` をバックエンドへ転送する設定を入れ、このADRを新しいADRで置き換える。フロントの `/api` は変えなくてよい。

<sub>written by Claude（Claude Code）, edited by 河口文哉.</sub>
