package com.fich.sarh.position.domain.model;

import java.util.List;

/** Resultado del reparto de puntos entre los cargos origen y el cargo nuevo.
 *  {@code shortfallPercentage} es el porcentaje negativo aplicado al último origen. */
public record PositionPointDeduction(
        List<Position> originPositions,
        long shortfallPoints,
        long shortfallPercentage) {
}
