import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import StockSearchBox from '../components/StockSearchBox'

vi.mock('../services/api', () => ({
  MarketApi: { search: vi.fn().mockResolvedValue([{ symbol: 'TATASTEEL', name: 'Tata Steel Limited', exchange: 'NSE', sector: 'Basic Materials' }]) },
}))

function Harness({ onPick }) {
  const [v, setV] = useState('')
  return <StockSearchBox id="s" value={v} onChange={setV} onPick={onPick} />
}

describe('StockSearchBox', () => {
  it('shows matching stocks and reports the picked one', async () => {
    const onPick = vi.fn()
    render(<Harness onPick={onPick} />)
    await userEvent.type(screen.getByRole('textbox'), 'tata')
    await userEvent.click(await screen.findByText('Tata Steel Limited'))
    expect(onPick).toHaveBeenCalledWith(expect.objectContaining({ symbol: 'TATASTEEL' }))
  })
})
