import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import { apiFetch } from '../api/client'
import Typography from '@mui/material/Typography'
import Alert from '@mui/material/Alert'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TableContainer from '@mui/material/TableContainer'
import Table from '@mui/material/Table'
import TableHead from '@mui/material/TableHead'
import TableBody from '@mui/material/TableBody'
import TableRow from '@mui/material/TableRow'
import TableCell from '@mui/material/TableCell'
import Chip from '@mui/material/Chip'

const API_URL = `${API_BASE_URL}/audit-logs`

/* NOTE: 2026-12-11 15:30:00のような形式に変換 */
function formatDateTime(value) {
  if (!value) return ''

  return value.replace('T', ' ').split('.')[0]
}

function AuditLogPage({ onUnauthorized }) {
  const [logs, setLogs] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    loadLogs()
  }, [])

  async function loadLogs() {
    setError('')

    try {
      const response = await apiFetch(API_URL)

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        throw new Error('監査ログの取得に失敗しました')
      }

      const data = await response.json()
      setLogs(data)
    } catch (err) {
      setError(err.message)
    }
  }


  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        監査ログ
      </Typography>
      {error && (
        <Alert severity="error">{error}</Alert>
      )}
      <Paper variant="outlined" sx={{ p: 2 }}>
        <TableContainer>
          {/* NOTE: minWidthは暫定値 */}
          <Table size="small" sx={{ minWidth: 800 }}>
            <TableHead>
              <TableRow>
                <TableCell>日時</TableCell>
                <TableCell>ユーザー</TableCell>
                <TableCell>操作</TableCell>
                <TableCell>対象</TableCell>
                <TableCell>詳細</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {logs.map((log) => (
                <TableRow key={log.id}>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>
                    {formatDateTime(log.createdAt)}
                  </TableCell>
                  <TableCell>{log.userName}</TableCell>
                  <TableCell>
                    <Chip
                      label={log.operation}
                      size="small"
                      variant="outlined"
                    />
                  </TableCell>
                  <TableCell>{log.target}</TableCell>
                  <TableCell>{log.detail}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      </Paper>
    </Stack>
  )
}

export default AuditLogPage