// Default map center: Addis Ababa, Ethiopia
export const ADDIS_ABABA_CENTER = [9.0192, 38.7525];
export const DEFAULT_ZOOM = 12;

// Verified reference coordinates for major Ethiopian cities and Addis Ababa neighborhoods
const ETHIOPIA_PLACES = {
  'addis ababa': { lat: 9.0192, lng: 38.7525, zoom: 12 },
  cmc: { lat: 9.0209, lng: 38.8473, zoom: 14 },
  bole: { lat: 8.9949, lng: 38.7867, zoom: 14 },
  ayat: { lat: 9.0358, lng: 38.8825, zoom: 14 },
  saris: { lat: 8.9522, lng: 38.7592, zoom: 14 },
  kazanchis: { lat: 9.0155, lng: 38.7654, zoom: 15 },
  piassa: { lat: 9.0331, lng: 38.7501, zoom: 15 },
  megenagna: { lat: 9.0204, lng: 38.8017, zoom: 14 },
  gerji: { lat: 9.0046, lng: 38.8141, zoom: 14 },
  summit: { lat: 9.0084, lng: 38.8594, zoom: 14 },
  goro: { lat: 8.9951, lng: 38.8454, zoom: 14 },
  sarbet: { lat: 8.9978, lng: 38.7429, zoom: 14 },
  mexico: { lat: 9.0102, lng: 38.7443, zoom: 15 },
  'lebu': { lat: 8.9562, lng: 38.7204, zoom: 14 },
  'bahir dar': { lat: 11.5742, lng: 37.3614, zoom: 13 },
  hawassa: { lat: 7.0621, lng: 38.4763, zoom: 13 },
  adama: { lat: 8.5400, lng: 39.2683, zoom: 13 },
  'debre birhan': { lat: 9.6795, lng: 39.5326, zoom: 13 },
  'dire dawa': { lat: 9.6009, lng: 41.8501, zoom: 13 },
  mekelle: { lat: 13.4967, lng: 39.4753, zoom: 13 },
  gondar: { lat: 12.6030, lng: 37.4521, zoom: 13 },
  jimma: { lat: 7.6734, lng: 36.8344, zoom: 13 },
  bishoftu: { lat: 8.7523, lng: 38.9785, zoom: 13 },
};

export function findKnownEthiopianPlace(text) {
  if (!text) return null;
  const norm = text.trim().toLowerCase();
  if (!norm) return null;
  if (ETHIOPIA_PLACES[norm]) return ETHIOPIA_PLACES[norm];
  for (const [key, coords] of Object.entries(ETHIOPIA_PLACES)) {
    if (norm.includes(key)) return coords;
  }
  return null;
}

export async function geocodeEthiopiaLocation(query) {
  const known = findKnownEthiopianPlace(query);
  if (known) return known;
  if (!query || !query.trim()) return null;

  try {
    const url = `https://nominatim.openstreetmap.org/search?format=json&countrycodes=et&limit=1&q=${encodeURIComponent(query.trim())}`;
    const res = await fetch(url, { headers: { Accept: 'application/json' } });
    if (!res.ok) return null;
    const items = await res.json();
    if (!Array.isArray(items) || items.length === 0) return null;
    const lat = Number(items[0].lat);
    const lng = Number(items[0].lon);
    if (Number.isNaN(lat) || Number.isNaN(lng)) return null;
    return { lat, lng, zoom: 14, label: items[0].display_name };
  } catch {
    return null;
  }
}

export function formatCompactEtb(price) {
  const num = Number(price);
  if (Number.isNaN(num)) return 'ETB';
  if (num >= 1_000_000) {
    return `ETB ${(num / 1_000_000).toFixed(1).replace(/\.0$/, '')}M`;
  }
  if (num >= 1_000) {
    return `ETB ${Math.round(num / 1_000)}K`;
  }
  return `ETB ${num.toLocaleString()}`;
}
