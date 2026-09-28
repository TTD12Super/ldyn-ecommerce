import { useEffect, useRef, useState, type CSSProperties, type HTMLAttributes, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { loadProducts, type ProductSummary } from '../features/catalog/api'
import { formatMoney, useDisplayCurrency } from '../features/catalog/currency'
import { getProductFallbackImage, getProductTypeFallbackImage } from '../features/catalog/productImage'
import { usePageTitle } from '../hooks/usePageTitle'

export const HERO_AUTOPLAY_MS = 6500
const HERO_TRANSITION_MS = 800
const heroSlides = [
  { key: 'homeHeroSlideOne', image: '/images/jade-bangle-natural-02.jpg' },
  { key: 'homeHeroSlideTwo', image: '/images/jade-bangle-lavender-04.jpg' },
  { key: 'homeHeroSlideThree', image: '/images/jade-bead-bracelet-editorial-21.png' },
  { key: 'homeHeroSlideFour', image: '/images/jade-ring-celadon-12.jpg' },
  { key: 'homeHeroSlideFive', image: '/images/jade-necklace-editorial-22.png' },
  { key: 'homeHeroSlideSix', image: '/images/jade-pendants-editorial-23.png' },
] as const
const jewelryTypes = ['BANGLE', 'BEAD_BRACELET', 'RING', 'NECKLACE', 'OTHER'] as const
const jewelryTypeImages: Record<(typeof jewelryTypes)[number], string> = {
  BANGLE: '/images/jade-bangle-natural-02.jpg',
  BEAD_BRACELET: '/images/jade-bead-bracelet-editorial-21.png',
  RING: '/images/jade-ring-celadon-12.jpg',
  NECKLACE: '/images/jade-necklace-editorial-22.png',
  OTHER: '/images/jade-pendants-editorial-23.png',
}
const sampleImages = [
  '/images/jade-bangle-natural-02.jpg',
  '/images/jade-bangle-lavender-04.jpg',
  '/images/jade-bangle-luminous-09.jpg',
  '/images/jade-ring-celadon-12.jpg',
  '/images/jade-necklace-07.jpg',
  '/images/jade-pendants-08.jpg',
] as const
const getSampleImage = (index: number) => sampleImages[index % sampleImages.length] ?? sampleImages[0]

export function HomePage() {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const currency = useDisplayCurrency()
  const [heroIndex, setHeroIndex] = useState(0)
  const [isPlaying, setIsPlaying] = useState(true)
  const [progressCycle, setProgressCycle] = useState(0)
  const products = useQuery({
    queryKey: ['home-products', locale],
    queryFn: ({ signal }) => loadProducts(locale, new URLSearchParams('size=8&sort=createdAt,desc'), signal),
    retry: false,
  })
  usePageTitle(t('homeDocumentTitle'))

  useEffect(() => {
    if (typeof window.matchMedia !== 'function') return
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)')
    const syncMotionPreference = () => {
      if (motion.matches) setIsPlaying(false)
    }
    syncMotionPreference()
    motion.addEventListener('change', syncMotionPreference)
    return () => motion.removeEventListener('change', syncMotionPreference)
  }, [])

  useEffect(() => {
    if (!isPlaying) return
    const timer = window.setTimeout(() => setHeroIndex((index) => (index + 1) % heroSlides.length), HERO_AUTOPLAY_MS)
    return () => window.clearTimeout(timer)
  }, [isPlaying, heroIndex])

  const featured = products.data?.items ?? []
  const heroSlide = heroSlides[heroIndex] ?? heroSlides[0]

  function moveHero(direction: number) {
    setHeroIndex((index) => (index + direction + heroSlides.length) % heroSlides.length)
    setProgressCycle((cycle) => cycle + 1)
  }

  function selectHero(index: number) {
    setHeroIndex(index)
    setProgressCycle((cycle) => cycle + 1)
  }

  function toggleHeroPlayback() {
    setIsPlaying((playing) => {
      if (!playing) setProgressCycle((cycle) => cycle + 1)
      return !playing
    })
  }

  return (
    <div className="home-page" aria-labelledby="home-title">
      <section className="home-hero-carousel" aria-roledescription="carousel" aria-label={t('homeHeroLabel')}>
        <div key={heroSlide.key} className={`home-hero-slide home-hero-slide-${heroIndex + 1}`} style={{ '--hero-transition-duration': `${HERO_TRANSITION_MS}ms` } as CSSProperties} aria-live="polite">
          <div className="home-hero-copy">
            <p className="eyebrow"><span aria-hidden="true">✦</span> {t('siteDescription')}</p>
            <h1 id="home-title">{t(`${heroSlide.key}Title`)}</h1>
            <p className="intro-note">{t(`${heroSlide.key}Copy`)}</p>
            <div className="home-actions"><Link className="button button-primary" to="/products">{t('catalogExplore')} <span aria-hidden="true">→</span></Link><a className="text-link" href="#home-story">{t('homeExploreInfo')} <span aria-hidden="true">↗</span></a></div>
          </div>
          <div className="home-hero-art"><div className="hero-product-frame"><img className="hero-product-image" src={heroSlide.image} alt={t(`${heroSlide.key}ArtLabel`)} fetchPriority="high" loading="eager" sizes="(max-width: 720px) 100vw, 56vw" decoding="async" /></div><div className="hero-art-caption"><span>LDYN</span><span>{t('homeArtCaption')}</span></div></div>
        </div>
        <div className="carousel-controls"><button className="carousel-arrow" type="button" onClick={() => moveHero(-1)} aria-label={t('homePreviousSlide')}>←</button><div className="carousel-dots">{heroSlides.map((slide, index) => <button key={slide.key} className={index === heroIndex ? 'is-active' : ''} type="button" onClick={() => selectHero(index)} aria-label={t('homeSlideLabel', { count: index + 1 })} aria-current={index === heroIndex ? 'true' : undefined} />)}</div><span key={`${heroIndex}-${progressCycle}`} className={`carousel-progress${isPlaying ? ' is-playing' : ''}`} style={{ '--hero-autoplay-duration': `${HERO_AUTOPLAY_MS}ms` } as CSSProperties} aria-hidden="true" /><button className="carousel-toggle" type="button" onClick={toggleHeroPlayback} aria-label={t(isPlaying ? 'homePauseCarousel' : 'homePlayCarousel')} aria-pressed={!isPlaying}>{isPlaying ? <PauseIcon /> : <PlayIcon />}</button><button className="carousel-arrow" type="button" onClick={() => moveHero(1)} aria-label={t('homeNextSlide')}>→</button></div>
        <a className="home-scroll-cue" href="#home-featured-title"><span aria-hidden="true">↓</span>{t('homeScrollCue')}</a>
      </section>

      <Reveal className="home-section home-featured-section" aria-labelledby="home-featured-title">
        <div className="section-heading-row"><SectionIntro id="home-featured-title" eyebrow={t('homeFeaturedEyebrow')} title={t('homeFeaturedTitle')} copy={t('homeFeaturedCopy')} /><Link className="text-link" to="/products">{t('homeViewAll')} <span aria-hidden="true">→</span></Link></div>
        {products.isPending ? <p role="status" className="home-data-note">{t('homeProductsLoading')}</p> : products.isError ? <p role="status" className="home-data-note">{t('homeProductsUnavailable')}</p> : featured.length === 0 ? <p role="status" className="home-data-note">{t('catalogEmptyDescription')}</p> : <div className="featured-grid reveal-stagger">{featured.slice(0, 4).map((product, index) => <FeaturedProduct key={product.id} product={product} locale={locale} currency={currency} lead={index === 0} fallbackImage={getSampleImage(index)} />)}</div>}
      </Reveal>

      <Reveal className="home-section home-about-section" aria-labelledby="home-about-title">
        <div className="home-about-art"><img className="parallax-image" src="/images/jade-bangle-editorial-green-19.png" alt={t('homeAboutArtLabel')} loading="lazy" sizes="(max-width: 720px) 100vw, 48vw" decoding="async" /></div>
        <div className="home-about-copy"><p className="eyebrow">{t('homeAboutEyebrow')}</p><h2 id="home-about-title">{t('homeAboutTitle')}</h2><p>{t('homeAboutCopy')}</p></div>
      </Reveal>

      <Reveal className="home-section home-mission-section" aria-labelledby="home-mission-title">
        <div><p className="eyebrow">{t('homeMissionEyebrow')}</p><h2 id="home-mission-title">{t('homeMissionTitle')}</h2><p>{t('homeMissionCopy')}</p><Link className="text-link" to="/products">{t('homeMissionCta')} <span aria-hidden="true">→</span></Link></div>
      </Reveal>

      <Reveal className="home-section home-story-section" id="home-story" aria-labelledby="home-story-title"><div className="story-art story-art-jade"><img className="parallax-image" src={getSampleImage(1)} alt={t('homeStoryArtLabel')} loading="lazy" sizes="(max-width: 720px) 100vw, 52vw" decoding="async" /></div><div className="story-copy"><p className="eyebrow">{t('homeStoryEyebrow')}</p><h2 id="home-story-title">{t('homeStoryTitle')}</h2><p>{t('homeStoryCopy')}</p><Link className="text-link" to="/products?gemstoneType=JADEITE">{t('homeDiscover')} <span aria-hidden="true">→</span></Link></div></Reveal>

      <Reveal className="home-section home-category-section" aria-labelledby="home-categories-title">
        <SectionIntro id="home-categories-title" eyebrow={t('homeCategoryEyebrow')} title={t('homeCategoriesTitle')} copy={t('homeCategoriesCopy')} />
        <div className="category-scroller reveal-stagger" tabIndex={0}>{jewelryTypes.map((type, index) => <Link key={type} aria-label={t(`gem_${type}`)} className={`category-tile category-tile-${type.toLowerCase()}`} to={`/products?jewelryType=${type}`}><span className="category-art"><img src={jewelryTypeImages[type] ?? getSampleImage(index)} alt="" loading="lazy" sizes="(max-width: 720px) 72vw, 22vw" decoding="async" /></span><span className="category-label">{t(`gem_${type}`)}</span><span className="category-subtitle">{t('homeCategoryExplore')}</span><span className="category-arrow" aria-hidden="true">↗</span></Link>)}</div>
      </Reveal>

      <Reveal className="home-section home-selection-section" aria-labelledby="home-selection-title">
        <SectionIntro id="home-selection-title" eyebrow={t('homeSelectionEyebrow')} title={t('homeSelectionTitle')} copy={t('homeSelectionCopy')} />
        <div className="selection-grid reveal-stagger">{(['material', 'form', 'finish', 'information'] as const).map((key) => <article key={key}><h3>{t(`homeSelection_${key}`)}</h3><p>{t(`homeSelection_${key}Copy`)}</p></article>)}</div>
      </Reveal>

      <Reveal className="home-section home-values-section" aria-labelledby="home-values-title"><SectionIntro id="home-values-title" eyebrow={t('homeValuesEyebrow')} title={t('homeValuesTitle')} copy={t('homeValuesCopy')} /><div className="values-grid reveal-stagger">{(['detail', 'price', 'availability', 'compare'] as const).map((key) => <article key={key}><h3>{t(`homeValue_${key}`)}</h3><p>{t(`homeValue_${key}Copy`)}</p></article>)}</div></Reveal>

      <Reveal className="home-section home-policy-section" aria-labelledby="home-policy-title">
        <div className="policy-heading"><p className="eyebrow">{t('homePolicyEyebrow')}</p><h2 id="home-policy-title">{t('homePolicyTitle')}</h2><p>{t('homePolicyCopy')}</p></div>
        <div className="policy-list reveal-stagger">{(['payment', 'delivery', 'information', 'support'] as const).map((key) => <article key={key}><h3>{t(`homePolicy_${key}`)}</h3><p>{t(`homePolicy_${key}Copy`)}</p></article>)}</div>
      </Reveal>

      <Reveal className="home-section home-collection-story" aria-labelledby="home-collection-story-title"><div className="collection-story-copy"><p className="eyebrow">{t('homeCollectionStoryEyebrow')}</p><h2 id="home-collection-story-title">{t('homeCollectionStoryTitle')}</h2><p>{t('homeCollectionStoryCopy')}</p><Link className="button button-secondary" to="/products?jewelryType=RING">{t('homeExploreCollection')} <span aria-hidden="true">→</span></Link></div><div className="collection-story-art"><img className="parallax-image" src={getProductTypeFallbackImage('RING', getSampleImage(2))} alt={t('homeCollectionStoryArtLabel')} loading="lazy" sizes="(max-width: 720px) 100vw, 58vw" decoding="async" /></div></Reveal>

      <Reveal className="home-commitment-section" aria-labelledby="home-commitment-title"><div><p className="eyebrow">{t('homeCommitmentEyebrow')}</p><h2 id="home-commitment-title">{t('homeCommitmentTitle')}</h2><p>{t('homeCommitmentCopy')}</p><Link className="button button-primary" to="/products">{t('homeCommitmentCta')} <span aria-hidden="true">→</span></Link></div><div className="commitment-art"><img src="/images/jade-bangle-editorial-lavender-20.png" alt={t('homeCommitmentArtLabel')} loading="lazy" sizes="(max-width: 720px) 100vw, 46vw" decoding="async" /></div></Reveal>

      <Reveal className="home-final-cta" aria-labelledby="home-final-title"><div><p className="eyebrow">LDYN</p><h2 id="home-final-title">{t('homeFinalTitle')}</h2><p>{t('homeFinalCopy')}</p><Link className="button button-primary" to="/products">{t('homeFinalCta')} <span aria-hidden="true">→</span></Link></div><div className="final-cta-art"><img src={getSampleImage(0)} alt="" loading="lazy" sizes="(max-width: 720px) 100vw, 48vw" decoding="async" /></div></Reveal>
    </div>
  )
}

