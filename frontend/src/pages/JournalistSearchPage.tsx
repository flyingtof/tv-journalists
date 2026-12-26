import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import type { JournalistListItem, Page } from '../types';
import { JournalistList } from '../components/JournalistList';
import { Autocomplete } from '../components/Autocomplete';
import { ApiError, fetchWithAuth, UnauthorizedError } from '../api/apiClient';
import { useI18n } from '../i18n/useI18n';
import '../styles/Search.css';

interface SortState {
  sortBy: string;
  direction: 'asc' | 'desc';
}

interface SearchQuery {
  name: string;
  media: string[];
  themes: string[];
  page: number;
  pageSize: number;
  sort: SortState;
}

interface NamedOption {
  name: string;
}

const DEFAULT_PAGE_SIZE = 10;
const DEFAULT_SORT: SortState = { sortBy: 'lastName', direction: 'asc' };
const DEBOUNCE_MS = 150;

const parseNonNegativeInt = (value: string | null, fallback: number) => {
  if (value === null) {
    return fallback;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) && parsed >= 0 ? Math.floor(parsed) : fallback;
};

const parsePositiveInt = (value: string | null, fallback: number) => {
  if (value === null) {
    return fallback;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) && parsed > 0 ? Math.floor(parsed) : fallback;
};

const parseQuery = (search: string): SearchQuery => {
  const params = new URLSearchParams(search);
  const [sortBy, direction] = (params.get('sort') ?? '').split(',');
  return {
    name: params.get('name') ?? '',
    media: params.getAll('media'),
    themes: params.getAll('themes'),
    page: parseNonNegativeInt(params.get('page'), 0),
    pageSize: parsePositiveInt(params.get('size'), DEFAULT_PAGE_SIZE),
    sort: {
      sortBy: sortBy || DEFAULT_SORT.sortBy,
      direction: direction === 'desc' ? 'desc' : 'asc',
    },
  };
};

const buildParams = ({ name, media, themes, page, pageSize, sort }: SearchQuery) => {
  const params = new URLSearchParams();
  if (name) {
    params.append('name', name);
  }
  media.forEach((item) => params.append('media', item));
  themes.forEach((theme) => params.append('themes', theme));
  params.append('page', String(page));
  params.append('size', String(pageSize));
  params.append('sort', `${sort.sortBy},${sort.direction}`);
  return params;
};

