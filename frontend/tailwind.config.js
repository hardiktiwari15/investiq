/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        // light "paper" theme: navy-* names are kept so existing classes resolve to the new tokens
        navy: { 950: '#0C2B2E', 900: '#EDF0F2', 800: '#FFFFFF', 700: '#F3F5F7', 600: '#D9DEE4' },
        slate: { 100: '#101828', 200: '#1B2433', 300: '#344054', 400: '#5B6677', 500: '#7A8494' },
        gain: '#0E8F5E',
        loss: '#D23B3B',
        gold: '#F5A524',
        accent: { DEFAULT: '#0F6E73', blue: '#4F5BD5' },
      },
      fontFamily: {
        sans: ['"Instrument Sans"', 'system-ui', 'sans-serif'],
        display: ['"Bricolage Grotesque"', '"Instrument Sans"', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
}
