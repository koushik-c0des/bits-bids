import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  Container,
  TextField,
  Typography,
  MenuItem,
  Alert,
  Paper,
  IconButton,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { createListing, uploadMedia } from '../services/listingService';

const CATEGORIES = [
  'Electronics',
  'Books',
  'Sports',
  'Furniture',
  'Clothing',
  'Other',
];

export default function CreateListingPage() {
  const navigate = useNavigate();
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('');
  const [description, setDescription] = useState('');
  const [askingPrice, setAskingPrice] = useState('');
  const [deadline, setDeadline] = useState('');
  const [images, setImages] = useState([]);
  const [video, setVideo] = useState(null);
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [loading, setLoading] = useState(false);

  function validate() {
    const e = {};
    if (!title.trim()) e.title = 'Title is required';
    if (!category) e.category = 'Category is required';
    if (!description.trim()) e.description = 'Description is required';
    if (!askingPrice || Number(askingPrice) <= 0)
      e.askingPrice = 'Enter a valid price';
    if (!deadline) e.deadline = 'Deadline is required';
    if (images.length === 0) e.images = 'At least 1 image is required';
    if (images.length > 10) e.images = 'Maximum 10 images allowed';
    setErrors(e);
    return Object.keys(e).length === 0;
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setSubmitError('');
    if (!validate()) return;

    setLoading(true);
    try {
      const res = await createListing({
        title: title.trim(),
        category,
        description: description.trim(),
        askingPrice: Math.round(Number(askingPrice) * 100),
        biddingDeadline: new Date(deadline).toISOString(),
      });

      const listingId = res.data.id;

      const mediaFiles = [...images];
      if (video) mediaFiles.push(video);
      if (mediaFiles.length > 0) {
        await uploadMedia(listingId, mediaFiles);
      }

      navigate(`/listings/${listingId}`);
    } catch (err) {
      setSubmitError(
        err.response?.data?.message || 'Failed to create listing.'
      );
    } finally {
      setLoading(false);
    }
  }

  function handleImageChange(e) {
    const files = Array.from(e.target.files || []);
    setImages((prev) => [...prev, ...files].slice(0, 10));
  }

  function removeImage(index) {
    setImages((prev) => prev.filter((_, i) => i !== index));
  }

  return (
    <Container maxWidth="sm" sx={{ py: { xs: 2, md: 4 }, px: { xs: 2, md: 3 } }}>
      <Paper elevation={3} sx={{ p: 4 }}>
        <Typography variant="h5" fontWeight="bold" gutterBottom>
          Create Listing
        </Typography>

        {submitError && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {submitError}
          </Alert>
        )}

        <Box component="form" onSubmit={handleSubmit} noValidate>
          <TextField
            label="Title"
            fullWidth
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            error={!!errors.title}
            helperText={errors.title}
            sx={{ mb: 2 }}
          />

          <TextField
            label="Category"
            select
            fullWidth
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            error={!!errors.category}
            helperText={errors.category}
            sx={{ mb: 2 }}
          >
            {CATEGORIES.map((c) => (
              <MenuItem key={c} value={c}>
                {c}
              </MenuItem>
            ))}
          </TextField>

          <TextField
            label="Description"
            fullWidth
            multiline
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            error={!!errors.description}
            helperText={errors.description}
            sx={{ mb: 2 }}
          />

          <TextField
            label="Asking Price (BITScoin)"
            type="number"
            fullWidth
            value={askingPrice}
            onChange={(e) => setAskingPrice(e.target.value)}
            error={!!errors.askingPrice}
            helperText={errors.askingPrice}
            sx={{ mb: 2 }}
          />

          <TextField
            label="Bidding Deadline"
            type="datetime-local"
            fullWidth
            value={deadline}
            onChange={(e) => setDeadline(e.target.value)}
            error={!!errors.deadline}
            helperText={errors.deadline}
            slotProps={{ inputLabel: { shrink: true } }}
            sx={{ mb: 2 }}
          />

          <Typography variant="subtitle2" sx={{ mb: 1 }}>
            Images (1–10, JPEG/PNG/WebP, max 5MB each)
          </Typography>
          <Button variant="outlined" component="label" sx={{ mb: 1 }}>
            Add Images
            <input
              type="file"
              hidden
              multiple
              accept="image/jpeg,image/png,image/webp"
              onChange={handleImageChange}
            />
          </Button>
          {errors.images && (
            <Typography color="error" variant="caption" display="block">
              {errors.images}
            </Typography>
          )}
          {images.map((file, i) => (
            <Box key={i} sx={{ display: 'flex', alignItems: 'center', mb: 0.5 }}>
              <Typography variant="body2" sx={{ flex: 1 }} noWrap>
                {file.name}
              </Typography>
              <IconButton size="small" onClick={() => removeImage(i)}>
                <DeleteIcon fontSize="small" />
              </IconButton>
            </Box>
          ))}

          <Typography variant="subtitle2" sx={{ mt: 2, mb: 1 }}>
            Video (optional, MP4, max 50MB)
          </Typography>
          <Button variant="outlined" component="label" sx={{ mb: 2 }}>
            {video ? video.name : 'Add Video'}
            <input
              type="file"
              hidden
              accept="video/mp4"
              onChange={(e) => setVideo(e.target.files?.[0] || null)}
            />
          </Button>
          {video && (
            <Button size="small" onClick={() => setVideo(null)} sx={{ ml: 1 }}>
              Remove
            </Button>
          )}

          <Button
            type="submit"
            variant="contained"
            fullWidth
            size="large"
            disabled={loading}
            sx={{ mt: 2 }}
          >
            {loading ? 'Creating…' : 'Create Listing'}
          </Button>
        </Box>
      </Paper>
    </Container>
  );
}