export const JournalistSearchPage: React.FC = () => {
  const { t } = useI18n();
  const [journalists, setJournalists] = useState<Page<JournalistListItem> | null>(null);
  const [mediaList, setMediaList] = useState<string[]>([]);
  const [themeList, setThemeList] = useState<string[]>([]);
  const [searchError, setSearchError] = useState<string | null>(null);
  const navigate = useNavigate();
  const location = useLocation();

  // The URL is the single source of truth for the search. Only the name being typed is
  // kept aside, until it has been written to the URL.
  const query = useMemo(() => parseQuery(location.search), [location.search]);
  const [nameDraft, setNameDraft] = useState<string | null>(null);
  const [retryCount, setRetryCount] = useState(0);
  const name = nameDraft ?? query.name;

  if (nameDraft !== null && nameDraft === query.name) {
    setNameDraft(null);
  }

  const fetchSuggestions = useCallback(
    async (path: string, setter: React.Dispatch<React.SetStateAction<string[]>>, errorMessage: string) => {
      try {
        const response = await fetchWithAuth(path);
        const data = (await response.json()) as NamedOption[];
        setter(data.map((item) => item.name));
      } catch (error) {
        if (!(error instanceof UnauthorizedError)) {
          console.error(errorMessage, error);
        }
      }
    },
    [],
  );

  useEffect(() => {
    void fetchSuggestions('/api/v1/media', setMediaList, 'Failed to fetch media list:');
    void fetchSuggestions('/api/v1/themes', setThemeList, 'Failed to fetch themes list:');
  }, [fetchSuggestions]);

  useEffect(() => {
    let isStale = false;

    const search = async () => {
      try {
        const response = await fetchWithAuth(`/api/v1/journalists?${buildParams(query).toString()}`);
        const data = (await response.json()) as Page<JournalistListItem>;
        if (!isStale) {
          setJournalists(data);
          setSearchError(null);
        }
      } catch (error) {
        if (isStale || error instanceof UnauthorizedError) {
          return;
        }
        console.error('Failed to fetch journalists:', error);
        setSearchError(error instanceof ApiError ? error.message : t('journalistSearch.loadError'));
      }
    };

    void search();

    return () => {
      isStale = true;
    };
  }, [query, retryCount, t]);

  const updateQuery = useCallback(
    (changes: Partial<SearchQuery>, options: { replace: boolean }) => {
      const next = { ...query, name, ...changes };
      if (next.name !== query.name) {
        next.page = 0;
      }
      navigate(`?${buildParams(next).toString()}`, options);
    },
    [name, navigate, query],
  );

  useEffect(() => {
    if (nameDraft === null) {
      return;
    }

    const timeoutId = window.setTimeout(() => updateQuery({}, { replace: false }), DEBOUNCE_MS);
    return () => window.clearTimeout(timeoutId);
  }, [nameDraft, updateQuery]);

  const handleSearch = () => {
    if (name === query.name && query.page === 0) {
      setRetryCount((count) => count + 1);
    } else {
      updateQuery({ page: 0 }, { replace: false });
    }
  };

  const handleSort = (sortBy: string) => {
    const direction = query.sort.sortBy === sortBy && query.sort.direction === 'asc' ? 'desc' : 'asc';
    updateQuery({ sort: { sortBy, direction } }, { replace: true });
  };

  const goToPage = (page: number) => updateQuery({ page }, { replace: true });

  const addTheme = (theme: string) => {
    if (theme && !query.themes.includes(theme)) {
      updateQuery({ themes: [...query.themes, theme], page: 0 }, { replace: false });
    }
  };

  const removeTheme = (theme: string) => {
    updateQuery({ themes: query.themes.filter((existing) => existing !== theme), page: 0 }, { replace: false });
  };

  const addMedia = (media: string) => {
    if (media && !query.media.includes(media)) {
      updateQuery({ media: [...query.media, media], page: 0 }, { replace: false });
    }
  };

  const removeMedia = (media: string) => {
    updateQuery({ media: query.media.filter((existing) => existing !== media), page: 0 }, { replace: false });
  };

  const handlePageSizeChange = (event: React.ChangeEvent<HTMLSelectElement>) => {
    updateQuery({ pageSize: Number(event.target.value), page: 0 }, { replace: true });
  };

  return (
    <div className="search-container">
      <h1 className="search-title">{t('journalistSearch.title')}</h1>

      <form onSubmit={(event) => { event.preventDefault(); handleSearch(); }} className="search-form">
        <div className="search-grid">
          <div className="search-field">
            <label htmlFor="name" className="field-label">{t('journalistSearch.nameLabel')}</label>
            <input
              type="text"
              id="name"
              name="name"
              placeholder={t('journalistSearch.namePlaceholder')}
              value={name}
              onChange={(event) => setNameDraft(event.target.value)}
              className="field-input"
            />
          </div>
          <div className="search-field">
            <label htmlFor="media" className="field-label">{t('journalistSearch.mediaLabel')}</label>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
              <div style={{ width: '100%' }}>
                <Autocomplete
                  suggestions={mediaList}
                  onSelect={addMedia}
                  name="media"
                  id="media"
                  placeholder={t('journalistSearch.mediaPlaceholder')}
                />
              </div>
              <div className="tags-container">
                {query.media.map((media) => (
                  <div key={media} className="tag">
                    <span>{media}</span>
                    <button type="button" onClick={() => removeMedia(media)} className="tag-remove" aria-label="Remove media">&times;</button>
                  </div>
                ))}
              </div>
            </div>
          </div>
          <div className="search-field">
            <label htmlFor="themes" className="field-label">{t('journalistSearch.themesLabel')}</label>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
              <div style={{ width: '100%' }}>
                <Autocomplete
                  suggestions={themeList}
                  onSelect={addTheme}
                  name="themes"
                  id="themes"
                  placeholder={t('journalistSearch.themesPlaceholder')}
                />
              </div>
              <div className="tags-container">
                {query.themes.map((theme) => (
                  <div key={theme} className="tag">
                    <span>{theme}</span>
                    <button type="button" onClick={() => removeTheme(theme)} className="tag-remove" aria-label={`Remove ${theme}`}>&times;</button>
                  </div>
                ))}
              </div>
            </div>
          </div>
          <button type="submit" className="search-button">
            {t('journalistSearch.search')}
          </button>
        </div>
      </form>

      {searchError && (
        <div role="alert" className="error-message">
          {searchError}
        </div>
      )}

      {journalists && (
        <div className="pagination-sticky">
          <div className="pagination-controls">
            <button
              onClick={() => goToPage(0)}
              disabled={journalists.first}
              className="pagination-button"
              aria-label={t('journalistSearch.pagination.first')}
            >
              &laquo;
            </button>
            <button
              onClick={() => goToPage(query.page - 1)}
              disabled={journalists.first}
              className="pagination-button"
              aria-label={t('journalistSearch.pagination.previous')}
            >
              &lsaquo;
            </button>
            <span className="pagination-info">
              {(() => {
                const total = journalists.totalElements ?? 0;
                const size = journalists.size ?? 0;
                const pageNum = journalists.number ?? 0;
                if (total === 0) return t('journalistSearch.pagination.emptyState');
                const start = pageNum * size + 1;
                const end = Math.min((pageNum + 1) * size, total);
                return t('journalistSearch.pagination.summary', { start, end, total });
              })()}
            </span>
            <button
              onClick={() => goToPage(query.page + 1)}
              disabled={journalists.last}
              className="pagination-button"
              aria-label={t('journalistSearch.pagination.next')}
            >
              &rsaquo;
            </button>
            <button
              onClick={() => goToPage(journalists.totalPages - 1)}
              disabled={journalists.last}
              className="pagination-button"
              aria-label={t('journalistSearch.pagination.last')}
            >
              &raquo;
            </button>
            <select value={query.pageSize} onChange={handlePageSizeChange} className="pagination-select">
              <option value={5}>5</option>
              <option value={10}>10</option>
              <option value={20}>20</option>
              <option value={50}>50</option>
            </select>
          </div>
        </div>
      )}

      <JournalistList
        journalists={journalists ? journalists.content : []}
        onSort={handleSort}
        sort={query.sort}
      />
    </div>
  );
};
