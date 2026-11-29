import {useEffect, useState} from 'react'
import {Link, Navigate, Route, Routes, useLocation, useNavigate} from 'react-router-dom'
import {AuthProvider, RequireRole, useAuth} from './lib/auth'
import AdminDashboard from './pages/AdminDashboard'
import EntitiesPage from './pages/admin/EntitiesPage'
import GeneratePage from './pages/admin/GeneratePage'
import InspectPage from './pages/admin/InspectPage'
import PenaltiesPage from './pages/admin/PenaltiesPage'
import TimetablePage from './pages/admin/TimetablePage'
import AccessPage from './pages/admin/AccessPage'
import FacultyLoginsPage from './pages/admin/FacultyLoginsPage'
import SubstitutionsPage from './pages/admin/SubstitutionsPage'
import FacultyView from './pages/FacultyView'
import StudentView from './pages/StudentView'
import Login from './pages/Login'
import ChangePasswordPage from './pages/ChangePasswordPage'
import {
    BookOpenIcon,
    CalendarIcon,
    InboxIcon,
    KeyIcon,
    LayersIcon,
    LogOutIcon,
    MenuIcon,
    SparklesIcon,
    UsersIcon,
    XIcon,
} from './components/Icons'

function Nav({studentAuthenticated}: {studentAuthenticated: boolean}) {
    const {profile, signOut} = useAuth()
    const navigate = useNavigate()
    const location = useLocation()
    const [mobileOpen, setMobileOpen] = useState(false)

    // Automatically close mobile menu when navigating to another route
    useEffect(() => {
        setMobileOpen(false)
    }, [location.pathname, location.hash])

    async function handleSignOut() {
        await signOut()
        navigate('/login')
    }

    const path = location.pathname
    const role = profile?.role ?? (studentAuthenticated ? 'student' : null)
    const items = role === 'admin' ? [
        {label: 'Overview', to: '/admin', icon: <CalendarIcon size={17}/>, active: path === '/admin' && !location.hash},
        {label: 'Data', to: '/admin/data', icon: <LayersIcon size={17}/>, active: path.startsWith('/admin/data')},
        {label: 'Access & Passkeys', to: '/admin/access', icon: <KeyIcon size={17}/>, active: path === '/admin/access'},
        {label: 'Faculty Logins', to: '/admin/faculty-logins', icon: <UsersIcon size={17}/>, active: path === '/admin/faculty-logins'},
        {label: 'Substitutions', to: '/admin/substitutions', icon: <InboxIcon size={17}/>, active: path === '/admin/substitutions'},
        {label: 'Timetable', to: '/admin/timetable', icon: <BookOpenIcon size={17}/>, active: path === '/admin/timetable'},
        {label: 'Generate', to: '/admin/generate', icon: <SparklesIcon size={17}/>, active: path === '/admin/generate'},
        {label: 'Versions & inspect', to: '/admin/versions', icon: <CalendarIcon size={17}/>, active: path === '/admin/versions'},
    ] : role === 'faculty' ? [
        {label: 'Faculty workspace', to: '/faculty', icon: <CalendarIcon size={17}/>, active: path === '/faculty'},
    ] : role === 'student' ? [
        {label: 'My section timetable', to: '/student', icon: <CalendarIcon size={17}/>, active: path === '/student'},
    ] : []

    return (
        <>
            <button className="mobile-menu-trigger" onClick={() => setMobileOpen((open) => !open)}
                    aria-label={mobileOpen ? 'Close navigation' : 'Open navigation'}>
                {mobileOpen ? <XIcon size={19}/> : <MenuIcon size={19}/>}
            </button>
            {mobileOpen && <button className="sidebar-backdrop" onClick={() => setMobileOpen(false)}
                                   aria-label="Close navigation"/>}
            <aside className={`app-sidebar${mobileOpen ? ' is-open' : ''}`} aria-label="Main navigation">
                <Link to={role === 'admin' ? '/admin' : '/'} className="brand-section" onClick={() => setMobileOpen(false)}>
                    <span className="brand-icon-box"><CalendarIcon size={21}/></span>
                    <span className="brand-text-box">
                        <strong>TS-SC</strong>
                        <span>Smart Classroom</span>
                    </span>
                </Link>
                <div className="sidebar-section-label">{role === 'admin' ? 'Workspace' : 'My workspace'}</div>
                <nav className="sidebar-nav">
                    {items.map((item) => (
                        <Link key={item.label} to={item.to}
                              className={`sidebar-link${item.active ? ' active' : ''}`}
                              aria-current={item.active ? 'page' : undefined}
                              onClick={() => setMobileOpen(false)}>
                            {item.icon}<span>{item.label}</span>
                        </Link>
                    ))}
                </nav>
                <div className="sidebar-account">
                    <div className="account-avatar">{role === 'admin' ? 'A' : role === 'faculty' ? 'F' : 'S'}</div>
                    <div className="account-meta">
                        <strong>{role === 'admin' ? 'Administrator' : role === 'faculty' ? 'Faculty account' : 'Section access'}</strong>
                        <span>{role}</span>
                    </div>
                    {profile && <button className="account-signout" onClick={handleSignOut} title="Sign out"
                                        aria-label="Sign out"><LogOutIcon size={17}/></button>}
                </div>
            </aside>
        </>
    )
}

