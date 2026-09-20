import { useState, type ReactNode } from 'react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { I18nextProvider } from 'react-i18next'
import type { i18n } from 'i18next'
import { appI18n } from '../../i18n'
import { CompareProvider } from '../../features/compare/CompareProvider'

interface AppProvidersProps {
  children: ReactNode
  i18nInstance?: i18n
  queryClient?: QueryClient
}

export function AppProviders({
  children,
  i18nInstance = appI18n,
  queryClient,
}: AppProvidersProps) {
  const [defaultQueryClient] = useState(() => new QueryClient())

  return (
    <I18nextProvider i18n={i18nInstance}>
      <QueryClientProvider client={queryClient ?? defaultQueryClient}>
        <CompareProvider>{children}</CompareProvider>
      </QueryClientProvider>
    </I18nextProvider>
  )
}
