const getPlaceName = async (lat, lng) => {
  if (!lat || !lng) return null;

  // Try Photon Komoot API (fast, OpenStreetMap data, exact road names, no rate limit)
  try {
    const res = await fetch(`https://photon.komoot.io/reverse?lat=${lat}&lon=${lng}`);
    if (res.ok) {
      const data = await res.json();
      if (data.features && data.features.length > 0) {
        const props = data.features[0].properties;
        const road = props.name || props.street || '';
        const district = props.county ? `${props.county} District` : (props.city || props.district || '');
        const state = props.state || props.country || '';

        const parts = [road, district, state].filter(Boolean);
        if (parts.length > 0) return parts.join(', ');
      }
    }
  } catch (e) {
    // fallback
  }

  // Fallback to BigDataCloud API
  try {
    const res = await fetch(
      `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lng}&localityLanguage=en`
    );
    if (res.ok) {
      const data = await res.json();
      const district = data.locality || data.city || '';
      const state = data.principalSubdivision || '';
      const parts = [district, state].filter(Boolean);
      if (parts.length > 0) return parts.join(', ');
    }
  } catch (e) {
    // ignore
  }

  return null;
};

module.exports = { getPlaceName };
