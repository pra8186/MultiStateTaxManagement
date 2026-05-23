interface FlyingButterflyProps {
  className?: string;
}

/** Animated flying butterfly (inline SVG + CSS). */
export function FlyingButterfly({ className = 'h-24 w-32' }: FlyingButterflyProps) {
  return (
    <svg
      viewBox="0 0 200 120"
      className={`butterfly-flyer ${className}`}
      role="img"
      aria-label="Loading"
    >
      <g className="butterfly-flight">
        <path
          className="butterfly-trail"
          d="M20 70 Q60 40 100 55 T180 48"
          fill="none"
          stroke="#d0271d"
          strokeWidth="1.5"
          strokeDasharray="4 6"
          opacity="0.35"
        />
        <g className="butterfly-body" transform="translate(88, 52)">
          <ellipse cx="12" cy="14" rx="4" ry="12" fill="#00205b" />
          <circle cx="12" cy="4" r="4" fill="#00205b" />
          <path
            className="butterfly-wing butterfly-wing-left"
            d="M12 10 C-8 0 -28 8 -22 28 C-10 32 4 24 12 18 Z"
            fill="#d0271d"
            opacity="0.85"
          />
          <path
            className="butterfly-wing butterfly-wing-right"
            d="M12 10 C32 0 52 8 46 28 C34 32 20 24 12 18 Z"
            fill="#2563eb"
            opacity="0.8"
          />
          <path
            className="butterfly-wing-inner butterfly-wing-left"
            d="M12 12 C2 6 -8 12 -6 22 C0 24 8 20 12 16 Z"
            fill="#f59e0b"
            opacity="0.7"
          />
          <path
            className="butterfly-wing-inner butterfly-wing-right"
            d="M12 12 C22 6 32 12 30 22 C24 24 16 20 12 16 Z"
            fill="#f59e0b"
            opacity="0.7"
          />
          <path d="M10 2 L14 0 L16 4 Z" fill="#00205b" />
        </g>
      </g>
      <circle className="butterfly-sparkle butterfly-sparkle-1" cx="40" cy="42" r="2" fill="#d0271d" opacity="0.5" />
      <circle className="butterfly-sparkle butterfly-sparkle-2" cx="150" cy="38" r="1.5" fill="#2563eb" opacity="0.5" />
    </svg>
  );
}
