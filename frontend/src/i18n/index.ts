import { createInstance } from 'i18next'
import { initReactI18next } from 'react-i18next'
import { resources } from './resources'

export function createAppI18n(language: 'vi' | 'en' = 'vi') {
  const instance = createInstance()

  // Resources ship with the app, so initialization requires no network request.
  void instance.use(initReactI18next).init({
    resources,
    lng: language,
    fallbackLng: 'vi',
    supportedLngs: ['vi', 'en'],
    initAsync: false,
    interpolation: { escapeValue: false },
  })

  return instance
}

export const appI18n = createAppI18n()
