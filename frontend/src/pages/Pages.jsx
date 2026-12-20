import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { Client } from '@stomp/stompjs';
import {
  ArrowDownRight, ArrowRight, ArrowUpRight, Bell, CalendarDays, Check, CheckCheck, ChevronDown,
  Circle, Clock3, FileText, Filter, Flag, FolderKanban, Loader2, MessageSquare, MoreHorizontal,
  Paperclip, Plus, Search, Send, Shield, Sparkles, Target, Trash2, TrendingUp, Users, X
} from 'lucide-react';
import {
  Bar, BarChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis
} from 'recharts';
import { dashboardApi, notificationApi, projectApi, ticketApi, userApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import EmptyState from '../components/EmptyState';
import { Loading } from '../components/Loading';
import Modal from '../components/Modal';

const STATUSES = ['TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE'];
const STATUS_LABELS = { TODO: 'To do', IN_PROGRESS: 'In progress', IN_REVIEW: 'In review', DONE: 'Done' };
const COLORS = ['#8993a8', '#635bff', '#e3a72f', '#27a779'];
const PRIORITY_COLOR = { LOW: 'priority-low', MEDIUM: 'priority-medium', HIGH: 'priority-high', CRITICAL: 'priority-critical' };

function useLoad(loader, deps = []) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const refresh = async () => {
    setLoading(true);
    try { setData(await loader()); setError(''); }
    catch (e) { setError(e.response?.data?.message || 'Unable to load this view'); }
    finally { setLoading(false); }
  };
  useEffect(() => { refresh(); }, deps); // eslint-disable-line react-hooks/exhaustive-deps
  return { data, loading, error, refresh };
}

function PageHeader({ eyebrow, title, description, action }) {
  return <div className="page-header">
    <div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1><p>{description}</p></div>
    {action}
  </div>;
}

function ErrorState({ message, retry }) {
  return <div className="inline-error"><span>{message}</span>{retry && <button className="btn btn-ghost btn-small" onClick={retry}>Try again</button>}</div>;
}

function StatusPill({ status }) {
  return <span className={`status-pill status-${status?.toLowerCase()}`}><i />{STATUS_LABELS[status] || status}</span>;
}

function Priority({ value }) {
  return <span className={`priority ${PRIORITY_COLOR[value]}`}><Flag size={13} />{value?.toLowerCase()}</span>;
}

