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
        texto: { DEFAULT: cor('--texto'), forte: cor('--texto-forte'), suave: cor('--texto-2'), fraco: cor('--texto-3') },
        neutro: cor('--neutro'),
        foco: cor('--foco'),
        marca: cor('--marca'),
        menu: {
          DEFAULT: cor('--menu'),
          ativo: cor('--menu-ativo'),
          texto: cor('--menu-texto'),
          secao: cor('--menu-secao'),
          fraco: cor('--menu-fraco'),
          claro: cor('--menu-claro'),
          rodape: cor('--menu-rodape'),
          borda: cor('--menu-borda'),
          destaque: cor('--menu-destaque'),
        },
        brand: { DEFAULT: cor('--verde'), claro: cor('--brand-claro'), escuro: cor('--verde-esc'), fundo: cor('--brand-fundo') },
        'brand-contraste': cor('--marca-contraste'),
        acento: {
          DEFAULT: cor('--amarelo'),
          escuro: cor('--amarelo-esc'),
          claro: cor('--amarelo-claro'),
          fundo: cor('--amarelo-claro'),
          borda: cor('--amarelo-borda'),
          contraste: cor('--acao-contraste'),
        },
        sucesso: { DEFAULT: cor('--sucesso'), marcador: cor('--sucesso-marcador'), fundo: cor('--sucesso-fundo') },
        perigo: { DEFAULT: cor('--vermelho'), forte: cor('--perigo-forte'), fundo: cor('--perigo-claro') },
        info: { DEFAULT: cor('--info'), fundo: cor('--info-fundo') },
      },
      fontFamily: {
        sans: ['Raleway', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
