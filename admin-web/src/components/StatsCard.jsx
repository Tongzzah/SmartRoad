function StatsCard({ title, value, color }) {
  return (
    <div className="card" style={{ borderTop: `4px solid ${color}` }}>
      <h3 style={{ fontSize: '0.875rem', color: 'var(--text-secondary)', textTransform: 'uppercase', marginBottom: '0.5rem' }}>{title}</h3>
      <div style={{ fontSize: '2.5rem', fontWeight: '700', color: 'var(--text-primary)' }}>{value}</div>
    </div>
  );
}

export default StatsCard;
