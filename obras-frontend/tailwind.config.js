/** @type {import('tailwindcss').Config} */
const cor = (v) => `rgb(var(${v}) / <alpha-value>)`;

export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        fundo: cor('--fundo'),
        superficie: { DEFAULT: cor('--sup'), alta: cor('--verde-claro') },
        borda: { DEFAULT: cor('--borda'), forte: cor('--verde-borda') },
        texto: { DEFAULT: cor('--texto'), suave: cor('--texto-2'), fraco: cor('--verde-esc') },
        neutro: cor('--texto-2'),
        foco: cor('--foco'),
        menu: { DEFAULT: cor('--sup'), ativo: cor('--verde-claro'), texto: cor('--texto-2'), destaque: cor('--verde-claro') },
        brand: { DEFAULT: cor('--verde'), claro: cor('--verde-esc'), escuro: cor('--verde-esc'), fundo: cor('--verde-claro') },
        'brand-contraste': cor('--marca-contraste'),
        acento: {
          DEFAULT: cor('--amarelo'),
          escuro: cor('--amarelo-esc'),
          claro: cor('--amarelo-claro'),
          fundo: cor('--amarelo-claro'),
          borda: cor('--amarelo-borda'),
          contraste: cor('--acao-contraste'),
        },
        sucesso: { DEFAULT: cor('--verde'), marcador: cor('--verde'), fundo: cor('--verde-claro') },
        perigo: { DEFAULT: cor('--vermelho'), forte: cor('--perigo-forte'), fundo: cor('--perigo-claro') },
        info: { DEFAULT: cor('--verde-esc'), fundo: cor('--verde-claro') },
      },
      fontFamily: {
        sans: ['Raleway', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
