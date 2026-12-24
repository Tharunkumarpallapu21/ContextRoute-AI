import { useEffect, useRef } from 'react';
import L from 'leaflet';
import { GeoPoint, getHazardMeta, HazardReport, RouteAlternative } from '../types/models';

interface ContextRouteMapProps {
  center: GeoPoint;
  zoom: number;
  userGpsLocation?: GeoPoint | null;
  startLocation?: GeoPoint | null;
  destinationLocation?: GeoPoint | null;
  routes?: RouteAlternative[];
  selectedRouteIndex?: number;
  hazards?: HazardReport[];
  showOsmTiles?: boolean;
  isPickerMode?: boolean;
  zoomInTrigger?: number;
  zoomOutTrigger?: number;
  recenterTrigger?: number;
  onViewportChanged?: (center: GeoPoint, zoom: number) => void;
  onSelectRoute?: (index: number) => void;
  className?: string;
}

export function ContextRouteMap({
  center,
  zoom,
  userGpsLocation,
  startLocation,
  destinationLocation,
  routes = [],
  selectedRouteIndex = 0,
  hazards = [],
  showOsmTiles = true,
  isPickerMode = false,
  zoomInTrigger = 0,
  zoomOutTrigger = 0,
  recenterTrigger = 0,
  onViewportChanged,
  onSelectRoute,
  className = 'w-full h-full',
}: ContextRouteMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const tileLayerRef = useRef<L.TileLayer | null>(null);
  const overlayLayerRef = useRef<L.LayerGroup | null>(null);
  const lastFitRouteIdRef = useRef<string>('');
  const onViewportRef = useRef(onViewportChanged);
  const onSelectRouteRef = useRef(onSelectRoute);

  onViewportRef.current = onViewportChanged;
  onSelectRouteRef.current = onSelectRoute;

  // Initialize Leaflet map once
  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;
    const map = L.map(containerRef.current, {
      center: [center.latitude, center.longitude],
      zoom,
      zoomControl: false,
      attributionControl: true,
    });

    tileLayerRef.current = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '© OpenStreetMap contributors',
      maxZoom: 19,
    });
    if (showOsmTiles) {
      tileLayerRef.current.addTo(map);
    }

    overlayLayerRef.current = L.layerGroup().addTo(map);

    map.on('moveend', () => {
      const c = map.getCenter();
      onViewportRef.current?.({ latitude: c.lat, longitude: c.lng }, map.getZoom());
    });

    mapRef.current = map;

    setTimeout(() => map.invalidateSize(), 150);

    return () => {
      map.remove();
      mapRef.current = null;
      tileLayerRef.current = null;
      overlayLayerRef.current = null;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Toggle OSM tile layer
  useEffect(() => {
    const map = mapRef.current;
    const tiles = tileLayerRef.current;
    if (!map || !tiles) return;
    if (showOsmTiles && !map.hasLayer(tiles)) {
      tiles.addTo(map);
    } else if (!showOsmTiles && map.hasLayer(tiles)) {
      map.removeLayer(tiles);
    }
  }, [showOsmTiles]);

  // Zoom / Recenter triggers
  useEffect(() => {
    if (zoomInTrigger > 0) mapRef.current?.zoomIn();
  }, [zoomInTrigger]);

  useEffect(() => {
    if (zoomOutTrigger > 0) mapRef.current?.zoomOut();
  }, [zoomOutTrigger]);

  useEffect(() => {
    if (recenterTrigger > 0 && mapRef.current) {
      const target = userGpsLocation ?? center;
      mapRef.current.setView([target.latitude, target.longitude], Math.max(zoom, 13), {
        animate: true,
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [recenterTrigger]);

  // Render overlays: routes, markers, hazards
  useEffect(() => {
    const map = mapRef.current;
    const group = overlayLayerRef.current;
    if (!map || !group) return;

    group.clearLayers();

    // Unselected routes first
    routes.forEach((route, idx) => {
      if (idx === selectedRouteIndex || route.geometry.length < 2) return;
      const latlngs = route.geometry.map((p) => [p.latitude, p.longitude] as [number, number]);
      const poly = L.polyline(latlngs, {
        color: '#80868b',
        weight: 5,
        opacity: 0.65,
      });
      poly.on('click', () => onSelectRouteRef.current?.(idx));
      poly.addTo(group);
    });

    // Selected route on top
    const selected = routes[selectedRouteIndex];
    if (selected && selected.geometry.length >= 2) {
      const latlngs = selected.geometry.map((p) => [p.latitude, p.longitude] as [number, number]);
      L.polyline(latlngs, {
        color: '#0b3b8c',
        weight: 9,
        opacity: 0.35,
      }).addTo(group);
      L.polyline(latlngs, {
        color: '#1a73e8',
        weight: 5.5,
        opacity: 0.95,
      }).addTo(group);

      if (lastFitRouteIdRef.current !== selected.routeId) {
        lastFitRouteIdRef.current = selected.routeId;
        const bounds = L.latLngBounds(latlngs);
        map.fitBounds(bounds, { padding: [36, 36] });
      }
    } else if (routes.length === 0) {
      lastFitRouteIdRef.current = '';
    }

    // Start marker
    if (startLocation && !isPickerMode) {
      L.circleMarker([startLocation.latitude, startLocation.longitude], {
        radius: 8,
        fillColor: '#16a34a',
        fillOpacity: 1,
        color: '#ffffff',
        weight: 2.5,
      })
        .bindTooltip('Start', { direction: 'top' })
        .addTo(group);
    }

    // Destination marker
    if (destinationLocation && !isPickerMode) {
      const destIcon = L.divIcon({
        className: '',
        html: `<div style="width:24px;height:24px;border-radius:999px;background:#d32f2f;border:3px solid #fff;box-shadow:0 2px 6px rgba(0,0,0,0.35);"></div>`,
        iconSize: [24, 24],
        iconAnchor: [12, 12],
      });
      L.marker([destinationLocation.latitude, destinationLocation.longitude], { icon: destIcon })
        .bindTooltip('Destination', { direction: 'top' })
        .addTo(group);
    }

    // User GPS dot
    if (userGpsLocation) {
      L.circleMarker([userGpsLocation.latitude, userGpsLocation.longitude], {
        radius: 16,
        fillColor: '#1a73e8',
        fillOpacity: 0.16,
        stroke: false,
      }).addTo(group);
      L.circleMarker([userGpsLocation.latitude, userGpsLocation.longitude], {
        radius: 7,
        fillColor: '#1a73e8',
        fillOpacity: 1,
        color: '#ffffff',
        weight: 2.5,
      })
        .bindTooltip('Your location', { direction: 'top' })
        .addTo(group);
    }

    // Hazards
    hazards.forEach((h) => {
      if (h.latitude == null || h.longitude == null) return;
      const meta = getHazardMeta(h.hazardType);
      const color = meta.severity === 'HIGH_RISK' ? '#d32f2f' : '#f59e0b';
      const icon = L.divIcon({
        className: '',
        html: `<div style="width:18px;height:18px;border-radius:999px;background:${color};border:2px solid #fff;box-shadow:0 1px 4px rgba(0,0,0,0.35);display:flex;align-items:center;justify-content:center;color:#fff;font-size:10px;font-weight:700;">!</div>`,
        iconSize: [18, 18],
        iconAnchor: [9, 9],
      });
      L.marker([h.latitude, h.longitude], { icon })
        .bindTooltip(`${meta.label}${h.locationName ? ` • ${h.locationName}` : ''}`, { direction: 'top' })
        .addTo(group);
    });
  }, [routes, selectedRouteIndex, startLocation, destinationLocation, userGpsLocation, hazards, isPickerMode]);

  return (
    <div className={`relative overflow-hidden ${className}`}>
      <div ref={containerRef} className="w-full h-full" />
      {!showOsmTiles && (
        <div className="pointer-events-none absolute top-2 left-2 rounded-md bg-white/90 dark:bg-[#0d1520]/90 border border-[#dde3ea] dark:border-[#28354a] px-2 py-1 text-[11px] text-[#5f6368] dark:text-[#bdc1c6]">
          OSM tiles hidden — enable in Settings
        </div>
      )}
      {isPickerMode && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center z-10">
          <div className="-translate-y-4 flex flex-col items-center">
            <div className="w-7 h-7 rounded-full bg-[#1a73e8] border-[3px] border-white shadow-lg flex items-center justify-center">
              <div className="w-2 h-2 rounded-full bg-white" />
            </div>
            <div className="w-0.5 h-3 bg-[#1a73e8]" />
            <div className="w-2.5 h-1 rounded-full bg-black/25" />
          </div>
        </div>
      )}
    </div>
  );
}
