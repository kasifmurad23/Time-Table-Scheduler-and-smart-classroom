import PasswordSecuritySection from '../components/PasswordSecuritySection'

export default function ChangePasswordPage() {
    return (
        <div className="auth-wrapper password-change-wrapper">
            <PasswordSecuritySection forcedChange/>
        </div>
    )
}
