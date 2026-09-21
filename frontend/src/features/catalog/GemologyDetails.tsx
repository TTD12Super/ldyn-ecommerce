import { useTranslation } from 'react-i18next'
import { jewelryTypes, transparencies, type Gemology, type Jewelry, type JewelryType } from './gemology'

const stoneFields: (keyof Gemology)[] = [
  'species', 'variety', 'primaryColor', 'colorDistribution', 'transparency', 'shape', 'cut',
  'origin', 'treatment', 'jadeTreatmentClassification', 'stoneWeightCt', 'lengthMm', 'widthMm', 'depthMm',
]
const typeFields: Record<JewelryType, (keyof Jewelry)[]> = {
  BANGLE: ['innerDiameterMm', 'outerDiameterMm', 'widthMm', 'thicknessMm'],
  BEAD_BRACELET: ['circumferenceMm', 'beadDiameterMm', 'beadCount'],
  RING: ['ringSize', 'widthMm', 'thicknessMm'],
  NECKLACE: ['necklaceLengthMm'],
  OTHER: [],
}
const stoneGroups: [string, (keyof Gemology)[]][] = [
  ['gem_groupIdentity', ['species', 'variety', 'primaryColor', 'colorDistribution']],
  ['gem_groupQuality', ['transparency', 'treatment', 'jadeTreatmentClassification', 'origin']],
  ['gem_groupDimensions', ['shape', 'cut', 'stoneWeightCt', 'lengthMm', 'widthMm', 'depthMm']],
]

export function GemologyDetails({ gemology, jewelry }: {
  gemology: Gemology | null | undefined; jewelry: Jewelry | null | undefined
}) {
  const { t, i18n } = useTranslation()
  const number = new Intl.NumberFormat(i18n.resolvedLanguage === 'en' ? 'en-US' : 'vi-VN', { maximumFractionDigits: 3 })
  const stoneRows = stoneFields.filter(key => gemology?.[key] != null)
  const jewelryRows: (keyof Jewelry)[] = jewelry
    ? ['jewelryType', ...typeFields[jewelry.jewelryType], 'jewelryWeightG', 'adjustable', 'material', 'metalDetails'] : []

  function display(key: string, value: string | number | boolean) {
    if (typeof value === 'boolean') return t(value ? 'gem_yes' : 'gem_no')
    if (typeof value === 'number') {
      const unit = key.endsWith('Mm') ? ' mm' : key.endsWith('Ct') ? ' ct' : key.endsWith('G') ? ' g' : ''
      return number.format(value) + unit
    }
    const controlled = key === 'jewelryType' ? jewelryTypes.find(type => type === value)
      : key === 'transparency' ? transparencies.find(type => type === value) : undefined
    return controlled ? t(`gem_${controlled}`) : value
  }
  if (stoneRows.length === 0 && !jewelry) return null
  return <div className="gemology-details">
    <p className="gemology-source">{t('gem_gemologySource')}</p>
    {gemology && stoneRows.length > 0 && <section aria-labelledby="gemology-title">
      <h2 id="gemology-title">{t('gem_gemologyTitle')}</h2>
      {stoneGroups.map(([group, fields]) => {
        const rows = fields.filter(key => stoneRows.includes(key))
        return rows.length > 0 && <div className="gemology-group" key={group}><h3>{t(group as never)}</h3><dl className="product-facts">{rows.map(key =>
          <div key={key}><dt>{t(`gem_${key}`)}</dt><dd>{display(key, gemology[key]!)}</dd></div>)}</dl></div>
      })}
    </section>}
    {jewelry && <section aria-labelledby="jewelry-title">
      <h2 id="jewelry-title">{t('gem_jewelryTitle')}</h2>
      <dl className="product-facts">{jewelryRows.filter(key => jewelry[key] != null).map(key =>
        <div key={key}><dt>{t(`gem_${key}`)}</dt><dd>{display(key, jewelry[key]!)}</dd></div>)}</dl>
    </section>}
  </div>
}
