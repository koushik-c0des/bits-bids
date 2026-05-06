import { useState, useEffect, useCallback } from 'react';
import {
  Container,
  Grid,
  Typography,
  Box,
  Pagination,
  CircularProgress,
  Alert,
} from '@mui/material';
import SearchBar from '../components/SearchBar';
import ListingCard from '../components/ListingCard';
import { getListings } from '../services/listingService';

export default function HomePage() {
  const [listings, setListings] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [searchParams, setSearchParams] = useState({});

  const fetchListings = useCallback(async (params, pageNum) => {
    setLoading(true);
    setError(null);
    try {
      const res = await getListings({ ...params, page: pageNum, size: 12 });
      const data = res.data;
      setListings(data.content || []);
      setTotalPages(data.totalPages || 0);
    } catch (err) {
      setError('Failed to load listings. Please try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchListings(searchParams, page);
  }, [searchParams, page, fetchListings]);

  const handleSearch = (params) => {
    setPage(0);
    setSearchParams(params);
  };

  const handlePageChange = (_event, value) => {
    setPage(value - 1);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 2, md: 3 }, px: { xs: 2, md: 3 } }}>
      <Typography variant="h4" fontWeight={700} gutterBottom>
        BITSbids
      </Typography>
      <SearchBar onSearch={handleSearch} />

      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
          <CircularProgress />
        </Box>
      ) : listings.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Typography variant="h6" color="text.secondary">
            No results found
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
            Try broadening your search or selecting a different category.
          </Typography>
        </Box>
      ) : (
        <>
          <Grid container spacing={2}>
            {listings.map((listing) => (
              <Grid
                key={listing.id}
                size={{ xs: 12, sm: 6, md: 4 }}
              >
                <ListingCard listing={listing} />
              </Grid>
            ))}
          </Grid>
          {totalPages > 1 && (
            <Box sx={{ display: 'flex', justifyContent: 'center', mt: 4 }}>
              <Pagination
                count={totalPages}
                page={page + 1}
                onChange={handlePageChange}
                color="primary"
              />
            </Box>
          )}
        </>
      )}
    </Container>
  );
}
