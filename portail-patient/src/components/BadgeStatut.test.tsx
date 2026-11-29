import { render, screen } from '@testing-library/react';
import { BadgeStatut } from './BadgeStatut';

describe('BadgeStatut', () => {
  it('affiche le libellé français et la couleur du statut confirmé', () => {
    render(<BadgeStatut statut="CONFIRME" />);
    const badge = screen.getByText('Confirmé');
    expect(badge).toBeInTheDocument();
    expect(badge).toHaveAttribute('data-statut', 'CONFIRME');
    expect(badge).toHaveClass('bg-emerald-100');
  });

  it('distingue un rendez-vous annulé par un libellé et une couleur différents', () => {
    render(<BadgeStatut statut="ANNULE" />);
    expect(screen.getByText('Annulé')).toHaveClass('bg-rose-100');
  });
});
