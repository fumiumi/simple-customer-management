import Alert from '@mui/material/Alert'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

// TODO(#11 作業4): ログインフォームを実装する。
// ログインに成功したら、/api/csrf でトークンを取り直してから onLoginSuccess() を呼ぶ（ADR 0002）。
function LoginPage({ message, onLoginSuccess }) {
  return (
    <Stack spacing={2} sx={{ p: 4 }}>
      <Typography variant="h5" component="h1">
        ログイン
      </Typography>
      {message && <Alert severity="warning">{message}</Alert>}
    </Stack>
  )
}

export default LoginPage
