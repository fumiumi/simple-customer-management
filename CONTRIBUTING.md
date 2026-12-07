# Contributing Guide

## 1. 概要

本ドキュメントは、本リポジトリにおける開発戦略、共通ルール、および作業手順を定義する。
開発プロセスの標準化、変更の追跡可能性の確保、およびコードの品質維持を目的とする。

## 2. ブランチ設計

### 2.1. ブランチ管理戦略

- 簡略化した Git-flow を採用する。
- 本番環境の運用を目的としたブランチは設けず、`main` を安定版の管理、`dev` を開発内容の統合に使用する。
- GitHubのデフォルトブランチを`dev`とする。

### 2.2. ブランチの種類

| ブランチ名 | 目的 | 寿命 |
|---|---|---|
| `main` | 安定版・成果物の管理 | 永続 |
| `dev` | 開発内容の統合 | 永続 |
| `feature/*` | 機能追加・改修 | 一時的 |
| `fix/*` | 不具合修正 | 一時的 |
| `docs/*` | ドキュメントの作成・更新 | 一時的 |
| `chore/*` | 開発環境・設定の整備 | 一時的 |

### 2.3. ブランチの命名規則

作業ブランチは以下の形式で命名する。

```
<type>/<description>
```

- 小文字の英数字を使用する。
- 単語の区切りにはハイフンを使用する。
- 作業の目的を簡潔に表現する。

例:

- `feature/mission-1`
- `fix/customer-validation`
- `docs/setup-dev-strategy`
- `chore/setup-github-workflow`

### 2.4. ブランチのライフサイクル

- 作業ブランチは原則として最新の `dev` から派生させる。
- 一つのブランチでは一つの目的を扱う。
- 作業完了後は Pull Request を通して `dev` に統合する。
- マージ済みの作業ブランチは削除する。
- `main` には動作確認済みの安定した成果物を統合する。

### 2.5. マージ戦略

ローカルでは、作業ブランチを`dev`から派生させて作成する。

```
git fetch origin
git switch -c <branch-name> origin/dev
git push -u origin <branch-name>
```

マージには毎回Pull Requestを作成する。

マージ後は、ブランチを削除する。

```
git branch -d <branch-name>
git push origin --delete <branch-name>
```

## 3. 開発ガイド

## 4. ワークフロー
