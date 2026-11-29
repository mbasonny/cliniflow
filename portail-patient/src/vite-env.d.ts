/// <reference types="vite/client" />

// Variables facultatives lues à la compilation. En temps normal, /config.json suffit.
interface ImportMetaEnv {
  readonly VITE_API_URL?: string;
  readonly VITE_KEYCLOAK_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
