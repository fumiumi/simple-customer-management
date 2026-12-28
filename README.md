# Customer Management（インフラ構築課題 スタートライン）

React + Spring Boot + PostgreSQL を使用したシンプルな顧客管理システムです。  
このリポジトリは**構築課題のスタートライン**として配布されています。

## 技術構成

| レイヤ | 技術 |
|---|---|
| フロントエンド | React 18 + Vite |
| バックエンド | Spring Boot 3 (Java 17) |
| データベース | PostgreSQL |
| セッションの保存先 | Redis（Docker Compose で起動） |

## 現在の機能

- 顧客一覧・検索・ページング・ソート・登録・編集・削除（CRUD）
- ダッシュボード
- ユーザー管理（CRUD）
- ステータス管理（CRUD）
- 監査ログ一覧表示

※ 初期状態では認証機能・Redisセッション管理・MUIデザイン・コンテナ設定は未実装です。

## ローカル起動手順

### 1. データベース作成・初期化

PostgreSQL に `crud_database` を作成し、初期テーブルをセットアップします：

```bash
psql -U postgres -c "CREATE DATABASE crud_database;"
psql -U postgres -d crud_database -f sql/setup.sql
```

※ バックエンドの接続先設定は `backend/src/main/resources/application.properties` にあります（デフォルト: `localhost:5432/crud_database`, ユーザー/パスワード: `postgres`）。

### 2. Redis の起動

ログインのセッションは Redis に保存します。Redis はコンテナで動かすため、Docker（Docker Compose を含む）の事前インストールが必要です。

```bash
# リポジトリのルートで実行する
docker compose up -d

# 起動の確認（PONG と表示されれば成功）
docker compose exec redis redis-cli ping
```

- Linux で権限エラーになる場合は、`sudo` を付けて実行してください。
- 6379 番ポートを使用します。使用中の場合は、そのポートを使っているプログラムを停止してください。
- Redis が起動していないと、バックエンドは起動しますが、ログインできません。
- セッションは永続化していません。Redis を停止・再起動すると消えるため、再ログインが必要です。
- 停止するには `docker compose down` を実行します。

※ 接続先のホストは環境変数 `REDIS_HOST` で変更できます（デフォルト: `localhost`）。

### 3. バックエンドの起動

Maven Wrapper（`mvnw` / `mvnw.cmd`）を同梱しているため、Maven の事前インストールは不要です（Java 17 のみ必要）。

#### 認証機能の導入前に作成したユーザーを削除する

認証機能の導入前にユーザー管理画面で登録したユーザーは、パスワードが平文のまま保存されています。平文のパスワードが DB に残るのは危険で、またこのユーザーではログインできないため、削除を推奨します。`admin`・`user` が平文で残っていると、次の初期ユーザーも作成されません。

```bash
# 対象のユーザーを確認する（BCrypt のハッシュは $2 で始まる）
psql -h localhost -U postgres -d crud_database -c "SELECT id, name FROM login_users WHERE password NOT LIKE '\$2%';"

# 確認したユーザーの ID を指定して削除する
psql -h localhost -U postgres -d crud_database -c "DELETE FROM login_users WHERE id IN ('対象のID');"
```

#### 初期ユーザーを作成する（初回起動時）

バックエンドの起動時に、ログイン用の初期ユーザーを作成します。パスワードはリポジトリに書かず、環境変数で渡します。

| ID | 名前 | ロール | パスワードの環境変数 |
|---|---|---|---|
| `admin` | 初期管理者 | ADMIN | `INITIAL_ADMIN_PASSWORD` |
| `user` | 初期ユーザー | USER | `INITIAL_USER_PASSWORD` |

初回は、次の「起動する」のコマンドの代わりに、環境変数を付けたコマンドで起動します。

```bash
cd backend

# macOS / Linux
INITIAL_ADMIN_PASSWORD='<admin のパスワード>' INITIAL_USER_PASSWORD='<user のパスワード>' ./mvnw spring-boot:run

# Windows (PowerShell)
$env:INITIAL_ADMIN_PASSWORD = '<admin のパスワード>'; $env:INITIAL_USER_PASSWORD = '<user のパスワード>'; .\mvnw.cmd spring-boot:run
```

