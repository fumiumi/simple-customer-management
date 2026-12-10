import { useEffect, useState } from 'react'
import { API_BASE_URL } from '../config'
import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Chip from '@mui/material/Chip'

const DASHBOARD_URL = `${API_BASE_URL}/dashboard`

/* NOTICE: 他ファイルでも再利用する場合、components/StatCard.jsx に移動すること */
function StatCard({ label, value }) {
  return (
    <Card variant="outlined">
      <CardContent>
        <Typography variant="body2" color="text.secondary">
          {label}
        </Typography>
        <Typography variant="h4" component="p">
          {value}
        </Typography>
      </CardContent>
    </Card>
  )
}

function DashboardPage({ onUnauthorized, loginUser }) {

  const [stats, setStats] = useState({
    customerCount: 0,
    userCount: 0,
    statusCount: 0,
  })

  useEffect(() => {
    loadDashboard()
  }, [])

  async function loadDashboard() {

    const response = await fetch(DASHBOARD_URL, {
      credentials: 'include',
    })

    if (response.status === 401) {
      onUnauthorized()
      return
    }

    const data = await response.json()

    setStats(data)
  }

  return (
    <>
      <Box>
        <Typography variant="h5" component="h1">
          ダッシュボード
        </Typography>
      </Box>
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            sm: 'repeat(2, minmax(0, 1fr))',
            lg: 'repeat(3, minmax(0, 1fr))',
          },
          gap: 2,
          mt: 2,
        }}
      >
        <StatCard label="顧客数" value={stats.customerCount} />
        <StatCard label="ユーザー数" value={stats.userCount} />
        <StatCard label="ステータス数" value={stats.statusCount} />
      </Box>
      <Box sx={{ mt: 2 }}>
        <Card variant="outlined">
          <CardContent>
            <Typography variant="h6" component="h2">
              ログインユーザー
            </Typography>
            <Typography component="p">
              {loginUser?.name}
            </Typography>
            <Typography variant="caption" component="span">
              {loginUser?.role}
            </Typography>
          </CardContent>
        </Card>
      </Box>
    </>
  )
}

export default DashboardPage