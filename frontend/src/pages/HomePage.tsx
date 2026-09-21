import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { loadProducts, type ProductSummary } from '../features/catalog/api'
import { formatVnd } from '../features/catalog/formatPrice'
import { usePageTitle } from '../hooks/usePageTitle'

const heroSlides = ['homeHeroSlideOne', 'homeHeroSlideTwo', 'homeHeroSlideThree'] as const
const jewelryTypes = ['BANGLE', 'BEAD_BRACELET', 'RING', 'NECKLACE', 'OTHER'] as const

export function HomePage() {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const [heroIndex, setHeroIndex] = useState(0)
  const [heroPaused, setHeroPaused] = useState(false)
  const [galleryIndex, setGalleryIndex] = useState(0)
  const [openFaq, setOpenFaq] = useState<number | null>(0)
  const products = useQuery({
    queryKey: ['home-products', locale],
    queryFn: ({ signal }) => loadProducts(locale, new URLSearchParams('size=8&sort=createdAt,desc'), signal),
    retry: false,
  })
  usePageTitle(t('homeDocumentTitle'))

  useEffect(() => {
    if (typeof window.matchMedia !== 'function') return
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)')
    const syncMotionPreference = () => setHeroPaused(motion.matches)
    syncMotionPreference()
    motion.addEventListener('change', syncMotionPreference)
    return () => motion.removeEventListener('change', syncMotionPreference)
  }, [])

  useEffect(() => {
    if (heroPaused) return
    const timer = window.setInterval(() => setHeroIndex((index) => (index + 1) % heroSlides.length), 7000)
    return () => window.clearInterval(timer)
  }, [heroPaused])

  const featured = products.data?.items ?? []
  const heroProduct = featured.find((product) => product.primaryMedia?.kind === 'IMAGE')
  const gallery = featured.filter((product) => product.primaryMedia?.kind === 'IMAGE')
  const galleryProduct = gallery[galleryIndex % Math.max(gallery.length, 1)]
  const heroSlide = heroSlides[heroIndex] ?? heroSlides[0]

  function moveHero(direction: number) {
    setHeroIndex((index) => (index + direction + heroSlides.length) % heroSlides.length)
  }

  function moveGallery(direction: number) {
    if (gallery.length > 0) setGalleryIndex((index) => (index + direction + gallery.length) % gallery.length)
  }

  return (
    <div className="home-page" aria-labelledby="home-title">
      <section className="home-hero-carousel" aria-roledescription="carousel" aria-label={t('homeHeroLabel')} onFocusCapture={() => setHeroPaused(true)}>
        <div className={`home-hero-slide home-hero-slide-${heroIndex + 1}`} aria-live="polite">
          <div className="home-hero-copy">
            <p className="eyebrow"><span aria-hidden="true">✦</span> {t('siteDescription')}</p>
            <p className="home-slide-count">0{heroIndex + 1} / 0{heroSlides.length}</p>
            <h1 id="home-title">{t(`${heroSlide}Title`)}</h1>
            <p className="intro-note">{t(`${heroSlide}Copy`)}</p>
            <div className="home-actions"><Link className="button button-primary" to="/products">{t('catalogExplore')} <span aria-hidden="true">→</span></Link><a className="text-link" href="#home-story">{t('homeExploreInfo')} <span aria-hidden="true">↗</span></a></div>
          </div>
          <div className="home-hero-art" role="img" aria-label={t(`${heroSlide}ArtLabel`)}>{heroProduct?.primaryMedia ? <img className="hero-product-image" src={heroProduct.primaryMedia.url} alt="" fetchPriority="high" sizes="(max-width: 720px) 100vw, 56vw" decoding="async" /> : <><div className="jade-orb jade-orb-large" aria-hidden="true" /><div className="jade-orb jade-orb-small" aria-hidden="true" /></>}<div className="hero-art-caption"><span>LDYN / 01</span><span>{t('homeArtCaption')}</span></div></div>
        </div>
        <div className="carousel-controls"><button className="carousel-arrow" type="button" onClick={() => moveHero(-1)} aria-label={t('homePreviousSlide')}>←</button><div className="carousel-dots">{heroSlides.map((slide, index) => <button key={slide} className={index === heroIndex ? 'is-active' : ''} type="button" onClick={() => setHeroIndex(index)} aria-label={t('homeSlideLabel', { count: index + 1 })} aria-current={index === heroIndex ? 'true' : undefined} />)}</div><button className="carousel-toggle" type="button" onClick={() => setHeroPaused((paused) => !paused)} aria-label={t(heroPaused ? 'homePlayCarousel' : 'homePauseCarousel')} aria-pressed={heroPaused}>{heroPaused ? <PlayIcon /> : <PauseIcon />}</button><button className="carousel-arrow" type="button" onClick={() => moveHero(1)} aria-label={t('homeNextSlide')}>→</button></div>
      </section>

      <section className="home-section home-category-section" aria-labelledby="home-categories-title">
        <SectionIntro id="home-categories-title" eyebrow={t('homeCategoryEyebrow')} title={t('homeCategoriesTitle')} copy={t('homeCategoriesCopy')} />
        <div className="category-scroller" tabIndex={0}>{jewelryTypes.map((type) => <Link key={type} aria-label={t(`gem_${type}`)} className={`category-tile category-tile-${type.toLowerCase()}`} to={`/products?jewelryType=${type}`}><span className="category-art" aria-hidden="true"><span className="category-mark">{type === 'BANGLE' ? '◯' : type === 'BEAD_BRACELET' ? '•••' : type === 'RING' ? '○' : type === 'NECKLACE' ? '⌒' : '◇'}</span></span><span className="category-label">{t(`gem_${type}`)}</span><span className="category-subtitle">{t('homeCategoryExplore')}</span><span className="category-arrow" aria-hidden="true">↗</span></Link>)}</div>
      </section>

      <section className="home-section home-featured-section" aria-labelledby="home-featured-title">
        <div className="section-heading-row"><SectionIntro id="home-featured-title" eyebrow={t('homeFeaturedEyebrow')} title={t('homeFeaturedTitle')} copy={t('homeFeaturedCopy')} /><Link className="text-link" to="/products">{t('homeViewAll')} <span aria-hidden="true">→</span></Link></div>
        {products.isPending ? <p role="status" className="home-data-note">{t('homeProductsLoading')}</p> : products.isError ? <p role="status" className="home-data-note">{t('homeProductsUnavailable')}</p> : featured.length === 0 ? <p role="status" className="home-data-note">{t('catalogEmptyDescription')}</p> : <div className="featured-grid">{featured.slice(0, 4).map((product, index) => <FeaturedProduct key={product.id} product={product} locale={locale} lead={index === 0} />)}</div>}
      </section>

      <EditorialBanner tone="light" eyebrow={t('homeBannerOneEyebrow')} title={t('homeBannerOneTitle')} copy={t('homeBannerOneCopy')} cta={t('homeExploreJewelry')} href="/products?jewelryType=BANGLE" />

      <section className="home-section home-story-section" id="home-story" aria-labelledby="home-story-title"><div className="story-art story-art-jade" role="img" aria-label={t('homeStoryArtLabel')}><span aria-hidden="true">◇</span></div><div className="story-copy"><p className="eyebrow">02 / {t('homeStoryEyebrow')}</p><h2 id="home-story-title">{t('homeStoryTitle')}</h2><p>{t('homeStoryCopy')}</p><Link className="text-link" to="/products">{t('homeDiscover')} <span aria-hidden="true">→</span></Link></div></section>

      <section className="home-section home-education-section" aria-labelledby="home-education-title"><SectionIntro id="home-education-title" eyebrow={t('homeEducationEyebrow')} title={t('homeEducationTitle')} copy={t('homeEducationCopy')} /><div className="education-layout"><div className="education-art" role="img" aria-label={t('homeEducationArtLabel')}><div className="education-stone" aria-hidden="true" /></div><dl className="education-facts">{(['species', 'primaryColor', 'transparency', 'treatment', 'origin', 'measurements'] as const).map((key, index) => <div key={key}><dt>0{index + 1}</dt><dd><strong>{t(`homeEducation_${key}`)}</strong><span>{t(`homeEducation_${key}Copy`)}</span></dd></div>)}</dl></div></section>

      <section className="home-section home-gallery-section" aria-labelledby="home-gallery-title"><div className="section-heading-row"><SectionIntro id="home-gallery-title" eyebrow={t('homeGalleryEyebrow')} title={t('homeGalleryTitle')} copy={t('homeGalleryCopy')} /><span className="gallery-counter" aria-live="polite">{String((galleryIndex % Math.max(gallery.length, 1)) + 1).padStart(2, '0')} / {String(Math.max(gallery.length, 1)).padStart(2, '0')}</span></div><div className="gallery-showcase">{galleryProduct?.primaryMedia ? <img src={galleryProduct.primaryMedia.url} alt={galleryProduct.primaryMedia.alt_text ?? galleryProduct.name} loading="lazy" sizes="(max-width: 720px) 100vw, 1080px" decoding="async" /> : <div className="gallery-placeholder" role="img" aria-label={t('homeGalleryPlaceholder')}><span aria-hidden="true">◇</span></div>}<div className="gallery-caption">{galleryProduct ? <Link to={`/products/${galleryProduct.slug}`}>{galleryProduct.name} <span aria-hidden="true">↗</span></Link> : <span>{t('homeGalleryPlaceholder')}</span>}<div><button className="carousel-arrow" type="button" onClick={() => moveGallery(-1)} disabled={gallery.length < 2} aria-label={t('homePreviousImage')}>←</button><button className="carousel-arrow" type="button" onClick={() => moveGallery(1)} disabled={gallery.length < 2} aria-label={t('homeNextImage')}>→</button></div></div></div></section>

      <section className="home-section home-certificate-section" aria-labelledby="home-certificate-title"><div className="certificate-preview" aria-hidden="true"><span>LDYN</span><strong>REPORT</strong><i>◇</i></div><div className="certificate-copy"><p className="eyebrow">06 / {t('homeCertificateEyebrow')}</p><h2 id="home-certificate-title">{t('homeCertificateTitle')}</h2><p>{t('homeCertificateCopy')}</p><Link className="text-link" to="/products?hasCertificate=true">{t('homeCertificateCta')} <span aria-hidden="true">→</span></Link></div></section>

      <section className="home-section home-values-section" aria-labelledby="home-values-title"><SectionIntro id="home-values-title" eyebrow={t('homeValuesEyebrow')} title={t('homeValuesTitle')} copy={t('homeValuesCopy')} /><div className="values-grid">{(['detail', 'price', 'availability', 'compare'] as const).map((key, index) => <article key={key}><span className="value-number">0{index + 1}</span><h3>{t(`homeValue_${key}`)}</h3><p>{t(`homeValue_${key}Copy`)}</p></article>)}</div></section>

      <section className="home-section journey-section" aria-labelledby="home-journey-title"><SectionIntro id="home-journey-title" eyebrow={t('homeJourneyEyebrow')} title={t('homeJourneyTitle')} copy={t('homeJourneyCopy')} /><ol className="journey-list">{(['discover', 'inspect', 'compare', 'wishlist', 'cart'] as const).map((key, index) => <li key={key}><span>{String(index + 1).padStart(2, '0')}</span><strong>{t(`homeJourney_${key}`)}</strong>{index < 4 && <i aria-hidden="true">→</i>}</li>)}</ol></section>

      <EditorialBanner tone="dark" eyebrow={t('homeBannerTwoEyebrow')} title={t('homeBannerTwoTitle')} copy={t('homeBannerTwoCopy')} cta={t('homeViewAll')} href="/products" />

      <section className="home-section home-collection-story" aria-labelledby="home-collection-story-title"><div className="collection-story-copy"><p className="eyebrow">09 / {t('homeCollectionStoryEyebrow')}</p><h2 id="home-collection-story-title">{t('homeCollectionStoryTitle')}</h2><p>{t('homeCollectionStoryCopy')}</p><Link className="button button-secondary" to="/products?jewelryType=RING">{t('homeExploreCollection')} <span aria-hidden="true">→</span></Link></div><div className="collection-story-art" role="img" aria-label={t('homeCollectionStoryArtLabel')}><span aria-hidden="true">◇</span></div></section>

      <section className="home-section home-faq-section" aria-labelledby="home-faq-title"><SectionIntro id="home-faq-title" eyebrow={t('homeFaqEyebrow')} title={t('homeFaqTitle')} copy={t('homeFaqCopy')} /><div className="faq-list">{(['information', 'availability', 'reservation', 'compare', 'certificate'] as const).map((key, index) => <details key={key} open={openFaq === index} onToggle={(event) => { if (event.currentTarget.open) setOpenFaq(index) }}><summary>{t(`homeFaq_${key}`)}<span aria-hidden="true">+</span></summary><p>{t(`homeFaq_${key}Answer`)}</p></details>)}</div></section>

      <section className="home-final-cta" aria-labelledby="home-final-title"><div><p className="eyebrow">LDYN / 14</p><h2 id="home-final-title">{t('homeFinalTitle')}</h2><p>{t('homeFinalCopy')}</p><Link className="button button-primary" to="/products">{t('homeFinalCta')} <span aria-hidden="true">→</span></Link></div><div className="final-cta-art" aria-hidden="true"><span>◇</span></div></section>
    </div>
  )
}

