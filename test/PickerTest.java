package es.biobuddi.fillet;

import java.time.Instant;
import java.util.List;

class PickerTest {

    public static void main(String[] arguments) {
        var north = new Place("north", "", "", 35.0003, -78.0);
        var south = new Place("south", "", "", 34.9998, -78.0);
        var far = new Place("far", "", "", 35.01, -78.0);
        var places = List.of(north, south, far);
        var picker = new Picker();
        var start = Instant.parse("2026-12-04T12:00:00Z");
        // Standing still: nearest
        assert picker.pick(places, 35.0, -78.0, 0, 0, start) == south;
        // Held for 10 seconds even after walking north
        assert picker.pick(places, 35.0002, -78.0, 1.4, 0, start.plusSeconds(9)) == south;
        // Then the nearest not shown recently
        assert picker.pick(places, 35.0, -78.0, 0, 0, start.plusSeconds(10)) == north;
        // Both resting: hold north while in range
        assert picker.pick(places, 35.0, -78.0, 0, 0, start.plusSeconds(30)) == north;
        // Rested: driving north at 20 m/s looks 100 meters ahead, past south
        assert picker.pick(places, 34.9998, -78.0, 20, 0, start.plusSeconds(130)) == north;
        assert new Picker().pick(places, 34.9998, -78.0, 0, 0, start) == south;
        // Out of range of everything: nothing
        assert new Picker().pick(places, 36.0, -78.0, 0, 0, start) == null;
    }
}
