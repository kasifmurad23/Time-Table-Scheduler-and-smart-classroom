import {useCallback, useEffect, useMemo, useState} from 'react'
import {Link} from 'react-router-dom'
import {api} from '../../lib/api'
import {AlertCircleIcon, ArrowRightIcon, ClockIcon, InboxIcon, RefreshIcon} from '../../components/Icons'

interface Candidate {
    faculty_id: string
    faculty_name: string
    priority: number
    response: string
    responded_at: string | null
    currently_eligible: boolean
    weekly_load: number | null
}

interface SubstitutionRequest {
    id: string
    created_at: string
    status: 'open' | 'assigned' | 'unfilled' | 'expired' | 'pending_admin'
    reason: string | null
    deadline: string
    requester_name: string
    requester_email: string
    assigned_name: string | null
    course_code: string
    course_name: string
    room_name: string
    section_name: string
    day_of_week: number
    period: number
    starts_at: string
    ends_at: string
    lecture_date: string | null
    candidates: Candidate[]
}

const DAYS = ['', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

function badgeClass(status: SubstitutionRequest['status']) {
    if (status === 'assigned') return 'badge-success'
    if (status === 'open') return 'badge-primary'
    if (status === 'pending_admin') return 'badge-warning'
    return 'badge-neutral'
}

export default function SubstitutionsPage() {
    const [requests, setRequests] = useState<SubstitutionRequest[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)
    const [search, setSearch] = useState('')
    const [busy, setBusy] = useState<string | null>(null)

    const load = useCallback(async () => {
        setLoading(true)
        try {
            setRequests(await api<SubstitutionRequest[]>('/api/admin/substitutions'))
            setError(null)
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : String(cause))
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => {
        void load()
    }, [load])

    const filtered = useMemo(() => {
        const query = search.trim().toLowerCase()
        if (!query) return requests
        return requests.filter((request) => [
            request.requester_name, request.requester_email, request.course_code, request.course_name,
            request.section_name, request.status, request.lecture_date,
            ...request.candidates.map((candidate) => candidate.faculty_name),
        ].some((value) => String(value ?? '').toLowerCase().includes(query)))
    }, [requests, search])

    async function forceAssign(request: SubstitutionRequest, candidate: Candidate) {
        if (!window.confirm(`Assign ${candidate.faculty_name} to ${request.course_code} · ${request.section_name}?`)) return
        setBusy(`${request.id}:${candidate.faculty_id}`)
        setError(null)
        try {
            await api(`/api/admin/substitutions/${request.id}/assignment`, {
                method: 'POST',
                body: JSON.stringify({faculty_id: candidate.faculty_id}),
            })
            await load()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : String(cause))
        } finally {
            setBusy(null)
        }
    }

    const pending = requests.filter((request) => request.status === 'open' || request.status === 'pending_admin').length

    return (
        <div className="admin-management-page">
            <header className="page-header">
                <div>
                    <p className="eyebrow">Workspace / Operations</p>
                    <h1 className="page-title"><InboxIcon size={25}/><span>Substitution Requests</span></h1>
                    <p className="page-subtitle">Review response status, candidate priority, and assign eligible coverage when needed.</p>
                </div>
                <button className="btn btn-secondary" type="button" onClick={() => void load()} disabled={loading}>
                    <RefreshIcon size={15}/><span>Refresh</span>
                </button>
            </header>

            <section className="admin-request-stats admin-request-stats-page">
                <div><strong>{loading ? '…' : requests.length}</strong><span>Requests loaded</span></div>
                <div><strong>{loading ? '…' : pending}</strong><span>Active / pending</span></div>
                <div><strong>{loading ? '…' : requests.filter((request) => request.status === 'assigned').length}</strong><span>Assigned</span></div>
            </section>

            {error && <div className="alert alert-danger" role="alert"><AlertCircleIcon size={16}/>{error}</div>}

            <section className="card admin-substitution-table-card">
                <div className="admin-table-toolbar">
                    <label className="form-group">
                        <span className="form-label">Search requests</span>
                        <input className="input" type="search" placeholder="Faculty, course, section, status…"
                               value={search} onChange={(event) => setSearch(event.target.value)}/>
                    </label>
                    <span className="badge badge-neutral">{filtered.length} of {requests.length} requests</span>
                </div>
                {loading ? <div className="admin-empty-state">Loading substitution requests…</div>
                    : filtered.length === 0 ? <div className="admin-empty-state">No substitution requests match this search.</div>
                        : <div className="table-responsive">
                            <table className="table admin-substitution-table">
                                <thead>
                                <tr><th>Status</th><th>Requesting faculty</th><th>Lecture</th><th>Slot &amp; deadline</th><th>Eligible candidates</th></tr>
                                </thead>
                                <tbody>{filtered.map((request) => {
                                    const canAssign = request.status === 'pending_admin' && Date.parse(request.deadline) <= Date.now()
                                    return <tr key={request.id}>
                                        <td>
                                            <span className={`badge ${badgeClass(request.status)}`}>
                                                {request.status === 'pending_admin' ? 'Pending Admin' : request.status}
                                            </span>
                                            {request.assigned_name && <small className="admin-table-subtext">Assigned: {request.assigned_name}</small>}
                                        </td>
                                        <td>
                                            <strong>{request.requester_name || 'Faculty'}</strong>
                                            {request.requester_email && <small className="admin-table-subtext">{request.requester_email}</small>}
                                            {request.reason && <small className="admin-table-subtext">“{request.reason}”</small>}
                                        </td>
                                        <td>
                                            <strong>{request.course_code} · {request.section_name}</strong>
                                            <small className="admin-table-subtext">{request.course_name}</small>
                                            <small className="admin-table-subtext">{request.room_name}</small>
                                        </td>
                                        <td>
                                            <strong>{request.lecture_date || 'Date unavailable'} · {DAYS[request.day_of_week] || `Day ${request.day_of_week}`} · Period {request.period}</strong>
                                            <small className="admin-table-subtext"><ClockIcon size={12}/>{request.starts_at}–{request.ends_at}</small>
                                            <small className="admin-table-subtext">Deadline {new Date(request.deadline).toLocaleString()}</small>
                                        </td>
                                        <td>
                                            {request.candidates.length === 0 ? <span className="text-muted">No candidates recorded</span>
                                                : <div className="admin-candidate-list">
                                                    {request.candidates.map((candidate) => <div className="admin-candidate-row" key={candidate.faculty_id}>
                                                        <span className="badge badge-neutral">P{candidate.priority}</span>
                                                        <span className="admin-candidate-name">{candidate.faculty_name}</span>
                                                        <span className={`badge ${candidate.currently_eligible ? 'badge-success' : 'badge-neutral'}`}>
                                                            {candidate.currently_eligible ? `${candidate.weekly_load ?? '—'} periods/wk` : candidate.response}
                                                        </span>
                                                        {canAssign && candidate.currently_eligible && <button className="btn btn-primary btn-sm"
                                                            type="button" disabled={busy === `${request.id}:${candidate.faculty_id}`}
                                                            onClick={() => void forceAssign(request, candidate)}>
                                                            {busy === `${request.id}:${candidate.faculty_id}` ? 'Assigning…' : 'Assign'}
                                                        </button>}
                                                    </div>)}
                                                </div>}
                                        </td>
                                    </tr>
                                })}</tbody>
                            </table>
                        </div>}
            </section>
            <Link to="/admin" className="text-link"><ArrowRightIcon size={14}/>Back to Overview</Link>
        </div>
    )
}
