"use client";
import "leaflet/dist/leaflet.css";
import type { LayerGroup, Map as LeafletMap } from "leaflet";
import { useEffect, useRef, useState } from "react";

export type Pin = { id: string; lat: number; lng: number; count: number; label: string; mine: boolean };

type L = typeof import("leaflet");

/** Campus pins only. Leaflet touches `window`, so it loads after mount. */
export function CampusMap({ pins, selected, onSelect, label }: {
  pins: Pin[]; selected: string | null; onSelect: (id: string) => void; label: string;
}) {
  const el = useRef<HTMLDivElement>(null);
  const lib = useRef<L | null>(null);
  const map = useRef<LeafletMap | null>(null);
  const layer = useRef<LayerGroup | null>(null);
  const select = useRef(onSelect);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    select.current = onSelect;
  }, [onSelect]);

  useEffect(() => {
    let gone = false;
    import("leaflet").then((m) => {
      const Lf = ((m as unknown as { default?: L }).default ?? m) as L;
      if (gone || !el.current || map.current) return;
      lib.current = Lf;
      map.current = Lf.map(el.current, { scrollWheelZoom: false }).setView([4.2, 108], 5);
      // shortcut: OpenStreetMap's public tiles are for light use only; move to a tile provider with a key before launch.
      Lf.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 18,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
      }).addTo(map.current);
      layer.current = Lf.layerGroup().addTo(map.current);
      setReady(true);
    });
    return () => {
      gone = true;
      map.current?.remove();
      map.current = null;
    };
  }, []);

  useEffect(() => {
    const Lf = lib.current, m = map.current, g = layer.current;
    if (!ready || !Lf || !m || !g) return;
    g.clearLayers();
    for (const p of pins) {
      const cls = `pin${p.mine ? " pin-me" : ""}${p.id === selected ? " pin-sel" : ""}`;
      Lf.marker([p.lat, p.lng], {
        icon: Lf.divIcon({ className: "", html: `<span class="${cls}">${p.count || ""}</span>`, iconSize: [36, 36], iconAnchor: [18, 18] }),
        title: p.label,
        alt: p.label,
        keyboard: true,
      }).on("click", () => select.current(p.id)).addTo(g);
    }
    if (pins.length) m.fitBounds(Lf.latLngBounds(pins.map((p) => [p.lat, p.lng] as [number, number])), { padding: [40, 40], maxZoom: 12 });
  }, [ready, pins, selected]);

  return <div ref={el} role="region" aria-label={label} className="z-0 h-72 overflow-hidden rounded-[var(--radius-card,20px)] bg-line" />;
}
