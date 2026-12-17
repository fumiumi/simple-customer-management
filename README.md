# Customer Management（インフラ構築課題 スタートライン）

React + Spring Boot + PostgreSQL を使用したシンプルな顧客管理システムです。  
このリポジトリは**構築課題のスタートライン**として配布されています。

## 技術構成

| レイヤ | 技術 |
|---|---|
| フロントエンド | React 18 + Vite |
| バックエンド | Spring Boot 3 (Java 17) |
| データベース | PostgreSQL |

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

### 2. バックエンドの起動

Maven Wrapper（`mvnw` / `mvnw.cmd`）を同梱しているため、Maven の事前インストールは不要です（Java 17 のみ必要）。

```bash
cd backend

# macOS / Linux
./mvnw spring-boot:run

# Windows (PowerShell / コマンドプロンプト)
.\mvnw.cmd spring-boot:run
```

バックエンド起動時に `DataInitializer` により、ステータスの初期データ、サンプル顧客データ（15件）、監査ログ画面の動作確認用サンプルデータ（10件）が自動投入されます。各テーブルに既存データが存在する場合は、対応する初期データの投入をスキップします。

監査ログのサンプルデータは、認証機能が未実装の段階でのUI動作確認を目的としています。

### 3. フロントエンドの起動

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

※ フロントエンドの API 接続先は `frontend/src/config.js` で管理しています。デフォルトは `http://localhost:8080/api` で、環境変数 `VITE_API_BASE_URL`（例: `/api`）で上書き可能です。

### 確認

- フロントエンド: `http://localhost:5173`
- バックエンド API: `http://localhost:8080/api/customers`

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
