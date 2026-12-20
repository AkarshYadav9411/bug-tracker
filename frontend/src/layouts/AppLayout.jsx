import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity, Bell, Boxes, ChevronDown, CircleHelp, Command, FolderKanban, LayoutDashboard,
  ListTodo, LogOut, Menu, Moon, Plus, Search, Settings, Sun, Users, X
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { notificationApi } from '../api/client';
import { useToast } from '../context/ToastContext';
import Modal from '../components/Modal';
import { projectApi } from '../api/client';
import { useForm } from 'react-hook-form';

const links = [
  { to: '/app', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/app/projects', label: 'Projects', icon: FolderKanban },
  { to: '/app/tickets', label: 'Issues', icon: ListTodo },
  { to: '/app/board', label: 'Board', icon: Boxes },
  { to: '/app/team', label: 'Team', icon: Users },
  { to: '/app/notifications', label: 'Notifications', icon: Bell, badge: true }
];

export default function AppLayout() {
  const { user, signOut } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const toast = useToast();
  const [unread, setUnread] = useState(0);
  const [menuOpen, setMenuOpen] = useState(false);
  const [quickCreate, setQuickCreate] = useState(false);
  const [dark, setDark] = useState(localStorage.getItem('bugflow.theme') === 'dark');

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
    localStorage.setItem('bugflow.theme', dark ? 'dark' : 'light');
  }, [dark]);

  useEffect(() => {
    let active = true;
    const refresh = () => notificationApi.unread().then(({ data }) => active && setUnread(data.count)).catch(() => {});
    refresh();
    const timer = window.setInterval(refresh, 45000);
    return () => { active = false; window.clearInterval(timer); };
  }, [location.pathname]);

  const initials = (user?.fullName || 'U').split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
  const pageTitle = links.find((item) => item.to === location.pathname)?.label
    || (location.pathname.includes('/projects/') ? 'Project workspace' : location.pathname.includes('/tickets/') ? 'Issue details' : 'Workspace');

  return (
    <div className="app-shell">
      <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
        <Link to="/app" className="brand-lockup" onClick={() => setMenuOpen(false)}>
          <span className="brand-mark"><Activity size={20} strokeWidth={2.6} /></span>
          <span>bugflow<span className="brand-period">.</span></span>
          <button className="sidebar-close icon-btn" aria-label="Close menu" onClick={(event) => { event.preventDefault(); setMenuOpen(false); }}><X size={18} /></button>
        </Link>
        <div className="workspace-switch">
          <div className="workspace-icon">B</div>
          <div className="workspace-copy"><strong>BugFlow Studio</strong><small>Personal workspace</small></div>
          <ChevronDown size={15} />
        </div>
        <button className="sidebar-create" onClick={() => setQuickCreate(true)}><Plus size={16} /> Create new <span>⌘ K</span></button>
        <div className="nav-label">WORKSPACE</div>
        <nav className="main-nav">
          {links.map(({ to, label, icon: Icon, end, badge }) => (
            <NavLink key={to} to={to} end={end} onClick={() => setMenuOpen(false)} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
              {badge && unread > 0 && <span className="nav-badge">{unread}</span>}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="sidebar-hint">
            <div className="hint-orbit"><Command size={17} /></div>
            <strong>Work, in sync.</strong>
            <p>Small steps make big progress. Keep your team in the loop.</p>
            <button onClick={() => navigate('/app/settings')}>Explore settings <span>↗</span></button>
          </div>
          <NavLink to="/app/settings" className="nav-link"><Settings size={18} /> Settings</NavLink>
          <button className="nav-link" onClick={() => navigate('/app/profile')}><CircleHelp size={18} /> Help & profile</button>
          <div className="profile-mini">
            <div className="avatar">{initials}</div>
            <div className="profile-copy"><strong>{user?.fullName}</strong><small>{user?.roles?.[0]?.replace('_', ' ') || 'Member'}</small></div>
            <button className="icon-btn" aria-label="Sign out" onClick={signOut}><LogOut size={17} /></button>
          </div>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <button className="mobile-menu icon-btn" onClick={() => setMenuOpen(true)} aria-label="Open menu"><Menu size={20} /></button>
          <div className="breadcrumbs"><span>Workspace</span><span className="crumb-slash">/</span><strong>{pageTitle}</strong></div>
          <div className="top-actions">
            <label className="global-search"><Search size={16} /><input placeholder="Search anything…" onKeyDown={(event) => {
              if (event.key === 'Enter' && event.currentTarget.value.trim()) navigate(`/app/tickets?search=${encodeURIComponent(event.currentTarget.value.trim())}`);
            }} /><kbd>⌘ K</kbd></label>
            <button className="icon-btn theme-toggle" aria-label="Toggle dark mode" onClick={() => setDark((value) => !value)}>{dark ? <Sun size={18} /> : <Moon size={18} />}</button>
            <button className="icon-btn notification-top" aria-label="Notifications" onClick={() => navigate('/app/notifications')}><Bell size={18} />{unread > 0 && <i />}</button>
            <button className="avatar avatar-top" onClick={() => navigate('/app/profile')} aria-label="Open profile">{initials}</button>
          </div>
        </header>
        <div className="page-wrap"><Outlet /></div>
      </main>
      {menuOpen && <button className="sidebar-scrim" aria-label="Close navigation" onClick={() => setMenuOpen(false)} />}
      <QuickCreate open={quickCreate} onClose={() => setQuickCreate(false)} onCreated={(project) => {
        toast('Project created');
        setQuickCreate(false);
        navigate(`/app/projects/${project.id}`);
      }} />
    </div>
  );
}

function QuickCreate({ open, onClose, onCreated }) {
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm();
  const toast = useToast();
  const submit = async (values) => {
    try {
      const { data } = await projectApi.create({ ...values, key: values.key.toUpperCase() });
      reset();
      onCreated(data);
    } catch (error) {
      toast(error.response?.data?.message || 'Could not create project', 'error');
    }
  };
  return <Modal open={open} onClose={onClose} title="Create a project">
    <form className="form-stack" onSubmit={handleSubmit(submit)}>
      <label>Project name<input autoFocus placeholder="e.g. Mobile app refresh" {...register('name', { required: 'Name is required', maxLength: 160 })} /></label>
      {errors.name && <span className="field-error">{errors.name.message}</span>}
      <label>Project key<input placeholder="e.g. APP" maxLength={20} {...register('key', { required: 'Project key is required', pattern: { value: /^[A-Za-z0-9_-]+$/, message: 'Use letters, numbers, - or _' } })} /></label>
      {errors.key && <span className="field-error">{errors.key.message}</span>}
      <label>Description<textarea rows="3" {...register('description')} /></label>
      <div className="form-actions"><button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button><button className="btn btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Creating…' : 'Create project'}</button></div>
    </form>
  </Modal>;
}
