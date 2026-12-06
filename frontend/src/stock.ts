import type { InventoryItem } from './types'

export function isLowStock(item: InventoryItem): boolean {
  return item.quantity < item.reorderPoint
}
