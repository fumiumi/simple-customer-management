import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import Typography from '@mui/material/Typography'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Box from '@mui/material/Box'
import TextField from '@mui/material/TextField'
import MenuItem from '@mui/material/MenuItem'
import Button from '@mui/material/Button'
import Alert from '@mui/material/Alert'
import TableContainer from '@mui/material/TableContainer'
import Table from '@mui/material/Table'
import TableHead from '@mui/material/TableHead'
import TableBody from '@mui/material/TableBody'
import TableRow from '@mui/material/TableRow'
import TableCell from '@mui/material/TableCell'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'

const USER_URL = `${API_BASE_URL}/users`

function UserPage({ onUnauthorized }) {
  const [users, setUsers] = useState([])
  const [form, setForm] = useState({
    id: '',
    name: '',
    email: '',
    password: '',
    role: 'USER',
  })
  /*editing: 新規登録か編集かのトグル */
  const [editingId, setEditingId] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    loadUsers()
  }, [])

  async function loadUsers() {
    setLoading(true)
    setError('')

    try {
      const response = await fetch(USER_URL, {
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (response.status === 403) {
        setError('管理者権限が必要です')
        return
      }

      if (!response.ok) throw new Error('ユーザー一覧の取得に失敗しました')

      const data = await response.json()
      setUsers(data)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  function resetForm() {
    setForm({
      id: '',
      name: '',
      email: '',
      password: '',
      role: 'USER',
    })
    setEditingId(null)
    setMessage('')
    setError('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setMessage('')
    setError('')

    if (!form.id.trim()) {
      setError('IDは必須です')
      return
    }

    if (!form.name.trim()) {
      setError('名前は必須です')
      return
    }

    if (!form.email.trim()) {
      setError('メールは必須です')
      return
    }

    if (!form.role.trim()) {
      setError('ロールは必須です')
      return
    }

    if (!editingId && !form.password.trim()) {
      setError('新規登録時はパスワードが必須です')
      return
    }

    try {
      const method = editingId ? 'PUT' : 'POST'
      const url = editingId ? `${USER_URL}/${editingId}` : USER_URL

      const response = await fetch(url, {
        method,
        credentials: 'include',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(form),
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (response.status === 403) {
        setError('管理者権限が必要です')
        return
      }

      if (!response.ok) {
        const errorBody = await response.text()
        throw new Error(errorBody || '保存に失敗しました')
      }

      const result = await response.json()

      if (editingId) {
        setUsers(users.map((user) => (user.id === editingId ? result : user)))
        setMessage('ユーザーを更新しました')
      } else {
        setUsers([...users, result])
        setMessage('ユーザーを登録しました')
      }

      resetForm()
    } catch (err) {
      setError(err.message)
    }
  }

  function handleEdit(user) {
    setEditingId(user.id)
    setForm({
      id: user.id,
      name: user.name ?? '',
      email: user.email ?? '',
      password: '',
      role: user.role ?? 'USER',
    })
    setMessage('編集モードです。パスワードは変更する場合のみ入力してください。')
    setError('')
  }

  async function handleDelete(id) {
    if (!window.confirm('このユーザーを削除しますか？')) return

    setMessage('')
    setError('')

    try {
      const response = await fetch(`${USER_URL}/${id}`, {
        method: 'DELETE',
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (response.status === 403) {
        setError('管理者権限が必要です')
        return
      }

      if (!response.ok) throw new Error('削除に失敗しました')

      setUsers(users.filter((user) => user.id !== id))
      setMessage('ユーザーを削除しました')

      if (editingId === id) {
        resetForm()
      }
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        ユーザー管理
      </Typography>
      {message && (
        <Alert severity="success">{message}</Alert>
      )}

      {error && (
        <Alert severity="error">{error}</Alert>
      )}
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          {editingId ? 'ユーザー情報を編集' : 'ユーザー登録'}
        </Typography>
        <Box
          component="form"
          onSubmit={handleSubmit}
          sx={{
            display: 'grid',
            gap: 2,
            gridTemplateColumns: {
              xs: '1fr',
              sm: 'repeat(2, minmax(0, 1fr))',
              lg: 'repeat(3, minmax(0, 1fr))',
            },
          }}
        >
          <TextField
            label="ID"
            required
            size="small"
            fullWidth
            value={form.id}
            disabled={editingId !== null}
            onChange={(e) =>
              setForm({ ...form, id: e.target.value })
            }
            placeholder="ログインIDを入力してください"
          />
          <TextField
            label="名前"
            required
            size="small"
            fullWidth
            value={form.name}
            onChange={(e) =>
              setForm({ ...form, name: e.target.value })
            }
            placeholder="名前を入力してください"
          />
          <TextField
            label="メール"
            type="email"
            required
            size="small"
            fullWidth
            value={form.email}
            onChange={(e) =>
              setForm({ ...form, email: e.target.value })
            }
            placeholder="メールアドレスを入力してください"
          />
          <TextField
            select
            label="ロール"
            required
            size="small"
            fullWidth
            value={form.role}
            onChange={(e) =>
              setForm({ ...form, role: e.target.value })
            }
          >
            <MenuItem value="USER">USER</MenuItem>
            <MenuItem value="ADMIN">ADMIN</MenuItem>
          </TextField>
          <TextField
            label="パスワード"
            type="password"
            required={editingId === null}
            size="small"
            fullWidth
            value={form.password}
            onChange={(e) =>
              setForm({ ...form, password: e.target.value })
            }
            placeholder="パスワードを入力してください"
            helperText={
              editingId !== null
                ? '変更する場合のみ入力してください'
                : undefined
            }
          />
          <Stack
            direction="row"
            spacing={1}
            sx={{
              gridColumn: '1 / -1',
              '& > .MuiButton-root': {
                minWidth: 100,
              },
              mt: 2,
            }}
          >
            <Button type="submit" variant="contained">
              {editingId ? '更新' : '登録'}
            </Button>

            {editingId && (
              <Button
                type="button"
                variant="outlined"
                onClick={resetForm}
              >
                キャンセル
              </Button>
            )}
          </Stack>
        </Box>
      </Paper>

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          ユーザー一覧
        </Typography>

        {loading ? (
          <Stack
            alignItems="center"
            spacing={1}
            sx={{ py: 4 }}
          >
            <CircularProgress size={28} />
            <Typography variant="body2" color="text.secondary">
              読み込み中...
            </Typography>
          </Stack>
        ) : (
          <TableContainer>
            {/* NOTE: minWidthは暫定値 */}
            <Table size="small" sx={{ minWidth: 640 }}>
              <TableHead>
                <TableRow>
                  <TableCell>ID</TableCell>
                  <TableCell>名前</TableCell>
                  <TableCell>メール</TableCell>
                  <TableCell>ロール</TableCell>
                  <TableCell>操作</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {users.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>
                      ユーザーが存在しません
                    </TableCell>
                  </TableRow>
                ) : (
                  users.map((user) => (
                    <TableRow key={user.id}>
                      <TableCell>{user.id}</TableCell>
                      <TableCell>{user.name}</TableCell>
                      <TableCell>{user.email}</TableCell>
                      <TableCell>
                        <Chip
                          label={user.role ?? '-'}
                          color={
                            user.role === 'ADMIN'
                              ? 'primary'
                              : 'default'
                          }
                          size="small"
                        />
                      </TableCell>
                      <TableCell>
                        <Stack direction="row" spacing={1}>
                          <Button
                            size="small"
                            onClick={() => handleEdit(user)}
                          >
                            編集
                          </Button>

                          <Button
                            size="small"
                            color="error"
                            onClick={() => handleDelete(user.id)}
                          >
                            削除
                          </Button>
                        </Stack>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Paper>
    </Stack>
  )
}

export default UserPage