package com.perfeccity.wallcraft.design.internal.template;

/** STRAIGHT: one rectangular Layout. L_CORNER: one rectangular Layout per wall face (GR-05, GR-06; Q-27h open). */
public enum WallType {
    STRAIGHT(1), L_CORNER(2);

    private final int layouts;

    WallType(int layouts) {
        this.layouts = layouts;
    }

    public int layouts() {
        return layouts;
    }
}
