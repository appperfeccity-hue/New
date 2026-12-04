package com.perfeccity.wallcraft.design.internal.geometry.dxf;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;

import java.util.List;

/** Parsed DXF content: source unit and entities. Unsupported entity kinds are listed but not selectable. */
public record DxfDocument(GeometryInput.SourceUnit unit, boolean unitDeclared, List<DxfEntity> entities) {

    public DxfDocument {
        entities = List.copyOf(entities);
    }

    /**
     * @param primitive the engine primitive, or null when the entity kind is unsupported (GR-31)
     * @param bounds    [minX, minY, maxX, maxY] in source units, or null
     */
    public record DxfEntity(String id, String type, String layer, boolean supported,
                            GeometryInput.Primitive primitive, double[] bounds) {
    }
}
