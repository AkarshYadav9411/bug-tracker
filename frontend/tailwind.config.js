/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        ink: '#17243a',
        muted: '#758198',
        brand: '#635bff',
        canvas: '#f5f7fb',
        line: '#e8ebf2'
      },
      boxShadow: {
        card: '0 8px 30px rgba(27, 39, 68, 0.055)'
      }
    }
  },
  plugins: []
};
