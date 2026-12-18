-- =============================================================================
-- Slice R0: Station Online Booking Flag (`bookable`)
-- Adds opt-in online booking capability flag to public.stations and enables it
-- initially for active EVsafe pilot stations with known port/slot capacity.
-- =============================================================================

ALTER TABLE public.stations
    ADD COLUMN IF NOT EXISTS bookable BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_stations_bookable
    ON public.stations (id)
    WHERE status = 'ACTIVE' AND bookable = true;

UPDATE public.stations s
SET bookable = true
FROM public.data_sources ds
WHERE s.data_source_id = ds.id
  AND s.status = 'ACTIVE'
  AND ds.name ILIKE '%EVsafe%'
  AND (
      EXISTS (
          SELECT 1
          FROM public.station_services ss
          JOIN public.charging_capabilities cc ON cc.station_service_id = ss.id
          WHERE ss.station_id = s.id
            AND cc.total_port_count > 0
      )
      OR EXISTS (
          SELECT 1
          FROM public.station_services ss
          JOIN public.swap_capabilities sc ON sc.station_service_id = ss.id
          WHERE ss.station_id = s.id
            AND sc.total_slot_count > 0
      )
  );
