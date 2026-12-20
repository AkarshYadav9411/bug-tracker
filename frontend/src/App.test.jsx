import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import App from './App';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';

describe('BugFlow landing page', () => {
  it('renders the primary product heading and actions', () => {
    render(
      <MemoryRouter initialEntries={['/']}>
        <AuthProvider>
          <ToastProvider>
            <App />
          </ToastProvider>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByRole('heading', { name: /Make work flow forward/i })).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: /Get started/i }).length).toBeGreaterThan(0);
  });
});
