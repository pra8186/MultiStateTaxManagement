import type { Config } from 'tailwindcss';

const config: Config = {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        /* Light corporate workspace (ADP-inspired, not a replica) */
        'bg-body': '#eef1f6',
        'bg-sidebar': '#00205b',
        'bg-card': '#ffffff',
        'bg-card-hover': '#f8fafc',
        'bg-input': '#ffffff',
        'bg-elevated': '#f1f5f9',
        'bg-header': '#ffffff',
        border: '#d7dee8',
        'border-light': '#e2e8f0',
        'text-primary': '#1a2b4a',
        'text-secondary': '#475569',
        'text-muted': '#64748b',
        'on-dark': '#ffffff',
        'on-dark-muted': '#b8c9de',
        navy: '#00205b',
        'navy-light': '#003d7a',
        'navy-muted': '#1e4a7a',
        accent: '#d0271d',
        'accent-light': '#e63946',
        'accent-dark': '#b01e16',
        green: '#0d7a52',
        yellow: '#b45309',
        red: '#c41e3a',
        blue: '#2563eb',
        purple: '#5b4b9a',
      },
      borderRadius: {
        DEFAULT: '8px',
        sm: '4px',
        lg: '10px',
        xl: '12px',
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'BlinkMacSystemFont', '"Segoe UI"', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 2px rgba(26, 43, 74, 0.06), 0 4px 16px rgba(26, 43, 74, 0.08)',
        'card-hover': '0 4px 20px rgba(26, 43, 74, 0.12)',
        header: '0 1px 0 #e2e8f0',
        nav: '2px 0 12px rgba(0, 32, 91, 0.08)',
      },
      backgroundImage: {
        'gradient-auth': 'linear-gradient(160deg, #00205b 0%, #003d7a 48%, #eef1f6 48%)',
        'gradient-navy': 'linear-gradient(180deg, #00205b 0%, #003566 100%)',
      },
      keyframes: {
        'fade-in': {
          '0%': { opacity: '0', transform: 'translateY(6px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
        'toast-in': {
          '0%': { opacity: '0', transform: 'translateX(16px) scale(0.96)' },
          '100%': { opacity: '1', transform: 'translateX(0) scale(1)' },
        },
        'toast-out': {
          '0%': { opacity: '1', transform: 'translateX(0) scale(1)' },
          '100%': { opacity: '0', transform: 'translateX(12px) scale(0.96)' },
        },
      },
      animation: {
        'fade-in': 'fade-in 0.35s ease-out forwards',
        shimmer: 'shimmer 1.6s ease-in-out infinite',
        'toast-in': 'toast-in 0.28s ease-out forwards',
        'toast-out': 'toast-out 0.2s ease-in forwards',
      },
      transitionTimingFunction: {
        smooth: 'cubic-bezier(0.4, 0, 0.2, 1)',
      },
    },
  },
  plugins: [],
};

export default config;
