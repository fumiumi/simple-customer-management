# セットアップガイド

このプロジェクトをローカル環境でセットアップして実行するための手順です。

## 前提条件

- Node.js 18.x 以上
- Java 17 以上（Maven は同梱の Maven Wrapper を使用するためインストール不要）
- PostgreSQL 13 以上
- Git

## 1. データベースのセットアップ

PostgreSQL に接続して `crud_database` を作成し、初期化スクリプトを実行します：

```bash
psql -U postgres -c "CREATE DATABASE crud_database;"
psql -U postgres -d crud_database -f sql/setup.sql
```

または、`psql` に接続後に以下を実行します：

```sql
CREATE DATABASE crud_database;
\c crud_database
\i sql/setup.sql
```

## 2. Backend のセットアップ

```bash
cd backend

# macOS / Linux
./mvnw spring-boot:run

# Windows (PowerShell / コマンドプロンプト)
.\mvnw.cmd spring-boot:run
```

### 起動確認
- `http://localhost:8080/` にアクセスして API ステータス JSON が返ることを確認
- `http://localhost:8080/api/customers` にアクセスして顧客一覧 JSON が表示されることを確認

## 3. Frontend のセットアップ

```bash
cd frontend
npm install
npm run dev
```

### 起動確認
- `http://localhost:5173` にアクセス
- 顧客管理 UI が表示され、サンプル顧客データが読み込まれることを確認

※ API 接続先は `frontend/src/config.js` で定義されており、環境変数 `VITE_API_BASE_URL` で変更できます（デフォルト: `http://localhost:8080/api`）。

## 主な API エンドポイント

| メソッド | エンドポイント | 説明 |
|---------|---------------|------|
| GET | `/api/customers` | すべての顧客を取得 |
| GET | `/api/customers/page` | 検索・ソート・ページング付き顧客一覧を取得 |
| GET | `/api/customers/{id}` | 特定の顧客を取得 |
| POST | `/api/customers` | 新しい顧客を作成 |
| PUT | `/api/customers/{id}` | 顧客を更新 |
| DELETE | `/api/customers/{id}` | 顧客を削除 |
| GET / POST / PUT / DELETE | `/api/users` | ユーザー管理 |
| GET / POST / PUT / DELETE | `/api/statuses` | ステータス管理 |
| GET | `/api/dashboard` | ダッシュボード集計 |
| GET | `/api/audit-logs` | 監査ログ一覧 |

## トラブルシューティング

### Frontend
- `npm: command not found` → Node.js をインストール
- API 通信エラー → バックエンドが `http://localhost:8080` で起動しているか、CORS 設定（`WebConfig.java`）を確認

### Backend
- データベース接続エラー → PostgreSQL が起動していること、`crud_database` が作成済みであること、`application.properties` の接続情報を確認
- `JAVA_HOME` エラー → `JAVA_HOME` に JDK 17 のルートディレクトリを設定

## ファイル構成

```
simple-customer-management/
├── frontend/                   # React + Vite プロジェクト
│   ├── src/
│   │   ├── components/         # 共通レイアウトコンポーネント
│   │   ├── pages/              # 各画面コンポーネント
│   │   └── config.js           # API ベース URL 設定
│   ├── package.json
│   └── vite.config.js
├── backend/                    # Spring Boot プロジェクト
│   ├── src/main/java/...       # Controller / Service / Repository / Model
│   ├── src/main/resources/
│   │   └── application.properties
│   ├── .mvn/wrapper/           # Maven Wrapper 設定
│   ├── mvnw / mvnw.cmd         # Maven Wrapper (Mac/Linux/Windows)
│   └── pom.xml
├── sql/                        # データベース初期化スクリプト
│   └── setup.sql
├── README.md                   # プロジェクト概要
└── SETUP.md                    # セットアップガイド
```
