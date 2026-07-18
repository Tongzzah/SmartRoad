require('dotenv').config();
const express = require('express');
const cors = require('cors');

const path = require('path');

const app = express();
const port = process.env.PORT || 3000;

app.use(cors());
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// Request logging middleware
app.use((req, res, next) => {
  console.log(`${new Date().toISOString()} - ${req.method} ${req.url}`);
  next();
});

// Serve static files from the uploads directory
const staticUploads = express.static(path.join(__dirname, process.env.UPLOAD_DIR || 'uploads'));
app.use('/uploads', staticUploads);
app.use('/api/uploads', staticUploads);

// Simple health check route
app.get('/api/health', (req, res) => {
  res.json({ success: true, message: 'API is running' });
});

// Routes
const authRoutes = require('./routes/auth');
const hazardRoutes = require('./routes/hazards');
const userRoutes = require('./routes/users');
const adminRoutes = require('./routes/admin');
app.use('/api/auth', authRoutes);
app.use('/api/hazards', hazardRoutes);
app.use('/api/users', userRoutes);
app.use('/api/admin', adminRoutes);

const multer = require('multer');

// Error handling middleware
app.use((err, req, res, next) => {
  console.error(err.stack);

  if (err instanceof multer.MulterError) {
    if (err.code === 'LIMIT_FILE_SIZE') {
      return res.status(400).json({ success: false, error: 'File size too large (max 5MB)' });
    }
    return res.status(400).json({ success: false, error: err.message });
  }

  if (err.message && err.message.includes('Only .jpg and .png')) {
    return res.status(400).json({ success: false, error: err.message });
  }

  res.status(500).json({ success: false, error: 'Internal Server Error' });
});

app.listen(port, () => {
  console.log(`Server listening on port ${port}`);
});
