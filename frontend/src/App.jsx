import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress' 
import { apiFetch, fetchCsrfToken, logout, ME_URL} from './api/client'
import Layout from './components/Layout'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import CustomerPage from './pages/CustomerPage'
import CustomerFormPage from './pages/CustomerFormPage'
import UserPage from './pages/UserPage'
import StatusPage from './pages/StatusPage'
import AuditLogPage from './pages/AuditLogPage'

function App() {
  // ログイン中のユーザー（/api/me の応答）。未ログインなら null
  const [loginUser, setLoginUser] = useState(null)
  // 起動時のログイン状態の確認が終わるまでは、ログイン画面も一覧も出さない
  const [authChecked, setAuthChecked] = useState(false)
  // ログイン画面に出す案内（セッション切れなど）
  const [loginMessage, setLoginMessage] = useState('')
  // ログアウトに失敗したときのエラー。ログイン中の画面の上に出す
  const [logoutError, setLogoutError] = useState('')
  const [selectedMenu, setSelectedMenu] = useState('dashboard')
  const [editingCustomerId, setEditingCustomerId] = useState(null)
  const [customerMessage, setCustomerMessage] = useState('')

  useEffect(() => {
    initializeAuth()
  }, [])

  // 起動時（再読み込みを含む）に、CSRFトークンを取得し、ログイン中かどうかを /api/me で確かめる
  async function initializeAuth() {
    try {
      await fetchCsrfToken()
      await loadLoginUser()
    } catch {
      setLoginMessage('サーバーに接続できませんでした。時間をおいて再読み込みしてください')
    } finally {
      setAuthChecked(true)
    }
  }

  async function loadLoginUser() {
    const response = await apiFetch(ME_URL)

    if (response.status === 401) {
      setLoginUser(null)
      return
    }

    if (!response.ok) {
      throw new Error('ログインユーザーの取得に失敗しました')
    }

    setLoginUser(await response.json())
  }

  // ログイン画面から、ログインの成功後に呼ばれる
  async function handleLoginSuccess() {
    setLoginMessage('')
    setLogoutError('')
    setSelectedMenu('dashboard')
    await loadLoginUser()
  }

  async function handleLogout() {
    setLogoutError('')

    try {
      await logout()
      setLoginUser(null)
      // 次にログインした人に、前の操作の完了メッセージを見せない
      setCustomerMessage('')
    } catch (err) {
      // サーバーにセッションが残っている可能性があるので、ログイン画面には切り替えない
      setLogoutError(err.message)
    }
  }

  // 各画面がAPIから401を受けたときに呼ばれる。原因はセッション切れのほか、別のタブでのログアウト、
  // サーバーの再起動、Cookieの削除などがあり、画面からは区別できない
  function handleUnauthorized() {
    setLoginUser(null)
    setLoginMessage('ログイン状態を確認できませんでした。もう一度ログインしてください')
  }

  function openCustomerCreate() {
    setEditingCustomerId(null)
    setCustomerMessage('')
    setSelectedMenu('customerForm')
  }

  function openCustomerEdit(customerId) {
    setEditingCustomerId(customerId)
    setCustomerMessage('')
    setSelectedMenu('customerForm')
  }

  function completeCustomerForm(message) {
    setCustomerMessage(message)
    setEditingCustomerId(null)
    setSelectedMenu('customers')
  }

  function backToCustomers() {
    setEditingCustomerId(null)
    setSelectedMenu('customers')
  }

  if (!authChecked) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
        <CircularProgress />
      </Box>
    )
  }

  if (!loginUser) {
    return <LoginPage message={loginMessage} onLoginSuccess={handleLoginSuccess} />
  }

  return (
    <Layout
      loginUser={loginUser}
      selectedMenu={selectedMenu}
      setSelectedMenu={setSelectedMenu}
      onLogout={handleLogout}
    >
      {logoutError && (
        <Alert severity="error" onClose={() => setLogoutError('')} sx={{ mb: 2 }}>
          {logoutError}
        </Alert>
      )}

      {selectedMenu === 'dashboard' && (
        <DashboardPage
          loginUser={loginUser}
          onUnauthorized={handleUnauthorized}
        />
      )}

      {selectedMenu === 'customers' && (
        <CustomerPage
          onUnauthorized={handleUnauthorized}
          onCreate={openCustomerCreate}
          onEdit={openCustomerEdit}
          message={customerMessage}
          clearMessage={() => setCustomerMessage('')}
        />
      )}

      {selectedMenu === 'customerForm' && (
        <CustomerFormPage
          customerId={editingCustomerId}
          onUnauthorized={handleUnauthorized}
          onCompleted={completeCustomerForm}
          onCancel={backToCustomers}
        />
      )}

      {selectedMenu === 'users' && (
        <UserPage onUnauthorized={handleUnauthorized} />
      )}

      {selectedMenu === 'statuses' && (
        <StatusPage onUnauthorized={handleUnauthorized} />
      )}

      {selectedMenu === 'auditLogs' && (
        <AuditLogPage onUnauthorized={handleUnauthorized} />
      )}
    </Layout>
  )
}

export default App
