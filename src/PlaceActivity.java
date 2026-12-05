package es.biobuddi.fillet;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;

/** Import places from a pasted, picked, or shared CSV; locate them; start or stop announcing. */
public class PlaceActivity extends Activity {

    static String read(Context context) {
        try {
            var file = new File(context.getFilesDir(), "places.csv");
            return file.exists()
                ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)
                : "";
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Addresses already located by Geocoder, to latitude and longitude. */
    static synchronized Map<String, double[]> located(Context context) {
        var properties = new Properties();
        try (
            var stream = new FileInputStream(new File(context.getFilesDir(), "located.properties"))
        ) {
            properties.load(stream);
        } catch (IOException exception) {
            return Map.of();
        }
        return properties
            .stringPropertyNames()
            .stream()
            .collect(
                Collectors.toMap(
                    address -> address,
                    address ->
                        List.of(properties.getProperty(address).split(","))
                            .stream()
                            .mapToDouble(Double::parseDouble)
                            .toArray()
                )
            );
    }

    static synchronized void locate(Context context, String address, Address result) {
        var properties = new Properties();
        var file = new File(context.getFilesDir(), "located.properties");
        try {
            if (file.exists()) {
                try (var stream = new FileInputStream(file)) {
                    properties.load(stream);
                }
            }
            properties.setProperty(address, result.getLatitude() + "," + result.getLongitude());
            try (var stream = new FileOutputStream(file)) {
                properties.store(stream, null);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private final Runnable refresh = this::refresh;
    private TextView diagnostics;
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Diagnostics.catchCrashes(this);
        String version;
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException exception) {
            version = exception.toString();
        }
        Diagnostics.log(
            this,
            "Opened " +
                version +
                "; Geocoder " +
                (Geocoder.isPresent() ? "present" : "missing") +
                ", GPS " +
                (getSystemService(LocationManager.class).isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
                    ? "on"
                    : "off")
        );
        requestPermissions(new String[] { Manifest.permission.ACCESS_FINE_LOCATION }, 0);
        status = new TextView(this);
        var paste = new EditText(this);
        paste.setHint("Paste CSV with Title, Artist, Album, and Latitude and Longitude or Address");
        paste.setMinLines(4);
        var layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setOrientation(LinearLayout.VERTICAL);
        // dup origin/bluetooth-metadata-inputs src/MetadataActivity.java:49 onCreate()
        // Android 15 draws edge to edge, under the status bar, so pad by system bar insets
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.ime() | WindowInsets.Type.systemBars());
            view.setPadding(bars.left + 48, bars.top + 48, bars.right + 48, bars.bottom + 48); // px
            return WindowInsets.CONSUMED;
        });
        var heading = new TextView(this);
        heading.setText("Fillet " + version);
        layout.addView(heading);
        layout.addView(status);
        layout.addView(paste);
        layout.addView(button("Import pasted CSV", () -> load(paste.getText().toString())));
        layout.addView(
            button("Open CSV file", () ->
                startActivityForResult(
                    new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*")
                        .putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
                            "text/csv",
                            "text/comma-separated-values",
                            "text/plain",
                        }),
                    0
                )
            )
        );
        layout.addView(
            button("Start", () -> startForegroundService(new Intent(this, PlaceService.class)))
        );
        layout.addView(button("Stop", () -> stopService(new Intent(this, PlaceService.class))));
        layout.addView(
            button("Copy diagnostics", () ->
                getSystemService(ClipboardManager.class).setPrimaryClip(
                    ClipData.newPlainText(
                        "Fillet diagnostics",
                        String.join("\n", Diagnostics.read(this))
                    )
                )
            )
        );
        layout.addView(
            button("Share diagnostics", () ->
                startActivity(
                    Intent.createChooser(
                        new Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, String.join("\n", Diagnostics.read(this))),
                        "Share diagnostics"
                    )
                )
            )
        );
        diagnostics = new TextView(this);
        diagnostics.setTextIsSelectable(true);
        diagnostics.setTypeface(Typeface.MONOSPACE);
        layout.addView(diagnostics);
        var scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        setContentView(scroll);
        Optional.ofNullable(
            getIntent().<Uri>getParcelableExtra(Intent.EXTRA_STREAM, Uri.class)
        ).ifPresentOrElse(this::load, () -> load(read(this)));
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        Diagnostics.log(
            this,
            "Location permission " + (results.length > 0 && results[0] == 0 ? "granted" : "denied")
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onPause() {
        diagnostics.removeCallbacks(refresh);
        super.onPause();
    }

    /** Newest events first, refreshed every second while visible. */
    private void refresh() {
        var lines = new ArrayList<>(Diagnostics.read(this));
        Collections.reverse(lines);
        diagnostics.setText(String.join("\n", lines.subList(0, Math.min(30, lines.size()))));
        diagnostics.postDelayed(refresh, 1000); // milliseconds
    }

    private Button button(String label, Runnable action) {
        var button = new Button(this);
        button.setText(label);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (result == RESULT_OK) {
            load(data.getData());
        }
    }

    private void load(Uri uri) {
        try (var stream = getContentResolver().openInputStream(uri)) {
            load(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            status.setText(exception.toString());
        }
    }

    private void load(String csv) {
        try {
            Files.write(
                new File(getFilesDir(), "places.csv").toPath(),
                csv.getBytes(StandardCharsets.UTF_8)
            );
        } catch (IOException exception) {
            status.setText(exception.toString());
            return;
        }
        var rows = Csv.parse(csv);
        var located = located(this);
        Diagnostics.log(this, "Loaded " + rows.size() + " rows");
        locate(
            rows,
            rows
                .stream()
                .map(Place::address)
                .filter(address -> !located.containsKey(address))
                .distinct()
                .collect(Collectors.toList()),
            0
        );
    }

    /** Geocode one address at a time, biased to within about 20 km of the last fix. */
    private void locate(List<Map<String, String>> rows, List<String> missing, int index) {
        var count = Place.from(rows, located(this)).size();
        status.post(() ->
            status.setText(
                count +
                    " of " +
                    rows.size() +
                    " located" +
                    (index < missing.size() ? ", locating " + missing.get(index) : "")
            )
        );
        if (index == missing.size()) {
            Diagnostics.log(this, count + " of " + rows.size() + " located");
            return;
        }
        var near =
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == 0
                ? getSystemService(LocationManager.class).getLastKnownLocation(
                      LocationManager.FUSED_PROVIDER
                  )
                : null;
        var degrees = near == null ? 180 : 0.2;
        var latitude = near == null ? 0 : near.getLatitude();
        var longitude = near == null ? 0 : near.getLongitude();
        new Geocoder(this).getFromLocationName(
            missing.get(index),
            1,
            Math.max(latitude - degrees, -90),
            longitude - degrees,
            Math.min(latitude + degrees, 90),
            longitude + degrees,
            new Geocoder.GeocodeListener() {
                @Override
                public void onGeocode(List<Address> results) {
                    if (results.isEmpty()) {
                        Diagnostics.log(PlaceActivity.this, "No match: " + missing.get(index));
                    } else {
                        locate(PlaceActivity.this, missing.get(index), results.get(0));
                    }
                    locate(rows, missing, index + 1);
                }

                @Override
                public void onError(String message) {
                    Diagnostics.log(
                        PlaceActivity.this,
                        "Geocoder error: " + missing.get(index) + ": " + message
                    );
                    locate(rows, missing, index + 1);
                }
            }
        );
    }
}
