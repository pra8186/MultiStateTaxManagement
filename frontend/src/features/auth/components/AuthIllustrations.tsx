/** Decorative SVG artwork for auth pages (no external assets). */

export function IllustrationDashboard() {
  return (
    <svg viewBox="0 0 320 200" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="320" height="200" rx="12" fill="#0d2847" />
      <rect x="16" y="16" width="288" height="28" rx="6" fill="#1a3a5c" />
      <rect x="24" y="24" width="80" height="12" rx="3" fill="#d0271d" opacity="0.9" />
      <rect x="16" y="56" width="88" height="56" rx="8" fill="#ffffff" opacity="0.95" />
      <rect x="24" y="78" width="64" height="10" rx="2" fill="#00205b" />
      <rect x="112" y="56" width="88" height="56" rx="8" fill="#ffffff" opacity="0.95" />
      <rect x="208" y="56" width="88" height="56" rx="8" fill="#ffffff" opacity="0.95" />
      <polyline
        points="32,168 72,140 112,152 152,118 192,130 232,108 272,120"
        fill="none"
        stroke="#d0271d"
        strokeWidth="3"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function IllustrationMultiState() {
  return (
    <svg viewBox="0 0 280 180" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="280" height="180" rx="12" fill="#0d2847" />
      <ellipse cx="140" cy="95" rx="100" ry="70" fill="#1a3a5c" />
      <circle cx="90" cy="80" r="14" fill="#d0271d" />
      <circle cx="140" cy="65" r="14" fill="#2563eb" />
      <circle cx="190" cy="90" r="14" fill="#10b981" />
      <text x="140" y="155" textAnchor="middle" fill="#b8c9de" fontSize="11" fontFamily="system-ui">
        CA · NY · TX · FL
      </text>
    </svg>
  );
}

export function IllustrationRegistrationSteps() {
  return (
    <svg viewBox="0 0 300 200" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="300" height="200" rx="12" fill="#0d2847" />
      {[0, 1, 2].map((i) => (
        <g key={i} transform={`translate(${24 + i * 92}, 40)`}>
          <rect width="76" height="120" rx="8" fill="#ffffff" opacity={0.95 - i * 0.08} />
          <circle cx="38" cy="28" r="16" fill={i === 0 ? '#d0271d' : '#1a3a5c'} />
          <text x="38" y="33" textAnchor="middle" fill="#fff" fontSize="14" fontWeight="bold">
            {i + 1}
          </text>
          <rect x="14" y="56" width="48" height="6" rx="2" fill="#94a3b8" />
          <rect x="14" y="70" width="40" height="5" rx="2" fill="#cbd5e1" />
          <rect x="14" y="88" width="48" height="20" rx="4" fill="#eef1f6" />
        </g>
      ))}
      <path d="M88 100 H108" stroke="#d0271d" strokeWidth="2" strokeDasharray="4 3" />
      <path d="M180 100 H200" stroke="#d0271d" strokeWidth="2" strokeDasharray="4 3" />
    </svg>
  );
}

export function IllustrationSecureProfile() {
  return (
    <svg viewBox="0 0 260 200" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="260" height="200" rx="12" fill="#0d2847" />
      <rect x="30" y="30" width="200" height="140" rx="10" fill="#ffffff" opacity="0.95" />
      <circle cx="130" cy="72" r="28" fill="#eef1f6" />
      <circle cx="130" cy="68" r="14" fill="#00205b" />
      <path d="M110 95 Q130 110 150 95" fill="#00205b" />
      <rect x="60" y="108" width="140" height="8" rx="2" fill="#94a3b8" />
      <rect x="80" y="124" width="100" height="6" rx="2" fill="#cbd5e1" />
      <path
        d="M200 50 L200 90 Q200 110 180 110 L160 110"
        fill="none"
        stroke="#10b981"
        strokeWidth="3"
      />
      <circle cx="200" cy="44" r="18" fill="#10b981" opacity="0.2" />
      <path d="M193 44 L198 49 L208 38" fill="none" stroke="#10b981" strokeWidth="2.5" />
    </svg>
  );
}

export function IllustrationPasswordReset() {
  return (
    <svg viewBox="0 0 300 200" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="300" height="200" rx="12" fill="#0d2847" />
      <rect x="55" y="35" width="190" height="130" rx="10" fill="#ffffff" />
      <rect x="75" y="55" width="90" height="10" rx="2" fill="#00205b" />
      <rect x="75" y="72" width="130" height="6" rx="2" fill="#94a3b8" />
      <rect x="75" y="92" width="110" height="36" rx="6" fill="#eef1f6" />
      <rect x="95" y="104" width="70" height="12" rx="4" fill="#d0271d" />
      <circle cx="220" cy="70" r="32" fill="#1a3a5c" />
      <rect x="208" y="58" width="24" height="28" rx="6" fill="#d0271d" />
      <circle cx="220" cy="68" r="6" fill="#ffffff" />
      <path
        d="M214 82 Q220 92 226 82"
        fill="none"
        stroke="#ffffff"
        strokeWidth="2"
        strokeLinecap="round"
      />
      <path
        d="M200 110 L240 110 M220 110 L220 130"
        fill="none"
        stroke="#10b981"
        strokeWidth="3"
        strokeLinecap="round"
      />
      <circle cx="200" cy="110" r="5" fill="#10b981" />
      <circle cx="240" cy="110" r="5" fill="#10b981" />
      <circle cx="220" cy="130" r="5" fill="#10b981" />
    </svg>
  );
}

export function IllustrationSecureLock() {
  return (
    <svg viewBox="0 0 240 180" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="240" height="180" rx="12" fill="#0d2847" />
      <circle cx="120" cy="88" r="52" fill="#1a3a5c" />
      <circle cx="120" cy="88" r="40" fill="#2563eb" opacity="0.25" />
      <rect x="98" y="72" width="44" height="36" rx="8" fill="#d0271d" />
      <path
        d="M108 82 V92 Q120 102 132 92 V82"
        fill="none"
        stroke="#ffffff"
        strokeWidth="3"
        strokeLinecap="round"
      />
      <circle cx="120" cy="86" r="4" fill="#ffffff" />
      <path
        d="M70 88 H90 M150 88 H170"
        fill="none"
        stroke="#b8c9de"
        strokeWidth="2"
        strokeLinecap="round"
        opacity="0.6"
      />
    </svg>
  );
}

export function IllustrationEmailVerify() {
  return (
    <svg viewBox="0 0 280 160" className="h-full w-full" aria-hidden="true" focusable="false">
      <rect width="280" height="160" rx="12" fill="#0d2847" />
      <rect x="50" y="24" width="180" height="112" rx="8" fill="#ffffff" />
      <rect x="70" y="44" width="80" height="8" rx="2" fill="#00205b" />
      <rect x="70" y="60" width="120" height="5" rx="2" fill="#94a3b8" />
      <rect x="70" y="78" width="100" height="32" rx="6" fill="#d0271d" opacity="0.15" />
      <rect x="90" y="88" width="60" height="12" rx="4" fill="#d0271d" />
      <circle cx="210" cy="48" r="22" fill="#2563eb" opacity="0.2" />
      <path
        d="M200 48 L220 48 L220 68 L200 68 Z M212 48 L220 40"
        fill="none"
        stroke="#2563eb"
        strokeWidth="2"
      />
    </svg>
  );
}
