import { useState } from 'react';
import { Link, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { Activity, ArrowRight, ArrowUpRight, Check, ChevronRight, Eye, EyeOff, Layers3, Menu, ShieldCheck, Sparkles, X } from 'lucide-react';
import { useForm } from 'react-hook-form';
import { authApi } from './api/client';
import { useAuth } from './context/AuthContext';
import { useToast } from './context/ToastContext';
import ProtectedRoute from './components/ProtectedRoute';
import AppLayout from './layouts/AppLayout';
import {
  BoardPage, DashboardPage, NotificationsPage, ProfilePage, ProjectDetailsPage, ProjectsPage,
  SettingsPage, TeamPage, TicketDetailsPage, TicketsPage
} from './pages/Pages';

export default function App() {
  return <Routes>
    <Route path="/" element={<LandingPage />} />
    <Route path="/login" element={<AuthPage mode="login" />} />
    <Route path="/signup" element={<AuthPage mode="signup" />} />
    <Route element={<ProtectedRoute />}>
      <Route path="/app" element={<AppLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="projects" element={<ProjectsPage />} />
        <Route path="projects/:id" element={<ProjectDetailsPage />} />
        <Route path="tickets" element={<TicketsPage />} />
        <Route path="tickets/:id" element={<TicketDetailsPage />} />
        <Route path="board" element={<BoardPage />} />
        <Route path="team" element={<TeamPage />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route path="profile" element={<ProfilePage />} />
        <Route path="settings" element={<SettingsPage />} />
      </Route>
    </Route>
    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes>;
}

function LandingPage() {
  const [menu, setMenu] = useState(false);
  return <main className="landing-page">
    <header className="landing-nav">
      <Link to="/" className="brand-lockup"><span className="brand-mark"><Activity size={20} strokeWidth={2.6} /></span><span>bugflow<span className="brand-period">.</span></span></Link>
      <nav className={menu ? 'landing-links landing-links-open' : 'landing-links'}>
        <a href="#product" onClick={() => setMenu(false)}>Product</a><a href="#how" onClick={() => setMenu(false)}>How it works</a><a href="#teams" onClick={() => setMenu(false)}>For teams</a>
        <Link to="/login" className="mobile-auth-link">Log in</Link><Link to="/signup" className="mobile-auth-link mobile-signup">Get started <ArrowRight size={15} /></Link>
      </nav>
      <div className="landing-actions"><Link to="/login" className="landing-login">Log in</Link><Link to="/signup" className="btn btn-primary">Get started <ArrowRight size={15} /></Link></div>
      <button className="landing-menu icon-btn" aria-label="Toggle navigation" onClick={() => setMenu(!menu)}>{menu ? <X size={20} /> : <Menu size={20} />}</button>
    </header>
    <section className="hero-section" id="product">
      <div className="hero-copy"><span className="hero-badge"><span /> THE CALMER WAY TO SHIP <ChevronRight size={13} /></span>
        <h1>Make work<br />flow <em>forward.</em></h1>
        <p>Bring your projects, people and priorities into focus. BugFlow helps teams trade scattered updates for clear momentum.</p>
        <div className="hero-actions"><Link to="/signup" className="btn btn-primary btn-large">Start building for free <ArrowRight size={16} /></Link><a className="watch-link" href="#how"><span><ArrowUpRight size={15} /></span> See how it works</a></div>
        <div className="hero-proof"><div className="proof-avatars"><span>A</span><span>M</span><span>J</span><span>+</span></div><div><strong>Made for teams that care</strong><small>One clear place to do your best work.</small></div></div>
      </div>
      <div className="hero-visual">
        <div className="visual-orbit orbit-one" /><div className="visual-orbit orbit-two" />
        <div className="floating-card card-project"><span className="mini-project-icon">S</span><span><b>Website refresh</b><small>Project is moving nicely</small></span><span className="mini-progress"><i /></span></div>
        <div className="preview-window">
          <div className="preview-top"><div className="preview-dots"><i /><i /><i /></div><div className="preview-brand"><span className="brand-mark"><Activity size={13} /></span> bugflow</div><span className="preview-user">A</span></div>
          <div className="preview-content"><div className="preview-sidebar"><i className="selected" /><i /><i /><i /><i /></div><div className="preview-main">
            <div className="preview-greeting"><small>MONDAY, LET'S MAKE IT COUNT</small><h3>Good morning, Alex <span>✦</span></h3></div>
            <div className="preview-stats"><div><small>Projects</small><b>08</b><i>↗ 12%</i></div><div><small>Open issues</small><b>24</b><i>↘ 8%</i></div><div><small>Team velocity</small><b>86%</b><i>↗ 6%</i></div></div>
            <div className="preview-board-head"><b>My board</b><small>View all <ArrowRight size={9} /></small></div>
            <div className="preview-board"><div><span className="preview-column-title"><i className="p-dot p-gray" />TO DO <b>2</b></span><div className="preview-task"><small>WEB-18</small><strong>Update welcome page copy</strong><span>◎ Design system</span></div><div className="preview-task"><small>WEB-21</small><strong>Gather launch feedback</strong><span>◎ Website refresh</span></div></div><div><span className="preview-column-title"><i className="p-dot p-purple" />IN PROGRESS <b>1</b></span><div className="preview-task preview-task-live"><small>APP-06 <i>↗</i></small><strong>Polish mobile navigation</strong><span>◎ Mobile app <b>A</b></span></div></div></div>
          </div></div></div>
        <div className="floating-card card-complete"><span><Check size={14} /></span><div><b>Nice progress!</b><small>Design system · 4 tasks done</small></div></div>
        <div className="floating-spark spark-one">✦</div><div className="floating-spark spark-two">✳</div>
      </div>
    </section>
    <section className="trusted-strip"><p>THE KIND OF CLARITY EVERY TEAM DESERVES</p><div><span><Layers3 size={17} /> product teams</span><span><ShieldCheck size={17} /> engineering</span><span><Sparkles size={17} /> creative studios</span><span><Activity size={17} /> growing teams</span></div></section>
    <section className="landing-feature" id="how"><span className="eyebrow">LESS NOISE, MORE MOMENTUM</span><h2>Everything in its right place.</h2><p>Clear priorities. Shared context. Work that keeps moving.</p><div className="feature-cards"><article><span className="feature-icon feature-violet"><Layers3 size={20} /></span><h3>See the whole picture</h3><p>Bring projects, tasks and progress into one focused workspace.</p></article><article><span className="feature-icon feature-blue"><Activity size={20} /></span><h3>Keep momentum visible</h3><p>Move work forward with a board that makes the next step obvious.</p></article><article id="teams"><span className="feature-icon feature-gold"><ShieldCheck size={20} /></span><h3>Make teamwork feel easy</h3><p>Give every teammate context, ownership and room to do their best.</p></article></div></section>
    <section className="landing-cta"><span className="eyebrow">YOUR NEXT GOOD THING STARTS HERE</span><h2>Let's make progress<br /><em>feel natural.</em></h2><Link to="/signup" className="btn btn-primary btn-large">Create your workspace <ArrowRight size={16} /></Link><small>Free to start · Your work stays yours</small></section>
    <footer className="landing-footer"><Link to="/" className="brand-lockup"><span className="brand-mark"><Activity size={17} /></span><span>bugflow<span className="brand-period">.</span></span></Link><small>Thoughtful work, better together.</small><small>© 2026 BugFlow</small></footer>
  </main>;
}

function AuthPage({ mode }) {
  const signup = mode === 'signup';
  const navigate = useNavigate();
  const location = useLocation();
  const { user, acceptAuth } = useAuth();
  const toast = useToast();
  const [showPassword, setShowPassword] = useState(false);
  const { register, handleSubmit, watch, formState: { errors, isSubmitting } } = useForm();
  if (user) return <Navigate to="/app" replace />;
  const password = watch('password', '');
  const submit = async (values) => {
    try {
      const { data } = signup
        ? await authApi.register({ fullName: values.fullName, email: values.email, password: values.password })
        : await authApi.login({ email: values.email, password: values.password });
      acceptAuth(data);
      navigate(location.state?.from?.pathname || '/app', { replace: true });
    } catch (error) {
      toast(error.response?.data?.message || (signup ? 'Unable to create your account' : 'Email or password is incorrect'), 'error');
    }
  };
  return <main className="auth-page">
    <Link to="/" className="brand-lockup auth-brand"><span className="brand-mark"><Activity size={20} /></span><span>bugflow<span className="brand-period">.</span></span></Link>
    <div className="auth-layout">
      <aside className="auth-aside"><div className="auth-aside-mark"><Sparkles size={19} /></div><span className="eyebrow">{signup ? 'A FRESH START' : 'WELCOME BACK'}</span><h1>{signup ? <>Give good work<br />a <em>place to grow.</em></> : <>A little more focus.<br /><em>A lot more flow.</em></>}</h1><p>{signup ? 'A thoughtful workspace makes room for great ideas. Get yours started in just a moment.' : 'Your projects are right where you left them. Pick up where your team is making progress.'}</p>
      <div className="auth-aside-quote"><span>“</span><p>Clarity is a kindness you give your future self.</p><small>— THE BUGFLOW WAY</small></div>
      </aside>
      <section className="auth-card">
        <div className="auth-card-heading"><span className="eyebrow">{signup ? 'YOUR WORKSPACE STARTS HERE' : 'YOUR TEAM IS WAITING'}</span><h2>{signup ? 'Create your account' : 'Welcome back'}</h2><p>{signup ? 'A few details and you’re on your way.' : 'Sign in to pick up where you left off.'}</p></div>
        <form className="form-stack auth-form" onSubmit={handleSubmit(submit)}>
          {signup && <label>Your name<input autoComplete="name" placeholder="Alex Morgan" {...register('fullName', { required: 'Your name is required', maxLength: 120 })} />{errors.fullName && <small className="field-error">{errors.fullName.message}</small>}</label>}
          <label>Work email<input type="email" autoComplete="email" placeholder="you@company.com" {...register('email', { required: 'Email is required', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email address' } })} />{errors.email && <small className="field-error">{errors.email.message}</small>}</label>
          <label>Password<span className="password-wrap"><input type={showPassword ? 'text' : 'password'} autoComplete={signup ? 'new-password' : 'current-password'} placeholder={signup ? 'At least 12 characters' : 'Your password'} {...register('password', { required: 'Password is required', minLength: signup ? { value: 12, message: 'Use at least 12 characters' } : undefined, maxLength: { value: 72, message: 'Password is too long' } })} /><button type="button" className="password-toggle" aria-label={showPassword ? 'Hide password' : 'Show password'} onClick={() => setShowPassword(!showPassword)}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></span>{errors.password && <small className="field-error">{errors.password.message}</small>}</label>
          {signup && <p className="auth-security"><ShieldCheck size={14} /> Your account starts with a secure developer role. Admins can update access later.</p>}
          <button className="btn btn-primary auth-submit" disabled={isSubmitting}>{isSubmitting ? 'One moment…' : signup ? 'Create your account' : 'Sign in'}<ArrowRight size={16} /></button>
        </form>
        <div className="auth-switch">{signup ? 'Already have a workspace?' : 'New to BugFlow?'} <Link to={signup ? '/login' : '/signup'}>{signup ? 'Sign in' : 'Create an account'} <ArrowUpRight size={14} /></Link></div>
        <div className="auth-privacy"><ShieldCheck size={13} /> Your work is private to your team.</div>
      </section>
    </div>
    <footer className="auth-footer"><span>© 2026 BugFlow</span><span>Made for thoughtful teams</span><Link to="/">Back to home <ArrowRight size={13} /></Link></footer>
  </main>;
}