function SectionIntro({ id, eyebrow, title, copy }: { id?: string; eyebrow: string; title: string; copy: string }) {
  return <div className="section-heading"><p className="eyebrow">{eyebrow}</p><h2 id={id}>{title}</h2><p>{copy}</p></div>
}

function FeaturedProduct({ product, locale, lead }: { product: ProductSummary; locale: 'vi' | 'en'; lead: boolean }) {
  return <article className={`featured-product${lead ? ' featured-product-lead' : ''}`}><Link to={`/products/${product.slug}`} className="featured-product-link" aria-label={product.name}><span className="featured-product-media">{product.primaryMedia?.kind === 'IMAGE' ? <img src={product.primaryMedia.url} alt={product.primaryMedia.alt_text ?? product.name} loading={lead ? 'eager' : 'lazy'} sizes="(max-width: 720px) 100vw, 42vw" decoding="async" /> : <span aria-hidden="true">◇</span>}</span><span className="featured-product-copy"><span className="product-sku">{product.sku}</span><strong>{product.name}</strong><span className="product-price">{formatVnd(product.price.amount, locale)}</span></span></Link></article>
}

function PauseIcon() {
  return <svg aria-hidden="true" viewBox="0 0 24 24" className="carousel-icon"><path d="M8 5v14M16 5v14" />
  </svg>
}

function PlayIcon() {
  return <svg aria-hidden="true" viewBox="0 0 24 24" className="carousel-icon"><path d="m9 5 10 7-10 7Z" />
  </svg>
}

function EditorialBanner({ tone, eyebrow, title, copy, cta, href }: { tone: 'light' | 'dark'; eyebrow: string; title: string; copy: string; cta: string; href: string }) {
  return <section className={`editorial-banner editorial-banner-${tone}`}><div><p className="eyebrow">{eyebrow}</p><h2>{title}</h2><p>{copy}</p><Link className="button button-secondary" to={href}>{cta} <span aria-hidden="true">→</span></Link></div><div className="editorial-banner-art" aria-hidden="true"><span>◇</span></div></section>
}
