ALTER TABLE planta_cargos ADD COLUMN IF NOT EXISTS fecha_desde date;
ALTER TABLE planta_cargos ADD COLUMN IF NOT EXISTS fecha_hasta date;
ALTER TABLE planta_cargos ADD COLUMN IF NOT EXISTS fecha_licencia_transitoria date;
ALTER TABLE planta_cargos ADD COLUMN IF NOT EXISTS fecha_suspension date;

ALTER TABLE planta_cargos DROP CONSTRAINT IF EXISTS planta_cargos_estado_vigente_id_check;
ALTER TABLE planta_cargos
    ADD CONSTRAINT planta_cargos_estado_vigente_id_check
    CHECK (estado_vigente_id >= 0 AND estado_vigente_id <= 4);

ALTER TABLE historia_planta DROP CONSTRAINT IF EXISTS historia_planta_estado_planta_check;
ALTER TABLE historia_planta
    ADD CONSTRAINT historia_planta_estado_planta_check
    CHECK (estado_planta >= 0 AND estado_planta <= 4);
