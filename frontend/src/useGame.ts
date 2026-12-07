import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type Game } from './api/client'

export type Change = (gameId: string) => Promise<Game>

/** The current life from the server; every decision replaces it with the server's answer. */
export const useGame = () => {
  const client = useQueryClient()
  const query = useQuery({ queryKey: ['game'], queryFn: api.current })
  const mutation = useMutation({
    mutationFn: (change: Change) => change(query.data!.id),
    onSuccess: (game) => client.setQueryData(['game'], game),
  })
  return { game: query.data, loadError: query.error, change: mutation.mutateAsync, busy: mutation.isPending }
}
