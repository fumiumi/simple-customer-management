import { useState } from 'react'
import './App.css'
import Layout from './components/Layout'
import DashboardPage from './pages/DashboardPage'
import CustomerPage from './pages/CustomerPage'
import CustomerFormPage from './pages/CustomerFormPage'
import UserPage from './pages/UserPage'
import StatusPage from './pages/StatusPage'
import AuditLogPage from './pages/AuditLogPage'

function App() {
  // 初期状態では認証未実装のため仮ユーザーを使用
  const [loginUser] = useState({ login: true, id: 'dev', name: '開発用ユーザー', role: 'ADMIN' })
  const [selectedMenu, setSelectedMenu] = useState('dashboard')
  const [editingCustomerId, setEditingCustomerId] = useState(null)
  const [customerMessage, setCustomerMessage] = useState('')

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

  return (
    <Layout
      loginUser={loginUser}
      selectedMenu={selectedMenu}
      setSelectedMenu={setSelectedMenu}
      onLogout={() => {}}
    >
      {selectedMenu === 'dashboard' && (
        <DashboardPage
          loginUser={loginUser}
          onUnauthorized={() => {}}
        />
      )}

      {selectedMenu === 'customers' && (
        <CustomerPage
          onUnauthorized={() => {}}
          onCreate={openCustomerCreate}
          onEdit={openCustomerEdit}
          message={customerMessage}
          clearMessage={() => setCustomerMessage('')}
        />
      )}

      {selectedMenu === 'customerForm' && (
        <CustomerFormPage
          customerId={editingCustomerId}
          onUnauthorized={() => {}}
          onCompleted={completeCustomerForm}
          onCancel={backToCustomers}
        />
      )}

      {selectedMenu === 'users' && (
        <UserPage onUnauthorized={() => {}} />
      )}

      {selectedMenu === 'statuses' && (
        <StatusPage onUnauthorized={() => {}} />
      )}

      {selectedMenu === 'auditLogs' && (
        <AuditLogPage onUnauthorized={() => {}} />
      )}
    </Layout>
  )
}

export default App
