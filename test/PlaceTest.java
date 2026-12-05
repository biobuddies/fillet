package es.biobuddi.fillet;

import java.util.List;
import java.util.Map;

class PlaceTest {

    public static void main(String[] arguments) {
        var places = Place.from(
            List.of(
                Map.of(
                    "Number",
                    "2909",
                    "Street",
                    "Glen Burnie Dr",
                    "Names",
                    "Covingtons",
                    "Kids",
                    "Ava (7)",
                    "Notes",
                    "Met"
                ),
                Map.of(
                    "Title",
                    "Bench",
                    "Artist",
                    "Park",
                    "Latitude",
                    "35.8",
                    "Longitude",
                    "-78.7"
                ),
                Map.of("Number", "1", "Street", "Unlocated Rd")
            ),
            Map.of("2909 Glen Burnie Dr", new double[] { 35.8226, -78.6938 })
        );
        assert places.equals(
            List.of(
                new Place("Covingtons", "2909 Glen Burnie Dr", "Ava (7) · Met", 35.8226, -78.6938),
                new Place("Bench", "Park", "", 35.8, -78.7)
            )
        );
        var home = places.get(0);
        assert Math.abs(home.meters(35.8226 - 0.0009, -78.6938) - 100) < 1;
        // Standing south of home: heading north sees it ahead, east sees it left
        assert home.arrow(35.8216, -78.6938, 0).equals("^");
        assert home.arrow(35.8216, -78.6938, 90).equals("<");
        assert home.arrow(35.8216, -78.6938, 180).equals("v");
        assert home.arrow(35.8216, -78.6938, 270).equals(">");
        assert home.arrow(35.8216, -78.6938, 359).equals("^");
    }
}
