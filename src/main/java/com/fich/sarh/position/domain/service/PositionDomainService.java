package com.fich.sarh.position.domain.service;

import com.fich.sarh.position.domain.model.Position;
import com.fich.sarh.position.domain.model.PositionPointDeduction;
import lombok.extern.log4j.Log4j2;

import java.util.List;

@Log4j2
public class PositionDomainService {

    /**
     * Mantiene la firma histórica: descuenta de los cargos origen y devuelve la misma lista.
     * El cálculo completo, incluido el déficit a financiar por el rectorado, está en
     * {@link #calculatePositionDeduction}.
     */
    public List<Position> calculatePosition(List<Position> positions, Long amountPoint) {
        return calculatePositionDeduction(positions, amountPoint).originPositions();
    }

    /**
     * Reparte {@code amountPoint} entre los cargos origen y devuelve el faltante.
     * El déficit se escribe como porcentaje negativo en el último origen suprimido;
     * el cargo nuevo conserva el 100% de sus puntos.
     */
    public PositionPointDeduction calculatePositionDeduction(List<Position> positions, Long amountPoint) {
        if (positions == null) {
            return new PositionPointDeduction(null, 0L, 0L);
        }
        if (positions.isEmpty()) {
            return new PositionPointDeduction(positions, 0L, 0L);
        }

        long nominal = amountPoint == null ? 0L : amountPoint;
        long remainingToDeduct = nominal;

        for (Position originator : positions) {
            if (remainingToDeduct <= 0) {
                break;
            }

            long availablePoints = realPoints(originator);
            if (availablePoints <= 0) {
                continue;
            }

            if (remainingToDeduct >= availablePoints) {
                remainingToDeduct -= availablePoints;
                originator.setPointsAvailable(0L);
                log.info("Posición vaciada. Restante por descontar: {}", remainingToDeduct);
            } else {
                long pointsAfterDeduction = availablePoints - remainingToDeduct;
                long newPercent = toPercentage(pointsAfterDeduction,
                        originator.getPoint().getAmountPoint());
                originator.setPointsAvailable(newPercent);
                remainingToDeduct = 0L;
                log.info("Deducción parcial. Nuevo porcentaje: {}", newPercent);
                break;
            }
        }

        long shortfallPoints = Math.min(remainingToDeduct, nominal);
        long shortfallPercentage = 0L;

        if (shortfallPoints > 0) {
            // El déficit lo absorbe el último cargo origen, que queda suprimido.
            // El cargo nuevo conserva el 100% de sus puntos.
            Position lastOrigin = positions.get(positions.size() - 1);
            long lastOriginNominal = lastOrigin.getPoint() == null
                    ? 0L : lastOrigin.getPoint().getAmountPoint();
            shortfallPercentage = -toPercentage(shortfallPoints, lastOriginNominal);
            lastOrigin.setPointsAvailable(shortfallPercentage);
            log.info("Déficit asignado al último origen suprimido. Nuevo porcentaje: {}",
                    shortfallPercentage);
        }

        return new PositionPointDeduction(positions, shortfallPoints, shortfallPercentage);
    }

    /** Puntos reales disponibles, con el mismo criterio de visualización del frontend. */
    private long realPoints(Position position) {
        if (position == null || position.getPoint() == null || position.getPointsAvailable() == null) {
            return 0L;
        }
        return (long) Math.floor(position.getPoint().getAmountPoint()
                * position.getPointsAvailable() / 100.0);
    }

    private long toPercentage(long points, long nominal) {
        return nominal == 0L ? 0L : Math.round(points * 100.0 / nominal);
    }
}
