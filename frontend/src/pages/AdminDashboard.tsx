import {useCallback, useEffect, useMemo, useState} from 'react'
import {Link} from 'react-router-dom'
import {api} from '../lib/api'
import {ENTITIES, EntityDef} from '../lib/entities'
import {
    AlertTriangleIcon,
    ArrowRightIcon,
    BookOpenIcon,
    CalendarIcon,
    CheckCircleIcon,
    ClockIcon,
    InboxIcon,
    LayersIcon,
    RefreshIcon,
    SparklesIcon,
    UsersIcon,
} from '../components/Icons'

interface TimetableVersion {
    id: string
    status: 'draft' | 'published' | 'archived'
    created_at: string
    published_at: string | null
    violations?: Record<string, unknown> | null
}

interface DashboardRequest {
    id: string
    created_at: string
    status: 'open' | 'assigned' | 'unfilled' | 'expired' | 'pending_admin'
    deadline: string
    requester_name: string
    course_code: string
    course_name: string
    section_name: string
    lecture_date: string | null
    period: number
    starts_at: string
    candidates: {
        faculty_id: string
        faculty_name: string
        priority: number
        response: string
        currently_eligible: boolean
        weekly_load: number | null
    }[]
}

const SUMMARY_ENTITIES = [
    {key: 'institutions', label: 'Institutions', icon: <LayersIcon size={18}/>},
    {key: 'departments', label: 'Departments', icon: <LayersIcon size={18}/>},
    {key: 'programs', label: 'Programs', icon: <BookOpenIcon size={18}/>},
    {key: 'courses', label: 'Courses', icon: <BookOpenIcon size={18}/>},
    {key: 'faculty', label: 'Faculty', icon: <UsersIcon size={18}/>},
    {key: 'sections', label: 'Sections', icon: <UsersIcon size={18}/>},
    {key: 'academic-schemes', label: 'Academic schemes', icon: <LayersIcon size={18}/>},
    {key: 'student-batches', label: 'Student batches', icon: <UsersIcon size={18}/>},
]

function endpointFor(def: EntityDef) {
    return def.endpointPath ?? `/api/admin/${def.name}`
}

function statusClass(status: DashboardRequest['status']) {
    if (status === 'assigned') return 'badge-success'
    if (status === 'pending_admin') return 'badge-warning'
    if (status === 'open') return 'badge-primary'
    return 'badge-neutral'
}

