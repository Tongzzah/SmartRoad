require('dotenv').config({ path: require('path').resolve(__dirname, '../.env') });
const bcrypt = require('bcrypt');
const db = require('../db');

async function seed() {
  try {
    const hash = await bcrypt.hash('admin123', 10);
    const result = await db.query(
      `INSERT INTO users (username, password_hash, full_name, email, is_admin) 
       VALUES ($1, $2, $3, $4, $5) 
       ON CONFLICT (username) DO NOTHING RETURNING id`,
      ['admin', hash, 'Admin User', 'admin@smartroad.local', true]
    );
    if (result.rows.length > 0) {
      console.log('Admin user seeded successfully (id:', result.rows[0].id, ')');
    } else {
      console.log('Admin user already exists');
    }
  } catch (err) {
    console.error('Error seeding admin user:', err);
  } finally {
    process.exit();
  }
}

seed();
