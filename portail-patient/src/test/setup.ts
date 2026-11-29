// Ajoute les assertions DOM (toBeInTheDocument, toHaveClass, etc.) à Vitest.
import '@testing-library/jest-dom/vitest';

afterEach(() => {
  vi.restoreAllMocks();
  window.sessionStorage.clear();
  window.localStorage.clear();
});
