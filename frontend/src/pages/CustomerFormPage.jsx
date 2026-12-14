import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import Typography from '@mui/material/Typography'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import MenuItem from '@mui/material/MenuItem'
import Button from '@mui/material/Button'
import Alert from '@mui/material/Alert'
import LinearProgress from '@mui/material/LinearProgress'


const API_URL = `${API_BASE_URL}/customers`
const STATUS_URL = `${API_BASE_URL}/customers/statuses`

function CustomerFormPage({ customerId, onUnauthorized, onCompleted, onCancel }) {
  const isEditMode = customerId !== null && customerId !== undefined

  const [statuses, setStatuses] = useState([])
  const [form, setForm] = useState({
    name: '',
    email: '',
    phone: '',
    statusCode: 'ST01',
  })
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const hasSelectedStatus = statuses.some(
    (status) => status.statusCode === form.statusCode
  )

  useEffect(() => {
    loadStatuses()

    if (isEditMode) {
      loadCustomer(customerId)
    }
  }, [customerId])

  async function loadStatuses() {
    try {
      const response = await fetch(STATUS_URL, {
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        throw new Error('ステータス一覧の取得に失敗しました')
      }

      const data = await response.json()
      setStatuses(data)
    } catch (err) {
      setError(err.message)
    }
  }

  async function loadCustomer(id) {
    setLoading(true)
    setError('')

    try {
      const response = await fetch(`${API_URL}/${id}`, {
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        throw new Error('顧客情報の取得に失敗しました')
      }

      const customer = await response.json()

      setForm({
        name: customer.name ?? '',
        email: customer.email ?? '',
        phone: customer.phone ?? '',
        statusCode: customer.statusCode ?? 'ST01',
      })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setMessage('')

    if (!form.name.trim()) {
      setError('名前は必須です')
      return
    }

    if (!hasSelectedStatus) {
      setError('有効なステータスを選択してください')
      return
    }

    setLoading(true)

    try {
      const method = isEditMode ? 'PUT' : 'POST'
      const url = isEditMode ? `${API_URL}/${customerId}` : API_URL

      const response = await fetch(url, {
        method,
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(form),
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        const errorBody = await response.text()
        throw new Error(errorBody || '保存に失敗しました')
      }

      await response.json()

      if (isEditMode) {
        onCompleted(`顧客編集が完了しました ID:${customerId}`)
      } else {
        onCompleted('顧客登録が完了しました')
      }
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }


  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        {isEditMode ? '顧客編集' : '顧客登録'}
      </Typography>
      {loading && (<LinearProgress aria-label="処理中" />)}
      {message && (<Alert severity="success">{message}</Alert>)}
      {error && (<Alert severity="error">{error}</Alert>)}
      <Paper
        variant="outlined"
        sx={{
          p: { xs: 2, sm: 3 },
          width: '100%',
          maxWidth: 640,
          boxSizing: 'border-box',
        }}
      >
        <Stack
          component="form"
          spacing={2}
          onSubmit={handleSubmit}
        >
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
            disabled={loading}
          />
          <TextField
            label="メール"
            type="email"
            size="small"
            fullWidth
            value={form.email}
            onChange={(e) =>
              setForm({ ...form, email: e.target.value })
            }
            placeholder="メールアドレスを入力してください"
            disabled={loading}
          />
          <TextField
            label="電話番号"
            type="tel"
            size="small"
            fullWidth
            value={form.phone}
            onChange={(e) =>
              setForm({ ...form, phone: e.target.value })
            }
            placeholder="電話番号を入力してください"
            disabled={loading}
          />
          <TextField
            select
            label="ステータス"
            size="small"
            fullWidth
            value={hasSelectedStatus ? form.statusCode : ''}
            onChange={(e) =>
              setForm({ ...form, statusCode: e.target.value })
            }
            disabled={loading || statuses.length === 0}
            slotProps={{
              select: {
                displayEmpty: true,
              },
              inputLabel: {
                shrink: true,
              },
            }}
          >
            <MenuItem value="" disabled>
              {statuses.length === 0
                ? 'ステータスを取得できていません'
                : 'ステータスを選択してください'}
            </MenuItem>
            {statuses.map((status) => (
              <MenuItem
                key={status.statusCode}
                value={status.statusCode}
              >
                {status.statusName}
              </MenuItem>
            ))}
          </TextField>

          <Stack
            direction="row"
            spacing={1}
            sx={{
              '& > .MuiButton-root': {
                minWidth: 100,
              },
            }}
          >
            <Button
              type="submit"
              variant="contained"
              disabled={loading || !hasSelectedStatus}
            >
              {isEditMode ? '更新' : '登録'}
            </Button>
            <Button
              type="button"
              variant="outlined"
              onClick={onCancel}
              disabled={loading}
            >
              戻る
            </Button>
          </Stack>
        </Stack>
      </Paper >
    </Stack >
  )
}

export default CustomerFormPage