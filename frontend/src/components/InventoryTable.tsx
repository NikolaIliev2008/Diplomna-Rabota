import { isLowStock } from '../stock'
import type { InventoryItem } from '../types'

interface InventoryTableProps {
  items: InventoryItem[]
}

export function InventoryTable({ items }: InventoryTableProps) {
  return (
    <div className="card table-card">
      <table>
        <thead>
          <tr>
            <th>SKU</th>
            <th>Product</th>
            <th>Category</th>
            <th>Package</th>
            <th className="number">Stock</th>
            <th className="number">Reorder point</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.sku} className={isLowStock(item) ? 'low' : undefined}>
              <td className="mono">{item.sku}</td>
              <td>
                {item.name}
                <span className="muted small"> · {item.brand}</span>
              </td>
              <td>{item.category}</td>
              <td>{item.packageSize}</td>
              <td className="number stock">{item.quantity}</td>
              <td className="number">{item.reorderPoint}</td>
              <td>
                {isLowStock(item) ? <span className="badge badge-low">Low stock</span> : <span className="badge">OK</span>}
              </td>
            </tr>
          ))}
          {items.length === 0 && (
            <tr>
              <td colSpan={7} className="muted empty">
                No products match.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}
