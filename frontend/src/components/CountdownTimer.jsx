import { useState, useEffect } from 'react';
import { Typography, Box } from '@mui/material';
import AccessTimeIcon from '@mui/icons-material/AccessTime';

function calcRemaining(deadline) {
  const diff = new Date(deadline) - new Date();
  if (diff <= 0) return null;
  return {
    days: Math.floor(diff / (1000 * 60 * 60 * 24)),
    hours: Math.floor((diff / (1000 * 60 * 60)) % 24),
    minutes: Math.floor((diff / (1000 * 60)) % 60),
    seconds: Math.floor((diff / 1000) % 60),
  };
}

export default function CountdownTimer({ deadline }) {
  const [remaining, setRemaining] = useState(() => calcRemaining(deadline));

  useEffect(() => {
    const timer = setInterval(() => {
      const r = calcRemaining(deadline);
      setRemaining(r);
      if (!r) clearInterval(timer);
    }, 1000);
    return () => clearInterval(timer);
  }, [deadline]);

  if (!remaining) {
    return (
      <Typography variant="body1" color="error" fontWeight={600}>
        Bidding Ended
      </Typography>
    );
  }

  const parts = [];
  if (remaining.days > 0) parts.push(`${remaining.days}d`);
  parts.push(`${remaining.hours}h`);
  parts.push(`${remaining.minutes}m`);
  parts.push(`${remaining.seconds}s`);

  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
      <AccessTimeIcon color="action" />
      <Typography variant="body1" fontWeight={600}>
        {parts.join(' ')} remaining
      </Typography>
    </Box>
  );
}
