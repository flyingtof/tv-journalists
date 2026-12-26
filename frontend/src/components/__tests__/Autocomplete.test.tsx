import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { I18nProvider } from '../../i18n/I18nProvider';
import { Autocomplete } from '../Autocomplete';

const setup = () => {
  const onSelect = vi.fn();
  const onSubmit = vi.fn((event: React.FormEvent) => event.preventDefault());
  render(
    <form onSubmit={onSubmit}>
      <label htmlFor="media">Média</label>
      <Autocomplete
        id="media"
        name="media"
        placeholder=""
        suggestions={['France 2', 'France 3', 'Arte']}
        onSelect={onSelect}
      />
    </form>,
    { wrapper: I18nProvider },
  );
  return { onSelect, onSubmit, user: userEvent.setup(), input: screen.getByLabelText('Média') };
};

describe('Autocomplete keyboard support', () => {
  it('selects the highlighted suggestion with Enter without submitting the form', async () => {
    const { onSelect, onSubmit, user, input } = setup();

    await user.type(input, 'fra{ArrowDown}{ArrowDown}{Enter}');

    expect(onSelect).toHaveBeenCalledExactlyOnceWith('France 3');
    expect(onSubmit).not.toHaveBeenCalled();
    expect(screen.queryByText('France 3')).not.toBeInTheDocument();
  });

  it('wraps around with the arrow keys', async () => {
    const { onSelect, user, input } = setup();

    await user.type(input, 'fra{ArrowUp}{ArrowDown}{Enter}');

    expect(onSelect).toHaveBeenCalledExactlyOnceWith('France 2');
  });

  it('does not submit the form while suggestions are open and none is highlighted', async () => {
    const { onSelect, onSubmit, user, input } = setup();

    await user.type(input, 'fra{Enter}');

    expect(onSelect).not.toHaveBeenCalled();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('closes the suggestions with Escape and reopens them with ArrowDown', async () => {
    const { user, input } = setup();

    await user.type(input, 'fra{Escape}');
    expect(screen.queryByText('France 2')).not.toBeInTheDocument();

    await user.keyboard('{ArrowDown}');
    expect(screen.getByText('France 2')).toBeInTheDocument();
  });

  it('exposes the highlighted suggestion to assistive technologies', async () => {
    const { user } = setup();
    const combobox = screen.getByRole('combobox', { name: 'Média' });
    expect(combobox).toHaveAttribute('aria-expanded', 'false');

    await user.type(combobox, 'fra{ArrowDown}');

    const option = screen.getByRole('option', { name: 'France 2', selected: true });
    expect(combobox).toHaveAttribute('aria-expanded', 'true');
    expect(combobox).toHaveAttribute('aria-controls', screen.getByRole('listbox').id);
    expect(combobox).toHaveAttribute('aria-activedescendant', option.id);
  });
});
