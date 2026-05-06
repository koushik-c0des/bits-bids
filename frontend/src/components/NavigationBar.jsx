import { useLocation, useNavigate } from 'react-router-dom';
import {
  AppBar,
  Toolbar,
  Typography,
  Button,
  Box,
  BottomNavigation,
  BottomNavigationAction,
  Paper,
  useMediaQuery,
  useTheme,
} from '@mui/material';
import HomeIcon from '@mui/icons-material/Home';
import AddCircleOutlineIcon from '@mui/icons-material/AddCircleOutline';
import MessageIcon from '@mui/icons-material/Message';
import PersonIcon from '@mui/icons-material/Person';
import NotificationPanel from './NotificationPanel';

const NAV_ITEMS = [
  { label: 'Home', path: '/', icon: <HomeIcon /> },
  { label: 'Create Listing', path: '/listings/new', icon: <AddCircleOutlineIcon /> },
  { label: 'Messages', path: '/messages', icon: <MessageIcon /> },
  { label: 'Profile', path: '/profile', icon: <PersonIcon /> },
];

export default function NavigationBar() {
  const location = useLocation();
  const navigate = useNavigate();
  const theme = useTheme();
  const isDesktop = useMediaQuery(theme.breakpoints.up('md'));

  const currentPath = location.pathname;

  const getActiveIndex = () => {
    if (currentPath === '/') return 0;
    if (currentPath.startsWith('/listings/new')) return 1;
    if (currentPath.startsWith('/messages')) return 2;
    if (currentPath === '/profile') return 3;
    return -1;
  };

  if (isDesktop) {
    return (
      <AppBar position="sticky" color="default" elevation={1}>
        <Toolbar>
          <Typography
            variant="h6"
            fontWeight={700}
            sx={{ cursor: 'pointer', mr: 3 }}
            onClick={() => navigate('/')}
          >
            BITSbids
          </Typography>
          <Box sx={{ display: 'flex', gap: 1, flex: 1 }}>
            {NAV_ITEMS.map((item) => (
              <Button
                key={item.path}
                startIcon={item.icon}
                onClick={() => navigate(item.path)}
                color={currentPath === item.path || (item.path !== '/' && currentPath.startsWith(item.path)) ? 'primary' : 'inherit'}
                sx={{
                  fontWeight: currentPath === item.path || (item.path !== '/' && currentPath.startsWith(item.path)) ? 700 : 400,
                }}
              >
                {item.label}
              </Button>
            ))}
          </Box>
          <NotificationPanel />
        </Toolbar>
      </AppBar>
    );
  }

  // Mobile: bottom navigation
  return (
    <Paper
      sx={{ position: 'fixed', bottom: 0, left: 0, right: 0, zIndex: 1100 }}
      elevation={3}
    >
      <BottomNavigation
        value={getActiveIndex()}
        onChange={(_, newValue) => {
          if (newValue >= 0 && newValue < NAV_ITEMS.length) {
            navigate(NAV_ITEMS[newValue].path);
          }
        }}
        showLabels
      >
        {NAV_ITEMS.map((item) => (
          <BottomNavigationAction
            key={item.path}
            label={item.label}
            icon={item.icon}
          />
        ))}
        <BottomNavigationAction
          label="Alerts"
          icon={<NotificationPanel />}
          onClick={(e) => e.stopPropagation()}
        />
      </BottomNavigation>
    </Paper>
  );
}