- パスワードはビルド時ではなく起動時に読み込まれ、BCrypt でハッシュ化して DB に保存されます。
- 同じ ID のユーザーが既にいる場合は作成しません（パスワードも変わりません）。2回目以降の起動では環境変数は不要です。
- 環境変数が未設定の場合、そのユーザーは作成されず、起動ログに「環境変数 INITIAL_ADMIN_PASSWORD が未設定のため、初期ユーザー「admin」を作成しませんでした」と警告が出ます。
- このコマンドはパスワードごとシェルの履歴に残ります。Ubuntu の bash の既定設定では、先頭に空白を入れたコマンドは履歴に残りません。PowerShell では、設定した環境変数がターミナルを閉じるまで残ります。

初回起動時に環境変数を設定し忘れた場合は、環境変数を設定して再起動してください。

#### 起動する

```bash
cd backend

# macOS / Linux
./mvnw spring-boot:run

# Windows (PowerShell / コマンドプロンプト)
.\mvnw.cmd spring-boot:run
```

バックエンド起動時に `DataInitializer` により、ステータスの初期データ、サンプル顧客データ（15件）、監査ログ画面の動作確認用サンプルデータ（10件）が自動投入されます。各テーブルに既存データが存在する場合は、対応する初期データの投入をスキップします。

監査ログのサンプルデータは、認証機能が未実装の段階でのUI動作確認を目的としています。

### 4. フロントエンドの起動

Node.jsおよびnpmの事前インストールが必要です。

セキュリティ上の理由から、以下のバージョン以降を使用してください。ただし、同一メジャーバージョン内に限ります。

| メジャーバージョン | 最低バージョン |
| --- | --- |
| 22.x | 22.24.0 |
| 24.x | 24.24.0 |
| 26.x | 26.15.0 |

バージョン要件は `frontend/package.json` で管理しています。要件を満たさない場合、npmの対応するコマンドの実行時に警告が表示されます。

Node.jsのバージョン確認：

```bash
node -v
```

依存ライブラリをインストールし、開発サーバーを起動します。

```bash
cd frontend
npm install
npm run dev
```

フロントエンドは API を `/api`（画面と同じオリジン）に送り、Vite の開発サーバーが `http://localhost:8080` に転送します（設計は `docs/adr/0001-CORSからVite-Proxyへの移行.md` を参照）。

- 転送先は `frontend/vite.config.js` の `server.proxy` で設定しています。
- `/api` は `frontend/src/config.js` の既定値で、環境変数 `VITE_API_BASE_URL` で上書きできます。ただし、バックエンドは CORS を許可していないため、別オリジンの URL を指定しても動作しません。
- この転送は Vite のサーバーの機能です。`npm run build` の成果物を Vite 以外のサーバーで配信する場合は、別途リバースプロキシが必要です。

### 確認

- フロントエンド: `http://localhost:5173`
- バックエンド API: `http://localhost:8080/api/customers`（ログインが必要。未ログインでは 401 になります）

### ログイン

ログイン認証には ID とパスワードを使用し、認証状態はセッション Cookie で維持します。セッションは、30 分間 API へのリクエストがないと期限切れになります（`application.properties` の `spring.session.timeout`）。また、CSRF 対策として CSRF トークンを使用します（設計は `docs/adr/` を参照）。

#### 画面からのログイン

1. バックエンドとフロントエンドを起動し、`http://localhost:5173` を開きます。未ログインの場合は、ログイン画面が表示されます。
2. 「初期ユーザーを作成する」で設定した ID（`admin` または `user`）とパスワードを入力します。成功すると、ダッシュボードが表示されます。
3. ログアウトするには、サイドバーの「ログアウト」を押します。画面の幅が狭い場合は、左上のメニューボタンからサイドバーを開きます。

