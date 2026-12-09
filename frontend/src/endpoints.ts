import { apiGet, apiSend } from './api'
import type { CurrentUser, InventoryItem, LoginOptions, Warehouse } from './types'

export function login(username: string, password: string): Promise<void> {
  return apiSend('POST', '/api/auth/login', { form: { username, password } })
}

export function logout(): Promise<void> {
  return apiSend('POST', '/api/auth/logout')
}

export function fetchCurrentUser(): Promise<CurrentUser> {
  return apiGet('/api/auth/me')
}

export function fetchWarehouses(): Promise<Warehouse[]> {
  return apiGet('/api/warehouses')
}

export function fetchInventory(warehouseCode: string): Promise<InventoryItem[]> {
  return apiGet(`/api/warehouses/${encodeURIComponent(warehouseCode)}/stock`)
}

export function fetchLoginOptions(): Promise<LoginOptions> {
  return apiGet('/api/auth/login-options')
}
