import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import { apiFetch } from '../api/client'
import Typography from '@mui/material/Typography'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Box from '@mui/material/Box'
import TextField from '@mui/material/TextField'
import Button from '@mui/material/Button'
import Alert from '@mui/material/Alert'
import TableContainer from '@mui/material/TableContainer'
import Table from '@mui/material/Table'
import TableHead from '@mui/material/TableHead'
import TableBody from '@mui/material/TableBody'
import TableRow from '@mui/material/TableRow'
import TableCell from '@mui/material/TableCell'

const STATUS_URL = `${API_BASE_URL}/statuses`

function StatusPage({ onUnauthorized }) {
  const [statuses, setStatuses] = useState([])
  const [form, setForm] = useState({ statusCode: '', statusName: '' })
  const [editingCode, setEditingCode] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    loadStatuses()
  }, [])

  async function loadStatuses() {
    setError('')

    const response = await apiFetch(STATUS_URL)

    if (response.status === 401) {
      onUnauthorized()
      return
    }

    if (response.status === 403) {
      setError('管理者権限が必要です')
      return
    }

    const data = await response.json()
    setStatuses(data)
  }

  function resetForm() {
    setForm({ statusCode: '', statusName: '' })
    setEditingCode(null)
    setMessage('')
    setError('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setMessage('')
    setError('')

    if (!form.statusCode.trim()) {
      setError('ステータスコードは必須です')
      return
    }

    if (!form.statusName.trim()) {
      setError('ステータス名は必須です')
      return
    }

    const method = editingCode ? 'PUT' : 'POST'
    const url = editingCode ? `${STATUS_URL}/${editingCode}` : STATUS_URL

    try {
      const response = await apiFetch(url, {
        method: method,
        headers: { 'Content-Type': 'application/json' },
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
        setError('保存に失敗しました')
        return
      }

      const result = await response.json()

      if (editingCode) {
        setStatuses(statuses.map((s) => (s.statusCode === editingCode ? result : s)))
        setMessage('ステータスを更新しました')
      } else {
        setStatuses([...statuses, result])
        setMessage('ステータスを登録しました')
      }

      resetForm()
    } catch (err) {
      setError(err.message)
    }
  }

  function handleEdit(status) {
    setEditingCode(status.statusCode)
    setForm({
      statusCode: status.statusCode,
      statusName: status.statusName,
    })
    setMessage('編集モードです')
    setError('')
  }

  async function handleDelete(statusCode) {
    if (!window.confirm('このステータスを削除しますか？')) return

    setMessage('')
    setError('')

    try {
      const response = await apiFetch(`${STATUS_URL}/${statusCode}`, {
        method: 'DELETE',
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
        setError('削除に失敗しました')
        return
      }

      setStatuses(statuses.filter((s) => s.statusCode !== statusCode))
      setMessage('ステータスを削除しました')

      if (editingCode === statusCode) {
        resetForm()
      }
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        ステータス管理
      </Typography>
      {message && (
        <Alert severity="success">{message}</Alert>
      )}
      {error && (
        <Alert severity="error">{error}</Alert>
      )}
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          {editingCode ? 'ステータス編集' : 'ステータス登録'}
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
            label="ステータスコード"
            required
            size="small"
            fullWidth
            value={form.statusCode}
            disabled={editingCode !== null}
            onChange={(e) =>
              setForm({ ...form, statusCode: e.target.value })
            }
            placeholder="例：ST05"
          />
          <TextField
            label="ステータス名"
            required
            size="small"
            fullWidth
            value={form.statusName}
            onChange={(e) =>
              setForm({ ...form, statusName: e.target.value })
            }
            placeholder="例：保留"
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
              {editingCode ? '更新' : '登録'}
            </Button>

            {editingCode && (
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
          ステータス一覧
        </Typography>
        <TableContainer>
          {/* NOTE: minWidthは暫定値 */}
          <Table size="small" sx={{ minWidth: 480 }}>
            <TableHead>
              <TableRow>
                <TableCell>ステータスコード</TableCell>
                <TableCell>ステータス名</TableCell>
                <TableCell>操作</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {statuses.map((status) => (
                <TableRow key={status.statusCode}>
                  <TableCell>{status.statusCode}</TableCell>
                  <TableCell>{status.statusName}</TableCell>

                  <TableCell>
                    <Stack direction="row" spacing={1}>
                      <Button
                        size="small"
                        onClick={() => handleEdit(status)}
                      >
                        編集
                      </Button>

                      <Button
                        size="small"
                        color="error"
                        onClick={() =>
                          handleDelete(status.statusCode)
                        }
                      >
                        削除
                      </Button>
                    </Stack>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      </Paper>
    </Stack>
  )
}

export default StatusPage