function Home() {
    const {profile, loading} = useAuth()
    if (loading) {
        return (
            <div className="card" style={{textAlign: 'center', padding: '3rem 1rem'}}>
                <p className="text-muted">Loading user profile &amp; permissions…</p>
            </div>
        )
    }
    if (!profile) return <Navigate to="/login" replace/>
    if (profile.role === 'admin') return <AdminDashboard/>
    if (profile.role === 'faculty' && profile.must_change_password)
        return <Navigate to="/faculty/change-password" replace/>
    if (profile.role === 'faculty') return <FacultyView/>
    return <StudentView/>
}

export default function App() {
    const location = useLocation()
    const isLoginPage = location.pathname === '/login'

    return (
        <AuthProvider>
            <AppShell isLoginPage={isLoginPage}/>
        </AuthProvider>
    )
}

function AppShell({isLoginPage}: {isLoginPage: boolean}) {
    const {profile} = useAuth()
    const location = useLocation()
    const [studentAuthenticated, setStudentAuthenticated] = useState(false)
    const theme = profile?.role ?? (studentAuthenticated ? 'student' : 'public')
    const hasWorkspace = !isLoginPage && Boolean(profile || studentAuthenticated)
    const adminPageTitle = location.pathname.startsWith('/admin/data') ? 'Data Management'
        : location.pathname === '/admin/access' ? 'Access & Passkeys'
            : location.pathname === '/admin/faculty-logins' ? 'Faculty Logins'
                : location.pathname === '/admin/substitutions' ? 'Substitutions'
                    : location.pathname === '/admin/generate' ? 'Timetable Generation'
                        : location.pathname === '/admin/versions' ? 'Versions & Inspection'
                            : location.pathname === '/admin/timetable' ? 'Timetable'
                                : 'Overview'

    return (
            <div className={`app-layout${hasWorkspace ? ' has-sidebar' : ''}`} data-theme={theme}>
                {hasWorkspace && <Nav studentAuthenticated={studentAuthenticated}/>}
                <main className={hasWorkspace ? 'main-content workspace-content' : isLoginPage ? '' : 'main-content'}>
                    {hasWorkspace && (
                        <div className="workspace-topbar">
                            <span>{profile?.role === 'admin' ? `Admin / ${adminPageTitle}` : profile?.role === 'faculty' ? 'Faculty portal' : 'Student portal'}</span>
                            {profile?.role === 'admin' && <Link to="/admin/generate" className="btn btn-primary btn-sm">
                                <SparklesIcon size={15}/><span>Generate timetable</span>
                            </Link>}
                        </div>
                    )}
                    <Routes>
                        <Route path="/login" element={<Login/>}/>
                        <Route path="/faculty/change-password" element={<RequireRole roles={['faculty']} allowPasswordChange><ChangePasswordPage/></RequireRole>}/>
                        <Route path="/" element={<Home/>}/>
                        <Route
                            path="/admin"
                            element={
                                <RequireRole roles={['admin']}>
                                    <AdminDashboard/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/admin/data"
                            element={
                                <RequireRole roles={['admin']}>
                                    <EntitiesPage/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/admin/data/:entity"
                            element={
                                <RequireRole roles={['admin']}>
                                    <EntitiesPage/>
                                </RequireRole>
                            }
                        />
                        <Route path="/admin/access" element={<RequireRole roles={['admin']}><AccessPage/></RequireRole>}/>
                        <Route path="/admin/faculty-logins" element={<RequireRole roles={['admin']}><FacultyLoginsPage/></RequireRole>}/>
                        <Route path="/admin/substitutions" element={<RequireRole roles={['admin']}><SubstitutionsPage/></RequireRole>}/>
                        <Route
                            path="/admin/generate"
                            element={
                                <RequireRole roles={['admin']}>
                                    <GeneratePage/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/admin/versions"
                            element={
                                <RequireRole roles={['admin']}>
                                    <InspectPage/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/admin/timetable"
                            element={
                                <RequireRole roles={['admin']}>
                                    <TimetablePage/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/admin/penalties"
                            element={
                                <RequireRole roles={['admin']}>
                                    <PenaltiesPage/>
                                </RequireRole>
                            }
                        />
                        <Route
                            path="/faculty"
                            element={
                                <RequireRole roles={['faculty']}>
                                    <FacultyView/>
                                </RequireRole>
                            }
                        />
                        <Route path="/student" element={<StudentView onAuthenticationChange={setStudentAuthenticated}/>}/>
                    </Routes>
                </main>
            </div>
    )
}
