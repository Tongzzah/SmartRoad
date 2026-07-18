const db = require('../db');

const getMe = async (req, res, next) => {
  try {
    const userId = req.user.id;
    
    const query = `
      SELECT
        u.id, u.username, u.full_name, u.email, u.is_admin, u.created_at,
        COUNT(hr.id)::int AS total_reports,
        COALESCE(SUM(CASE WHEN hr.status = 'resolved' THEN 1 ELSE 0 END), 0)::int AS resolved_reports
      FROM users u
      LEFT JOIN hazard_reports hr ON u.id = hr.user_id
      WHERE u.id = $1
      GROUP BY u.id
    `;
    
    const result = await db.query(query, [userId]);
    
    if (result.rows.length === 0) {
      return res.status(404).json({ success: false, error: 'User not found' });
    }
    
    res.json({ success: true, data: result.rows[0] });
  } catch (err) {
    next(err);
  }
};

module.exports = {
  getMe
};
