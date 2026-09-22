import { useQuery, type QueryClient } from '@tanstack/react-query'
import { loadCurrentUser, type Customer } from './api'

export const currentUserQueryKey = ['auth', 'current-user'] as const

export function useCurrentUser() {
  return useQuery({
    queryKey: currentUserQueryKey,
    queryFn: ({ signal }) => loadCurrentUser(signal),
    retry: false,
    staleTime: 30_000,
  })
}

export function clearCustomerQueries(client: QueryClient) {
  client.setQueryData<Customer | null>(currentUserQueryKey, null)
  void client.removeQueries({ queryKey: ['cart'] })
  void client.removeQueries({ queryKey: ['wishlist'] })
  void client.removeQueries({ queryKey: ['addresses'] })
  void client.removeQueries({ queryKey: ['checkout'] })
  void client.removeQueries({ queryKey: ['admin-identity'] })
}
