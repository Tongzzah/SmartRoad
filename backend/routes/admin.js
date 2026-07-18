const express = require('express');
const router = express.Router();
const adminController = require('../controllers/adminController');
const { verifyToken } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/admin');

router.use(verifyToken);
router.use(requireAdmin);

router.get('/stats', adminController.getStats);

module.exports = router;
