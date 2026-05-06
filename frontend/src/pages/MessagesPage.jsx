import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Container,
  Typography,
  List,
  ListItemButton,
  ListItemText,
  CircularProgress,
  Box,
  Alert,
  Paper,
} from '@mui/material';
import MessageIcon from '@mui/icons-material/Message';
import { getThreads } from '../services/messageService';

export default function MessagesPage() {
  const navigate = useNavigate();
  const [threads, setThreads] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    const fetchThreads = async () => {
      try {
        const res = await getThreads();
        setThreads(res.data);
      } catch {
        setError('Failed to load message threads.');
      } finally {
        setLoading(false);
      }
    };
    fetchThreads();
  }, []);

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Container maxWidth="md" sx={{ py: { xs: 2, md: 3 }, px: { xs: 2, md: 3 } }}>
      <Typography variant="h5" fontWeight={700} gutterBottom>
        <MessageIcon sx={{ mr: 1, verticalAlign: 'middle' }} />
        My Messages
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {threads.length === 0 ? (
        <Typography color="text.secondary" sx={{ mt: 4, textAlign: 'center' }}>
          No message threads yet.
        </Typography>
      ) : (
        <Paper variant="outlined">
          <List disablePadding>
            {threads.map((listingId, idx) => (
              <ListItemButton
                key={listingId}
                divider={idx < threads.length - 1}
                onClick={() => navigate(`/messages/${listingId}`)}
              >
                <ListItemText
                  primary={`Listing ${listingId}`}
                  secondary="Click to view conversation"
                />
              </ListItemButton>
            ))}
          </List>
        </Paper>
      )}
    </Container>
  );
}
