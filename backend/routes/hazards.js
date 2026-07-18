const express = require('express');
const { body } = require('express-validator');
const router = express.Router();
const hazardController = require('../controllers/hazardController');
const { verifyToken } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/admin');
const upload = require('../middleware/upload');
const { validateRequest } = require('../middleware/validate');

// Apply verifyToken to all hazard routes
router.use(verifyToken);

router.get('/', hazardController.getAllHazards);
router.get('/:id', hazardController.getHazardById);

const hazardTypes = ['pothole', 'flood', 'accident', 'fallen_tree', 'road_sign', 'traffic_light', 'roadblock'];
const hazardStatuses = ['new', 'investigating', 'resolved'];

router.post('/', 
  upload.single('photo'),
  [
    body('hazard_type').isIn(hazardTypes).withMessage('Invalid hazard type'),
    body('latitude').isFloat({ min: -90, max: 90 }).withMessage('Valid latitude is required'),
    body('longitude').isFloat({ min: -180, max: 180 }).withMessage('Valid longitude is required'),
    validateRequest
  ],
  hazardController.createHazard
);

// Routes accessible to authenticated users
router.put('/:id', 
  [
    body('hazard_type').optional().isIn(hazardTypes).withMessage('Invalid hazard type'),
    body('latitude').optional().isFloat({ min: -90, max: 90 }).withMessage('Valid latitude is required'),
    body('longitude').optional().isFloat({ min: -180, max: 180 }).withMessage('Valid longitude is required'),
    validateRequest
  ],
  hazardController.updateHazard
);

router.patch('/:id/status', 
  [
    body('status').isIn(hazardStatuses).withMessage('Invalid status'),
    validateRequest
  ],
  hazardController.updateHazardStatus
);

router.delete('/:id', hazardController.deleteHazard);

module.exports = router;
