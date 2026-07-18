const bcrypt = require('bcrypt');
const jwt = require('jsonwebtoken');
const db = require('../db');

const login = async (req, res, next) => {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ success: false, error: 'Username and password are required' });
    }

    const result = await db.query('SELECT * FROM users WHERE username = $1', [username]);
    if (result.rows.length === 0) {
      return res.status(401).json({ success: false, error: 'Invalid credentials' });
    }

    const user = result.rows[0];
    const isPasswordValid = await bcrypt.compare(password, user.password_hash);
    if (!isPasswordValid) {
      return res.status(401).json({ success: false, error: 'Invalid credentials' });
    }

    const token = jwt.sign(
      { id: user.id, username: user.username, is_admin: user.is_admin },
      process.env.JWT_SECRET,
      { expiresIn: '24h' }
    );

    const userProfile = {
      id: user.id,
      username: user.username,
      full_name: user.full_name,
      email: user.email,
      is_admin: user.is_admin,
      created_at: user.created_at
    };

    res.json({ success: true, data: { token, user: userProfile } });
  } catch (err) {
    next(err);
  }
};

const register = async (req, res, next) => {
  try {
    const { username, password, full_name, email } = req.body;
    
    // Check if username already exists
    const userExist = await db.query('SELECT id FROM users WHERE username = $1', [username]);
    if (userExist.rows.length > 0) {
      return res.status(400).json({ success: false, error: 'Username is already taken' });
    }

    if (email) {
      const emailExist = await db.query('SELECT id FROM users WHERE email = $1', [email]);
      if (emailExist.rows.length > 0) {
        return res.status(400).json({ success: false, error: 'Email is already registered' });
      }
    }

    // Hash password
    const saltRounds = 10;
    const passwordHash = await bcrypt.hash(password, saltRounds);

    // Insert user
    const result = await db.query(
      'INSERT INTO users (username, password_hash, full_name, email, is_admin) VALUES ($1, $2, $3, $4, FALSE) RETURNING *',
      [username, passwordHash, full_name, email || null]
    );

    const user = result.rows[0];

    // Generate JWT token so they are logged in immediately
    const token = jwt.sign(
      { id: user.id, username: user.username, is_admin: user.is_admin },
      process.env.JWT_SECRET,
      { expiresIn: '24h' }
    );

    const userProfile = {
      id: user.id,
      username: user.username,
      full_name: user.full_name,
      email: user.email,
      is_admin: user.is_admin,
      created_at: user.created_at
    };

    res.status(201).json({ success: true, data: { token, user: userProfile } });
  } catch (err) {
    next(err);
  }
};

module.exports = { login, register };
