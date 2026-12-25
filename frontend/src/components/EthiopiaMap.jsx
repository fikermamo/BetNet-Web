import { useEffect, useMemo, useRef, useState } from 'react';
import { MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import { Link } from 'react-router-dom';
import { propertyApi } from '../api/services';
import { formatMoney } from './UI';
import {
  ADDIS_ABABA_CENTER,
  DEFAULT_ZOOM,
  formatCompactEtb,
  geocodeEthiopiaLocation,
} from '../utils/ethiopiaLocations';

// Fix default Leaflet marker icon paths in Vite builds
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
});

function createPriceIcon(price, selected) {
  return L.divIcon({
    className: 'betnet-price-marker-wrapper',
    html: `<div class="betnet-price-marker ${selected ? 'selected' : ''}">${formatCompactEtb(price)}</div>`,
    iconSize: [94, 28],
    iconAnchor: [47, 14],
  });
}

function MapSyncController({ properties, selectedId, focusTarget }) {
  const map = useMap();

  useEffect(() => {
    if (selectedId) {
      const target = properties.find((p) => p.id === selectedId && p.latitude != null && p.longitude != null);
      if (target) {
        map.flyTo([Number(target.latitude), Number(target.longitude)], 15, { duration: 0.6 });
        return;
      }
    }
    if (focusTarget) {
      map.flyTo([focusTarget.lat, focusTarget.lng], focusTarget.zoom || 14, { duration: 0.6 });
      return;
    }
    const withCoords = properties.filter((p) => p.latitude != null && p.longitude != null);
    if (withCoords.length === 1) {
      map.flyTo([Number(withCoords[0].latitude), Number(withCoords[0].longitude)], 14, { duration: 0.5 });
    } else if (withCoords.length > 1) {
      const bounds = L.latLngBounds(withCoords.map((p) => [Number(p.latitude), Number(p.longitude)]));
      map.fitBounds(bounds, { padding: [40, 40], maxZoom: 15 });
    }
  }, [map, properties, selectedId, focusTarget]);

  return null;
}

function PropertyMarker({ property, selected, onSelect }) {
  const markerRef = useRef(null);
  const icon = useMemo(() => createPriceIcon(property.price, selected), [property.price, selected]);

  useEffect(() => {
    if (selected && markerRef.current) {
      markerRef.current.openPopup();
    }
  }, [selected]);

  const imgSrc = property.primaryImageId
    ? propertyApi.imageUrl(property.primaryImageId)
    : '/images/interior-luxury-suite.jpg';

  return (
    <Marker
      ref={markerRef}
      position={[Number(property.latitude), Number(property.longitude)]}
      icon={icon}
      eventHandlers={{ click: () => onSelect?.(property.id) }}
    >
      <Popup maxWidth={240}>
        <div style={{ minWidth: '190px' }}>
          <img
            src={imgSrc}
            alt={property.title}
            style={{ width: '100%', height: '110px', objectFit: 'cover', borderRadius: '6px', marginBottom: '8px' }}
          />
          <div style={{ fontWeight: 700, color: '#10233F', marginBottom: '2px' }}>{property.title}</div>
          <div style={{ fontWeight: 800, color: '#C99A45', marginBottom: '4px' }}>
            {formatMoney(property.price, property.currency)}
          </div>
          <div style={{ fontSize: '0.82rem', color: '#475569', marginBottom: '8px' }}>
            {[property.neighborhood, property.subCity, property.city].filter(Boolean).join(', ')}
          </div>
          <Link to={`/properties/${property.id}`} className="btn btn-primary btn-sm" style={{ width: '100%' }}>
            View Details
          </Link>
        </div>
      </Popup>
    </Marker>
  );
}

