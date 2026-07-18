import { useState, useEffect } from 'react';

export default function LocationName({ latitude, longitude, locationName = null, compact = false }) {
  const [location, setLocation] = useState(locationName);
  const [loading, setLoading] = useState(!locationName);

  useEffect(() => {
    if (locationName) {
      setLocation(locationName);
      setLoading(false);
      return;
    }
    if (!latitude || !longitude) {
      setLoading(false);
      return;
    }

    let isMounted = true;
    const fetchLocation = async () => {
      try {
        const res = await fetch(`https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${latitude}&longitude=${longitude}&localityLanguage=en`);
        if (res.ok) {
          const data = await res.json();
          const district = data.locality || data.city || '';
          const state = data.principalSubdivision || '';
          const placeName = [district, state].filter(Boolean).join(', ');
          if (isMounted && placeName) setLocation(placeName);
        }
      } catch (e) {
        // fallback
      } finally {
        if (isMounted) setLoading(false);
      }
    };

    fetchLocation();
    return () => { isMounted = false; };
  }, [latitude, longitude, locationName]);

  const mapsUrl = `https://www.google.com/maps?q=${latitude},${longitude}`;

  if (compact) {
    return (
      <span style={{ fontSize: '0.875rem' }}>
        {loading ? (
          <span className="text-secondary">Loading road...</span>
        ) : location ? (
          <span>📍 <strong>{location}</strong></span>
        ) : (
          <span>📍 Location ({latitude?.toFixed(4)}, {longitude?.toFixed(4)})</span>
        )}
      </span>
    );
  }

  return (
    <div>
      {loading ? (
        <span className="text-secondary" style={{ fontSize: '0.875rem' }}>Resolving location...</span>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
          <span style={{ fontSize: '1rem', fontWeight: '600', color: 'var(--primary-color)' }}>
            📍 {location || `${latitude}, ${longitude}`}
          </span>
          <span className="text-secondary" style={{ fontSize: '0.85rem' }}>
            Coordinates: {latitude}, {longitude}{' '}
            <a href={mapsUrl} target="_blank" rel="noopener noreferrer" style={{ marginLeft: '0.5rem', textDecoration: 'underline' }}>
              Open in Google Maps ↗
            </a>
          </span>
        </div>
      )}
    </div>
  );
}
