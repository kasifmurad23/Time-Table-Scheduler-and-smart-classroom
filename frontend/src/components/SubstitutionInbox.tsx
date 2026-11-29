import {useEffect, useState} from 'react'
import {api} from '../lib/api'
import {tryFinaliseRequest} from '../lib/substitution'
import {AlertCircleIcon, BookOpenIcon, CheckCircleIcon, ClockIcon, InboxIcon, UsersIcon, XIcon,} from './Icons'

interface InboxRow {
    candidate_id: string
    request_id: string
    priority: number
    deadline: string
    lecture_date: string | null
    reason: string | null
    requester_name: string
    course_code: string
    course_name: string
    section_name: string
    room_name: string
    day_of_week: number
    period: number
}

const DAYS = ['', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

export default function SubstitutionInbox({facultyId}: { facultyId: string }) {
    const [rows, setRows] = useState<InboxRow[]>([])
    const [error, setError] = useState<string | null>(null)
    const [notice, setNotice] = useState<string | null>(null)
    const [busy, setBusy] = useState<string | null>(null)
    const [loading, setLoading] = useState(true)

    async function load() {
        setLoading(true)
        try {
            setRows(await api<InboxRow[]>('/api/substitutions/inbox'));
            setError(null)
        } catch (error) {
            setError(error instanceof Error ? error.message : String(error))
        } finally {
            setLoading(false)
        }
    }

    useEffect(() => {
        load()
    }, [facultyId])

    async function handleResponse(candId: string, requestId: string, deadline: string, accept: boolean) {
        // Boundary check: Candidate responding after deadline
        if (new Date() > new Date(deadline)) {
            setError('This substitution request has already passed its deadline and is expired.')
            await tryFinaliseRequest(requestId)
            await load()
            return
        }

        setBusy(candId)
        setError(null)
        setNotice(null)
        try {
            const response = accept ? 'accepted' : 'rejected'
            await api(`/api/substitutions/${requestId}/response`, {method: 'PUT', body: JSON.stringify({response})})
            await tryFinaliseRequest(requestId)
            setNotice(accept
                ? 'Your acceptance was recorded. Assignment is finalized after candidate responses are resolved.'
                : 'Your response was recorded.')
            await load()
        } catch (err) {
            setError(err instanceof Error ? err.message : String(err))
        } finally {
            setBusy(null)
        }
    }

    if (loading) {
        return (
            <div className="card" style={{textAlign: 'center', padding: '2.5rem 1rem'}}>
                <p className="text-muted">Checking substitution requests inboxâ€¦</p>
            </div>
        )
    }

    return (
        <div>
            {error && (
                <div className="alert alert-danger">
                    <AlertCircleIcon size={18} style={{flexShrink: 0}}/>
                    <div>{error}</div>
                </div>
            )}
            {notice && <div className="alert alert-success">{notice}</div>}

            {rows.length === 0 ? (
                <div className="card" style={{textAlign: 'center', padding: '3.5rem 1rem'}}>
                    <div className="stat-icon emerald" style={{margin: '0 auto 1rem', width: 52, height: 52}}>
                        <InboxIcon size={26}/>
                    </div>
                    <h3 style={{fontSize: '1.1rem', fontWeight: 700, color: 'var(--slate-800)'}}>
                        Your Substitution Inbox is Clear
                    </h3>
                    <p className="text-muted" style={{maxWidth: 440, margin: '0.4rem auto 0', fontSize: '0.875rem'}}>
                        No colleagues have requested coverage for classes during your free periods. Any urgent peer
                        substitution requests will appear here in real-time.
                    </p>
                </div>
            ) : (
                <div
                    style={{display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: '1rem'}}>
                    {rows.map((r) => {
                        const isDeadlinePassed = new Date(r.deadline) < new Date()
                        return (
                            <div key={r.candidate_id} className="card"
                                 style={{borderLeft: '4px solid var(--primary-600)'}}>
                                <div style={{
                                    display: 'flex',
                                    alignItems: 'center',
                                    justifyContent: 'space-between',
                                    marginBottom: '0.75rem'
                                }}>
                  <span className="badge badge-primary">
                    Match Priority {r.priority}
                  </span>
                                    <span className={`badge ${isDeadlinePassed ? 'badge-danger' : 'badge-warning'}`}>
                    <ClockIcon size={12}/>
                    <span>
                      {isDeadlinePassed
                          ? 'Deadline Expired'
                          : `Respond by ${new Date(r.deadline).toLocaleTimeString([], {
                              hour: '2-digit',
                              minute: '2-digit'
                          })}`}
                    </span>
                  </span>
                                </div>

                                <div style={{marginBottom: '1rem'}}>
                                    <div style={{fontSize: '0.8125rem', color: 'var(--text-muted)'}}>
                                        Request from:
                                    </div>
                                    <div style={{
                                        fontSize: '1.05rem',
                                        fontWeight: 700,
                                        color: 'var(--slate-900)',
                                        display: 'flex',
                                        alignItems: 'center',
                                        gap: '0.4rem'
                                    }}>
                                        <UsersIcon size={16} style={{color: 'var(--primary-600)'}}/>
                                        <span>{r.requester_name}</span>
                                    </div>
                                </div>

                                <div style={{
                                    background: 'var(--slate-50)',
                                    padding: '0.75rem',
                                    borderRadius: 'var(--radius-md)',
                                    marginBottom: '1.25rem',
                                    fontSize: '0.85rem'
                                }}>
                                    <div style={{
                                        fontWeight: 700,
                                        color: 'var(--slate-900)',
                                        display: 'flex',
                                        alignItems: 'center',
                                        gap: '0.35rem'
                                    }}>
                                        <BookOpenIcon size={14} style={{color: 'var(--primary-600)'}}/>
                                        <span>{r.course_code}</span> â€” {r.course_name}
                                    </div>
                                    <div className="text-muted" style={{marginTop: '0.25rem', fontSize: '0.78rem'}}>
                                        Section {r.section_name} Â· {DAYS[r.day_of_week]} Period {r.period}
                                        {r.lecture_date && ` · ${r.lecture_date}`}
                                        {r.room_name && ` · ${r.room_name}`}
                                    </div>
                                    {r.reason && <p className="text-muted" style={{margin: '0.55rem 0 0', fontSize: '0.78rem'}}>{r.reason}</p>}
                                </div>

                                <div style={{display: 'flex', gap: '0.5rem', marginTop: 'auto'}}>
                                    <button
                                        disabled={busy === r.candidate_id || isDeadlinePassed}
                                        onClick={() => handleResponse(r.candidate_id, r.request_id, r.deadline, true)}
                                        className="btn btn-primary btn-sm"
                                        style={{flex: 1}}
                                    >
                                        <CheckCircleIcon size={14}/>
                                        <span>{busy === r.candidate_id ? 'Acceptingâ€¦' : 'Accept Request'}</span>
                                    </button>

                                    <button
                                        disabled={busy === r.candidate_id || isDeadlinePassed}
                                        onClick={() => handleResponse(r.candidate_id, r.request_id, r.deadline, false)}
                                        className="btn btn-secondary btn-sm"
                                    >
                                        <XIcon size={14}/>
                                        <span>Decline</span>
                                    </button>
                                </div>
                            </div>
                        )
                    })}
                </div>
            )}
        </div>
    )
}
