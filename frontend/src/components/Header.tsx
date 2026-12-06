import type { CurrentUser, Role } from '../types'

const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrator',
  MANAGER: 'Manager',
  EMPLOYEE: 'Employee',
}

interface HeaderProps {
  user: CurrentUser
  onLogout: () => void
}

export function Header({ user, onLogout }: HeaderProps) {
  return (
    <header className="header">
      <span className="brand">Warehouse AI</span>
      <div className="user">
        <span>
          <strong>{user.username}</strong>
          <span className="role">{ROLE_LABELS[user.role]}</span>
        </span>
        <button type="button" onClick={onLogout}>
          Log out
        </button>
      </div>
    </header>
  )
}
