import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { loadArticle } from '../features/content/api'
import { usePageTitle } from '../hooks/usePageTitle'

export function KnowledgeArticlePage() {
  const { slug = '' } = useParams(); const { i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const query = useQuery({ queryKey: ['knowledge-article', slug, locale], queryFn: ({ signal }) => loadArticle(slug, locale, signal), retry: false })
  usePageTitle(query.data?.seoTitle ?? query.data?.title ?? 'LDYN')
  if (query.isPending) return <section className="content-page"><p role="status">{locale === 'en' ? 'Loading…' : 'Đang tải…'}</p></section>
  if (query.isError) return <section className="content-page"><h1>{locale === 'en' ? 'Article not found' : 'Không tìm thấy bài viết'}</h1><Link className="text-link" to="/knowledge">{locale === 'en' ? 'Back to knowledge' : 'Về góc kiến thức'}</Link></section>
  return <article className="content-page knowledge-article"><Link className="text-link" to="/knowledge">{locale === 'en' ? 'Knowledge center' : 'Góc kiến thức'}</Link><p className="eyebrow">{locale.toUpperCase()}</p><h1>{query.data.title}</h1><p className="intro-note">{query.data.excerpt}</p><div className="article-body">{query.data.body.split('\n').map((paragraph, index) => <p key={index}>{paragraph}</p>)}</div></article>
}
