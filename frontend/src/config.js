// ローカル開発時は http://localhost:8080/api を使用します。
// コンテナ化・Nginx リバースプロキシ構成にする場合は環境変数 VITE_API_BASE_URL（例: /api）で上書きできます。
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api'
