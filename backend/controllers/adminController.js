const db = require('../db');

const getStats = async (req, res, next) => {
  try {
    const usersResult = await db.query('SELECT COUNT(*)::int AS total_users FROM users');
    
    const reportsResult = await db.query(`
      SELECT
        COUNT(*)::int AS total_reports,
        COALESCE(SUM(CASE WHEN status != 'resolved' THEN 1 ELSE 0 END), 0)::int AS open_reports,
        COALESCE(SUM(CASE WHEN status = 'resolved' THEN 1 ELSE 0 END), 0)::int AS resolved_reports
      FROM hazard_reports
    `);
    
    const stats = {
      total_users: usersResult.rows[0].total_users,
      total_reports: reportsResult.rows[0].total_reports,
      open_reports: reportsResult.rows[0].open_reports,
      resolved_reports: reportsResult.rows[0].resolved_reports
    };
    
    res.json({ success: true, data: stats });
  } catch (err) {
    next(err);
  }
};

module.exports = {
  getStats
};
