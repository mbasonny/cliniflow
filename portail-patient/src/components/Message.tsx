import type { ReactNode } from 'react';

// Zone de message annoncée par les lecteurs d'écran. Le conteneur aria-live doit
// exister avant que le texte n'y apparaisse, d'où son rendu permanent.
export function Message({ type, children }: { type: 'succes' | 'erreur'; children?: ReactNode }) {
  const classes =
    type === 'succes'
      ? 'border-emerald-300 bg-emerald-50 text-emerald-900'
      : 'border-rose-300 bg-rose-50 text-rose-900';
  return (
    <div aria-live={type === 'erreur' ? 'assertive' : 'polite'} role={type === 'erreur' ? 'alert' : 'status'}>
      {children ? <p className={`rounded-lg border px-4 py-3 text-sm ${classes}`}>{children}</p> : null}
    </div>
  );
}
