import { Heart, MapPin, BedDouble, Bath, Maximize2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { propertyApi } from '../api/services';
import { formatMoney, StatusBadge } from './UI';

export default function PropertyCard({ property, isFavorite = false, onToggleFavorite, selected = false, onSelect }) {
  const imgSrc = property.primaryImageId
    ? propertyApi.imageUrl(property.primaryImageId)
    : '/images/interior-luxury-suite.jpg';

  const hasCoords = property.latitude != null && property.longitude != null;

  return (
    <article
      id={`property-card-${property.id}`}
      className={`property-card ${selected ? 'selected' : ''}`}
      onClick={() => onSelect?.(property.id)}
      style={onSelect ? { cursor: 'pointer' } : undefined}
    >
      <div className="property-card-media">
        <Link to={`/properties/${property.id}`} onClick={(e) => e.stopPropagation()}>
          <img src={imgSrc} alt={property.title} loading="lazy" />
        </Link>
        <div className="property-card-badges">
          {String(property.listingStatus).toUpperCase() === 'SOLD' && (
            <span className="badge badge-danger">SOLD</span>
          )}
          <span className="badge badge-gold">FOR SALE</span>
          {property.propertyType && <StatusBadge status={property.propertyType} />}
          {property.verificationStatus === 'APPROVED' && (
            <span className="badge badge-success">VERIFIED</span>
          )}
        </div>
        {onToggleFavorite && (
          <button
            type="button"
            className={`property-fav-btn ${isFavorite ? 'saved' : ''}`}
            onClick={(e) => { e.stopPropagation(); onToggleFavorite(property.id, isFavorite); }}
            aria-label={isFavorite ? 'Remove from favorites' : 'Save to favorites'}
            title={isFavorite ? 'Remove from favorites' : 'Save to favorites'}
          >
            <Heart size={16} fill={isFavorite ? 'currentColor' : 'none'} />
          </button>
        )}
      </div>
      <div className="property-card-body">
        <div className="property-price tabular-nums">{formatMoney(property.price, property.currency)}</div>
        <Link
          to={`/properties/${property.id}`}
          onClick={(e) => e.stopPropagation()}
          className="property-card-title"
        >
          {property.title}
        </Link>
        <div className="property-card-location">
          <MapPin size={14} style={{ flexShrink: 0 }} />
          <span>{[property.neighborhood, property.subCity, property.city].filter(Boolean).join(', ')}</span>
        </div>
        <div className="property-meta tabular-nums" style={{ marginTop: 'auto', paddingTop: '8px', justifyContent: 'space-between', alignItems: 'center' }}>
          <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
            {property.bedrooms != null && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                <BedDouble size={14} /> {property.bedrooms} bd
              </span>
            )}
            {property.bathrooms != null && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                <Bath size={14} /> {property.bathrooms} ba
              </span>
            )}
            {property.areaSize != null && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                <Maximize2 size={14} /> {property.areaSize} {property.areaUnit}
              </span>
            )}
            {property.price > 0 && property.areaSize > 0 && (
              <span style={{ fontSize: '0.78rem', color: 'var(--color-text-muted)' }}>
                {Math.round(Number(property.price) / Number(property.areaSize)).toLocaleString()} {property.currency || 'ETB'}/m²
              </span>
            )}
          </div>
          {onSelect && (
            <span style={{ fontSize: '0.78rem', fontWeight: 600, color: hasCoords ? 'var(--color-blue)' : 'var(--color-text-muted)' }}>
              {hasCoords ? 'Show on map' : 'No pin'}
            </span>
          )}
        </div>
      </div>
    </article>
  );
}