操作中にログイン画面に戻った場合は、もう一度ログインしてください。セッションの期限切れのほか、別のタブでのログアウトや Redis の再起動でも、ログインが必要になります。バックエンドを再起動しても、ログイン状態は保たれます。

#### ロールによる権限

使える機能は、ユーザーのロールによって異なります。

| 画面 | API（配下のパスを含む） | ADMIN | USER |
|---|---|---|---|
| ダッシュボード | `/api/dashboard` | ○ | ○ |
| 顧客管理 | `/api/customers` | ○ | ○ |
| ユーザー管理 | `/api/users` | ○ | × |
| ステータス管理 | `/api/statuses` | ○ | × |
| 監査ログ | `/api/audit-logs` | ○ | × |

- USER でログインすると、使えない画面のメニューは表示されません。API を直接呼んだ場合も、バックエンドが拒否します。
- ロールを変更しても、ログイン中のユーザーの権限は変わりません。再ログインすると反映されます。

#### API

| 操作 | リクエスト | 成功 | 失敗 |
|---|---|---|---|
| CSRF トークンの取得 | `GET /api/csrf` | 200（`token`, `headerName` などを含む JSON） | — |
| ログイン | `POST /api/login`（フォーム形式で `id`, `password`。`X-CSRF-TOKEN` ヘッダーが必要） | 204 | 401（ID・パスワードの誤り）、403（CSRF トークンの誤り） |
| ログインユーザーの取得 | `GET /api/me` | 200（`id`, `name`, `role`） | 401 |
| ログアウト | `POST /api/logout`（`X-CSRF-TOKEN` ヘッダーが必要） | 204 | 403（CSRF トークンの誤り） |

- POST・PUT・DELETE には `X-CSRF-TOKEN` ヘッダーが必要です。誤っている場合は 403 と `{"code":"CSRF_INVALID"}` が返ります。
  - CSRF トークンの確認はログインの確認より先に行われるため、未ログインでもトークンが誤っていれば 403 です。
- 未ログインで `/api/csrf`・`/api/login`・`/api/logout` 以外の API を呼ぶと、401 になります（POST・PUT・DELETE は CSRF トークンが正しい場合）。
- USER が ADMIN 限定の API を呼ぶと、403 と `{"code":"FORBIDDEN"}` が返ります（POST・PUT・DELETE は CSRF トークンが正しい場合）。
- `/api/logout` は、未ログインでも CSRF トークンが正しければ 204 を返します。
- ログインに成功すると CSRF トークンが変わります。ログイン後は `/api/csrf` でトークンを取り直してください。

#### curl での確認（macOS / Linux）

`scripts/login.sh` は、CSRF トークンの取得 → ログイン → ログイン後の CSRF トークンの取得をまとめて行います。Cookie は `/tmp/scm-cookies.txt` に保存され、標準出力にはログイン後の CSRF トークンだけが出ます。

```bash
# リポジトリのルートで実行する。admin でログインし、ログイン後の CSRF トークンを TOKEN に入れる
# user でログインする場合は LOGIN_ID=user を追加する
TOKEN=$(LOGIN_PASSWORD='<パスワード>' scripts/login.sh)

# GET は Cookie だけでよい
curl -b /tmp/scm-cookies.txt http://localhost:8080/api/me

# POST・PUT・DELETE は X-CSRF-TOKEN ヘッダーも付ける
curl -b /tmp/scm-cookies.txt -H "X-CSRF-TOKEN: $TOKEN" -X POST -i http://localhost:8080/api/logout
```

その他の設定（ログイン ID、バックエンドの URL、Cookie の保存先）は `scripts/login.sh` の先頭のコメントを参照してください。

---

## 課題の進め方

| MISSION | 内容 |
|---|---|
| **MISSION 1** | MUI を導入して UI 刷新 |
| **MISSION 2** | ログイン認証と Redis セッション管理の実装 |
| **MISSION 3** | Azure 上のアーキテクチャ設計 |
| **MISSION 4** | Azure インフラの調達と DB 構築 |
| **MISSION 5** | Kubernetes によるコンテナ化とデプロイ |

課題の詳細は配布された課題シートを参照してください。
