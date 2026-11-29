import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './app/App.jsx';
import { aplicarTema, temaInicial } from './shared/tema/tema.js';
import './styles/index.css';

aplicarTema(temaInicial());

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
