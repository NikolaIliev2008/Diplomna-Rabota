import { useEffect, useMemo, useState } from 'react'
import { ApiError } from '../api'
import { fetchInventory, fetchWarehouses } from '../endpoints'
import { isLowStock } from '../stock'
import type { InventoryItem, Warehouse } from '../types'

interface InventoryPageProps {
  onSessionExpired: () => void
}

interface LoadedInventory {
  warehouseCode: string | null
  items: InventoryItem[]
}

export function InventoryPage({ onSessionExpired }: InventoryPageProps) {
  const [warehouses, setWarehouses] = useState<Warehouse[]>([])
  const [warehouseCode, setWarehouseCode] = useState<string | null>(null)
  const [loaded, setLoaded] = useState<LoadedInventory | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [lowOnly, setLowOnly] = useState(false)

  useEffect(() => {
    fetchWarehouses()
      .then((list) => {
        setWarehouses(list)
        setWarehouseCode(list[0]?.code ?? null)
        if (list.length === 0) {
          setLoaded({ warehouseCode: null, items: [] })
        }
      })
      .catch((failure: unknown) => handleFailure(failure, setError, onSessionExpired))
  }, [onSessionExpired])

  useEffect(() => {
    if (!warehouseCode) {
      return
    }
    let current = true
    fetchInventory(warehouseCode)
      .then((list) => current && setLoaded({ warehouseCode, items: list }))
      .catch((failure: unknown) => current && handleFailure(failure, setError, onSessionExpired))
    return () => {
      current = false
    }
  }, [warehouseCode, onSessionExpired])

  const items = loaded && loaded.warehouseCode === warehouseCode ? loaded.items : null

  const visibleItems = useMemo(() => {
    const query = search.trim().toLowerCase()
    return (items ?? []).filter(
      (item) =>
        (!lowOnly || isLowStock(item)) &&
        (query === '' || [item.sku, item.name, item.category, item.brand].some((text) => text.toLowerCase().includes(query))),
    )
  }, [items, search, lowOnly])

  const lowCount = (items ?? []).filter(isLowStock).length

  return (
    <section>
      <div className="page-title">
        <h1>Inventory</h1>
        {items && (
          <p className="muted">
            {items.length} products · <span className={lowCount > 0 ? 'low-text' : ''}>{lowCount} below reorder point</span>
          </p>
        )}
      </div>

      <div className="toolbar">
        <label>
          Warehouse
          <select value={warehouseCode ?? ''} onChange={(event) => setWarehouseCode(event.target.value)}>
            {warehouses.map((warehouse) => (
              <option key={warehouse.code} value={warehouse.code}>
                {warehouse.name} ({warehouse.code})
              </option>
            ))}
          </select>
        </label>
        <label>
          Search
          <input
            type="search"
            placeholder="SKU, name, category or brand"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </label>
        <label className="checkbox">
          <input type="checkbox" checked={lowOnly} onChange={(event) => setLowOnly(event.target.checked)} />
          Only low stock
        </label>
      </div>

      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}

      {!error && items === null && <p className="muted">Loading stock…</p>}

      {!error && items !== null && (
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
              {visibleItems.map((item) => (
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
              {visibleItems.length === 0 && (
                <tr>
                  <td colSpan={7} className="muted empty">
                    No products match.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

function handleFailure(failure: unknown, setError: (message: string) => void, onSessionExpired: () => void) {
  if (failure instanceof ApiError && failure.status === 401) {
    onSessionExpired()
    return
  }
  setError(failure instanceof Error ? failure.message : 'Could not load the inventory')
}
