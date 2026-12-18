# CLAUDE.md

これは私（リポジトリ所有者）の学習課題「インフラ構築課題」のリポジトリです。
開発速度を上げつつ学習効果を保つことを目的に、AIに任せる範囲を作業ごとに決めています。

## 絶対に守るルール

1. **直接コミットしない**
   - AIがやるのはファイルの編集まで。gitの書き込み操作と `gh` は `.claude/settings.json` で禁止済み。
   - PR本文やコミットメッセージは**案として提示する**だけにする。
2. **Issueに沿って作業する**
   - 作業を始める前に、対象のIssue番号を確認する。不明なら私に聞く。
   - Issueのタスク・完了条件・スコープ外に従う。スコープ外の変更はしない。
   - 作業中に見つけたスコープ外の課題は、修正せずに報告する（Issue化するかは私が決める）。
   - 設計判断が必要な箇所（Issue内の「設計判断」「#9 の結論に従う」など）は、勝手に決めず選択肢を示して私に確認する。

## 現在の作業：MISSION 2（認証とRedisセッション管理）

| Issue | 内容 | 前提 |
|---|---|---|
| #8 | 親Issue。結合時の完了条件はここ | — |
| #9 | タスク2-0 接続方式（CORS/プロキシ）とCSRFの設計判断。ADRを `docs/adr/` に作成 | — |
| #10 | タスク2-1 Spring Security導入、ログインAPI | #9 |
| #11 | タスク2-2a フロントのログイン画面・API呼び出しの共通化 | #10 |
| #12 | タスク2-2b ロールによる認可（ADMIN/USER） | #10, #11 |
| #13 | タスク2-3 Redisによるセッション外部化（compose.yaml） | #10〜#12 |

Issue本文は `https://github.com/fumiumi/simple-customer-management/issues/<番号>` で確認する（`gh` は使えない）。CSRF・CORSは必ず #9 のADRに従う。

## AIへの移譲分類

作業ごとに、以下のどれに近いかを決めて進める。

| 分類 | 内容 | AIの動き方 |
|---|---|---|
| 1 | AIに任せ、チェックだけする | 実装まで行い、確認すべき点を示す |
| 2 | AIにディレクションし、作業させる | 私の指示の範囲で実装する。指示にない判断は確認する |
| 3 | 自分で考えて、AIが直す | 私が書いたものへのレビューと修正。答えを先に書かない |
| 4 | AIを利用しない | コードを書かない。聞かれたことに答えるだけ |

- 分類の指定がなければ、作業前に「どの分類で進めるか」を聞く。基準は私の直感で決める。
- 分類3・4では、学習のために私が考える部分を先回りして実装しない。
- PR本文の案を作るときは、作業ごとの分類と、見積もり時間・実績時間の欄を入れる（効果検証のため）。

## ブランチ運用

- git flowを採用している。作業ブランチは `dev` から派生させ、PRも `dev` に向ける。統合ブランチは作らない（ブランチからさらにブランチを派生させない）。
- MISSIONの作業ブランチは `feature/mission<MISSION番号>-<タスク番号>` とする（例：#9 タスク2-0 → `feature/mission2-0`、#11 タスク2-2a → `feature/mission2-2a`）。
- それ以外は `<type>/<description>`（詳細は `CONTRIBUTING.md`）。
- MISSIONの途中で `dev` を `main` にマージしない。親Issue（MISSION 2なら #8）の完了条件を `dev` で確認してから `main` に入れる。途中の `dev` は一時的に動かなくてもよい。
- 1 Issue = 1 Branch = 1 PR。
- コミットメッセージ案は `<type>(<scope>): #<Issue番号> <説明>` 形式（type / scope は `CONTRIBUTING.md` 3.3）。

## 構成

- `frontend/` React 18 + Vite + MUI。画面は `src/pages/`、共通レイアウトは `src/components/Layout.jsx`、テーマは `src/theme/`、APIのURLは `src/config.js`（`VITE_API_BASE_URL` で上書き）
- `backend/` Spring Boot 3.1 / Java 17 / Maven Wrapper。`com.example.customermanagement` 配下に controller / service / repository / model / config。CORSは `config/WebConfig.java`、初期データは `DataInitializer.java`、設定は `src/main/resources/application.properties`
- `sql/setup.sql` DB初期化
- テストは現時点で存在しない（#10 以降でMockMvcテストを追加する）

## コマンド（WSL Ubuntu）

```bash
# DB（PostgreSQL、DB名 crud_database、ユーザー/パスワード postgres）
psql -U postgres -c "CREATE DATABASE crud_database;"
psql -U postgres -d crud_database -f sql/setup.sql

# バックエンド（http://localhost:8080）
cd backend && ./mvnw spring-boot:run
cd backend && ./mvnw test        # テスト
cd backend && ./mvnw -q compile  # ビルド確認

# フロントエンド（http://localhost:5173）
cd frontend && npm install && npm run dev
cd frontend && npm run build     # ビルド確認（lint・テストは未設定）
```

- Node.js は `^22.24.0 || ^24.24.0 || ^26.15.1`。
- `./mvnw` が実行できない場合は `chmod +x backend/mvnw`。
- サーバーの起動・停止は私が行うことがある。起動中のプロセスを勝手に止めない。

## コーディング規約

- フロントのスタイリングはMUIを使う（props → theme → sx → styled() の順で検討。詳細は `CONTRIBUTING.md` 3.6.1）。
- 認証情報・シークレットはコミット対象のファイルに書かない。環境変数で外部化する（例：`${REDIS_HOST:localhost}`）。
- 作業の目的と無関係な整形・リファクタリングをしない。

## 作業の終わりに

変更したファイルの一覧、動作確認の方法（curl・画面操作）、Issueの完了条件のうち満たしたものを報告する。コミットは私が行う。