export function EthiopiaPropertyMap({ properties = [], selectedId, onSelectProperty, locationQuery }) {
  const [focusTarget, setFocusTarget] = useState(null);

  useEffect(() => {
    let active = true;
    if (!locationQuery || !locationQuery.trim()) {
      setFocusTarget(null);
      return;
    }
    geocodeEthiopiaLocation(locationQuery).then((res) => {
      if (active && res) setFocusTarget(res);
    });
    return () => { active = false; };
  }, [locationQuery]);

  const mappable = useMemo(
    () => properties.filter((p) => p.latitude != null && p.longitude != null),
    [properties]
  );

  return (
    <div className="map-panel">
      <MapContainer
        center={ADDIS_ABABA_CENTER}
        zoom={DEFAULT_ZOOM}
        style={{ width: '100%', height: '100%', minHeight: '460px', borderRadius: 'var(--radius-md)' }}
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <MapSyncController properties={mappable} selectedId={selectedId} focusTarget={focusTarget} />
        {mappable.map((p) => (
          <PropertyMarker
            key={p.id}
            property={p}
            selected={p.id === selectedId}
            onSelect={onSelectProperty}
          />
        ))}
      </MapContainer>
    </div>
  );
}

function PickerClickHandler({ onPick }) {
  useMapEvents({
    click(e) {
      onPick(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
    },
  });
  return null;
}

function PickerCenterSync({ center }) {
  const map = useMap();
  useEffect(() => {
    if (center) map.flyTo(center, 15, { duration: 0.5 });
  }, [map, center]);
  return null;
}

export function SellerLocationPicker({ latitude, longitude, onChange }) {
  const [searchText, setSearchText] = useState('');
  const [searching, setSearching] = useState(false);
  const [mapCenter, setMapCenter] = useState(null);
  const [searchMsg, setSearchMsg] = useState('');

  const hasPin = latitude !== '' && latitude != null && longitude !== '' && longitude != null;
  const position = hasPin ? [Number(latitude), Number(longitude)] : null;

  const handleGeocode = async () => {
    if (!searchText.trim()) return;
    setSearching(true);
    setSearchMsg('');
    const found = await geocodeEthiopiaLocation(searchText);
    setSearching(false);
    if (!found) {
      setSearchMsg('Location not found in Ethiopia. Try a city/sub-city (e.g. CMC, Bole, Bahir Dar) or click directly on the map.');
      return;
    }
    setMapCenter([found.lat, found.lng]);
    onChange(Number(found.lat.toFixed(6)), Number(found.lng.toFixed(6)));
  };

  return (
    <div className="card card-compact" style={{ marginBottom: '16px' }}>
      <h4 style={{ marginBottom: '8px' }}>Exact Property Location on Ethiopian Map</h4>
      <p style={{ fontSize: '0.86rem', color: 'var(--color-text-muted)', marginTop: 0 }}>
        Search a neighborhood (e.g. CMC, Bole, Ayat, Bahir Dar) or click/drag the pin to your property&apos;s exact position.
      </p>
      <div style={{ display: 'flex', gap: '8px', marginBottom: '10px', flexWrap: 'wrap' }}>
        <input
          className="form-control"
          style={{ flex: 1, minWidth: '220px' }}
          placeholder="Search Ethiopian location (e.g. CMC, Addis Ababa)..."
          value={searchText}
          onChange={(e) => setSearchText(e.target.value)}
        />
        <button type="button" className="btn btn-primary btn-sm" onClick={handleGeocode} disabled={searching}>
          {searching ? 'Searching...' : 'Locate on Map'}
        </button>
        {hasPin && (
          <button type="button" className="btn btn-outline btn-sm" onClick={() => onChange('', '')}>
            Clear Pin
          </button>
        )}
      </div>
      {searchMsg && <div className="alert alert-warning">{searchMsg}</div>}
      <div style={{ height: '320px', width: '100%', borderRadius: 'var(--radius-sm)', overflow: 'hidden', border: '1px solid var(--color-border)' }}>
        <MapContainer
          center={position || ADDIS_ABABA_CENTER}
          zoom={position ? 15 : DEFAULT_ZOOM}
          style={{ width: '100%', height: '100%' }}
        >
          <TileLayer
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          />
          <PickerClickHandler onPick={onChange} />
          <PickerCenterSync center={mapCenter} />
          {position && (
            <Marker
              position={position}
              draggable
              eventHandlers={{
                dragend(e) {
                  const pos = e.target.getLatLng();
                  onChange(Number(pos.lat.toFixed(6)), Number(pos.lng.toFixed(6)));
                },
              }}
            />
          )}
        </MapContainer>
      </div>
    </div>
  );
}
