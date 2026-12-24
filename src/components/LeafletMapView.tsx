import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import type { GeoPoint, HazardReport, RouteAlternative } from '../types';
import { getHazardCategory } from '../data/catalog';

interface LeafletMapViewProps {
  center: GeoPoint;
  zoom: number;
  userGpsLocation?: GeoPoint | null;
  startLocation?: GeoPoint | null;
  destinationLocation?: GeoPoint | null;
  routes?: RouteAlternative[];
  selectedRouteIndex?: number;
  hazards?: HazardReport[];
  showOsmTiles?: boolean;
  showTrafficOverlay?: boolean;
  pickerMode?: boolean;
  onViewportChanged?: (center: GeoPoint, zoom: number) => void;
  onMapClick?: (point: GeoPoint) => void;
  className?: string;
}

export const LeafletMapView: React.FC<LeafletMapViewProps> = ({
  center,
  zoom,
  userGpsLocation = null,
  startLocation = null,
  destinationLocation = null,
  routes = [],
  selectedRouteIndex = 0,
  hazards = [],
  showOsmTiles = true,
  showTrafficOverlay = false,
  pickerMode = false,
  onViewportChanged,
  onMapClick,
  className = '',
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const tileLayerRef = useRef<L.TileLayer | null>(null);
  const overlayLayerRef = useRef<L.LayerGroup | null>(null);
  const lastProgrammaticRef = useRef<string>('');
  const onViewportRef = useRef(onViewportChanged);
  const onClickRef = useRef(onMapClick);
  onViewportRef.current = onViewportChanged;
  onClickRef.current = onMapClick;

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const map = L.map(containerRef.current, {
      center: [center.latitude, center.longitude],
      zoom,
      zoomControl: false,
      attributionControl: true,
    });

    const tiles = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap contributors',
    });
    if (showOsmTiles) {
      tiles.addTo(map);
    }

    const overlay = L.layerGroup().addTo(map);

    map.on('moveend zoomend', () => {
      const c = map.getCenter();
      const z = map.getZoom();
      const key = `${c.lat.toFixed(4)}_${c.lng.toFixed(4)}_${z}`;
      lastProgrammaticRef.current = key;
      onViewportRef.current?.({ latitude: c.lat, longitude: c.lng }, z);
    });

    map.on('click', (e: L.LeafletMouseEvent) => {
      onClickRef.current?.({ latitude: e.latlng.lat, longitude: e.latlng.lng });
    });

    mapRef.current = map;
    tileLayerRef.current = tiles;
    overlayLayerRef.current = overlay;

    // Ensure proper size after mount transitions
    const t = window.setTimeout(() => map.invalidateSize(), 150);

    return () => {
      window.clearTimeout(t);
      map.remove();
      mapRef.current = null;
      tileLayerRef.current = null;
      overlayLayerRef.current = null;
    };
  }, []);

  // Toggle OSM tile layer
  useEffect(() => {
    const map = mapRef.current;
    const tiles = tileLayerRef.current;
    if (!map || !tiles) return;
    if (showOsmTiles) {
      if (!map.hasLayer(tiles)) tiles.addTo(map);
    } else {
      if (map.hasLayer(tiles)) map.removeLayer(tiles);
    }
  }, [showOsmTiles]);

  // Sync external center/zoom changes
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    const key = `${center.latitude.toFixed(4)}_${center.longitude.toFixed(4)}_${Math.round(zoom)}`;
    if (key === lastProgrammaticRef.current) return;
    lastProgrammaticRef.current = key;
    map.setView([center.latitude, center.longitude], zoom, { animate: true });
  }, [center.latitude, center.longitude, zoom]);

  // Render routes, pins, GPS dot, and hazards
  useEffect(() => {
    const map = mapRef.current;
    const layer = overlayLayerRef.current;
    if (!map || !layer) return;
    layer.clearLayers();

    // Subtle traffic indicator corridors when live traffic is toggled on
    if (showTrafficOverlay && routes.length === 0) {
      const sampleCorridors: Array<[number, number][][]> = [];
      void sampleCorridors;
    }

    // Draw alternative routes first
    routes.forEach((route, idx) => {
      if (idx === selectedRouteIndex || route.geometry.length < 2) return;
      const latlngs = route.geometry.map((p) => [p.latitude, p.longitude] as [number, number]);
      L.polyline(latlngs, {
        color: '#64748B',
        weight: 5,
        opacity: 0.65,
        dashArray: '8 6',
      }).addTo(layer);
    });

    // Draw selected route on top
    const selected = routes[selectedRouteIndex];
    if (selected && selected.geometry.length >= 2) {
      const latlngs = selected.geometry.map((p) => [p.latitude, p.longitude] as [number, number]);
      L.polyline(latlngs, {
        color: '#092C64',
        weight: 9,
        opacity: 0.25,
      }).addTo(layer);
      L.polyline(latlngs, {
        color: '#005BDB',
        weight: 6,
        opacity: 0.95,
      }).addTo(layer);
    }

    // Fit bounds when routes change
    if (selected && selected.geometry.length >= 2) {
      const bounds = L.latLngBounds(
        selected.geometry.map((p) => [p.latitude, p.longitude] as [number, number])
      );
      map.fitBounds(bounds, { padding: [48, 48], maxZoom: 15 });
    }

    // User GPS marker
    if (userGpsLocation) {
      const gpsIcon = L.divIcon({
        className: 'cr-gps-dot',
        html: `<div style="position:relative;width:22px;height:22px;">
          <div style="position:absolute;inset:0;border-radius:9999px;background:rgba(0,91,219,0.22);"></div>
          <div style="position:absolute;inset:4px;border-radius:9999px;background:#005BDB;border:2.5px solid #fff;box-shadow:0 2px 6px rgba(0,0,0,0.25);"></div>
        </div>`,
        iconSize: [22, 22],
        iconAnchor: [11, 11],
      });
      L.marker([userGpsLocation.latitude, userGpsLocation.longitude], { icon: gpsIcon })
        .bindTooltip('Your location')
        .addTo(layer);
    }

    // Start marker
    if (startLocation) {
      const startIcon = L.divIcon({
        className: 'cr-start-pin',
        html: `<div style="width:18px;height:18px;border-radius:9999px;background:#1E8E3E;border:3px solid #fff;box-shadow:0 2px 8px rgba(0,0,0,0.3);"></div>`,
        iconSize: [18, 18],
        iconAnchor: [9, 9],
      });
      L.marker([startLocation.latitude, startLocation.longitude], { icon: startIcon })
        .bindTooltip('Start')
        .addTo(layer);
    }

    // Destination marker
    if (destinationLocation) {
      const destIcon = L.divIcon({
        className: 'cr-dest-pin',
        html: `<div style="width:26px;height:26px;border-radius:9999px 9999px 9999px 0;transform:rotate(-45deg);background:#D93025;border:3px solid #fff;box-shadow:0 3px 10px rgba(0,0,0,0.32);"></div>`,
        iconSize: [26, 26],
        iconAnchor: [13, 24],
      });
      L.marker([destinationLocation.latitude, destinationLocation.longitude], { icon: destIcon })
        .bindTooltip('Destination')
        .addTo(layer);
    }

    // Community hazard markers
    hazards.forEach((h) => {
      if (h.latitude == null || h.longitude == null) return;
      const cat = getHazardCategory(h.hazardType);
      const hazardIcon = L.divIcon({
        className: 'cr-hazard-pin',
        html: `<div style="width:24px;height:24px;border-radius:8px;background:${cat.color};border:2px solid #fff;color:#fff;font-weight:700;font-size:12px;display:flex;align-items:center;justify-content:center;box-shadow:0 2px 6px rgba(0,0,0,0.28);">!</div>`,
        iconSize: [24, 24],
        iconAnchor: [12, 12],
      });
      L.marker([h.latitude, h.longitude], { icon: hazardIcon })
        .bindPopup(
          `<div style="font-size:12px;"><strong>${cat.label}</strong><br/>${h.locationName || 'Reported location'}</div>`
        )
        .addTo(layer);
    });
  }, [routes, selectedRouteIndex, userGpsLocation, startLocation, destinationLocation, hazards, showTrafficOverlay]);

  return (
    <div className={`relative w-full h-full overflow-hidden ${className}`}>
      <div ref={containerRef} className="w-full h-full z-0" />
      {!showOsmTiles && (
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(#cbd5e1_1px,transparent_1px)] dark:bg-[radial-gradient(#334155_1px,transparent_1px)] [background-size:24px_24px] opacity-60 z-[1]" />
      )}
      {pickerMode && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center z-[400]">
          <div className="-translate-y-4 flex flex-col items-center">
            <div className="w-8 h-8 rounded-full bg-[#005BDB] border-4 border-white shadow-lg flex items-center justify-center">
              <div className="w-2 h-2 rounded-full bg-white" />
            </div>
            <div className="w-0.5 h-3 bg-[#092C64]" />
            <div className="w-3 h-1 rounded-full bg-[#092C64]/30" />
          </div>
        </div>
      )}
    </div>
  );
};
