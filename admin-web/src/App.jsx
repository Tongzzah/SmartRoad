import { Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import ManageReports from './pages/ManageReports';
import ReportDetail from './pages/ReportDetail';
import { ToastProvider } from './components/ToastProvider';

function ProtectedRoute({ children }) {
  const token = localStorage.getItem('token');
  if (!token) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function App() {
  return (
    <ToastProvider>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }>
          <Route index element={<Dashboard />} />
          <Route path="reports" element={<ManageReports />} />
          <Route path="reports/:id" element={<ReportDetail />} />
        </Route>
      </Routes>
    </ToastProvider>
  );
}

export default App;
