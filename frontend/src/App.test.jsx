import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import App from './App.jsx';

describe('App', () => {
  it('renders the welcome text', () => {
    render(<App />);
    expect(screen.getByText('BITSbids - Welcome')).toBeInTheDocument();
  });
});
