import { useState, useEffect } from 'react'

import Box from '@mui/material/Box'
import AppBar from '@mui/material/AppBar'
import ToolBar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import Drawer from '@mui/material/Drawer'
import ListItem from '@mui/material/ListItem'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import List from '@mui/material/List'
import Divider from '@mui/material/Divider'
import Button from '@mui/material/Button'
import useMediaQuery from '@mui/material/useMediaQuery'
import IconButton from '@mui/material/IconButton'
import MenuIcon from '@mui/icons-material/Menu'

const drawerWidth = 240

const menuItems = [
    { id: 'dashboard', label: 'ダッシュボード' },
    { id: 'customers', label: '顧客管理' },
    { id: 'users', label: 'ユーザー管理', adminOnly: true },
    { id: 'statuses', label: 'ステータス管理', adminOnly: true },
    { id: 'auditLogs', label: '監査ログ', adminOnly: true },
]

function Layout({
    loginUser,
    selectedMenu,
    setSelectedMenu,
    onLogout,
    children
}) {
    /*モバイルではメニューは開閉式 */
    const [mobileOpen, setMobileOpen] = useState(false)

    /* ブレークポイントmdは900px */
    const isDesktop = useMediaQuery(
        (theme) => theme.breakpoints.up('md'),
    )

    useEffect(() => {
        if (isDesktop) {
            setMobileOpen(false)
        }
    }, [isDesktop])

    function handleMenuSelect(menuId) {
        setSelectedMenu(menuId)
        setMobileOpen(false)
    }

    return (
        <Box
            sx={{
                display: 'flex',
                flexDirection: 'column',
                height: '100vh',
                overflow: 'hidden',
                bgcolor: 'background.default',
                color: 'text.primary',
            }}
        >
            {/* ヘッダー */}
            <AppBar
                position="static"
                sx={{ m: 0, textAlign: 'left' }}
            >
                <ToolBar>
                    {!isDesktop && (
                        <IconButton
                            color="inherit"
                            aria-label="ナビゲーションメニューを開く"
                            edge="start"
                            onClick={() => setMobileOpen(true)}
                            sx={{ mr: 2 }}
                        >
                            <MenuIcon />
                        </IconButton>
                    )}
                    <Typography variant="h6" component="div">
                        Customer Management System
                    </Typography>
                </ToolBar>
            </AppBar>
            {/* コンテンツ領域 */}
            <Box sx={{ display: 'flex', flexGrow: 1, minHeight: '0' }}>
                {/* サイドバー */}
                <Drawer
                    variant={isDesktop ? 'permanent' : 'temporary'}
                    open={isDesktop || mobileOpen}
                    onClose={() => setMobileOpen(false)}
                    sx={
                        isDesktop
                            ? {
                                width: drawerWidth,
                                flexShrink: 0,
                            }
                            : undefined
                    }
                    slotProps={{
                        paper: {
                            sx: {
                                width: drawerWidth,
                                maxWidth: '100vw',
                                boxSizing: 'border-box',
                                ...(isDesktop && {
                                    position: 'relative',
                                    height: '100%',
                                }),
                            },
                        },
                    }}
                >
                    <Box
                        sx={{
                            display: 'flex',
                            flexDirection: 'column',
                            minHeight: '100%',
                        }}
                    >
                        <List
                            component="nav"
                            aria-label="メインメニュー"
                            sx={{ flexGrow: 1 }}
                        >
                            {menuItems
                                .filter(
                                    (item) => !item.adminOnly || loginUser.role === 'ADMIN'
                                )
                                .map((item) => (
                                    <ListItem key={item.id} disablePadding>
                                        <ListItemButton
                                            selected={selectedMenu === item.id}
                                            onClick={() => handleMenuSelect(item.id)}
                                        >
                                            <ListItemText primary={item.label} />
                                        </ListItemButton>
                                    </ListItem>
                                ))}
                        </List>
                        <Divider />
                        {/* ユーザー情報 */}
                        <Box sx={{ p: 2 }}>
                            {/*TODO: 認証機能を実装したらログアウト状態も作る */}
                            <Typography variant="caption" color="text.secondary">
                                ログイン中
                            </Typography>
                            <Typography variant="body2">
                                {loginUser.name}
                            </Typography>
                            <Button
                                variant="outlined"
                                fullWidth
                                onClick={onLogout}
                                sx={{ mt: 2 }}
                            >
                                ログアウト
                            </Button>
                        </Box>
                    </Box>
                </Drawer>
                {/* メインコンテンツ */}
                <Box
                    component="main"
                    sx={{
                        flexGrow: 1,
                        minHeight: '0',
                        overflow: 'auto',
                        p: { xs: 2, md: 3 },
                    }}
                >
                    {children}
                </Box>
            </Box>
        </Box >
    )
}

export default Layout
