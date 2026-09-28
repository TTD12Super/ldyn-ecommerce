import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { loadKnowledge } from '../features/content/api'
import { usePageTitle } from '../hooks/usePageTitle'

export function KnowledgePage() {
  const { i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  usePageTitle(locale === 'en' ? 'Knowledge Center — LDYN' : 'Góc kiến thức — LDYN')
  const query = useQuery({ queryKey: ['knowledge', locale], queryFn: ({ signal }) => loadKnowledge(locale, signal), retry: false })
  if (query.isPending) return <section className="content-page"><p role="status">{locale === 'en' ? 'Loading…' : 'Đang tải…'}</p></section>
  if (query.isError) return <section className="content-page"><h1>{locale === 'en' ? 'Knowledge center' : 'Góc kiến thức'}</h1><p>{locale === 'en' ? 'Content is temporarily unavailable.' : 'Nội dung tạm thời chưa khả dụng.'}</p></section>
  return <section className="content-page" aria-labelledby="knowledge-title"><p className="eyebrow">LDYN / KNOWLEDGE</p><h1 id="knowledge-title">{locale === 'en' ? 'Learn before you choose' : 'Hiểu hơn trước khi chọn'}</h1><div className="content-grid">{query.data.map(article => <article className="content-card" key={article.id}><p className="eyebrow">{locale.toUpperCase()}</p><h2><Link to={`/knowledge/${article.slug}`}>{article.title}</Link></h2><p>{article.excerpt}</p><Link className="text-link" to={`/knowledge/${article.slug}`}>{locale === 'en' ? 'Read article' : 'Đọc bài viết'}</Link></article>)}</div></section>
}
