-- Índices únicos parciales para PostgreSQL (complementan el esquema generado por JPA/Hibernate).
-- Sus nombres coinciden con los manejados en GlobalExceptionHandler.resolverMensajeIntegridad().

-- RN-01: Una placa solo puede tener un ticket abierto (ACTIVO, PAGADO o RELIQUIDACION) a la vez.
CREATE UNIQUE INDEX IF NOT EXISTS uq_vehiculo_ticket_abierto
    ON tickets (vehiculo_placa)
    WHERE estado IN ('ACTIVO', 'PAGADO', 'RELIQUIDACION');

-- RN-09: Una celda solo puede estar asignada a un ticket abierto a la vez.
CREATE UNIQUE INDEX IF NOT EXISTS uq_celda_ticket_abierto
    ON tickets (celda_id)
    WHERE estado IN ('ACTIVO', 'PAGADO', 'RELIQUIDACION');

-- RN-15 / RN-21: Solo puede existir una tarifa activa por tipo de vehículo.
CREATE UNIQUE INDEX IF NOT EXISTS uq_tarifa_activa_por_tipo
    ON tarifas (tipo_vehiculo)
    WHERE activa = true;

-- CU-06: Un ticket solo puede tener una reliquidación pendiente de pago a la vez.
CREATE UNIQUE INDEX IF NOT EXISTS uq_reliquidacion_pendiente_por_ticket
    ON reliquidaciones (ticket_id)
    WHERE estado = 'PENDIENTE';
