import { useTranslation } from 'react-i18next'

export function LanguageSelector() {
  const { t, i18n } = useTranslation()

  return (
    <label className="language-selector">
      <span className="visually-hidden">{t('languageLabel')}</span>
      <select
        value={i18n.resolvedLanguage ?? 'vi'}
        onChange={(event) => {
          const language = event.target.value
          if (language === 'vi' || language === 'en') {
            void i18n.changeLanguage(language)
          }
        }}
      >
        <option value="vi" lang="vi">VI</option>
        <option value="en" lang="en">EN</option>
      </select>
    </label>
  )
}
