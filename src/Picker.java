package es.biobuddi.fillet;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Show the place nearest where you will be, holding each a while and resting recent ones. */
final class Picker {

    static final Duration HOLD = Duration.ofSeconds(10);
    static final double RANGE = 100; // meters
    static final Duration REST = Duration.ofMinutes(2);

    private final Map<Place, Instant> shown = new HashMap<>();
    private Place current;

    /** Speed in meters per second; heading in degrees clockwise of north. */
    Place pick(
        List<Place> places,
        double latitude,
        double longitude,
        double speed,
        double heading,
        Instant now
    ) {
        if (current != null && now.isBefore(shown.get(current).plus(HOLD))) {
            return current;
        }
        var ahead = (speed * HOLD.toSeconds()) / 2 / Place.EARTH_RADIUS; // radians
        var aheadLatitude = latitude + Math.toDegrees(ahead * Math.cos(Math.toRadians(heading)));
        var aheadLongitude =
            longitude +
            Math.toDegrees(
                (ahead * Math.sin(Math.toRadians(heading))) / Math.cos(Math.toRadians(latitude))
            );
        places
            .stream()
            .filter(
                place -> !shown.containsKey(place) || !now.isBefore(shown.get(place).plus(REST))
            )
            .filter(place -> place.meters(aheadLatitude, aheadLongitude) <= RANGE)
            .min(Comparator.comparingDouble(place -> place.meters(aheadLatitude, aheadLongitude)))
            .ifPresentOrElse(
                place -> {
                    current = place;
                    shown.put(place, now);
                },
                () -> {
                    if (current != null && current.meters(latitude, longitude) > RANGE) {
                        current = null;
                    }
                }
            );
        return current;
    }
}
