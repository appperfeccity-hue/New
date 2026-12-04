package com.perfeccity.wallcraft.design.internal.geometry;

import java.util.List;

/** The candidate geometry was rejected; nothing was released (GR-80). */
public class GeometryRejectedException extends RuntimeException {

    private final List<GeometryError> errors;

    public GeometryRejectedException(List<GeometryError> errors) {
        super("Candidate geometry rejected: " + errors);
        this.errors = List.copyOf(errors);
    }

    public List<GeometryError> errors() {
        return errors;
    }
}
