export default function GlobeButton({ label, lang, onSwitch }) {
  return (
    <button type="button" className="link icon-button" lang={lang} aria-label={label} title={label} onClick={onSwitch}>
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="12" cy="12" r="9" />
        <path d="M3 12h18M12 3c5 5 5 13 0 18M12 3c-5 5-5 13 0 18" />
      </svg>
    </button>
  )
}
