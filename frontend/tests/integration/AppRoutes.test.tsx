import { QueryClient, useQuery } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'

import { AppProviders } from '../../src/app/providers/AppProviders'
import { AppRoutes } from '../../src/app/router/AppRoutes'
import { createAppI18n } from '../../src/i18n'

function renderApplication(initialEntry = '/') {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false, gcTime: 0 } },
  })

  return render(
    <AppProviders i18nInstance={createAppI18n()} queryClient={queryClient}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <AppRoutes />
      </MemoryRouter>
    </AppProviders>,
  )
}

describe('application integration', () => {
  it('renders the home route and switches its content and document language between VI and EN', async () => {
    const user = userEvent.setup()
    renderApplication()

    expect(
      screen.getByRole('heading', { level: 1, name: 'Vẻ đẹp tự nhiên, được trân trọng.' }),
    ).toBeVisible()
    expect(document.documentElement).toHaveAttribute('lang', 'vi')
    expect(document.title).toBe('LDYN — Đá quý & trang sức ngọc')

    await user.selectOptions(screen.getByRole('combobox', { name: 'Ngôn ngữ' }), 'en')

    expect(
      screen.getByRole('heading', { level: 1, name: 'Natural beauty, thoughtfully treasured.' }),
    ).toBeVisible()
    expect(screen.getByRole('link', { name: 'Home' })).toHaveAttribute('aria-current', 'page')
    expect(document.documentElement).toHaveAttribute('lang', 'en')
    expect(document.title).toBe('LDYN — Gemstones & jade jewelry')

    await user.selectOptions(screen.getByRole('combobox', { name: 'Language' }), 'vi')

    expect(
      screen.getByRole('heading', { level: 1, name: 'Vẻ đẹp tự nhiên, được trân trọng.' }),
    ).toBeVisible()
    expect(document.documentElement).toHaveAttribute('lang', 'vi')
    expect(document.title).toBe('LDYN — Đá quý & trang sức ngọc')
  })

  it('offers a working route back home after an unknown address', async () => {
    const user = userEvent.setup()
    renderApplication('/unknown-route')

    expect(
      screen.getByRole('heading', { level: 1, name: 'Không tìm thấy trang' }),
    ).toBeVisible()
    expect(screen.getByRole('link', { name: 'Trang chủ' })).not.toHaveAttribute('aria-current')
    expect(document.title).toBe('Không tìm thấy trang — LDYN')

    await user.click(screen.getByRole('link', { name: 'Về trang chủ' }))

    expect(
      screen.getByRole('heading', { level: 1, name: 'Vẻ đẹp tự nhiên, được trân trọng.' }),
    ).toBeVisible()
    expect(screen.queryByRole('link', { name: 'Về trang chủ' })).not.toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Trang chủ' })).toHaveAttribute('aria-current', 'page')
    expect(document.title).toBe('LDYN — Đá quý & trang sức ngọc')
  })

  it('provides a working default QueryClient without a business API', async () => {
    function QueryConsumer() {
      const { data, isPending } = useQuery({
        queryKey: ['bootstrap-fixture'],
        queryFn: () => Promise.resolve('Provider ready'),
      })

      return <p role="status">{isPending ? 'Loading fixture' : data}</p>
    }

    render(
      <AppProviders i18nInstance={createAppI18n()}>
        <QueryConsumer />
      </AppProviders>,
    )

    expect(await screen.findByText('Provider ready')).toBeVisible()
  })
})
