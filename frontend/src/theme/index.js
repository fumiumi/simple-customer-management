import { createTheme } from '@mui/material/styles'

const theme = createTheme({
  palette: {
    mode: 'light',
    primary: {
      main: '#2563eb',
    },
    background: {
      default: '#f5f7fb',
      paper: '#ffffff',
    },
    text: {
      primary: '#1f2937',
    },
  },
  typography: {
    fontFamily: '"Segoe UI", "Meiryo", sans-serif',
  },
  shape: {
    borderRadius: 8,
  },
  spacing: 8,
})

export default theme