import {UsersIcon} from '../../components/Icons'
import FacultyAccountManager from '../../components/FacultyAccountManager'

export default function FacultyLoginsPage() {
    return (
        <div className="admin-management-page">
            <header className="page-header">
                <div>
                    <p className="eyebrow">Workspace / Faculty</p>
                    <h1 className="page-title"><UsersIcon size={25}/><span>Faculty Logins</span></h1>
                    <p className="page-subtitle">Create and manage faculty authentication credentials and account status.</p>
                </div>
            </header>
            <FacultyAccountManager/>
        </div>
    )
}
