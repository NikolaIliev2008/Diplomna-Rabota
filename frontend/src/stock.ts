import type { InventoryItem } from './types'

export function isLowStock(item: InventoryItem): boolean {
  return item.quantity < item.reorderPoint
}

export function matchesSearch(item: InventoryItem, query: string): boolean {
  const text = query.trim().toLowerCase()
  if (text === '') {
    return true
  }
  return [item.sku, item.name, item.category, item.brand].some((field) => field.toLowerCase().includes(text))
}
