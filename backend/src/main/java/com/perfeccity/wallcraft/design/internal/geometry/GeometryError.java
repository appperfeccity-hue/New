package com.perfeccity.wallcraft.design.internal.geometry;

/** One validation error, tagged with the canonical pipeline stage (1–18) that detected it. */
public record GeometryError(int stage, String code, String message) {
}
