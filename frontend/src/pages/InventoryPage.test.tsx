import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { fakeBackend } from '../test/fakeBackend'
import type { InventoryItem } from '../types'
import { InventoryPage } from './InventoryPage'

function item(sku: string, name: string, quantity: number, reorderPoint: number): InventoryItem {
  return { sku, name, category: 'Dairy', brand: 'Alpha', packageSize: '1 l', quantity, reorderPoint }
}

const WAREHOUSES = [
  { id: 1, code: 'PLD', name: 'Plovdiv Warehouse' },
  { id: 2, code: 'SOF', name: 'Sofia Warehouse' },
]

const ROUTES = {
  'GET /api/warehouses': { body: WAREHOUSES },
  'GET /api/warehouses/PLD/stock': { body: [item('P-001', 'Fresh Milk', 22, 20), item('P-002', 'Coffee', 4, 8)] },
  'GET /api/warehouses/SOF/stock': { body: [item('P-001', 'Fresh Milk', 6, 20)] },
}

function row(sku: string) {
  return screen.getByRole('cell', { name: sku }).closest('tr') as HTMLElement
}

describe('InventoryPage', () => {
  it('shows the stock of the first warehouse and marks low stock', async () => {
    fakeBackend(ROUTES)
    render(<InventoryPage onSessionExpired={vi.fn()} />)

    expect(await screen.findByRole('cell', { name: 'P-002' })).toBeInTheDocument()
    expect(screen.getByText('1 below reorder point')).toBeInTheDocument()
    expect(within(row('P-001')).getByText('OK')).toBeInTheDocument()
    expect(within(row('P-002')).getByText('Low stock')).toBeInTheDocument()
  })

  it('loads another warehouse when it is selected', async () => {
    fakeBackend(ROUTES)
    render(<InventoryPage onSessionExpired={vi.fn()} />)
    await screen.findByRole('cell', { name: 'P-002' })

    await userEvent.selectOptions(screen.getByLabelText('Warehouse'), 'SOF')

    expect(await screen.findByText('6')).toBeInTheDocument()
    expect(screen.queryByRole('cell', { name: 'P-002' })).not.toBeInTheDocument()
    expect(within(row('P-001')).getByText('Low stock')).toBeInTheDocument()
  })

  it('filters by search text and by low stock', async () => {
    fakeBackend(ROUTES)
    render(<InventoryPage onSessionExpired={vi.fn()} />)
    await screen.findByRole('cell', { name: 'P-002' })

    await userEvent.type(screen.getByLabelText('Search'), 'milk')
    expect(screen.getByRole('cell', { name: 'P-001' })).toBeInTheDocument()
    expect(screen.queryByRole('cell', { name: 'P-002' })).not.toBeInTheDocument()

    await userEvent.clear(screen.getByLabelText('Search'))
    await userEvent.click(screen.getByLabelText('Only low stock'))
    expect(screen.queryByRole('cell', { name: 'P-001' })).not.toBeInTheDocument()
    expect(screen.getByRole('cell', { name: 'P-002' })).toBeInTheDocument()
  })

  it('reports an expired session instead of showing an error', async () => {
    fakeBackend({ 'GET /api/warehouses': { status: 401 } })
    const onSessionExpired = vi.fn()
    render(<InventoryPage onSessionExpired={onSessionExpired} />)

    await vi.waitFor(() => expect(onSessionExpired).toHaveBeenCalled())
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('shows other errors to the user', async () => {
    fakeBackend({ 'GET /api/warehouses': { status: 503 } })
    render(<InventoryPage onSessionExpired={vi.fn()} />)

    expect(await screen.findByRole('alert')).toHaveTextContent('The server is unavailable')
  })

  it('shows the table again after a failed warehouse when another one loads', async () => {
    fakeBackend({
      'GET /api/warehouses': { body: WAREHOUSES },
      'GET /api/warehouses/PLD/stock': { status: 503 },
      'GET /api/warehouses/SOF/stock': { body: [item('P-001', 'Fresh Milk', 6, 20)] },
    })
    render(<InventoryPage onSessionExpired={vi.fn()} />)
    expect(await screen.findByRole('alert')).toHaveTextContent('The server is unavailable')

    await userEvent.selectOptions(screen.getByLabelText('Warehouse'), 'SOF')

    expect(await screen.findByRole('cell', { name: 'P-001' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('never shows the old warehouse while the new one is still loading', async () => {
    let answerSofia: (response: { body: InventoryItem[] }) => void = () => undefined
    fakeBackend({
      ...ROUTES,
      'GET /api/warehouses/SOF/stock': () => new Promise((resolve) => (answerSofia = resolve)),
    })
    render(<InventoryPage onSessionExpired={vi.fn()} />)
    await screen.findByRole('cell', { name: 'P-002' })

    await userEvent.selectOptions(screen.getByLabelText('Warehouse'), 'SOF')

    expect(screen.getByText('Loading stock…')).toBeInTheDocument()
    expect(screen.queryByRole('cell', { name: 'P-002' })).not.toBeInTheDocument()

    answerSofia({ body: [item('P-001', 'Fresh Milk', 6, 20)] })
    expect(await screen.findByText('6')).toBeInTheDocument()
  })
})