export function DashboardPage() {
  const { data: stats, loading, error, refresh } = useLoad(async () => (await dashboardApi.get()).data, []);
  const { user } = useAuth();
  if (loading) return <><PageHeader eyebrow="OVERVIEW" title="Good to see you" description="Your workspace at a glance." /><Loading rows={6} /></>;
  if (error) return <><PageHeader eyebrow="OVERVIEW" title="Good to see you" description="Your workspace at a glance." /><ErrorState message={error} retry={refresh} /></>;

  const cards = [
    { title: 'Total projects', value: stats.totalProjects, icon: FolderKanban, tone: 'violet', note: 'Across your workspace' },
    { title: 'Open issues', value: stats.openTickets, icon: Target, tone: 'blue', note: `${stats.completedTickets} completed` },
    { title: 'High priority', value: stats.highPriorityTickets, icon: Flag, tone: 'orange', note: 'Needs your attention' },
    { title: 'Past due', value: stats.overdueTickets, icon: Clock3, tone: 'red', note: 'Check due dates' }
  ];
  const statusChart = Object.entries(stats.ticketsByStatus || {}).map(([name, value]) => ({ name: STATUS_LABELS[name] || name, value }));
  const priorityChart = Object.entries(stats.ticketsByPriority || {}).map(([name, value]) => ({ name, value }));

  return <>
    <PageHeader eyebrow="MONDAY, LET'S MAKE IT COUNT" title={`Hey, ${user?.fullName?.split(' ')[0] || 'there'} 👋`} description="Here’s what’s happening across your projects." action={<Link className="btn btn-primary" to="/app/tickets"><Plus size={16} /> New issue</Link>} />
    <div className="stat-grid">
      {cards.map(({ title, value, icon: Icon, tone, note }, index) => <div className="stat-card" key={title} style={{ animationDelay: `${index * 65}ms` }}>
        <div className="stat-top"><span className={`stat-icon ${tone}`}><Icon size={18} /></span><span className="stat-trend"><TrendingUp size={13} /> Live</span></div>
        <div className="stat-value">{value.toLocaleString()}</div><div className="stat-title">{title}</div><div className="stat-note">{note}</div>
      </div>)}
    </div>
    <div className="dashboard-grid">
      <section className="card chart-card">
        <div className="card-heading"><div><h2>Issue activity</h2><p>Work moving through each stage</p></div><span className="chart-period"><CalendarDays size={14} /> Current</span></div>
        {stats.totalTickets === 0 ? <EmptyState title="Your board is clear" description="Create an issue and your progress will show up here." /> :
          <div className="chart-wrap"><ResponsiveContainer width="100%" height={248}><BarChart data={statusChart} barSize={42} margin={{ top: 8, right: 8, bottom: 0, left: -20 }}>
            <CartesianGrid strokeDasharray="3 5" vertical={false} stroke="var(--chart-grid)" />
            <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: 'var(--muted)', fontSize: 12 }} />
            <YAxis allowDecimals={false} axisLine={false} tickLine={false} tick={{ fill: 'var(--muted)', fontSize: 11 }} />
            <Tooltip cursor={{ fill: 'rgba(99,91,255,.06)' }} contentStyle={{ borderRadius: 12, border: '1px solid var(--line)', background: 'var(--surface)' }} />
            <Bar dataKey="value" name="Issues" radius={[7, 7, 0, 0]}>{statusChart.map((entry, index) => <Cell key={entry.name} fill={COLORS[index]} />)}</Bar>
          </BarChart></ResponsiveContainer></div>}
      </section>
      <section className="card priority-card">
        <div className="card-heading"><div><h2>Priority overview</h2><p>Keep focus on what matters</p></div><span className="icon-muted"><MoreHorizontal size={19} /></span></div>
        {stats.totalTickets === 0 ? <EmptyState title="No issues to prioritize" /> :
          <div className="priority-chart">
            <ResponsiveContainer width="100%" height={190}><PieChart><Pie data={priorityChart} dataKey="value" nameKey="name" innerRadius={56} outerRadius={80} paddingAngle={4} stroke="none">
              {priorityChart.map((entry, index) => <Cell key={entry.name} fill={['#9ba4b5', '#6488ef', '#e6a43b', '#e06b76'][index]} />)}
            </Pie><Tooltip contentStyle={{ borderRadius: 12, border: '1px solid var(--line)', background: 'var(--surface)' }} /></PieChart></ResponsiveContainer>
            <div className="priority-total"><strong>{stats.totalTickets}</strong><span>issues</span></div>
          </div>}
        <div className="legend-grid">{priorityChart.map((item, index) => <span key={item.name}><i style={{ background: ['#9ba4b5', '#6488ef', '#e6a43b', '#e06b76'][index] }} />{item.name.toLowerCase()} <b>{item.value}</b></span>)}</div>
      </section>
      <section className="card projects-card">
        <div className="card-heading"><div><h2>Project progress</h2><p>Your team’s latest projects</p></div><Link className="text-link" to="/app/projects">All projects <ArrowRight size={14} /></Link></div>
        {stats.projectProgress.length === 0 ? <EmptyState title="Start with a project" description="Projects are where your team brings work together." /> :
          <div className="project-progress-list">{stats.projectProgress.map((project) => {
            const percent = project.total ? Math.round(project.completed / project.total * 100) : 0;
            return <Link to={`/app/projects/${project.projectId}`} className="project-progress" key={project.projectId}>
              <span className="project-monogram">{project.projectName.slice(0, 1).toUpperCase()}</span>
              <span className="project-progress-copy"><strong>{project.projectName}</strong><small>{project.total} issues · {project.completed} done</small></span>
              <span className="progress-meter"><i style={{ width: `${percent}%` }} /></span><b className="progress-value">{percent}%</b>
            </Link>;
          })}</div>}
      </section>
      <section className="card trends-card">
        <div className="card-heading"><div><h2>Created over time</h2><p>New issues in the last six months</p></div><span className="stat-trend"><TrendingUp size={13} /> Trend</span></div>
        <div className="trend-list">{stats.monthlyTrends.map((month) => <div className="trend-row" key={month.month}><span>{new Date(`${month.month}-01T00:00:00`).toLocaleDateString(undefined, { month: 'short' })}</span><div className="trend-track"><i style={{ width: `${Math.min(100, month.tickets / Math.max(1, ...stats.monthlyTrends.map((m) => m.tickets)) * 100)}%` }} /></div><b>{month.tickets}</b></div>)}</div>
      </section>
    </div>
  </>;
}

