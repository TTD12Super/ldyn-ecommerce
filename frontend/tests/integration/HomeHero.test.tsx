import { act, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { AppProviders } from '../../src/app/providers/AppProviders'
import { HomePage, HERO_AUTOPLAY_MS } from '../../src/pages/HomePage'
import { createAppI18n } from '../../src/i18n'

function renderHero() {
  return render(
    <AppProviders i18nInstance={createAppI18n()}>
      <MemoryRouter>
        <HomePage />
      </MemoryRouter>
    </AppProviders>,
  )
}

function activeSlide() {
  return screen.getByRole('button', { current: true }).getAttribute('aria-label')
}

describe('home hero carousel timing', () => {
  it('keeps autoplay, progress reset and controls on one cycle', async () => {
    vi.useFakeTimers()
    try {
      renderHero()

      expect(screen.getAllByRole('button', { name: /Chuyển đến trang/ })).toHaveLength(6)
      expect(activeSlide()).toBe('Chuyển đến trang 1')
      expect(screen.getByRole('button', { name: 'Tạm dừng trình chiếu' })).toBeVisible()

      await act(() => vi.advanceTimersByTime(HERO_AUTOPLAY_MS - 1))
      expect(activeSlide()).toBe('Chuyển đến trang 1')
      await act(() => vi.advanceTimersByTime(1))
      expect(activeSlide()).toBe('Chuyển đến trang 2')

      fireEvent.click(screen.getByRole('button', { name: 'Trang sau' }))
      expect(activeSlide()).toBe('Chuyển đến trang 3')
      await act(() => vi.advanceTimersByTime(HERO_AUTOPLAY_MS - 1))
      expect(activeSlide()).toBe('Chuyển đến trang 3')

      fireEvent.click(screen.getByRole('button', { name: 'Trang trước' }))
      expect(activeSlide()).toBe('Chuyển đến trang 2')
      fireEvent.click(screen.getByRole('button', { name: 'Chuyển đến trang 5' }))
      expect(activeSlide()).toBe('Chuyển đến trang 5')

      fireEvent.click(screen.getByRole('button', { name: 'Tạm dừng trình chiếu' }))
      expect(screen.getByRole('button', { name: 'Tiếp tục trình chiếu' })).toBeVisible()
      await act(() => vi.advanceTimersByTime(HERO_AUTOPLAY_MS + 1))
      expect(activeSlide()).toBe('Chuyển đến trang 5')

      fireEvent.click(screen.getByRole('button', { name: 'Tiếp tục trình chiếu' }))
      expect(activeSlide()).toBe('Chuyển đến trang 5')
      await act(() => vi.advanceTimersByTime(HERO_AUTOPLAY_MS))
      expect(activeSlide()).toBe('Chuyển đến trang 6')
    } finally {
      vi.useRealTimers()
    }
  })
})
