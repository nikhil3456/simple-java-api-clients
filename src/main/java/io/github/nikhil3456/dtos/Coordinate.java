package io.github.nikhil3456.dtos;

import org.jetbrains.annotations.NotNull;

public record Coordinate(double latitude, double longitude) {
    @NotNull
    @Override
    public String toString() {
        return latitude + "," + longitude;
    }
}
