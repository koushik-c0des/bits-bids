import { useNavigate } from 'react-router-dom';
import {
  Card,
  CardActionArea,
  CardContent,
  CardMedia,
  Typography,
  Chip,
  Box,
} from '@mui/material';
import AccessTimeIcon from '@mui/icons-material/AccessTime';

function formatTimeRemaining(deadline) {
  const now = new Date();
  const end = new Date(deadline);
  const diff = end - now;
  if (diff <= 0) return 'Ended';
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  const hours = Math.floor((diff / (1000 * 60 * 60)) % 24);
  const minutes = Math.floor((diff / (1000 * 60)) % 60);
  if (days > 0) return `${days}d ${hours}h left`;
  if (hours > 0) return `${hours}h ${minutes}m left`;
  return `${minutes}m left`;
}

export default function ListingCard({ listing }) {
  const navigate = useNavigate();
  const primaryImage =
    listing.mediaUrls && listing.mediaUrls.length > 0
      ? listing.mediaUrls[0]
      : null;

  const displayPrice = listing.highestBid ?? listing.askingPrice;
  const priceLabel = listing.highestBid ? 'Highest Bid' : 'Asking Price';

  return (
    <Card sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardActionArea
        onClick={() => navigate(`/listings/${listing.id}`)}
        sx={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'stretch' }}
      >
        <CardMedia
          component="img"
          height="180"
          image={primaryImage || '/placeholder.png'}
          alt={listing.title}
          sx={{ objectFit: 'cover', bgcolor: 'grey.200' }}
        />
        <CardContent sx={{ flex: 1 }}>
          <Typography variant="subtitle1" noWrap fontWeight={600}>
            {listing.title}
          </Typography>
          {listing.category && (
            <Chip label={listing.category} size="small" sx={{ mt: 0.5, mb: 1 }} />
          )}
          <Typography variant="h6" color="primary">
            {(displayPrice / 100).toFixed(2)} BITScoin
          </Typography>
          <Typography variant="caption" color="text.secondary">
            {priceLabel}
          </Typography>
          <Box sx={{ display: 'flex', alignItems: 'center', mt: 1, gap: 0.5 }}>
            <AccessTimeIcon fontSize="small" color="action" />
            <Typography variant="body2" color="text.secondary">
              {formatTimeRemaining(listing.biddingDeadline)}
            </Typography>
          </Box>
        </CardContent>
      </CardActionArea>
    </Card>
  );
}
