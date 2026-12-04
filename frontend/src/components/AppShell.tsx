import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const NAV: Record<string, { to: string; label: string }[]> = {
  ADMIN: [{ to: '/admin/skus', label: 'SKU Master' }, { to: '/admin/skus/new', label: 'New SKU' }],
  DESIGNER: [{ to: '/designer/library', label: 'Design Library' }],
  CONSULTANT: [{ to: '/consultant/library', label: 'Design Library' }, { to: '/consultant/projects', label: 'Projects' }],
};

const WORKSPACE: Record<string, string> = {
  ADMIN: 'Product Truth',
  DESIGNER: 'Design Truth',
  CONSULTANT: 'Project Truth',
};

export function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  if (!user) return null;
  return (
    <div className="shell">
      <header className="topbar">
        <div className="brand">
          <img src="/favicon.svg" alt="" width={24} height={24} />
          <span>WallCraft OS</span>
          <span className="workspace">{WORKSPACE[user.role]}</span>
        </div>
        <nav>
          {NAV[user.role].map((n) => (
            <NavLink key={n.to} to={n.to} end>{n.label}</NavLink>
          ))}
        </nav>
        <div className="user">
          <span>{user.displayName} · {user.role}</span>
          <button className="btn btn-ghost" onClick={() => { logout(); navigate('/login'); }}>Sign out</button>
        </div>
      </header>
      <main className="content"><Outlet /></main>
    </div>
  );
}
