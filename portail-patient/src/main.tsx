import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import { AuthProvider } from './auth/AuthProvider';
import { chargerConfiguration } from './config';
import { LangueProvider } from './LangueContext';
import './index.css';

const racine = document.getElementById('root');
if (!racine) {
  throw new Error('L’élément #root est introuvable dans index.html.');
}

// Le mode d'authentification (demo ou keycloak) est lu dans /config.json avant le premier rendu.
// La langue enveloppe l'authentification pour que l'écran de connexion soit déjà traduit.
void chargerConfiguration().then(() => {
  createRoot(racine).render(
    <StrictMode>
      <LangueProvider>
        <AuthProvider>
          <App />
        </AuthProvider>
      </LangueProvider>
    </StrictMode>,
  );
});
