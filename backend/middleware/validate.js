const { validationResult } = require('express-validator');

const validateRequest = (req, res, next) => {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({
      success: false,
      error: errors.array().map(e => `${e.path}: ${e.msg}`).join(', ')
    });
  }
  next();
};

module.exports = { validateRequest };
