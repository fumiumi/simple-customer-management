import { API_BASE_URL } from '../config'

const CSRF_HEADER_NAME = 'X-CSRF-TOKEN'
const CSRF_URL = `${API_BASE_URL}/csrf`
const LOGIN_URL = `${API_BASE_URL}/login`
const LOGOUT_URL = `${API_BASE_URL}/logout`
const ME_URL = `${API_BASE_URL}/me`   // App.jsx でも使う

// CSRFトークンはメモリだけに持つ（localStorageには保存しない）。ADR 0002
let csrfToken = null

/**
 * /api/csrf からCSRFトークンを取得して保持する。
 * 呼び出すのは、アプリの初期化時・ログインの送信直前・ログイン成功後（ADR 0002）。
 */
async function fetchCsrfToken() {
  const response = await fetch(CSRF_URL)

  if (!response.ok) {
    throw new Error('CSRFトークンの取得に失敗しました')
  }

  const data = await response.json()
  csrfToken = data.token
}

/**
 * fetch と同じ引数で呼べるAPI呼び出し。GET以外にはCSRFトークンのヘッダーを付ける。
 * 401 は処理せずにそのまま返す（各画面の onUnauthorized で扱う）。
 * CSRFトークンの誤り（403 CSRF_INVALID）のときは、ログイン状態を確かめて、
 * - 未ログイン（セッション切れ）なら、401 の応答を返す
 * - ログイン中なら、トークンを取り直して Error を投げる
 * 権限不足（403 FORBIDDEN）のときは、Error を投げる。
 */
async function apiFetch(url, options = {}) {
  const method = (options.method ?? 'GET').toUpperCase()

  const requestOptions = method === 'GET'
    ? options
    : { ...options, headers: { ...options.headers, [CSRF_HEADER_NAME]: csrfToken } }

  const response = await fetch(url, requestOptions)

  if (response.status === 403) {
    // 呼び出し側が本文を読めるように、複製を読む。本文がJSONでなければ null にする
    const body = await response.clone().json().catch(() => null)

    if (body?.code === 'FORBIDDEN') {
      throw new Error('管理者権限が必要です')
    }

    if (body?.code === 'CSRF_INVALID') {
      const meResponse = await fetch(ME_URL)

      if (meResponse.status === 401) {
        return meResponse
      }

      await fetchCsrfToken()
      throw new Error('操作を完了できませんでした。もう一度操作してください')
    }
  }

  return response
}

/**
 * ログインする。成功したら true、IDかパスワードが誤っていたら false を返す。
 * 送信直前と成功後に、CSRFトークンを取得する（ADR 0002）。
 * 成功後に取り直すのは、ログイン成功時にサーバーが古いトークンを破棄するため。
 */
async function login(id, password) {
  await fetchCsrfToken()

  // URLSearchParams を body にすると、フォーム形式（application/x-www-form-urlencoded）で送られる
  const response = await fetch(LOGIN_URL, {
    method: 'POST',
    headers: { [CSRF_HEADER_NAME]: csrfToken },
    body: new URLSearchParams({ id, password }),
  })

  if (response.status === 401) {
    return false
  }

  if (!response.ok) {
    throw new Error('ログインに失敗しました。時間をおいてもう一度お試しください')
  }

  await fetchCsrfToken()
  return true
}

/**
 * ログアウトする。401 はすでにログアウト済みという意味なので、成功と同じに扱う。
 */
async function logout() {
  const response = await apiFetch(LOGOUT_URL, {
    method: 'POST',
  })

  if (response.status === 401) {
    return
  }

  if (!response.ok) {
    throw new Error('ログアウトに失敗しました。時間をおいてもう一度お試しください')
  }
}

export { fetchCsrfToken, apiFetch, login, logout, ME_URL }
