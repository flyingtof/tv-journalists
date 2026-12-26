import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, fetchWithAuth } from '../../api/apiClient';
import { JournalistSearchPage } from '../JournalistSearchPage';
import { I18nProvider } from '../../i18n/I18nProvider';

vi.mock('../../components/Autocomplete', () => ({
  Autocomplete: () => <div data-testid="autocomplete" />,
}));

vi.mock('../../components/JournalistList', () => ({
  JournalistList: () => <div data-testid="journalist-list" />,
}));

vi.mock('../../api/apiClient', async () => {
  const actual = await vi.importActual<typeof import('../../api/apiClient')>('../../api/apiClient');
  return {
    ...actual,
    fetchWithAuth: vi.fn(),
  };
});

const jsonResponse = (data: unknown) =>
  ({
    json: async () => data,
  }) as Response;

const emptyPage = {
  content: [],
  totalPages: 0,
  totalElements: 0,
  size: 10,
  number: 0,
  first: true,
  last: true,
  numberOfElements: 0,
  empty: true,
};

const renderSearchPage = () =>
  render(
    <I18nProvider>
      <MemoryRouter initialEntries={['/']}>
        <JournalistSearchPage />
      </MemoryRouter>
    </I18nProvider>,
  );

describe('JournalistSearchPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('sanitizes invalid page and size values from the URL before searching', async () => {
    const fetchWithAuthMock = vi.mocked(fetchWithAuth);
    fetchWithAuthMock.mockImplementation(async (url: string) => {
      if (url === '/api/v1/media' || url === '/api/v1/themes') {
        return jsonResponse([]);
      }
      return jsonResponse(emptyPage);
    });

    renderSearchPage();

    await waitFor(() => {
      expect(fetchWithAuthMock).toHaveBeenCalledWith(
        expect.stringContaining('/api/v1/journalists?page=0&size=10&sort=lastName%2Casc'),
      );
    });
  });

  it('shows an alert when loading journalists fails', async () => {
    const fetchWithAuthMock = vi.mocked(fetchWithAuth);
    fetchWithAuthMock.mockImplementation(async (url: string) => {
      if (url === '/api/v1/media' || url === '/api/v1/themes') {
        return jsonResponse([]);
      }
      throw new ApiError(500, 'Erreur backend');
    });

    renderSearchPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Erreur backend');
  });

  it('renders page title using i18n', async () => {
    const fetchWithAuthMock = vi.mocked(fetchWithAuth);
    fetchWithAuthMock.mockImplementation(async (url: string) => {
      if (url === '/api/v1/media' || url === '/api/v1/themes') {
        return jsonResponse([]);
      }
      return jsonResponse(emptyPage);
    });

    render(
      <I18nProvider>
        <MemoryRouter initialEntries={['/']}>
          <JournalistSearchPage />
        </MemoryRouter>
      </I18nProvider>,
    );

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Recherche de journalistes', level: 1 })).toBeInTheDocument();
    });
  });

  it('renders pagination buttons with i18n text', async () => {
    const fetchWithAuthMock = vi.mocked(fetchWithAuth);
    fetchWithAuthMock.mockImplementation(async (url: string) => {
      if (url === '/api/v1/media' || url === '/api/v1/themes') {
        return jsonResponse([]);
      }
      const page = {
        ...emptyPage,
        first: false,
        last: false,
        totalElements: 50,
      };
      return jsonResponse(page);
    });

    renderSearchPage();

    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Précédent' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Suivant' })).toBeInTheDocument();
    });
  });

  describe('when searches overlap', () => {
    // Each search stays pending until the test answers it.
    const mockPendingSearches = () => {
      const searches: { params: URLSearchParams; respond: (totalElements: number) => Promise<void> }[] = [];
      vi.mocked(fetchWithAuth).mockImplementation((url: string) => {
        if (url === '/api/v1/media' || url === '/api/v1/themes') {
          return Promise.resolve(jsonResponse([]));
        }
        return new Promise<Response>((resolve) => {
          searches.push({
            params: new URLSearchParams(url.split('?')[1]),
            respond: (totalElements) =>
              act(async () => resolve(jsonResponse({ ...emptyPage, last: false, totalElements }))),
          });
        });
      });
      return searches;
    };

    const typeName = (value: string) =>
      fireEvent.change(screen.getByLabelText('Nom'), { target: { value } });

    it('searches for text typed while a previous search is still pending', async () => {
      const searches = mockPendingSearches();
      renderSearchPage();
      await waitFor(() => expect(searches).toHaveLength(1));

      typeName('ab');

      await waitFor(() => expect(searches.at(-1)?.params.get('name')).toBe('ab'));
      expect(screen.getByLabelText('Nom')).toHaveValue('ab');
    });

    it('ignores a response that arrives after a newer search', async () => {
      const searches = mockPendingSearches();
      renderSearchPage();
      await waitFor(() => expect(searches).toHaveLength(1));
      await searches[0].respond(100);
      typeName('a');
      await waitFor(() => expect(searches).toHaveLength(2));
      typeName('ab');
      await waitFor(() => expect(searches.at(-1)?.params.get('name')).toBe('ab'));

      await searches.at(-1)!.respond(2);
      await searches[1].respond(50);

      expect(screen.getByText('1-2 sur 2')).toBeInTheDocument();
    });

    it('sends a single request when the form is submitted right after typing', async () => {
      const searches = mockPendingSearches();
      renderSearchPage();
      await waitFor(() => expect(searches).toHaveLength(1));
      await searches[0].respond(100);

      typeName('a');
      fireEvent.click(screen.getByRole('button', { name: 'Rechercher' }));
      await act(() => new Promise<void>((resolve) => setTimeout(resolve, 300)));

      expect(searches.map(({ params }) => params.get('name'))).toEqual([null, 'a']);
    });
  });
});
