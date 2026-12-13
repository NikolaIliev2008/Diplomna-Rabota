import { useState } from 'react'
import { InventoryTable } from '../components/InventoryTable'
import { useInventory, useWarehouses } from '../hooks/useInventory'
import { isLowStock, matchesSearch } from '../stock'

interface InventoryPageProps {
  onSessionExpired: () => void
}

export function InventoryPage({ onSessionExpired }: InventoryPageProps) {
  const warehouses = useWarehouses(onSessionExpired)
  const [chosenCode, setChosenCode] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [lowOnly, setLowOnly] = useState(false)

  const warehouseCode = chosenCode ?? warehouses.data?.[0]?.code ?? null
  const inventory = useInventory(warehouseCode, onSessionExpired)

  const items = inventory.data
  const visibleItems = (items ?? []).filter((item) => (!lowOnly || isLowStock(item)) && matchesSearch(item, search))
  const lowCount = (items ?? []).filter(isLowStock).length
  const error = warehouses.error ?? inventory.error
  const noWarehouses = warehouses.data !== null && warehouses.data.length === 0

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
          <select value={warehouseCode ?? ''} onChange={(event) => setChosenCode(event.target.value)}>
            {(warehouses.data ?? []).map((warehouse) => (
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

      {noWarehouses && <p className="muted">There are no warehouses yet.</p>}

      {!error && !noWarehouses && items === null && <p className="muted">Loading stock…</p>}

      {!error && items !== null && <InventoryTable items={visibleItems} />}
    </section>
  )
}
