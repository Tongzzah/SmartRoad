const db = require('../db');
const fs = require('fs');
const path = require('path');
const { getPlaceName } = require('../utils/geocoding');

// Helper to convert DD-MM-YYYY to YYYY-MM-DD for postgres
const parseDate = (dateStr) => {
  const parts = dateStr.split('-');
  if (parts.length === 3) {
    // parts[0] = DD, parts[1] = MM, parts[2] = YYYY
    return `${parts[2]}-${parts[1]}-${parts[0]}`;
  }
  return null;
};

const getAllHazards = async (req, res, next) => {
  try {
    const { type, status, date, search } = req.query;
    
    let query = 'SELECT * FROM hazard_reports WHERE 1=1';
    let values = [];
    let counter = 1;

    if (type) {
      query += ` AND hazard_type = $${counter++}`;
      values.push(type);
    }
    if (status) {
      query += ` AND status = $${counter++}`;
      values.push(status);
    }
    if (date) {
      const parsedDate = parseDate(date);
      if (parsedDate) {
        query += ` AND created_at::date = $${counter++}::date`;
        values.push(parsedDate);
      }
    }
    if (search) {
      query += ` AND description ILIKE $${counter++}`;
      values.push(`%${search}%`);
    }

    query += ' ORDER BY created_at DESC';

    const result = await db.query(query, values);

    // Populate missing location_names
    const rows = await Promise.all(
      result.rows.map(async (row) => {
        if (!row.location_name && row.latitude && row.longitude) {
          const placeName = await getPlaceName(row.latitude, row.longitude);
          if (placeName) {
            row.location_name = placeName;
            db.query('UPDATE hazard_reports SET location_name = $1 WHERE id = $2', [placeName, row.id]).catch(() => {});
          }
        }
        return row;
      })
    );

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
};

const getHazardById = async (req, res, next) => {
  try {
    const { id } = req.params;
    const query = `
      SELECT h.*, u.username, u.full_name 
      FROM hazard_reports h
      LEFT JOIN users u ON h.user_id = u.id
      WHERE h.id = $1
    `;
    const result = await db.query(query, [id]);
    
    if (result.rows.length === 0) {
      return res.status(404).json({ success: false, error: 'Hazard not found' });
    }

    const hazard = result.rows[0];
    if (!hazard.location_name && hazard.latitude && hazard.longitude) {
      const placeName = await getPlaceName(hazard.latitude, hazard.longitude);
      if (placeName) {
        hazard.location_name = placeName;
        db.query('UPDATE hazard_reports SET location_name = $1 WHERE id = $2', [placeName, hazard.id]).catch(() => {});
      }
    }
    
    res.json({ success: true, data: hazard });
  } catch (err) {
    next(err);
  }
};

const createHazard = async (req, res, next) => {
  try {
    const { hazard_type, description, latitude, longitude } = req.body;
    
    if (!hazard_type || !latitude || !longitude) {
      return res.status(400).json({ success: false, error: 'hazard_type, latitude, and longitude are required' });
    }

    const lat = parseFloat(latitude);
    const lng = parseFloat(longitude);
    if (isNaN(lat) || isNaN(lng)) {
      return res.status(400).json({ success: false, error: 'latitude and longitude must be valid numbers' });
    }

    let photo_url = null;
    if (req.file) {
      photo_url = `/uploads/${req.file.filename}`;
    }

    const user_agent = req.headers['user-agent'] || 'Unknown';
    const location_name = await getPlaceName(lat, lng);

    const query = `
      INSERT INTO hazard_reports (user_id, hazard_type, description, latitude, longitude, photo_url, location_name, user_agent, status, created_at, updated_at)
      VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'new', NOW(), NOW())
      RETURNING *
    `;
    const values = [req.user.id, hazard_type, description, lat, lng, photo_url, location_name, user_agent];
    
    const result = await db.query(query, values);
    res.status(201).json({ success: true, data: result.rows[0] });
  } catch (err) {
    next(err);
  }
};

const updateHazard = async (req, res, next) => {
  try {
    const { id } = req.params;
    const { hazard_type, description, latitude, longitude } = req.body;

    const query = `
      UPDATE hazard_reports 
      SET hazard_type = COALESCE($1, hazard_type),
          description = COALESCE($2, description),
          latitude = COALESCE($3, latitude),
          longitude = COALESCE($4, longitude),
          updated_at = NOW()
      WHERE id = $5
      RETURNING *
    `;
    const lat = latitude ? parseFloat(latitude) : null;
    const lng = longitude ? parseFloat(longitude) : null;
    
    const values = [hazard_type, description, lat, lng, id];
    const result = await db.query(query, values);

    if (result.rows.length === 0) {
      return res.status(404).json({ success: false, error: 'Hazard not found' });
    }
    
    res.json({ success: true, data: result.rows[0] });
  } catch (err) {
    next(err);
  }
};

const updateHazardStatus = async (req, res, next) => {
  try {
    const { id } = req.params;
    const { status } = req.body;

    if (!status) {
      return res.status(400).json({ success: false, error: 'status is required' });
    }

    const current = await db.query('SELECT status FROM hazard_reports WHERE id = $1', [id]);
    if (current.rows.length === 0) {
      return res.status(404).json({ success: false, error: 'Hazard not found' });
    }
    
    const old_status = current.rows[0].status;

    if (old_status !== status) {
      const updateResult = await db.query(
        'UPDATE hazard_reports SET status = $1, updated_at = NOW() WHERE id = $2 RETURNING *',
        [status, id]
      );

      await db.query(
        'INSERT INTO hazard_status_log (report_id, old_status, new_status, changed_by) VALUES ($1, $2, $3, $4)',
        [id, old_status, status, req.user.id]
      );

      return res.json({ success: true, data: updateResult.rows[0] });
    }

    res.json({ success: true, data: current.rows[0] });
  } catch (err) {
    next(err);
  }
};

const deleteHazard = async (req, res, next) => {
  try {
    const { id } = req.params;

    const result = await db.query('DELETE FROM hazard_reports WHERE id = $1 RETURNING photo_url', [id]);
    
    if (result.rows.length === 0) {
      return res.status(404).json({ success: false, error: 'Hazard not found' });
    }

    const photo_url = result.rows[0].photo_url;
    if (photo_url) {
      const filename = photo_url.split('/').pop();
      const filePath = path.join(process.cwd(), process.env.UPLOAD_DIR || './uploads', filename);
      if (fs.existsSync(filePath)) {
        fs.unlinkSync(filePath);
      }
    }

    res.json({ success: true, data: { message: 'Hazard deleted successfully' } });
  } catch (err) {
    next(err);
  }
};

module.exports = {
  getAllHazards,
  getHazardById,
  createHazard,
  updateHazard,
  updateHazardStatus,
  deleteHazard
};
