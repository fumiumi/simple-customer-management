import { useState } from 'react'
import { login } from '../api/client'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'

function LoginPage({ message, onLoginSuccess }) {
  const [form, setForm] = useState({ id: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setLoading(true)

    try {
      const succeeded = await login(form.id, form.password)

      if (!succeeded) {
        setError('ユーザーIDまたはパスワードが違います')
        setForm({ ...form, password: '' })
        return
      }

      // 成功後は App がログインユーザーを読み込み、この画面は表示されなくなる
      await onLoginSuccess()
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        bgcolor: 'background.default',
        p: 2,
      }}
    >
      <Paper sx={{ width: '100%', maxWidth: 400, p: { xs: 3, sm: 4 } }}>
        <Stack component="form" spacing={2} onSubmit={handleSubmit} noValidate>
          <Typography variant="h6" component="p" color="text.secondary">
            Customer Management System
          </Typography>
          <Typography variant="h5" component="h1">
            ログイン
          </Typography>

          {message && <Alert severity="warning">{message}</Alert>}
          {error && <Alert severity="error">{error}</Alert>}

          <TextField
            label="ユーザーID"
            value={form.id}
            onChange={(e) => setForm({ ...form, id: e.target.value })}
            autoComplete="username"
            autoFocus
            required
            fullWidth
          />
          <TextField
            label="パスワード"
            type="password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            autoComplete="current-password"
            required
            fullWidth
          />
          <Button
            type="submit"
            variant="contained"
            size="large"
            disabled={loading || !form.id || !form.password}
            fullWidth
          >
            {loading ? 'ログイン中…' : 'ログイン'}
          </Button>
        </Stack>
      </Paper>
    </Box>
  )
}

export default LoginPage