function SectionIntro({ id, eyebrow, title, copy }: { id?: string; eyebrow: string; title: string; copy: string }) {
  return <div className="section-heading"><p className="eyebrow">{eyebrow}</p><h2 id={id}>{title}</h2><p>{copy}</p></div>
}

function Reveal({ children, className = '', ...props }: HTMLAttributes<HTMLElement> & { children: ReactNode }) {
  const ref = useRef<HTMLElement>(null)
  const [visible, setVisible] = useState(false)
  useEffect(() => {
    const element = ref.current
    if (!element || typeof IntersectionObserver === 'undefined') { setVisible(true); return }
    const observer = new IntersectionObserver(([entry]) => {
      if (entry?.isIntersecting) { setVisible(true); observer.disconnect() }
    }, { threshold: 0.12, rootMargin: '0px 0px -6% 0px' })
    observer.observe(element)
    return () => observer.disconnect()
  }, [])
  return <section ref={ref} className={`reveal${visible ? ' is-visible' : ''}${className ? ` ${className}` : ''}`} {...props}>{children}</section>
}

function FeaturedProduct({ product, locale, currency, lead, fallbackImage }: { product: ProductSummary; locale: 'vi' | 'en'; currency: 'VND' | 'USD'; lead: boolean; fallbackImage: string }) {
  const image = product.primaryMedia?.kind === 'IMAGE' ? product.primaryMedia.url : getProductFallbackImage(product, fallbackImage)
  return <article className={`featured-product${lead ? ' featured-product-lead' : ''}`}><Link to={`/products/${product.slug}`} className="featured-product-link" aria-label={product.name}><span className="featured-product-media"><img src={image} alt={product.primaryMedia?.alt_text ?? product.name} loading={lead ? 'eager' : 'lazy'} sizes="(max-width: 720px) 100vw, 42vw" decoding="async" /></span><span className="featured-product-copy"><span className="product-sku">{product.sku}</span><strong>{product.name}</strong><span className="product-price">{formatMoney(product.price.amount, locale, currency)}</span></span></Link></article>
}

function PauseIcon() {
  return <svg aria-hidden="true" viewBox="0 0 24 24" className="carousel-icon"><path d="M8 5v14M16 5v14" /></svg>
}

function PlayIcon() {
  return <svg aria-hidden="true" viewBox="0 0 24 24" className="carousel-icon"><path d="m9 5 10 7-10 7Z" /></svg>
}
