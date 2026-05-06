import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  Container,
  Paper,
  Typography,
  CircularProgress,
  Divider,
  List,
  ListItem,
  ListItemText,
  Chip,
  Alert,
} from '@mui/material';
import LogoutIcon from '@mui/icons-material/Logout';
import AccountBalanceWalletIcon from '@mui/icons-material/AccountBalanceWallet';
import useAuthStore from '../store/authStore';
import { getProfile, getTransactions } from '../services/userService';

export default function ProfilePage() {
  const [profile, setProfile] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const logout = useAuthStore((s) => s.logout);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [profileData, txData] = await Promise.all([
          getProfile(),
          getTransactions(0),
        ]);
        setProfile(profileData);
        setTransactions(txData.content || []);
      } catch (err) {
        setError('Failed to load profile data.');
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, []);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  if (loading) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <CircularProgress />
      </Box>
    );
  }

  const formatBITScoin = (cents) => {
    if (cents == null) return '0.00';
    return (cents / 100).toFixed(2);
  };

  return (
    <Container maxWidth="sm" sx={{ py: { xs: 2, md: 4 }, px: { xs: 2, md: 3 } }}>
      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}

      <Paper elevation={3} sx={{ p: 3, mb: 3 }}>
        <Typography variant="h5" fontWeight="bold" gutterBottom>
          Profile
        </Typography>
        <Divider sx={{ mb: 2 }} />

        <Typography variant="body1" sx={{ mb: 1 }}>
          Alias: {profile?.displayAlias || '—'}
        </Typography>
        <Typography variant="body1" sx={{ mb: 2 }}>
          Email: {profile?.email || '—'}
        </Typography>

        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 2 }}>
          <AccountBalanceWalletIcon color="primary" />
          <Typography variant="h6">
            {formatBITScoin(profile?.walletBalance)} BITScoin
          </Typography>
        </Box>

        <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
          <Chip label={`Active Listings: ${profile?.activeListingsCount ?? 0}`} variant="outlined" />
          <Chip label={`Active Bids: ${profile?.activeBidsCount ?? 0}`} variant="outlined" />
        </Box>
      </Paper>

      <Paper elevation={3} sx={{ p: 3, mb: 3 }}>
        <Typography variant="h6" fontWeight="bold" gutterBottom>
          Transaction History
        </Typography>
        <Divider sx={{ mb: 1 }} />
        {transactions.length === 0 ? (
          <Typography variant="body2" color="text.secondary">
            No transactions yet.
          </Typography>
        ) : (
          <List dense>
            {transactions.map((tx) => (
              <ListItem key={tx.transactionId}>
                <ListItemText
                  primary={`${tx.type} — ${formatBITScoin(tx.amount)} BITScoin`}
                  secondary={new Date(tx.completedAt).toLocaleString()}
                />
              </ListItem>
            ))}
          </List>
        )}
      </Paper>

      <Button
        variant="outlined"
        color="error"
        startIcon={<LogoutIcon />}
        fullWidth
        onClick={handleLogout}
      >
        Logout
      </Button>
    </Container>
  );
}
