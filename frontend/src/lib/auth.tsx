import type {ReactNode} from 'react'
import {createContext, useContext, useEffect, useState} from 'react'
import {Navigate} from 'react-router-dom'
import {api, refreshLogin, setAccessToken} from './api'

export type Role = 'admin' | 'faculty' | 'student'

export interface Profile {
    user_id: string;
    role: Role;
    faculty_id: string | null;
    section_id: string | null
}

interface Session {
    user: { id: string; email: string }
}

interface AuthState {
    session: Session | null;
    profile: Profile | null;
    loading: boolean;
    signOut: () => Promise<void>;
    acceptLogin: (user: any) => void
}

const AuthCtx = createContext<AuthState>({
    session: null, profile: null, loading: true, signOut: async () => {
    }, acceptLogin: () => {
    }
})

export function AuthProvider({children}: { children: ReactNode }) {
    const [session, setSession] = useState<Session | null>(null), [profile, setProfile] = useState<Profile | null>(null), [loading, setLoading] = useState(true)
    useEffect(() => {
        let live = true;
        refreshLogin().then((u: any) => {
            if (!live) return;
            setSession(u ? {user: {id: u.id, email: u.email}} : null);
            setProfile(u ? {user_id: u.id, role: u.role, faculty_id: u.faculty_id, section_id: u.section_id} : null);
            setLoading(false)
        });
        return () => {
            live = false
        }
    }, [])

    function acceptLogin(u: any) {
        setSession({user: {id: u.id, email: u.email}});
        setProfile({user_id: u.id, role: u.role, faculty_id: u.faculty_id, section_id: u.section_id})
    }

    async function signOut() {
        try {
            await api('/api/auth/logout', {method: 'POST'})
        } finally {
            setAccessToken(null);
            setSession(null);
            setProfile(null)
        }
    }

    return <AuthCtx.Provider value={{session, profile, loading, signOut, acceptLogin}}>{children}</AuthCtx.Provider>
}

export function useAuth() {
    return useContext(AuthCtx)
}

export function RequireRole({roles, children}: { roles: Role[]; children: JSX.Element }) {
    const {session, profile, loading} = useAuth();
    if (loading) return <p>Loading…</p>;
    if (!session) return <Navigate to="/login" replace/>;
    if (!profile || !roles.includes(profile.role)) return <Navigate to="/" replace/>;
    return children
}
