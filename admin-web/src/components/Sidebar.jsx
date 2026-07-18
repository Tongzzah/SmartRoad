import { NavLink, useNavigate } from 'react-router-dom';

function Sidebar() {
  const navigate = useNavigate();

  const handleLogout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  const linkStyle = {
    display: 'block',
    padding: '0.75rem 1rem',
    marginBottom: '0.5rem',
    borderRadius: 'var(--radius-md)',
    textDecoration: 'none',
    transition: 'background-color 0.2s, color 0.2s'
  };

  return (
    <div style={{ width: '250px', backgroundColor: 'var(--surface-color)', borderRight: '1px solid var(--border-color)', display: 'flex', flexDirection: 'column' }}>
      <div style={{ padding: '1.5rem 1.5rem 1rem 1.5rem', display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
        <img src="/smartroad_logo.png" alt="SmartRoad Logo" style={{ height: '36px', width: 'auto', objectFit: 'contain' }} />
        <span style={{ fontSize: '1.5rem', fontWeight: 'bold', color: 'var(--primary-color)' }}>SmartRoad</span>
      </div>
      <nav style={{ flexGrow: 1, padding: '0 1rem' }}>
        <NavLink 
          to="/" 
          end 
          style={({ isActive }) => ({
            ...linkStyle,
            backgroundColor: isActive ? 'var(--primary-light)' : 'transparent',
            color: isActive ? 'var(--primary-color)' : 'var(--text-primary)',
            fontWeight: isActive ? '600' : '500'
          })}
        >
          Dashboard
        </NavLink>
        <NavLink 
          to="/reports" 
          style={({ isActive }) => ({
            ...linkStyle,
            backgroundColor: isActive ? 'var(--primary-light)' : 'transparent',
            color: isActive ? 'var(--primary-color)' : 'var(--text-primary)',
            fontWeight: isActive ? '600' : '500'
          })}
        >
          Manage Reports
        </NavLink>
      </nav>
      <div style={{ padding: '1rem' }}>
        <button 
          onClick={handleLogout} 
          style={{ 
            width: '100%', 
            backgroundColor: 'transparent', 
            color: 'var(--text-secondary)', 
            border: '1px solid var(--border-color)' 
          }}
          onMouseOver={(e) => { e.target.style.backgroundColor = '#f1f5f9' }}
          onMouseOut={(e) => { e.target.style.backgroundColor = 'transparent' }}
        >
          Logout
        </button>
      </div>
    </div>
  );
}

export default Sidebar;
