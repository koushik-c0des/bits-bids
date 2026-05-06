import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Container,
  Typography,
  Box,
  Grid,
  Chip,
  Divider,
  TextField,
  Button,
  CircularProgress,
  Alert,
  Paper,
  IconButton,
} from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import GavelIcon from '@mui/icons-material/Gavel';
import MessageIcon from '@mui/icons-material/Message';
import DeleteIcon from '@mui/icons-material/Delete';
import CountdownTimer from '../components/CountdownTimer';
import ImageGallery from '../components/ImageGallery';
import { getListing, deleteListing } from '../services/listingService';
import { placeBid } from '../services/bidService';
import useAuthStore from '../store/authStore';

export default function ListingDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [listing, setListing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [bidAmount, setBidAmount] = useState('');
  const [bidLoading, setBidLoading] = useState(false);
  const [bidSuccess, setBidSuccess] = useState(null);
  const [bidError, setBidError] = useState(null);
  const user = useAuthStore((s) => s.user);

  const fetchListing = async () => {
    setLoading(true);
    try {
      const res = await getListing(id);
      setListing(res.data);
    } catch (err) {
      setError('Failed to load listing.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchListing();
  }, [id]);

  const handlePlaceBid = async () => {
    const amount = parseFloat(bidAmount);
    if (!amount || amount <= 0) {
      setBidError('Please enter a valid bid amount.');
      return;
    }
    const amountInCents = Math.round(amount * 100);
    setBidLoading(true);
    setBidError(null);
    setBidSuccess(null);
    try {
      await placeBid(id, amountInCents);
      setBidSuccess('Bid placed successfully!');
      setBidAmount('');
      await fetchListing();
    } catch (err) {
      const msg =
        err.response?.data?.error?.message ||
        err.response?.data?.message ||
        err.response?.data ||
        'Failed to place bid.';
      setBidError(typeof msg === 'string' ? msg : 'Failed to place bid.');
    } finally {
      setBidLoading(false);
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (error || !listing) {
    return (
      <Container maxWidth="md" sx={{ py: 4 }}>
        <Alert severity="error">{error || 'Listing not found.'}</Alert>
      </Container>
    );
  }

  const images = (listing.mediaUrls || []).filter(
    (url) => !url.includes('video')
  );
  const video = (listing.mediaUrls || []).find((url) =>
    url.includes('video')
  );

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 2, md: 3 }, px: { xs: 2, md: 3 } }}>
      <IconButton onClick={() => navigate(-1)} sx={{ mb: 1 }}>
        <ArrowBackIcon />
      </IconButton>

      <Grid container spacing={{ xs: 2, md: 4 }}>
        {/* Left: Images / Video */}
        <Grid size={{ xs: 12, md: 7 }}>
          <ImageGallery images={images} alt={listing.title} />

          {/* Video player */}
          {video && (
            <Box sx={{ mt: 2 }}>
              <Typography variant="subtitle2" gutterBottom>
                Video
              </Typography>
              <Box
                component="video"
                controls
                src={video}
                sx={{ width: '100%', borderRadius: 2, maxHeight: 400 }}
              />
            </Box>
          )}
        </Grid>

        {/* Right: Details */}
        <Grid size={{ xs: 12, md: 5 }}>
          <Typography variant="h4" fontWeight={700} gutterBottom sx={{ fontSize: { xs: '1.5rem', md: '2.125rem' } }}>
            {listing.title}
          </Typography>

          {listing.category && (
            <Chip label={listing.category} sx={{ mb: 2 }} />
          )}

          <CountdownTimer deadline={listing.biddingDeadline} />

          <Divider sx={{ my: 2 }} />

          <Box sx={{ display: 'flex', gap: { xs: 2, md: 4 }, mb: 2, flexWrap: 'wrap' }}>
            <Box>
              <Typography variant="caption" color="text.secondary">
                Asking Price
              </Typography>
              <Typography variant="h6">{(listing.askingPrice / 100).toFixed(2)} BITScoin</Typography>
            </Box>
            <Box>
              <Typography variant="caption" color="text.secondary">
                Highest Bid
              </Typography>
              <Typography variant="h6" color="primary">
                {listing.highestBid != null ? (listing.highestBid / 100).toFixed(2) : '—'}
                {listing.highestBid != null && ' BITScoin'}
              </Typography>
            </Box>
          </Box>

          <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
            {listing.bidCount} bid{listing.bidCount !== 1 ? 's' : ''} placed
          </Typography>

          <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
            Seller: {listing.sellerAlias}
          </Typography>

          <Divider sx={{ my: 2 }} />

          <Typography variant="subtitle1" fontWeight={600} gutterBottom>
            Description
          </Typography>
          <Typography variant="body1" sx={{ mb: 3, whiteSpace: 'pre-wrap' }}>
            {listing.description}
          </Typography>

          <Divider sx={{ my: 2 }} />

          {/* Place Bid section */}
          <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
            <Typography variant="subtitle1" fontWeight={600} gutterBottom>
              <GavelIcon fontSize="small" sx={{ mr: 0.5, verticalAlign: 'middle' }} />
              Place a Bid
            </Typography>
            {bidSuccess && (
              <Alert severity="success" sx={{ mb: 1 }}>{bidSuccess}</Alert>
            )}
            {bidError && (
              <Alert severity="error" sx={{ mb: 1 }}>{bidError}</Alert>
            )}
            <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start' }}>
              <TextField
                type="number"
                size="small"
                label="Bid Amount (BITScoin)"
                value={bidAmount}
                onChange={(e) => setBidAmount(e.target.value)}
                sx={{ flex: 1 }}
              />
              <Button
                variant="contained"
                onClick={handlePlaceBid}
                disabled={bidLoading || !bidAmount}
              >
                {bidLoading ? 'Placing...' : 'Bid'}
              </Button>
            </Box>
          </Paper>

          {/* Message Seller button */}
          <Button
            variant="outlined"
            startIcon={<MessageIcon />}
            fullWidth
            onClick={() => navigate(`/messages/${id}`)}
          >
            Message Seller
          </Button>

          {/* Delete listing button — only visible to the seller when no bids */}
          {user && listing.bidCount === 0 && (
            <Button
              variant="outlined"
              color="error"
              startIcon={<DeleteIcon />}
              fullWidth
              sx={{ mt: 1 }}
              onClick={async () => {
                if (window.confirm('Are you sure you want to delete this listing?')) {
                  try {
                    await deleteListing(id);
                    navigate('/');
                  } catch (err) {
                    const msg = err.response?.data?.error?.message || 'Failed to delete listing.';
                    setBidError(msg);
                  }
                }
              }}
            >
              Delete Listing
            </Button>
          )}
        </Grid>
      </Grid>
    </Container>
  );
}