export function ProjectsPage() {
  const toast = useToast();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState('');
  const { data, loading, error, refresh } = useLoad(async () => (await projectApi.list({ size: 100, search: search || undefined })).data.content || [], [search]);
  const canCreate = user?.roles?.some((role) => ['ADMIN', 'PROJECT_MANAGER'].includes(role));
  return <>
    <PageHeader eyebrow="YOUR WORKSPACE" title="Projects" description="The workspaces where your team makes progress." action={canCreate && <button className="btn btn-primary" onClick={() => setOpen(true)}><Plus size={16} /> New project</button>} />
    <div className="toolbar"><label className="search-field"><Search size={16} /><input placeholder="Find a project…" value={search} onChange={(event) => setSearch(event.target.value)} /></label><span className="subtle-count">{data?.length || 0} projects</span></div>
    {loading ? <Loading rows={4} /> : error ? <ErrorState message={error} retry={refresh} /> : data.length === 0 ? <EmptyState title={search ? 'No matching projects' : 'No projects yet'} description={search ? 'Try another search.' : 'Create a project to give your work a home.'} /> :
      <div className="project-grid">{data.map((project, index) => <Link to={`/app/projects/${project.id}`} className="project-card card" key={project.id} style={{ animationDelay: `${index * 40}ms` }}>
        <div className="project-card-top"><span className={`project-emblem emblem-${index % 5}`}>{project.key.slice(0, 2)}</span><StatusPill status={project.status} /><button className="icon-btn" onClick={(event) => event.preventDefault()}><MoreHorizontal size={18} /></button></div>
        <span className="project-key">{project.key}</span><h2>{project.name}</h2><p className="project-description">{project.description || 'A shared space for great work.'}</p>
        <div className="project-card-footer"><span><Users size={15} />{project.memberCount} members</span><span><Target size={15} />{project.ticketCount} issues</span><span className="project-owner-avatar">{project.managerName?.slice(0, 1)}</span></div>
      </Link>)}</div>}
    <ProjectModal open={open} onClose={() => setOpen(false)} onDone={(project) => { setOpen(false); toast('Project created'); navigate(`/app/projects/${project.id}`); }} />
  </>;
}

function ProjectModal({ open, onClose, onDone }) {
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm();
  const toast = useToast();
  const submit = async (values) => {
    try { const { data } = await projectApi.create({ ...values, key: values.key.toUpperCase() }); reset(); onDone(data); }
    catch (error) { toast(error.response?.data?.message || 'Could not create project', 'error'); }
  };
  return <Modal open={open} onClose={onClose} title="Create project">
    <form className="form-stack" onSubmit={handleSubmit(submit)}>
      <label>Project name<input autoFocus placeholder="Website redesign" {...register('name', { required: 'Give your project a name' })} /></label>{errors.name && <span className="field-error">{errors.name.message}</span>}
      <label>Project key<input placeholder="WEB" maxLength={20} {...register('key', { required: 'A project key is required', pattern: { value: /^[A-Za-z0-9_-]+$/, message: 'Use letters, numbers, - or _' } })} /></label>{errors.key && <span className="field-error">{errors.key.message}</span>}
      <label>Description<textarea rows="3" {...register('description')} /></label>
      <div className="form-actions"><button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button><button className="btn btn-primary" disabled={isSubmitting}>Create project</button></div>
    </form>
  </Modal>;
}

export function ProjectDetailsPage() {
  const { id } = useParams();
  const [tab, setTab] = useState('issues');
  const [memberId, setMemberId] = useState('');
  const toast = useToast();
  const { user } = useAuth();
  const { data: project, loading, error, refresh } = useLoad(async () => (await projectApi.get(id)).data, [id]);
  const team = useLoad(async () => (await projectApi.team(id)).data, [id]);
  const issues = useLoad(async () => (await ticketApi.list({ projectId: id, size: 100 })).data.content || [], [id]);
  const users = useLoad(async () => (await userApi.list({ size: 100 })).data.content || [], []);
  if (loading) return <Loading rows={5} />;
  if (error) return <ErrorState message={error} retry={refresh} />;
  const manager = project.managerName === user?.fullName;
  const canManageTeam = manager || user?.roles?.includes('ADMIN');
  const addMember = async () => {
    if (!memberId) return;
    try { await projectApi.addMember(id, memberId); setMemberId(''); await team.refresh(); toast('Teammate added'); }
    catch (e) { toast(e.response?.data?.message || 'Could not add teammate', 'error'); }
  };
  return <>
    <div className="project-hero card">
      <div className="project-hero-top"><Link to="/app/projects" className="back-link">Projects</Link><span className="crumb-slash">/</span><span>{project.key}</span></div>
      <div className="project-hero-main"><span className="project-emblem emblem-0">{project.key.slice(0, 2)}</span><div><div className="eyebrow">{project.key} · PROJECT</div><h1>{project.name}</h1><p>{project.description || 'A shared space for your team.'}</p></div><StatusPill status={project.status} /></div>
      <div className="project-hero-metrics"><span><b>{project.ticketCount}</b> issues</span><span><b>{project.memberCount}</b> teammates</span><span><b>{project.managerName}</b> project lead</span></div>
    </div>
    <div className="tabs"><button className={tab === 'issues' ? 'tab-active' : ''} onClick={() => setTab('issues')}>Issues <span>{issues.data?.length || 0}</span></button><button className={tab === 'team' ? 'tab-active' : ''} onClick={() => setTab('team')}>Team <span>{team.data?.length || 0}</span></button></div>
    {tab === 'issues' ? <TicketTable tickets={issues.data || []} loading={issues.loading} error={issues.error} onRetry={issues.refresh} /> :
      <section className="card team-card">
        <div className="card-heading"><div><h2>Project team</h2><p>People building this together.</p></div>
          {canManageTeam && <div className="add-member-inline"><select value={memberId} onChange={(event) => setMemberId(event.target.value)}><option value="">Add a teammate…</option>{(users.data || []).filter((person) => !team.data?.some((member) => member.id === person.id)).map((person) => <option value={person.id} key={person.id}>{person.fullName}</option>)}</select><button className="btn btn-primary btn-small" onClick={addMember} disabled={!memberId}><Plus size={15} /> Add</button></div>}
        </div>
        {team.loading ? <Loading rows={2} /> : team.data?.length === 0 ? <EmptyState title="No teammates added yet" /> : <div className="team-list">{team.data?.map((member) => <div className="team-row" key={member.id}><span className="avatar">{member.fullName.slice(0, 1)}</span><span className="team-copy"><strong>{member.fullName}</strong><small>{member.email}</small></span><span className="role-pill">{member.roles.join(', ')}</span>{canManageTeam && <button className="icon-btn danger-quiet" aria-label={`Remove ${member.fullName}`} onClick={async () => { try { await projectApi.removeMember(id, member.id); await team.refresh(); toast('Teammate removed'); } catch { toast('Unable to remove teammate', 'error'); } }}><X size={17} /></button>}</div>)}</div>}
      </section>}
  </>;
}

