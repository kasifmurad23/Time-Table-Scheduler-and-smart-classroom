const API_URL = (import.meta.env.VITE_API_URL as string | undefined) || 'http://localhost:8000'
let accessToken: string | null = null

export function setAccessToken(token: string | null) {
    accessToken = token
}

export function getAccessToken() {
    return accessToken
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
    const headers = new Headers(init.headers)
    if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
    if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)
    let response = await fetch(`${API_URL}${path}`, {...init, headers, credentials: 'include'})
    if (response.status === 401 && path !== '/api/auth/login' && path !== '/api/auth/refresh') {
        const refreshed = await fetch(`${API_URL}/api/auth/refresh`, {method: 'POST', credentials: 'include'})
        if (refreshed.ok) {
            const body = await refreshed.json()
            accessToken = body.access_token
            headers.set('Authorization', `Bearer ${accessToken}`)
            response = await fetch(`${API_URL}${path}`, {...init, headers, credentials: 'include'})
        }
    }
    if (!response.ok) {
        const body = await response.json().catch(() => ({}))
        throw new Error(body.message || body.error || `Request failed (${response.status})`)
    }
    if (response.status === 204) return undefined as T
    return response.json() as Promise<T>
}

export async function login(email: string, password: string) {
    const result = await api<{
        access_token: string;
        user: {
            id: string;
            email: string;
            role: 'admin' | 'faculty' | 'student';
            faculty_id: string | null;
            section_id: string | null;
            must_change_password: boolean
        }
    }>('/api/auth/login', {method: 'POST', body: JSON.stringify({email, password})})
    setAccessToken(result.access_token)
    return result.user
}

export async function refreshLogin() {
    try {
        const r = await api<{ access_token: string }>('/api/auth/refresh', {method: 'POST'});
        setAccessToken(r.access_token);
        return await api('/api/auth/me')
    } catch {
        setAccessToken(null);
        return null
    }
}
