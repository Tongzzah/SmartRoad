const express = require('express');
const { body } = require('express-validator');
const router = express.Router();
const authController = require('../controllers/authController');
const { validateRequest } = require('../middleware/validate');

router.post('/login',
  [
    body('username').trim().notEmpty().withMessage('Username is required'),
    body('password').notEmpty().withMessage('Password is required'),
    validateRequest
  ],
  authController.login
);

router.post('/register',
  [
    body('username')
      .trim()
      .notEmpty().withMessage('Username is required')
      .isLength({ min: 3, max: 50 }).withMessage('Username must be between 3 and 50 characters'),
    body('password')
      .notEmpty().withMessage('Password is required')
      .isLength({ min: 6 }).withMessage('Password must be at least 6 characters long'),
    body('full_name')
      .trim()
      .notEmpty().withMessage('Full name is required'),
    body('email')
      .optional({ values: 'falsy' })
      .isEmail().withMessage('Invalid email format'),
    validateRequest
  ],
  authController.register
);

module.exports = router;
