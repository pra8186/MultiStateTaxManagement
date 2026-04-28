import type { Config } from 'tailwindcss';

const config: Config = {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        'bg-body': '#0f1117',
        'bg-sidebar': '#13151d',
        'bg-card': '#1a1d28',
        'bg-card-hover': '#1f2230',
        'bg-input': '#141620',
        border: '#2a2d3a',
        'border-light': '#333649',
        'text-primary': '#e8eaf0',
        'text-secondary': '#9498a8',
        'text-muted': '#6b6f82',
        accent: '#6366f1',
        'accent-light': '#818cf8',
        'accent-dark': '#4f46e5',
        green: '#22c55e',
        yellow: '#eab308',
        red: '#ef4444',
        blue: '#3b82f6',
        purple: '#a855f7',
      },
      borderRadius: {
        DEFAULT: '10px',
        sm: '6px',
      },
      fontFamily: {
        sans: ['-apple-system', 'BlinkMacSystemFont', '"Segoe UI"', 'Inter', 'Roboto', 'sans-serif'],
      },
    },
  },
  plugins: [],
};

export default config;
