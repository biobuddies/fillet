package es.biobuddi.fillet;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Coordinates with now-playing text; artist follows an arrow pointing the way. */
record Place(String title, String artist, String album, double latitude, double longitude) {
    static final double EARTH_RADIUS = 6_371_000; // meters

    static String address(Map<String, String> row) {
        return row.containsKey("Address")
            ? row.get("Address")
            : (row.getOrDefault("Number", "") + " " + row.getOrDefault("Street", "")).trim();
    }

    /**
     * Title, Artist, and Album columns default to Names, address, and Kids, Pets, and Notes.
     * Coordinates come from Latitude and Longitude columns, else from located addresses.
     */
    static List<Place> from(List<Map<String, String>> rows, Map<String, double[]> located) {
        return rows
            .stream()
            .map(row -> {
                var address = address(row);
                var coordinates =
                    row.getOrDefault("Latitude", "").isEmpty() ||
                    row.getOrDefault("Longitude", "").isEmpty()
                        ? located.get(address)
                        : new double[] {
                              Double.parseDouble(row.get("Latitude")),
                              Double.parseDouble(row.get("Longitude")),
                          };
                return coordinates == null
                    ? null
                    : new Place(
                          row.getOrDefault("Title", row.getOrDefault("Names", "")),
                          row.getOrDefault("Artist", address),
                          row.containsKey("Album")
                              ? row.get("Album")
                              : Stream.of("Kids", "Pets", "Notes")
                                    .map(row::get)
                                    .filter(value -> value != null && !value.isEmpty())
                                    .collect(Collectors.joining(" · ")),
                          coordinates[0],
                          coordinates[1]
                      );
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    /** Equirectangular approximation, plenty for a neighborhood. */
    double meters(double latitude, double longitude) {
        return Math.hypot(east(latitude, longitude), north(latitude)) * EARTH_RADIUS;
    }

    /** One of ^ > v < for ahead, right, behind, or left; heading in degrees clockwise of north. */
    String arrow(double latitude, double longitude, double heading) {
        var bearing = Math.toDegrees(Math.atan2(east(latitude, longitude), north(latitude)));
        return String.valueOf(
            "^>v<".charAt((int) Math.floorMod(Math.round(bearing - heading) + 45, 360L) / 90)
        );
    }

    private double east(double latitude, double longitude) {
        return Math.toRadians(this.longitude - longitude) * Math.cos(Math.toRadians(latitude));
    }

    private double north(double latitude) {
        return Math.toRadians(this.latitude - latitude);
    }
}
