import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import Typography from '@mui/material/Typography'
import Alert from '@mui/material/Alert'
import Paper from '@mui/material/Paper'
import Box from '@mui/material/Box'
import TextField from '@mui/material/TextField'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import Button from '@mui/material/Button'
import TableContainer from '@mui/material/TableContainer'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Chip from '@mui/material/Chip'
import Pagination from '@mui/material/Pagination'
import CircularProgress from '@mui/material/CircularProgress'

const API_URL = `${API_BASE_URL}/customers`
const STATUS_URL = `${API_BASE_URL}/customers/statuses`

function CustomerPage({ onUnauthorized, onCreate, onEdit, message, clearMessage }) {
  const [customers, setCustomers] = useState([])
  const [statuses, setStatuses] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [search, setSearch] = useState({ name: '', email: '', statusCode: '' })
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [sort, setSort] = useState('id')
  const [direction, setDirection] = useState('asc')

  useEffect(() => {
    loadCustomers()
  }, [page, sort, direction])

  useEffect(() => {
    loadStatuses()
  }, [])

  useEffect(() => {
    if (!message) return

    /*Q: タイマーよりもクリックをトリガーにするべきではないか */
    const timer = setTimeout(() => {
      clearMessage()
    }, 3000)

    return () => clearTimeout(timer)
  }, [message])

  async function loadCustomers() {
    setLoading(true)
    setError('')

    try {
      const params = new URLSearchParams()

      params.append('page', page)
      params.append('size', 10)
      params.append('sort', sort)
      params.append('direction', direction)

      if (search.name.trim()) {
        params.append('name', search.name)
      }

      if (search.email.trim()) {
        params.append('email', search.email)
      }

      if (search.statusCode.trim()) {
        params.append('statusCode', search.statusCode)
      }

      const response = await fetch(`${API_URL}/page?${params.toString()}`, {
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        throw new Error('顧客一覧の取得に失敗しました')
      }

      const data = await response.json()

      setCustomers(data.content)
      setTotalPages(data.totalPages)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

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

  async function handleDelete(id) {
    if (!window.confirm('この顧客を削除しますか？')) return
    setError('')

    try {
      const response = await fetch(`${API_URL}/${id}`, {
        method: 'DELETE',
        credentials: 'include',
      })

      if (response.status === 401) {
        onUnauthorized()
        return
      }

      if (!response.ok) {
        throw new Error('削除に失敗しました')
      }

      setCustomers(customers.filter((item) => item.id !== id))
    } catch (err) {
      setError(err.message)
    }
  }

  function handleSearch(event) {
    event.preventDefault()
    setPage(0)
    setTimeout(() => {
      loadCustomers()
    }, 0)
  }

  function handleClearSearch() {
    setSearch({ name: '', email: '', statusCode: '' })
    setPage(0)

    const params = new URLSearchParams()
    params.append('page', 0)
    params.append('size', 10)
    params.append('sort', sort)
    params.append('direction', direction)

    fetch(`${API_URL}/page?${params.toString()}`, {
      credentials: 'include',
    })
      .then((response) => {
        if (response.status === 401) {
          onUnauthorized()
          return null
        }

        return response.json()
      })
      .then((data) => {
        if (!data) return

        setCustomers(data.content)
        setTotalPages(data.totalPages)
      })
      .catch(() => {
        setError('顧客一覧の取得に失敗しました')
      })
  }

  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        顧客管理
      </Typography>

      {message && (
        <Alert severity="success">{message}</Alert>
      )}
      {error && (
        <Alert severity="error">{error}</Alert>
      )}

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          顧客検索
        </Typography>
        <Box
          component="form"
          onSubmit={handleSearch}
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
            label="名前"
            size="small"
            fullWidth
            value={search.name}
            onChange={(e) =>
              setSearch({ ...search, name: e.target.value })
            }
          />
          <TextField
            label="メール"
            size="small"
            fullWidth
            value={search.email}
            onChange={(e) =>
              setSearch({ ...search, email: e.target.value })
            }
          />
          <TextField
            select
            label="ステータス"
            size="small"
            fullWidth
            value={search.statusCode}
            onChange={(e) =>
              setSearch({ ...search, statusCode: e.target.value })
            }
            slotProps={{
              select: {
                displayEmpty: true,
              },
              inputLabel: {
                shrink: true,
              },
            }}
          >
            <MenuItem value="">すべて</MenuItem>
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
            sx={{ gridColumn: '1 / -1' }}
          >
            <Button
              type="submit"
              variant="contained"
              sx={{ minWidth: 100 }}
            >
              検索
            </Button>
            <Button
              type="button"
              variant="outlined"
              onClick={handleClearSearch}
              sx={{ minWidth: 100 }}
            >
              クリア
            </Button>
          </Stack>
        </Box>
      </Paper>
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          表示条件
        </Typography>
        <Box
          sx={{
            display: 'grid',
            gap: 2,
            gridTemplateColumns: {
              xs: '1fr',
              sm: 'repeat(2, minmax(0, 1fr))',
              /* NOTE: TextFieldが引き伸ばされるのを防ぐため */
              lg: 'repeat(3, minmax(0, 1fr))',
            },
          }}
        >
          <TextField
            select
            label="並び替え項目"
            size="small"
            fullWidth
            value={sort}
            onChange={(e) => {
              setSort(e.target.value)
              setPage(0)
            }}
          >
            <MenuItem value="id">ID</MenuItem>
            <MenuItem value="name">名前</MenuItem>
            <MenuItem value="email">メール</MenuItem>
            <MenuItem value="processedAt">処理日時</MenuItem>
            <MenuItem value="statusCode">ステータス</MenuItem>
          </TextField>
          <TextField
            select
            label="並び順"
            size="small"
            fullWidth
            value={direction}
            onChange={(e) => {
              setDirection(e.target.value)
              setPage(0)
            }}
          >
            <MenuItem value="asc">昇順</MenuItem>
            <MenuItem value="desc">降順</MenuItem>
          </TextField>
        </Box>
      </Paper>
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          顧客一覧
        </Typography>
        <Button
          variant="contained"
          onClick={onCreate}
          sx={{ minWidth: 100 }}
        >
          顧客登録
        </Button>
        <Box sx={{ mt: 2 }}>
          {totalPages > 0 && (
            <Pagination
              count={totalPages}
              /* NOTE: MUI Pagination is 1-indexed, while the API is 0-indexed. */
              page={page + 1}
              onChange={(_, value) => setPage(value - 1)}
              color="primary"
              disabled={loading}
            />
          )}
        </Box>
        {/**TODO: レスポンシブ対応、 */}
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
            <Table size="small" sx={{ minWidth: 800 }}>
              <TableHead>
                <TableRow>
                  <TableCell>ID</TableCell>
                  <TableCell>名前</TableCell>
                  <TableCell>メール</TableCell>
                  <TableCell>電話番号</TableCell>
                  <TableCell>ステータス</TableCell>
                  <TableCell>操作</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {customers.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan="6">顧客が存在しません</TableCell>
                  </TableRow>
                ) : (
                  customers.map((customer) => (
                    <TableRow key={customer.id}>
                      <TableCell>{customer.id}</TableCell>
                      <TableCell>{customer.name}</TableCell>
                      <TableCell>{customer.email ?? '-'}</TableCell>
                      <TableCell>{customer.phone ?? '-'}</TableCell>
                      <TableCell>
                        <Chip
                          label={customer.statusName ?? '-'}
                          size="small"
                        />
                      </TableCell>
                      <TableCell>
                        <Stack direction="row" spacing={1}>
                          <Button
                            size="small"
                            onClick={() => onEdit(customer.id)}
                          >
                            編集
                          </Button>
                          <Button
                            size="small"
                            color="error"
                            onClick={() => handleDelete(customer.id)}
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
        <Box sx={{ mt: 2 }}>
          {totalPages > 0 && (
            <Pagination
              count={totalPages}
              /* NOTE: MUI Pagination is 1-indexed, while the API is 0-indexed. */
              page={page + 1}
              onChange={(_, value) => setPage(value - 1)}
              color="primary"
              disabled={loading}
            />
          )}
        </Box>
      </Paper>
    </Stack >
  )
}

export default CustomerPage