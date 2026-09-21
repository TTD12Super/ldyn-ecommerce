import { render, screen, within } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import userEvent from '@testing-library/user-event'
import { I18nextProvider } from 'react-i18next'
import { MemoryRouter, Route, Routes } from 'react-router'
import { describe, expect, it } from 'vitest'

import { AppShell } from '../../src/components/layout/AppShell'
import { createAppI18n } from '../../src/i18n'

describe('AppShell', () => {
  it('provides semantic landmarks, labeled navigation and a keyboard-accessible skip link', async () => {
    const user = userEvent.setup()

    render(<QueryClientProvider client={new QueryClient()}><I18nextProvider i18n={createAppI18n()}>
      <MemoryRouter><Routes><Route element={<AppShell />}><Route path="/" element={<h1>Shell content</h1>} /></Route></Routes></MemoryRouter>
    </I18nextProvider></QueryClientProvider>)

    expect(within(screen.getByRole('banner')).getByRole('link', { name: 'LDYN' })).toHaveAttribute(
      'href',
      '/',
    )
    expect(
      within(screen.getByRole('navigation')).getByRole('link', { name: 'Trang chủ' }),
    ).toHaveAttribute('aria-current', 'page')
    expect(screen.getByRole('combobox', { name: 'Ngôn ngữ' })).toHaveValue('vi')
    expect(screen.getByRole('contentinfo')).toBeInTheDocument()

    const main = screen.getByRole('main')
    const skipLink = screen.getByRole('link', { name: 'Đến nội dung chính' })

    expect(within(main).getByRole('heading', { level: 1, name: 'Shell content' })).toBeVisible()
    expect(main).toHaveAttribute('id', 'main-content')
    expect(main).toHaveAttribute('tabindex', '-1')
    expect(skipLink).toHaveAttribute('href', '#main-content')

    await user.tab()

    expect(skipLink).toHaveFocus()
  })
})
