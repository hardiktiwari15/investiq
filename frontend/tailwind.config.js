/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: { 950: '#070d1a', 900: '#0b1220', 800: '#111a2e', 700: '#1a2640', 600: '#243352' },
        gain: '#22c55e',
        loss: '#ef4444',
        accent: { DEFAULT: '#7c6cff', blue: '#3b82f6' },
      },
      fontFamily: { sans: ['Inter', 'system-ui', 'sans-serif'] },
    },
  },
  plugins: [],
}
