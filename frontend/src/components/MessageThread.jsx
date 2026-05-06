import { useState, useEffect, useRef } from 'react';
import { useParams } from 'react-router-dom';
import {
  Box,
  Typography,
  TextField,
  IconButton,
  Paper,
  Alert,
  CircularProgress,
  Container,
} from '@mui/material';
import SendIcon from '@mui/icons-material/Send';
import { sendMessage, getMessages } from '../services/messageService';

export default function MessageThread() {
  const { listingId } = useParams();
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState(null);
  const bottomRef = useRef(null);

  const fetchMessages = async () => {
    try {
      const res = await getMessages(listingId);
      setMessages(res.data);
    } catch {
      setError('Failed to load messages.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMessages();
  }, [listingId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async () => {
    const text = input.trim();
    if (!text) return;
    setSending(true);
    setError(null);
    try {
      await sendMessage(listingId, text);
      setInput('');
      await fetchMessages();
    } catch {
      setError('Failed to send message.');
    } finally {
      setSending(false);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Container maxWidth="md" sx={{ py: { xs: 2, md: 3 }, px: { xs: 2, md: 3 }, display: 'flex', flexDirection: 'column', height: { xs: 'calc(100vh - 120px)', md: '80vh' } }}>
      <Typography variant="h6" gutterBottom>
        Messages
      </Typography>

      {/* Message list */}
      <Box sx={{ flex: 1, overflowY: 'auto', mb: 2 }}>
        {messages.length === 0 && (
          <Typography color="text.secondary" sx={{ textAlign: 'center', mt: 4 }}>
            No messages yet. Start the conversation!
          </Typography>
        )}
        {messages.map((msg) => (
          <Box
            key={msg.messageId}
            sx={{
              mb: 1.5,
              display: 'flex',
              justifyContent: msg.ownMessage ? 'flex-end' : 'flex-start',
            }}
          >
            <Paper
              elevation={1}
              sx={{
                p: 1.5,
                maxWidth: '75%',
                bgcolor: msg.ownMessage ? 'primary.main' : 'grey.100',
                color: msg.ownMessage ? 'primary.contrastText' : 'text.primary',
                borderRadius: 2,
                borderTopRightRadius: msg.ownMessage ? 0 : 16,
                borderTopLeftRadius: msg.ownMessage ? 16 : 0,
              }}
            >
              {!msg.ownMessage && (
                <Typography
                  variant="caption"
                  sx={{
                    display: 'block',
                    mb: 0.5,
                    fontWeight: 600,
                    color: msg.ownMessage ? 'primary.contrastText' : 'text.secondary',
                  }}
                >
                  {msg.senderAlias}
                </Typography>
              )}
              {msg.personalInfoWarning && (
                <Alert severity="warning" sx={{ mb: 0.5, py: 0 }}>
                  This message may contain personal information.
                </Alert>
              )}
              <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>
                {msg.content}
              </Typography>
              <Typography
                variant="caption"
                sx={{
                  display: 'block',
                  mt: 0.5,
                  textAlign: 'right',
                  opacity: 0.7,
                  fontSize: '0.65rem',
                }}
              >
                {new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              </Typography>
            </Paper>
          </Box>
        ))}
        <div ref={bottomRef} />
      </Box>

      {/* Error */}
      {error && (
        <Alert severity="error" sx={{ mb: 1 }}>
          {error}
        </Alert>
      )}

      {/* Input */}
      <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-end' }}>
        <TextField
          fullWidth
          size="small"
          placeholder="Type a message..."
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={handleKeyDown}
          multiline
          maxRows={3}
        />
        <IconButton color="primary" onClick={handleSend} disabled={sending || !input.trim()}>
          <SendIcon />
        </IconButton>
      </Box>
    </Container>
  );
}
