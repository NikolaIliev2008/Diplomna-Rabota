import { fetchInventory, fetchWarehouses } from '../endpoints'
import type { InventoryItem, Warehouse } from '../types'
import { useApiData, type ApiData } from './useApiData'

export function useWarehouses(onSessionExpired: () => void): ApiData<Warehouse[]> {
  return useApiData('all', fetchWarehouses, onSessionExpired)
}

export function useInventory(warehouseCode: string | null, onSessionExpired: () => void): ApiData<InventoryItem[]> {
  return useApiData(warehouseCode, fetchInventory, onSessionExpired)
}
