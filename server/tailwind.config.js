/** @type {import('tailwindcss').Config} */
module.exports = {
    content: [
      './src/main/resources/**/*.html',
      './src/main/resources/**/*.js',
      './src/main/resources/**/*.ftl',
    ],
    theme: {
      fontFamily: {
        sans: ['Inter', 'sans-serif'],
        serif: ['Noto serif', 'serif']
      }
    },
    plugins: [],
  }
  