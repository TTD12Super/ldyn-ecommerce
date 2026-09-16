import { useEffect } from 'react'

export function usePageDescription(description: string) {
  useEffect(() => {
    const existing = document.querySelector<HTMLMetaElement>('meta[name="description"]')
    const previousContent = existing?.content ?? ''
    const element = existing ?? document.createElement('meta')
    element.name = 'description'
    element.content = description
    if (!existing) document.head.append(element)
    return () => {
      if (existing) element.content = previousContent
      else element.remove()
    }
  }, [description])
}
