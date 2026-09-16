export const jewelryTypes = ['BANGLE', 'BEAD_BRACELET', 'RING', 'NECKLACE', 'OTHER'] as const
export type JewelryType = typeof jewelryTypes[number]
export const transparencies = ['TRANSPARENT', 'TRANSLUCENT', 'OPAQUE'] as const

export interface Gemology {
  species?: string | null
  variety?: string | null
  primaryColor?: string | null
  colorDistribution?: string | null
  transparency?: typeof transparencies[number] | null
  shape?: string | null
  cut?: string | null
  origin?: string | null
  treatment?: string | null
  jadeTreatmentClassification?: 'A' | 'B' | 'C' | 'B+C' | null
  stoneWeightCt?: number | null
  lengthMm?: number | null
  widthMm?: number | null
  depthMm?: number | null
}

export interface Jewelry {
  jewelryType: JewelryType
  innerDiameterMm?: number | null
  outerDiameterMm?: number | null
  widthMm?: number | null
  thicknessMm?: number | null
  circumferenceMm?: number | null
  beadDiameterMm?: number | null
  beadCount?: number | null
  jewelryWeightG?: number | null
  adjustable?: boolean | null
  material?: string | null
  metalDetails?: string | null
  ringSize?: string | null
  necklaceLengthMm?: number | null
}

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}
function validFields(value: Record<string, unknown>, texts: string[], numbers: string[]): boolean {
  return texts.every(key => value[key] == null || (typeof value[key] === 'string' && value[key].length <= 240))
    && numbers.every(key => value[key] == null || (typeof value[key] === 'number' && Number.isFinite(value[key])
      && value[key] > 0 && value[key] < 1_000_000_000))
}
export function isGemology(value: unknown): value is Gemology | null | undefined {
  if (value == null) return true
  return record(value) && validFields(value,
    ['species', 'variety', 'primaryColor', 'colorDistribution', 'transparency', 'shape', 'cut', 'origin', 'treatment', 'jadeTreatmentClassification'],
    ['stoneWeightCt', 'lengthMm', 'widthMm', 'depthMm'])
    && (value.transparency == null || transparencies.some(item => item === value.transparency))
    && (value.jadeTreatmentClassification == null || (value.species === 'jadeite'
      && ['A', 'B', 'C', 'B+C'].some(item => item === value.jadeTreatmentClassification)))
}
export function isJewelry(value: unknown): value is Jewelry | null | undefined {
  if (value == null) return true
  return record(value) && jewelryTypes.some(type => type === value.jewelryType)
    && validFields(value, ['material', 'metalDetails', 'ringSize'],
      ['innerDiameterMm', 'outerDiameterMm', 'widthMm', 'thicknessMm', 'circumferenceMm', 'beadDiameterMm', 'jewelryWeightG', 'necklaceLengthMm'])
    && (value.beadCount == null || (typeof value.beadCount === 'number' && Number.isSafeInteger(value.beadCount) && value.beadCount > 0))
    && (value.adjustable == null || typeof value.adjustable === 'boolean')
}
