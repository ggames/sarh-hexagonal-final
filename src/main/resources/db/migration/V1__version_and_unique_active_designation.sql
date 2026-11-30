UPDATE cargos SET version = 0 WHERE version IS NULL;
ALTER TABLE cargos ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE cargos ALTER COLUMN version SET NOT NULL;

UPDATE planta_cargos SET version = 0 WHERE version IS NULL;
ALTER TABLE planta_cargos ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE planta_cargos ALTER COLUMN version SET NOT NULL;

CREATE UNIQUE INDEX ux_planta_cargos_agente_cargo_activo
ON planta_cargos (agente_id, cargo_id)
WHERE estado_vigente_id = 0 AND agente_id IS NOT NULL;
