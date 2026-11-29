import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import { AuthProvider } from './auth/AuthProvider';
import { LangueProvider } from './LangueContext';
import './index.css';

const racine = document.getElementById('root');
if (!racine) {
  throw new Error('L’élément #root est introuvable dans index.html.');
}

// La langue enveloppe l'authentification pour que l'écran de connexion soit déjà traduit.
createRoot(racine).render(
  <StrictMode>
    <LangueProvider>
      <AuthProvider>
        <App />
      </AuthProvider>
    </LangueProvider>
  </StrictMode>,
);
