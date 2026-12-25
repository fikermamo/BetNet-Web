import { useEffect, useMemo, useRef, useState } from 'react';
import { ChevronDown, ChevronUp, MapPin, Search, SlidersHorizontal, Tag, X } from 'lucide-react';
import { propertyApi } from '../api/services';
import { FieldError } from './UI';
import { validateLocation, validatePriceRange, validateSearchKeyword } from '../utils/validation';

const suggestionCache = new Map();

const PROPERTY_TYPE_OPTIONS = [
  { value: '', label: 'All Property Types' },
  { value: 'HOUSE', label: 'House' },
  { value: 'APARTMENT', label: 'Apartment' },
  { value: 'TOWNHOUSE', label: 'Townhouse' },
  { value: 'COMMERCIAL', label: 'Commercial' },
  { value: 'LAND', label: 'Land' },
];

export default function SmartSearchBar({
  variant = 'marketplace',
  filters,
  onChange,
  onSubmit,
  onReset,
  loading = false,
  errorText = '',
  labels = {},
}) {
  const [advancedOpen, setAdvancedOpen] = useState(
    Boolean(
      filters.propertyType ||
      filters.minPrice ||
      filters.maxPrice ||
      filters.bedrooms ||
      filters.bathrooms ||
      (filters.sort && filters.sort !== 'newest')
    )
  );
  const [activeField, setActiveField] = useState(null); // 'query' | 'city' | null
  const [suggestions, setSuggestions] = useState(null);
  const [fetchingSug, setFetchingSug] = useState(false);
  const [highlightIdx, setHighlightIdx] = useState(-1);
  const [localError, setLocalError] = useState('');
  const wrapRef = useRef(null);

  const activeInput = activeField === 'city' ? filters.city : filters.query;

  useEffect(() => {
    const onDocClick = (e) => {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) {
        setActiveField(null);
        setHighlightIdx(-1);
      }
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  useEffect(() => {
    if (!activeField) return;
    const term = String(activeInput || '').trim();
    const cacheKey = term.toLowerCase();
    if (suggestionCache.has(cacheKey)) {
      setSuggestions(suggestionCache.get(cacheKey));
      return;
    }
    let cancelled = false;
    const timer = setTimeout(async () => {
      setFetchingSug(true);
      try {
        const res = await propertyApi.suggestions(term);
        const data = res?.data || null;
        if (data) suggestionCache.set(cacheKey, data);
        if (!cancelled) {
          setSuggestions(data);
          setHighlightIdx(-1);
        }
      } catch {
        if (!cancelled) setSuggestions(null);
      } finally {
        if (!cancelled) setFetchingSug(false);
      }
    }, 220);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [activeField, activeInput]);

  const flatOptions = useMemo(() => {
    if (!suggestions) return [];
    const list = [];
    if (activeField === 'city') {
      (suggestions.locations || []).forEach((text) => list.push({ kind: 'location', text }));
    } else {
      (suggestions.locations || []).forEach((text) => list.push({ kind: 'location', text }));
      (suggestions.propertyTypes || []).forEach((text) => list.push({ kind: 'type', text }));
      (suggestions.titles || []).forEach((text) => list.push({ kind: 'title', text }));
    }
    return list;
  }, [suggestions, activeField]);

  const selectSuggestion = (item) => {
    setActiveField(null);
    setHighlightIdx(-1);
    if (item.kind === 'location') {
      onChange({ ...filters, city: item.text });
    } else if (item.kind === 'type') {
      const upper = item.text.toUpperCase().replace(/\s+/g, '_');
      const matched = PROPERTY_TYPE_OPTIONS.find((opt) => opt.value === upper);
      if (matched) {
        onChange({ ...filters, propertyType: matched.value });
      } else {
        onChange({ ...filters, query: item.text });
      }
    } else {
      onChange({ ...filters, query: item.text });
    }
  };

  const handleKeyDown = (e) => {
    if (!activeField || flatOptions.length === 0) {
      if (e.key === 'Escape') setActiveField(null);
      return;
    }
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setHighlightIdx((i) => (i + 1) % flatOptions.length);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setHighlightIdx((i) => (i <= 0 ? flatOptions.length - 1 : i - 1));
    } else if (e.key === 'Enter' && highlightIdx >= 0) {
      e.preventDefault();
      selectSuggestion(flatOptions[highlightIdx]);
    } else if (e.key === 'Escape') {
      setActiveField(null);
      setHighlightIdx(-1);
    }
  };

  const handleFormSubmit = (e) => {
    e.preventDefault();
    const qErr = validateSearchKeyword(filters.query);
    if (qErr) { setLocalError(qErr); return; }
    const locErr = validateLocation(filters.city, false);
    if (locErr) { setLocalError(locErr); return; }
    const priceErr = validatePriceRange(filters.minPrice, filters.maxPrice);
    if (priceErr) { setLocalError(priceErr); return; }
    setLocalError('');
    setActiveField(null);
    onSubmit(e);
  };

  const renderSuggestions = (field) => {
    if (activeField !== field) return null;
    return (
      <div className="smart-suggestions-menu" role="listbox" aria-label="Search suggestions">
        {fetchingSug && !suggestions ? (
          <div style={{ padding: '8px 10px', fontSize: '0.84rem', color: 'var(--color-text-muted)' }}>
            Finding matches...
          </div>
        ) : flatOptions.length === 0 ? (
          <div style={{ padding: '8px 10px', fontSize: '0.84rem', color: 'var(--color-text-muted)' }}>
            No matching suggestions. Press Search to view available listings.
          </div>
        ) : (
          <>
            {suggestions?.locations?.length > 0 && (
              <div className="smart-suggestion-group">Locations</div>
            )}
            {(suggestions?.locations || []).map((loc) => {
              const idx = flatOptions.findIndex((o) => o.kind === 'location' && o.text === loc);
              return (
                <button
                  key={`loc-${loc}`}
                  type="button"
                  role="option"
                  aria-selected={idx === highlightIdx}
                  className={`smart-suggestion-item ${idx === highlightIdx ? 'active' : ''}`}
                  onMouseDown={(e) => { e.preventDefault(); selectSuggestion({ kind: 'location', text: loc }); }}
                >
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    <MapPin size={14} color="var(--color-gold)" /> {loc}
                  </span>
                  <span style={{ fontSize: '0.74rem', color: 'var(--color-text-muted)' }}>Location</span>
                </button>
              );
            })}
            {field === 'query' && suggestions?.propertyTypes?.length > 0 && (
              <div className="smart-suggestion-group">Property Types</div>
            )}
            {field === 'query' && (suggestions?.propertyTypes || []).map((pt) => {
              const idx = flatOptions.findIndex((o) => o.kind === 'type' && o.text === pt);
              return (
                <button
                  key={`type-${pt}`}
                  type="button"
                  role="option"
                  aria-selected={idx === highlightIdx}
                  className={`smart-suggestion-item ${idx === highlightIdx ? 'active' : ''}`}
                  onMouseDown={(e) => { e.preventDefault(); selectSuggestion({ kind: 'type', text: pt }); }}
                >
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    <Tag size={14} color="var(--color-blue)" /> {pt}
                  </span>
                  <span style={{ fontSize: '0.74rem', color: 'var(--color-text-muted)' }}>Type</span>
                </button>
              );
            })}
            {field === 'query' && suggestions?.titles?.length > 0 && (
              <div className="smart-suggestion-group">Matching Properties</div>
            )}
            {field === 'query' && (suggestions?.titles || []).map((title) => {
              const idx = flatOptions.findIndex((o) => o.kind === 'title' && o.text === title);
              return (
                <button
                  key={`title-${title}`}
                  type="button"
                  role="option"
                  aria-selected={idx === highlightIdx}
                  className={`smart-suggestion-item ${idx === highlightIdx ? 'active' : ''}`}
                  onMouseDown={(e) => { e.preventDefault(); selectSuggestion({ kind: 'title', text: title }); }}
                >
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    <Search size={14} color="var(--color-text-muted)" /> {title}
                  </span>
                </button>
              );
            })}
          </>
        )}
      </div>
    );
  };

  if (variant === 'hero') {
    return (
      <div ref={wrapRef}>
        <form className="hero-search-bar" onSubmit={handleFormSubmit} noValidate>
          <div className="smart-input-wrap">
            <input
              className="form-control"
              aria-label="Search property keyword"
              placeholder={labels.keywordPlaceholder || 'Search neighborhood, title, or keyword...'}
              value={filters.query}
              onFocus={() => setActiveField('query')}
              onKeyDown={handleKeyDown}
              onChange={(e) => {
                const val = e.target.value;
                onChange({ ...filters, query: val });
                setLocalError(validateSearchKeyword(val) || validateLocation(filters.city, false));
              }}
            />
            {renderSuggestions('query')}
          </div>
          <div className="smart-input-wrap">
            <input
              className="form-control"
              aria-label="Search Ethiopian location"
              placeholder={labels.cityPlaceholder || 'City or area (e.g. Bole, CMC)'}
              value={filters.city}
              onFocus={() => setActiveField('city')}
              onKeyDown={handleKeyDown}
              onChange={(e) => {
                const val = e.target.value;
                onChange({ ...filters, city: val });
                setLocalError(validateLocation(val, false) || validateSearchKeyword(filters.query));
              }}
            />
            {renderSuggestions('city')}
          </div>
          <select
            className="form-control"
            aria-label="Property type"
            value={filters.propertyType || ''}
            onChange={(e) => onChange({ ...filters, propertyType: e.target.value })}
          >
            {PROPERTY_TYPE_OPTIONS.map((opt) => (
              <option key={opt.value || 'all'} value={opt.value}>{opt.label}</option>
            ))}
          </select>
          <button type="submit" className="btn btn-gold">
            <Search size={16} /> {labels.searchBtn || 'Search'}
          </button>
        </form>
        {(localError || errorText) && (
          <div
            style={{
              marginTop: '8px',
              background: 'rgba(185, 28, 28, 0.92)',
              color: '#fff',
              padding: '6px 12px',
              borderRadius: 'var(--radius-sm)',
              fontSize: '0.85rem',
              fontWeight: 500,
            }}
            role="alert"
          >
            {localError || errorText}
          </div>
        )}
      </div>
    );
  }

  const activeChips = [];
  if (filters.query) activeChips.push({ key: 'query', label: `Keyword: ${filters.query}` });
  if (filters.city) activeChips.push({ key: 'city', label: `Location: ${filters.city}` });
  if (filters.propertyType) activeChips.push({ key: 'propertyType', label: `Type: ${filters.propertyType}` });
  if (filters.minPrice) activeChips.push({ key: 'minPrice', label: `Min: ${Number(filters.minPrice).toLocaleString()} ETB` });
  if (filters.maxPrice) activeChips.push({ key: 'maxPrice', label: `Max: ${Number(filters.maxPrice).toLocaleString()} ETB` });
  if (filters.bedrooms) activeChips.push({ key: 'bedrooms', label: `${filters.bedrooms}+ Beds` });
  if (filters.bathrooms) activeChips.push({ key: 'bathrooms', label: `${filters.bathrooms}+ Baths` });

  return (
    <form ref={wrapRef} className="smart-search-card" onSubmit={handleFormSubmit} noValidate>
      <div className="smart-search-primary">
        <div className="smart-input-wrap">
          <input
            className="form-control"
            aria-label="Property name or keyword"
            placeholder="Property name or keyword..."
            value={filters.query}
            onFocus={() => setActiveField('query')}
            onKeyDown={handleKeyDown}
            onChange={(e) => {
              const val = e.target.value;
              onChange({ ...filters, query: val });
              setLocalError(validateSearchKeyword(val) || validateLocation(filters.city, false) || validatePriceRange(filters.minPrice, filters.maxPrice));
            }}
          />
          {renderSuggestions('query')}
        </div>

        <div className="smart-input-wrap">
          <input
            className="form-control"
            aria-label="City, sub-city, or area"
            placeholder="City, Sub-city, or Area (CMC, Bole...)"
            value={filters.city}
            onFocus={() => setActiveField('city')}
            onKeyDown={handleKeyDown}
            onChange={(e) => {
              const val = e.target.value;
              onChange({ ...filters, city: val });
              setLocalError(validateLocation(val, false) || validateSearchKeyword(filters.query) || validatePriceRange(filters.minPrice, filters.maxPrice));
            }}
          />
          {renderSuggestions('city')}
        </div>

        <select
          className="form-control"
          aria-label="Property type"
          value={filters.propertyType}
          onChange={(e) => onChange({ ...filters, propertyType: e.target.value })}
        >
          {PROPERTY_TYPE_OPTIONS.map((opt) => (
            <option key={opt.value || 'all'} value={opt.value}>{opt.label}</option>
          ))}
        </select>

        <button
          type="button"
          className="btn btn-outline"
          aria-expanded={advancedOpen}
          onClick={() => setAdvancedOpen((o) => !o)}
        >
          <SlidersHorizontal size={15} />
          <span>Filters</span>
          {advancedOpen ? <ChevronUp size={15} /> : <ChevronDown size={15} />}
        </button>

        <button type="submit" className="btn btn-primary" disabled={loading}>
          <Search size={15} /> {labels.searchBtn || 'Search'}
        </button>

        <button type="button" className="btn btn-outline" onClick={onReset} disabled={loading}>
          {labels.resetFiltersBtn || 'Clear'}
        </button>
      </div>

      {advancedOpen && (
        <div className="smart-advanced-panel">
          <select
            className="form-control"
            aria-label="Property type"
            value={filters.propertyType}
            onChange={(e) => onChange({ ...filters, propertyType: e.target.value })}
          >
            {PROPERTY_TYPE_OPTIONS.map((opt) => (
              <option key={opt.value || 'all'} value={opt.value}>{opt.label}</option>
            ))}
          </select>

          <input
            className="form-control"
            aria-label="Minimum price in ETB"
            type="number"
            min="0"
            placeholder="Min Price (ETB)"
            value={filters.minPrice}
            onChange={(e) => {
              const val = e.target.value;
              onChange({ ...filters, minPrice: val });
              setLocalError(validatePriceRange(val, filters.maxPrice));
            }}
          />

          <input
            className="form-control"
            aria-label="Maximum price in ETB"
            type="number"
            min="0"
            placeholder="Max Price (ETB)"
            value={filters.maxPrice}
            onChange={(e) => {
              const val = e.target.value;
              onChange({ ...filters, maxPrice: val });
              setLocalError(validatePriceRange(filters.minPrice, val));
            }}
          />

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1.2fr', gap: '8px' }}>
            <input
              className="form-control"
              aria-label="Minimum bedrooms"
              type="number"
              min="0"
              placeholder="Beds"
              value={filters.bedrooms}
              onChange={(e) => onChange({ ...filters, bedrooms: e.target.value })}
            />
            <input
              className="form-control"
              aria-label="Minimum bathrooms"
              type="number"
              min="0"
              placeholder="Baths"
              value={filters.bathrooms}
              onChange={(e) => onChange({ ...filters, bathrooms: e.target.value })}
            />
            <select
              className="form-control"
              aria-label="Sort properties"
              value={filters.sort}
              onChange={(e) => onChange({ ...filters, sort: e.target.value })}
            >
              <option value="newest">Newest</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
              <option value="area_desc">Largest Area</option>
            </select>
          </div>
        </div>
      )}

      {activeChips.length > 0 && (
        <div className="active-filter-chips" aria-label="Active filters">
          {activeChips.map((chip) => (
            <span key={chip.key} className="filter-chip">
              {chip.label}
              <button
                type="button"
                aria-label={`Remove ${chip.label}`}
                onClick={() => onChange({ ...filters, [chip.key]: '' })}
              >
                <X size={13} />
              </button>
            </span>
          ))}
        </div>
      )}

      <FieldError error={localError || errorText} />
    </form>
  );
}
