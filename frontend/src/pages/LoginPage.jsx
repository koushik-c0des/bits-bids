import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  Container,
  TextField,
  Typography,
  Alert,
  Paper,
} from '@mui/material';
import useAuthStore from '../store/authStore';

const BITS_DOMAINS = [
  'pilani.bits-pilani.ac.in',
  'goa.bits-pilani.ac.in',
  'hyderabad.bits-pilani.ac.in',
  'dubai.bits-pilani.ac.in',
];

function isBitsEmail(email) {
  const domain = email.split('@')[1];
  return domain && BITS_DOMAINS.includes(domain.toLowerCase());
}

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const login = useAuthStore((s) => s.login);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!email.trim()) {
      setError('Please enter your email address.');
      return;
    }

    if (!isBitsEmail(email.trim())) {
      setError('Please use a valid BITS institutional email address.');
      return;
    }

    setLoading(true);
    try {
      await login(email.trim());
      navigate('/');
    } catch (err) {
      const message =
        err.response?.data?.error?.message ||
        err.response?.data?.message ||
        'Login failed. Please try again.';
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <Container maxWidth="sm">
      <Box
        sx={{
          minHeight: '100vh',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
        }}
      >
        <Paper elevation={3} sx={{ p: 4, width: '100%', maxWidth: 420 }}>
          <Typography variant="h4" align="center" fontWeight="bold" gutterBottom>
            BITSbids
          </Typography>
          <Typography variant="body2" align="center" color="text.secondary" sx={{ mb: 3 }}>
            Student-to-student bidding platform
          </Typography>

          {error && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {error}
            </Alert>
          )}

          <Box component="form" onSubmit={handleSubmit} noValidate>
            <TextField
              label="BITS Email"
              type="email"
              fullWidth
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="f20220001@pilani.bits-pilani.ac.in"
              sx={{ mb: 2 }}
              autoFocus
            />
            <Button
              type="submit"
              variant="contained"
              fullWidth
              size="large"
              disabled={loading}
            >
              {loading ? 'Signing in…' : 'Sign in with BITS Email'}
            </Button>
          </Box>
        </Paper>
      </Box>
    </Container>
  );
}