export default function AdminDashboard() {
    const [counts, setCounts] = useState<Record<string, number>>({})
    const [versions, setVersions] = useState<TimetableVersion[]>([])
    const [requests, setRequests] = useState<DashboardRequest[]>([])
    const [loading, setLoading] = useState(true)
    const [substitutionsLoading, setSubstitutionsLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)
    const [dataError, setDataError] = useState<string | null>(null)
    const [substitutionError, setSubstitutionError] = useState<string | null>(null)
    const [actionBusy, setActionBusy] = useState(false)
    const [notice, setNotice] = useState<string | null>(null)

    const refresh = useCallback(async () => {
        setLoading(true)
        const [countResults, timetableResult] = await Promise.all([
            Promise.all(SUMMARY_ENTITIES.map(async (summary) => {
                const def = ENTITIES.find((entity) => entity.name === summary.key)
                if (!def) return {key: summary.key, count: null}
                try {
                    const rows = await api<unknown[]>(endpointFor(def))
                    return {key: summary.key, count: rows.length, error: null}
                } catch (cause) {
                    return {
                        key: summary.key,
                        count: null,
                        error: cause instanceof Error ? cause.message : String(cause),
                    }
                }
            })),
            api<TimetableVersion[]>('/api/timetables')
                .then((data) => ({data, error: null}))
                .catch((cause: unknown) => ({
                    data: [] as TimetableVersion[],
                    error: cause instanceof Error ? cause.message : String(cause),
                })),
        ])
        setCounts(Object.fromEntries(countResults.filter((item) => item.count !== null)
            .map((item) => [item.key, item.count as number])))
        const missingCounts = countResults.filter((item) => item.error).map((item) => item.key)
        setDataError(missingCounts.length ? `Could not load counts for: ${missingCounts.join(', ')}.` : null)
        setError(timetableResult.error)
        setVersions(timetableResult.data)
        setLoading(false)
    }, [])

    const refreshSubstitutions = useCallback(async () => {
        setSubstitutionsLoading(true)
        try {
            setRequests(await api<DashboardRequest[]>('/api/admin/substitutions'))
            setSubstitutionError(null)
        } catch (cause) {
            setSubstitutionError(cause instanceof Error ? cause.message : String(cause))
        } finally {
            setSubstitutionsLoading(false)
        }
    }, [])

    useEffect(() => {
        void refresh()
        void refreshSubstitutions()
    }, [refresh, refreshSubstitutions])

    const activeRequests = useMemo(() => requests
        .filter((request) => request.status === 'open' || request.status === 'pending_admin')
        .sort((a, b) => Date.parse(a.deadline) - Date.parse(b.deadline)), [requests])
    const requestCounts = requests.reduce<Record<string, number>>((acc, request) => {
        acc[request.status] = (acc[request.status] ?? 0) + 1
        return acc
    }, {})
    const drafts = versions.filter((version) => version.status === 'draft')
        .sort((a, b) => Date.parse(b.created_at) - Date.parse(a.created_at))
    const published = versions.filter((version) => version.status === 'published')
        .sort((a, b) => Date.parse(b.created_at) - Date.parse(a.created_at))[0]
    const latestDraft = drafts[0]
    const latestVersion = [...versions].sort((a, b) => Date.parse(b.created_at) - Date.parse(a.created_at))[0]
    const reportedConflicts = latestVersion?.violations
        ? ['hard_conflicts', 'conflict_count', 'conflicts'].find((key) =>
            typeof latestVersion.violations?.[key] === 'number')
        : undefined

    async function publishDraft() {
        if (!latestDraft) return
        setActionBusy(true)
        setNotice(null)
        setError(null)
        try {
            await api(`/api/admin/timetables/${latestDraft.id}`, {
                method: 'PATCH',
                body: JSON.stringify({status: 'published'}),
            })
            setNotice('The latest draft has been published.')
            await refresh()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : String(cause))
        } finally {
            setActionBusy(false)
        }
    }

    return (
        <div className="admin-dashboard">
            <header className="page-header admin-dashboard-header">
                <div>
                    <p className="eyebrow">Workspace / Overview</p>
                    <h1 className="page-title"><LayersIcon size={25}/><span>Admin Overview</span></h1>
                    <p className="page-subtitle">A concise view of timetable operations and campus activity.</p>
                </div>
                <div className="page-header-actions">
                    <button className="btn btn-secondary" type="button" onClick={() => {
                        void refresh()
                        void refreshSubstitutions()
                    }}>
                        <RefreshIcon size={15}/><span>Refresh</span>
                    </button>
                    <Link to="/admin/generate" className="btn btn-primary">
                        <SparklesIcon size={16}/><span>Generate timetable</span>
                    </Link>
                </div>
            </header>

            {error && <div className="alert alert-danger" role="alert">Could not load timetable versions: {error}</div>}
            {dataError && <div className="alert alert-warning" role="status">{dataError} Unavailable values are shown as dashes.</div>}
            {notice && <div className="alert alert-success" role="status"><CheckCircleIcon size={16}/>{notice}</div>}

            <section className="admin-overview-grid">
                <div className="admin-overview-left">
                    <section className="card admin-overview-card">
                        <div className="card-header">
                            <div>
                                <h2 className="card-title"><InboxIcon size={18}/>Substitution requests</h2>
                                <p className="text-muted">Recent requests needing attention or awaiting a response.</p>
                            </div>
                            <Link to="/admin/substitutions" className="btn btn-secondary btn-sm">Manage requests <ArrowRightIcon size={14}/></Link>
                        </div>
                        <div className="admin-request-stats">
                            <div><strong>{substitutionsLoading ? '…' : requestCounts.open ?? 0}</strong><span>Awaiting response</span></div>
                            <div><strong>{substitutionsLoading ? '…' : requestCounts.pending_admin ?? 0}</strong><span>Pending Admin</span></div>
                            <div><strong>{substitutionsLoading ? '…' : requestCounts.assigned ?? 0}</strong><span>Assigned</span></div>
                        </div>
                        {substitutionError && <div className="alert alert-danger">{substitutionError}</div>}
                        {substitutionsLoading ? <p className="text-muted">Loading requests…</p>
                            : activeRequests.length === 0 ? <div className="admin-empty-state">No active substitution requests.</div>
                                : <div className="admin-request-list">
                                    {activeRequests.slice(0, 4).map((request) => {
                                        const candidates = request.candidates.filter((candidate) => candidate.currently_eligible).slice(0, 3)
                                        return <article className="admin-request-item" key={request.id}>
                                            <div className="admin-request-heading">
                                                <div>
                                                    <strong>{request.course_code} · {request.section_name}</strong>
                                                    <span>{request.requester_name} · {request.lecture_date || 'Date unavailable'} · Period {request.period}</span>
                                                </div>
                                                <span className={`badge ${statusClass(request.status)}`}>
                                                    {request.status === 'pending_admin' ? 'Pending Admin' : request.status}
                                                </span>
                                            </div>
                                            <div className="admin-request-candidates">
                                                <span className="text-muted">Eligible substitutes:</span>
                                                {candidates.length
                                                    ? candidates.map((candidate) => <span className="badge badge-neutral" key={candidate.faculty_id}>
                                                        P{candidate.priority} · {candidate.faculty_name}
                                                    </span>)
                                                    : <span className="text-muted">No current candidate preview</span>}
                                            </div>
                                        </article>
                                    })}
                                </div>}
                    </section>

                    <section className="card admin-overview-card admin-conflict-card">
                        <div className="card-header">
                            <h2 className="card-title"><AlertTriangleIcon size={18}/>Timetable conflicts</h2>
                            <Link to="/admin/versions" className="btn btn-secondary btn-sm">Inspect timetable</Link>
                        </div>
                        {latestVersion ? <>
                            <div className="admin-conflict-summary">
                                <span className={`stat-icon ${reportedConflicts ? 'emerald' : 'amber'}`}>
                                    {reportedConflicts ? <CheckCircleIcon size={19}/> : <ClockIcon size={19}/>}
                                </span>
                                <div>
                                    <strong>{reportedConflicts
                                        ? String(latestVersion.violations?.[reportedConflicts])
                                        : 'Not reported'}</strong>
                                    <span>{reportedConflicts ? 'Conflicts in latest solver report' : 'Solver report does not include a conflict count'}</span>
                                </div>
                                <span className={`badge ${latestVersion.status === 'published' ? 'badge-success' : 'badge-neutral'}`}>
                                    {latestVersion.status}
                                </span>
                            </div>
                            <p className="text-muted">Review solver metrics and session details in timetable inspection.</p>
                        </> : <div className="admin-empty-state">Generate a timetable to review solver-reported conflicts and quality metrics.</div>}
                    </section>
                </div>

                <div className="admin-overview-right">
                    <section className="card admin-overview-card admin-generation-card">
                        <div className="card-header">
                            <div>
                                <h2 className="card-title"><CalendarIcon size={18}/>Timetable generation</h2>
                                <p className="text-muted">Current published schedule and latest draft.</p>
                            </div>
                            <span className="badge badge-primary">CP-SAT</span>
                        </div>
                        <div className="admin-version-summary">
                            <div>
                                <span className="badge badge-success">Published</span>
                                <strong>{published ? new Date(published.created_at).toLocaleDateString() : 'No published timetable'}</strong>
                                {published && <small>{published.published_at
                                    ? `Published ${new Date(published.published_at).toLocaleString()}`
                                    : `Created ${new Date(published.created_at).toLocaleString()}`}</small>}
                            </div>
                            <div>
                                <span className="badge badge-warning">Latest draft</span>
                                <strong>{latestDraft ? new Date(latestDraft.created_at).toLocaleDateString() : 'No draft available'}</strong>
                                {latestDraft && <small>Created {new Date(latestDraft.created_at).toLocaleString()}</small>}
                            </div>
                        </div>
                        <div className="admin-generation-actions">
                            <Link to="/admin/generate" className="btn btn-primary"><SparklesIcon size={15}/>Generate timetable</Link>
                            {latestDraft && <button className="btn btn-secondary" type="button" disabled={actionBusy}
                                onClick={() => void publishDraft()}>
                                <CheckCircleIcon size={15}/>{actionBusy ? 'Publishing…' : 'Publish latest draft'}
                            </button>}
                            <Link to="/admin/versions" className="text-link">View all versions <ArrowRightIcon size={14}/></Link>
                        </div>
                    </section>

                    <section className="card admin-overview-card">
                        <div className="card-header">
                            <div>
                                <h2 className="card-title"><LayersIcon size={18}/>Data summary</h2>
                                <p className="text-muted">Live totals loaded from Admin REST APIs.</p>
                            </div>
                            <Link to="/admin/data" className="btn btn-secondary btn-sm">Open Data</Link>
                        </div>
                        <div className="admin-compact-stats">
                            {SUMMARY_ENTITIES.map((item) => <div key={item.key}>
                                <span>{item.icon}{item.label}</span>
                                <strong>{loading ? '…' : counts[item.key] ?? '—'}</strong>
                            </div>)}
                        </div>
                        <nav className="admin-quick-links" aria-label="Admin quick links">
                            <Link to="/admin/data"><BookOpenIcon size={15}/>Data</Link>
                            <Link to="/admin/access"><LayersIcon size={15}/>Access &amp; Passkeys</Link>
                            <Link to="/admin/faculty-logins"><UsersIcon size={15}/>Faculty Logins</Link>
                        </nav>
                    </section>
                </div>
            </section>
        </div>
    )
}