export function TicketsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState(searchParams.get('search') || '');
  const [projectId, setProjectId] = useState('');
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [modal, setModal] = useState(false);
  const projects = useLoad(async () => (await projectApi.list({ size: 100 })).data.content || [], []);
  const query = { size: 100, search: search || undefined, projectId: projectId || undefined, status: status || undefined, priority: priority || undefined };
  const { data, loading, error, refresh } = useLoad(async () => (await ticketApi.list(query)).data.content || [], [search, projectId, status, priority]);
  const toast = useToast();
  return <>
    <PageHeader eyebrow="ALL WORK, ONE PLACE" title="Issues" description="Track every task, bug and brilliant idea." action={<button className="btn btn-primary" onClick={() => setModal(true)}><Plus size={16} /> Create issue</button>} />
    <div className="toolbar tickets-toolbar">
      <label className="search-field"><Search size={16} /><input value={search} placeholder="Search issues…" onChange={(event) => { setSearch(event.target.value); setSearchParams(event.target.value ? { search: event.target.value } : {}); }} /></label>
      <label className="select-field"><Filter size={15} /><select value={projectId} onChange={(event) => setProjectId(event.target.value)}><option value="">All projects</option>{projects.data?.map((project) => <option value={project.id} key={project.id}>{project.key} · {project.name}</option>)}</select></label>
      <select className="filter-select" value={status} onChange={(event) => setStatus(event.target.value)}><option value="">Any status</option>{STATUSES.map((value) => <option value={value} key={value}>{STATUS_LABELS[value]}</option>)}</select>
      <select className="filter-select" value={priority} onChange={(event) => setPriority(event.target.value)}><option value="">Any priority</option>{['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((value) => <option key={value}>{value}</option>)}</select>
      <span className="subtle-count">{data?.length || 0} issues</span>
    </div>
    <TicketTable tickets={data || []} loading={loading} error={error} onRetry={refresh} />
    <TicketModal open={modal} projects={projects.data || []} onClose={() => setModal(false)} onDone={async () => { setModal(false); await refresh(); toast('Issue created'); }} />
  </>;
}

function TicketTable({ tickets, loading, error, onRetry }) {
  if (loading) return <Loading rows={5} />;
  if (error) return <ErrorState message={error} retry={onRetry} />;
  if (!tickets.length) return <EmptyState title="No issues found" description="Try adjusting your filters, or create a new issue." />;
  return <div className="table-card card">
    <div className="table-scroll"><table><thead><tr><th>Issue</th><th>Status</th><th>Priority</th><th>Assignee</th><th>Project</th><th>Due date</th></tr></thead>
      <tbody>{tickets.map((ticket) => <tr key={ticket.id}><td><Link to={`/app/tickets/${ticket.id}`} className="issue-title"><span className="issue-key">{ticket.key}</span><strong>{ticket.title}</strong></Link></td><td><StatusPill status={ticket.status} /></td><td><Priority value={ticket.priority} /></td><td>{ticket.assigneeName ? <span className="assignee-cell"><span className="avatar avatar-xs">{ticket.assigneeName.slice(0, 1)}</span>{ticket.assigneeName}</span> : <span className="muted-cell">Unassigned</span>}</td><td><Link className="project-ref" to={`/app/projects/${ticket.projectId}`}>{ticket.projectKey}</Link></td><td className="date-cell">{ticket.dueDate || '—'}</td></tr>)}</tbody>
    </table></div>
  </div>;
}

function TicketModal({ open, projects, onClose, onDone }) {
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm({ defaultValues: { priority: 'MEDIUM', status: 'TODO' } });
  const users = useLoad(async () => (await userApi.list({ size: 100 })).data.content || [], []);
  const toast = useToast();
  const submit = async (values) => {
    try {
      await ticketApi.create({ ...values, projectId: values.projectId, assigneeId: values.assigneeId || null, dueDate: values.dueDate || null });
      reset(); await onDone();
    } catch (error) { toast(error.response?.data?.message || 'Could not create issue', 'error'); }
  };
  return <Modal open={open} onClose={onClose} title="Create an issue" wide>
    <form className="form-stack" onSubmit={handleSubmit(submit)}>
      <label>Issue title<input autoFocus placeholder="What needs to be done?" {...register('title', { required: 'Add a title', maxLength: 200 })} /></label>{errors.title && <span className="field-error">{errors.title.message}</span>}
      <label>Description<textarea rows="3" placeholder="Add context for your team…" {...register('description')} /></label>
      <div className="form-grid">
        <label>Project<select {...register('projectId', { required: 'Choose a project' })}><option value="">Choose project</option>{projects.map((project) => <option value={project.id} key={project.id}>{project.key} · {project.name}</option>)}</select></label>
        <label>Assignee<select {...register('assigneeId')}><option value="">Unassigned</option>{users.data?.map((user) => <option value={user.id} key={user.id}>{user.fullName}</option>)}</select></label>
        <label>Priority<select {...register('priority')}><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></label>
        <label>Due date<input type="date" {...register('dueDate')} /></label>
      </div>
      {errors.projectId && <span className="field-error">{errors.projectId.message}</span>}
      <div className="form-actions"><button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button><button className="btn btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Saving…' : 'Create issue'}</button></div>
    </form>
  </Modal>;
}

export function BoardPage() {
  const [projectId, setProjectId] = useState('');
  const projects = useLoad(async () => (await projectApi.list({ size: 100 })).data.content || [], []);
  const { data: tickets, loading, error, refresh } = useLoad(async () => (await ticketApi.list({ projectId: projectId || undefined, size: 100 })).data.content || [], [projectId]);
  const [moving, setMoving] = useState('');
  const toast = useToast();
  const move = async (ticket, status) => {
    if (ticket.status === status) return;
    setMoving(ticket.id);
    try { await ticketApi.status(ticket.id, status); await refresh(); }
    catch (e) { toast(e.response?.data?.message || 'Unable to update issue status', 'error'); }
    finally { setMoving(''); }
  };
  const onDrop = (event, status) => {
    event.preventDefault();
    const id = event.dataTransfer.getData('text/plain');
    const ticket = tickets?.find((item) => item.id === id);
    if (ticket) move(ticket, status);
  };
  return <>
    <PageHeader eyebrow="VISUAL WORKFLOW" title="Board" description="Move issues through your team’s workflow." action={<label className="select-field"><Filter size={15} /><select value={projectId} onChange={(event) => setProjectId(event.target.value)}><option value="">Every project</option>{projects.data?.map((project) => <option key={project.id} value={project.id}>{project.key} · {project.name}</option>)}</select></label>} />
    {loading ? <Loading rows={5} /> : error ? <ErrorState message={error} retry={refresh} /> : <div className="kanban-board">
      {STATUSES.map((status, index) => {
        const cards = (tickets || []).filter((ticket) => ticket.status === status);
        return <section className="kanban-column" key={status} onDragOver={(event) => event.preventDefault()} onDrop={(event) => onDrop(event, status)}>
          <header><span className={`column-dot dot-${index}`} /><strong>{STATUS_LABELS[status]}</strong><span className="column-count">{cards.length}</span><button className="icon-btn"><MoreHorizontal size={17} /></button></header>
          <div className="kanban-cards">
            {cards.map((ticket) => <article className={`kanban-ticket card ${moving === ticket.id ? 'moving' : ''}`} key={ticket.id} draggable onDragStart={(event) => event.dataTransfer.setData('text/plain', ticket.id)}>
              <div className="kanban-ticket-top"><Link to={`/app/tickets/${ticket.id}`} className="issue-key">{ticket.key}</Link><Priority value={ticket.priority} /></div>
              <Link to={`/app/tickets/${ticket.id}`} className="kanban-title">{ticket.title}</Link>
              <div className="kanban-project"><span className="project-dot">{ticket.projectKey?.slice(0, 1)}</span>{ticket.projectName}</div>
              <footer>{ticket.dueDate && <span className="due-chip"><CalendarDays size={12} />{ticket.dueDate}</span>}<span className="avatar avatar-xs">{ticket.assigneeName?.slice(0, 1) || '?'}</span>
                <select aria-label={`Move ${ticket.key}`} value={ticket.status} onChange={(event) => move(ticket, event.target.value)}><option value={ticket.status}>{STATUS_LABELS[ticket.status]}</option>{STATUSES.filter((value) => value !== ticket.status).map((value) => <option key={value} value={value}>{STATUS_LABELS[value]}</option>)}</select>
              </footer>
            </article>)}
            {cards.length === 0 && <div className="column-empty"><Circle size={16} />Drop an issue here</div>}
          </div>
        </section>;
      })}
    </div>}
  </>;
}

export function TicketDetailsPage() {
  const { id } = useParams();
  const toast = useToast();
  const [body, setBody] = useState('');
  const ticketLoad = useLoad(async () => (await ticketApi.get(id)).data, [id]);
  const comments = useLoad(async () => (await ticketApi.comments(id)).data, [id]);
  const activity = useLoad(async () => (await ticketApi.activity(id)).data, [id]);
  const attachments = useLoad(async () => (await ticketApi.attachments(id)).data, [id]);
  const submitComment = async (event) => {
    event.preventDefault();
    if (!body.trim()) return;
    try { await ticketApi.addComment(id, body); setBody(''); await comments.refresh(); await activity.refresh(); toast('Comment added'); }
    catch (e) { toast(e.response?.data?.message || 'Could not add comment', 'error'); }
  };
  if (ticketLoad.loading) return <Loading rows={5} />;
  if (ticketLoad.error) return <ErrorState message={ticketLoad.error} retry={ticketLoad.refresh} />;
  const ticket = ticketLoad.data;
  const upload = async (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    const payload = new FormData(); payload.append('file', file);
    try { await ticketApi.upload(id, payload); await attachments.refresh(); toast('Attachment uploaded'); }
    catch (e) { toast(e.response?.data?.message || 'Upload failed; allowed types are PDF, PNG, JPEG, GIF, and plain text (10 MB max)', 'error'); }
    event.target.value = '';
  };
  const download = async (attachment) => {
    try { const response = await ticketApi.download(id, attachment.id); const url = URL.createObjectURL(response.data); const a = document.createElement('a'); a.href = url; a.download = attachment.fileName; a.click(); URL.revokeObjectURL(url); }
    catch { toast('Unable to download attachment', 'error'); }
  };
  return <>
    <div className="ticket-breadcrumb"><Link to="/app/tickets">Issues</Link><span>/</span><Link to={`/app/projects/${ticket.projectId}`}>{ticket.projectKey}</Link><span>/</span><strong>{ticket.key}</strong></div>
    <div className="ticket-detail-grid">
      <section className="ticket-main card">
        <div className="ticket-detail-tags"><span className="issue-key">{ticket.key}</span><StatusPill status={ticket.status} /></div>
        <h1 className="ticket-detail-title">{ticket.title}</h1><p className="ticket-description">{ticket.description || 'No description provided.'}</p>
        <div className="ticket-control-row"><label>Status<select value={ticket.status} onChange={async (event) => { try { await ticketApi.status(id, event.target.value); await ticketLoad.refresh(); await activity.refresh(); toast('Issue status updated'); } catch (e) { toast(e.response?.data?.message || 'Could not update status', 'error'); } }}>{STATUSES.map((status) => <option key={status} value={status}>{STATUS_LABELS[status]}</option>)}</select></label><span><Priority value={ticket.priority} /></span></div>
        <section className="detail-section">
          <div className="section-title"><MessageSquare size={17} /><h2>Conversation</h2><span>{comments.data?.length || 0}</span></div>
          {comments.loading ? <Loading rows={2} /> : comments.data?.length === 0 ? <p className="muted-copy">No comments yet — start the conversation.</p> :
            <div className="comment-list">{comments.data?.map((comment) => <div className="comment-row" key={comment.id}><span className="avatar">{comment.authorName.slice(0, 1)}</span><div className="comment-body"><div className="comment-meta"><strong>{comment.authorName}</strong><time>{new Date(comment.createdAt).toLocaleString()}</time></div><p>{comment.body}</p></div></div>)}</div>}
          <form className="comment-composer" onSubmit={submitComment}><textarea rows="2" placeholder="Share an update or ask a question…" value={body} onChange={(event) => setBody(event.target.value)} /><button className="btn btn-primary btn-small" disabled={!body.trim()}><Send size={14} /> Send</button></form>
        </section>
        <section className="detail-section">
          <div className="section-title"><Paperclip size={17} /><h2>Attachments</h2><span>{attachments.data?.length || 0}</span></div>
          <label className="upload-zone"><input type="file" accept=".pdf,.png,.jpg,.jpeg,.gif,.txt" onChange={upload} /><Paperclip size={17} /><span>Add file <small>PDF, images or text · up to 10 MB</small></span><Plus size={16} /></label>
          <div className="attachment-list">{attachments.data?.map((item) => <button className="attachment-row" key={item.id} onClick={() => download(item)}><FileText size={17} /><span><b>{item.fileName}</b><small>{Math.ceil(item.fileSize / 1024)} KB · {item.uploadedBy}</small></span><ArrowDownRight size={16} /></button>)}</div>
        </section>
      </section>
      <aside className="ticket-side">
        <section className="card details-card"><div className="card-heading"><div><h2>Details</h2><p>Issue information</p></div><MoreHorizontal size={18} /></div>
          <dl><dt>Project</dt><dd><Link to={`/app/projects/${ticket.projectId}`}>{ticket.projectKey} · {ticket.projectName}</Link></dd><dt>Assignee</dt><dd>{ticket.assigneeName || 'Unassigned'}</dd><dt>Created by</dt><dd>{ticket.createdByName}</dd><dt>Due date</dt><dd>{ticket.dueDate || 'Not set'}</dd><dt>Created</dt><dd>{new Date(ticket.createdAt).toLocaleDateString()}</dd><dt>Updated</dt><dd>{new Date(ticket.updatedAt).toLocaleDateString()}</dd></dl>
        </section>
        <section className="card activity-card"><div className="card-heading"><div><h2>Activity</h2><p>Changes made to this issue</p></div></div>
          {activity.loading ? <Loading rows={3} /> : <div className="activity-feed">{activity.data?.slice().reverse().map((entry) => <div className="activity-row" key={entry.id}><span className="activity-mark"><ActivityMark action={entry.action} /></span><p><strong>{entry.actorName}</strong> {entry.action.toLowerCase().replaceAll('_', ' ')}{entry.newValue ? <> to <b>{entry.newValue}</b></> : null}<small>{new Date(entry.createdAt).toLocaleString()}</small></p></div>)}</div>}
        </section>
      </aside>
    </div>
  </>;
}

function ActivityMark({ action }) {
  if (action?.includes('COMMENT')) return <MessageSquare size={13} />;
  if (action?.includes('STATUS')) return <Check size={13} />;
  if (action?.includes('ASSIGNEE')) return <Users size={13} />;
  return <Activity size={13} />;
}

export function TeamPage() {
  const { user } = useAuth();
  const canManage = user?.roles?.includes('ADMIN');
  const { data, loading, error, refresh } = useLoad(async () => (await userApi.list({ size: 100 })).data.content || [], []);
  const [search, setSearch] = useState('');
  const toast = useToast();
  const visible = useMemo(() => (data || []).filter((person) => `${person.fullName} ${person.email}`.toLowerCase().includes(search.toLowerCase())), [data, search]);
  const changeRole = async (person) => {
    const next = person.roles.includes('PROJECT_MANAGER') ? person.roles.filter((role) => role !== 'PROJECT_MANAGER') : [...person.roles, 'PROJECT_MANAGER'];
    try { await userApi.update(person.id, { roles: next }); await refresh(); toast('Team member role updated'); }
    catch (e) { toast(e.response?.data?.message || 'Could not update role', 'error'); }
  };
  return <>
    <PageHeader eyebrow="PEOPLE & PERMISSIONS" title="Team" description="The people who keep the work moving." />
    <div className="toolbar"><label className="search-field"><Search size={16} /><input placeholder="Search people…" value={search} onChange={(event) => setSearch(event.target.value)} /></label><span className="subtle-count">{visible.length} people</span></div>
    <section className="card team-card"><div className="table-scroll"><table><thead><tr><th>Member</th><th>Role</th><th>Joined</th><th>Status</th>{canManage && <th />}</tr></thead><tbody>
      {loading ? <tr><td colSpan="5"><Loading rows={3} /></td></tr> : error ? <tr><td colSpan="5"><ErrorState message={error} retry={refresh} /></td></tr> : visible.map((person) => <tr key={person.id}><td><span className="assignee-cell"><span className="avatar">{person.fullName.slice(0, 1)}</span><span><b>{person.fullName}</b><small className="team-email">{person.email}</small></span></span></td><td><span className="role-pill">{person.roles.join(', ')}</span></td><td className="date-cell">{new Date(person.createdAt).toLocaleDateString()}</td><td><span className={person.enabled ? 'enabled-state' : 'disabled-state'}><i />{person.enabled ? 'Active' : 'Disabled'}</span></td>{canManage && <td><button className="btn btn-ghost btn-small" onClick={() => changeRole(person)}>{person.roles.includes('PROJECT_MANAGER') ? 'Remove manager' : 'Make manager'}</button></td>}</tr>)}
    </tbody></table></div></section>
  </>;
}

export function NotificationsPage() {
  const toast = useToast();
  const [liveTick, setLiveTick] = useState(0);
  const { data, loading, error, refresh } = useLoad(async () => (await notificationApi.list({ size: 100, sort: 'createdAt,desc' })).data.content || [], [liveTick]);
  useEffect(() => {
    const token = localStorage.getItem('bugflow.token');
    if (!token) return undefined;
    const configuredUrl = import.meta.env.VITE_WS_URL;
    const brokerURL = configuredUrl || `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host.replace(':5173', ':8080')}/ws`;
    const client = new Client({
      brokerURL,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => client.subscribe('/user/queue/notifications', () => setLiveTick((value) => value + 1)),
      onStompError: () => toast('Live notifications disconnected; updates will refresh when reopened.', 'error')
    });
    client.activate();
    return () => { client.deactivate(); };
  }, []);
  const markRead = async (notification) => {
    try { await notificationApi.markRead(notification.id); await refresh(); }
    catch { toast('Could not update notification', 'error'); }
  };
  const markAllRead = async () => {
    try { await notificationApi.markAllRead(); await refresh(); toast('All notifications marked as read'); }
    catch { toast('Could not update notifications', 'error'); }
  };
  return <>
    <PageHeader eyebrow="STAY IN THE LOOP" title="Notifications" description="Updates that matter to your work." action={<button className="btn btn-ghost" onClick={markAllRead}><CheckCheck size={15} /> Mark all read</button>} />
    <section className="card notification-list">{loading ? <Loading rows={4} /> : error ? <ErrorState message={error} retry={refresh} /> : data.length === 0 ? <EmptyState title="You’re all caught up" description="New assignments and updates will appear here." /> :
      data.map((item) => <div className={`notification-row ${item.readAt ? '' : 'notification-unread'}`} key={item.id}><span className="notification-icon"><Bell size={17} /></span><div className="notification-copy"><p>{item.message}</p><small>{new Date(item.createdAt).toLocaleString()}</small></div>{!item.readAt && <button className="btn btn-ghost btn-small" onClick={() => markRead(item)}><CheckCheck size={14} /> Mark read</button>}</div>)}</section>
  </>;
}

export function ProfilePage() {
  const { user, setUser } = useAuth();
  const { data, loading, error, refresh } = useLoad(async () => (await userApi.me()).data, []);
  useEffect(() => { if (data) setUser((previous) => ({ ...previous, ...data })); }, [data, setUser]);
  return <>
    <PageHeader eyebrow="YOUR ACCOUNT" title="Profile" description="Your identity and access in this workspace." />
    {loading ? <Loading rows={3} /> : error ? <ErrorState message={error} retry={refresh} /> : <section className="card profile-card">
      <div className="profile-cover"><span className="profile-large-avatar">{data.fullName.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase()}</span></div>
      <div className="profile-info"><h2>{data.fullName}</h2><p>{data.email}</p><div className="profile-role-list">{data.roles.map((role) => <span className="role-pill" key={role}><Shield size={13} />{role.replace('_', ' ')}</span>)}</div>
        <div className="profile-meta"><span><small>Account status</small><b>{data.enabled ? 'Active' : 'Disabled'}</b></span><span><small>Member since</small><b>{new Date(data.createdAt).toLocaleDateString()}</b></span></div>
      </div>
    </section>}
  </>;
}

export function SettingsPage() {
  const [dark, setDark] = useState(document.documentElement.classList.contains('dark'));
  const toggle = () => {
    const next = !dark; setDark(next); document.documentElement.classList.toggle('dark', next);
    localStorage.setItem('bugflow.theme', next ? 'dark' : 'light');
  };
  return <>
    <PageHeader eyebrow="MAKE IT YOURS" title="Settings" description="Tune your workspace to fit the way you work." />
    <section className="card settings-card"><div className="settings-title"><span className="settings-icon"><Sparkles size={18} /></span><div><h2>Appearance</h2><p>Choose the look that works for you.</p></div></div>
      <div className="settings-option"><div><strong>Dark mode</strong><small>Use a darker palette across BugFlow.</small></div><button className={`switch ${dark ? 'switch-on' : ''}`} role="switch" aria-checked={dark} onClick={toggle}><span /></button></div>
    </section>
    <section className="card settings-card"><div className="settings-title"><span className="settings-icon"><Shield size={18} /></span><div><h2>Security</h2><p>Your session is protected with a short-lived access token.</p></div></div>
      <div className="settings-option"><div><strong>Signed-in account</strong><small>BugFlow expires access tokens automatically for security.</small></div><span className="enabled-state"><i />Protected</span></div>
    </section>
  </>;
}
