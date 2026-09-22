import { useTranslation } from 'react-i18next'
import { type Gemology, type Jewelry, type JewelryType } from './gemology'

const stoneFields: (keyof Gemology)[] = [
  'species', 'variety', 'primaryColor', 'colorDistribution', 'transparency', 'treatment',
  'jadeTreatmentClassification', 'origin', 'shape', 'cut', 'stoneWeightCt', 'lengthMm', 'widthMm', 'depthMm',
]
const typeFields: Record<JewelryType, (keyof Jewelry)[]> = {
  BANGLE: ['innerDiameterMm', 'outerDiameterMm', 'widthMm', 'thicknessMm'],
  BEAD_BRACELET: ['circumferenceMm', 'beadDiameterMm', 'beadCount'],
  RING: ['ringSize', 'widthMm', 'thicknessMm'],
  NECKLACE: ['necklaceLengthMm'],
  OTHER: [],
}
const commonJewelryFields: (keyof Jewelry)[] = ['jewelryWeightG', 'adjustable', 'material', 'metalDetails']
const labels: Record<string, Record<string, string>> = {
  vi: { jadeite: 'Jadeite', nephrite: 'Nephrite', ruby: 'Ruby', sapphire: 'Sapphire', green: 'Xanh', red: 'Đỏ', blue: 'Xanh dương', purple: 'Tím', lavender: 'Tím lavender', untreated: 'Không xử lý', treated: 'Đã xử lý', round: 'Tròn', oval: 'Oval', bangle: 'Vòng kiềng', a: 'Loại A', b: 'Loại B', c: 'Loại C', 'b+c': 'Loại B+C' },
  en: { jadeite: 'Jadeite', nephrite: 'Nephrite', ruby: 'Ruby', sapphire: 'Sapphire', green: 'Green', red: 'Red', blue: 'Blue', purple: 'Purple', lavender: 'Lavender', untreated: 'Untreated', treated: 'Treated', round: 'Round', oval: 'Oval', bangle: 'Bangle', a: 'Grade A', b: 'Grade B', c: 'Grade C', 'b+c': 'Grade B+C' },
}

function humanize(value: string) {
  return value.replace(/[_-]+/g, ' ').replace(/\b\w/g, character => character.toUpperCase())
}

export function GemologyDetails({ gemology, jewelry }: { gemology: Gemology | null | undefined; jewelry: Jewelry | null | undefined }) {
  const { t, i18n } = useTranslation()
  const translate = (key: string) => t(key as never)
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const number = new Intl.NumberFormat(locale === 'en' ? 'en-US' : 'vi-VN', { maximumFractionDigits: 3 })
  const stoneRows = stoneFields.filter(key => gemology?.[key] != null)
  const jewelryFields = jewelry ? ['jewelryType', ...typeFields[jewelry.jewelryType], ...commonJewelryFields] as (keyof Jewelry)[] : []
  const jewelryRows = jewelryFields.filter(key => jewelry?.[key] != null)

  function display(key: string, value: string | number | boolean) {
    if (typeof value === 'boolean') return t(value ? 'gem_yes' : 'gem_no')
    if (typeof value === 'number') {
      const unit = key.endsWith('Mm') ? ' mm' : key.endsWith('Ct') ? ' ct' : key.endsWith('G') ? ' g' : ''
      return number.format(value) + unit
    }
    if (key === 'jewelryType' || key === 'transparency') return translate(`gem_${value}`)
    if (key === 'jadeTreatmentClassification') return value
    return labels[locale]?.[value.toLowerCase()] ?? humanize(value)
  }

  if (stoneRows.length === 0 && jewelryRows.length === 0) return null
  const renderRows = (rows: (keyof Gemology | keyof Jewelry)[], source: Gemology | Jewelry) => <dl className="gemology-spec-list">
    {rows.map(key => <div className="gemology-spec-row" key={key}>
      <dt>{translate(`gem_${key}`)}</dt>
      <dd>{display(String(key), (source as Record<string, unknown>)[String(key)] as string | number | boolean)}</dd>
    </div>)}
  </dl>

  return <div className="gemology-details">
    <p className="gemology-source">{t('gem_gemologySource')}</p>
    {gemology && stoneRows.length > 0 && <section aria-labelledby="gemology-title"><h2 id="gemology-title">{translate('gem_gemologyTitle')}</h2>{renderRows(stoneRows, gemology)}</section>}
    {jewelry && jewelryRows.length > 0 && <section aria-labelledby="jewelry-title"><h2 id="jewelry-title">{translate('gem_jewelryTitle')}</h2>{renderRows(jewelryRows, jewelry)}</section>}
  </div>
}
