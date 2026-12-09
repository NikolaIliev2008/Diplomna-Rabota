export type Role = 'ADMIN' | 'MANAGER' | 'EMPLOYEE'

export interface CurrentUser {
  username: string
  role: Role
}

export interface Warehouse {
  id: number
  code: string
  name: string
}

export interface InventoryItem {
  sku: string
  name: string
  category: string
  brand: string
  packageSize: string
  reorderPoint: number
  quantity: number
}

export interface LoginOptions {
  google: boolean
}
