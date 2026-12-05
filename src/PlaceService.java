package es.biobuddi.fillet;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.IBinder;
import java.time.Instant;
import java.util.List;

/** Announce nearby places as now-playing metadata for lock screens, watches, and cars. */
public class PlaceService extends Service implements LocationListener {

    private final Picker picker = new Picker();
    private double heading; // degrees clockwise of north
    private List<Place> places;
    private Instant logged = Instant.MIN;
    private String playing = "";
    private String shown = "";
    private MediaSession session;
    // Bluetooth and Android Auto follow the session whose app is producing audio
    private AudioTrack silence;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (session != null) {
            return START_NOT_STICKY;
        }
        Diagnostics.catchCrashes(this);
        places = Place.from(Csv.parse(PlaceActivity.read(this)), PlaceActivity.located(this));
        Diagnostics.log(this, "Started with " + places.size() + " located places");
        session = new MediaSession(this, "Places");
        session.setCallback(
            new MediaSession.Callback() {
                @Override
                public void onPause() {
                    Diagnostics.log(PlaceService.this, "Paused by media control");
                    stopSelf();
                }

                @Override
                public void onStop() {
                    Diagnostics.log(PlaceService.this, "Stopped by media control");
                    stopSelf();
                }
            }
        );
        session.setPlaybackState(
            new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_STOP)
                .setState(PlaybackState.STATE_PLAYING, 0, 0)
                .build()
        );
        session.setActive(true);
        show("Places", places.size() + " located", "Waiting for GPS");
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("places", "Places", NotificationManager.IMPORTANCE_LOW)
        );
        startForeground(
            1,
            new Notification.Builder(this, "places")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()))
                .build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION |
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        );
        var samples = 8000; // one second
        silence = new AudioTrack.Builder()
            .setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
            )
            .setAudioFormat(
                new AudioFormat.Builder()
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(samples)
                    .build()
            )
            .setBufferSizeInBytes(samples * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build();
        silence.write(new short[samples], 0, samples);
        silence.setLoopPoints(0, samples, -1);
        silence.play();
        Diagnostics.log(
            this,
            "Silent audio " +
                (silence.getPlayState() == AudioTrack.PLAYSTATE_PLAYING ? "playing" : "not playing")
        );
        getSystemService(LocationManager.class).requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            1000, // milliseconds
            0, // meters
            this
        );
        return START_NOT_STICKY;
    }

    @Override
    public void onLocationChanged(Location location) {
        // GPS bearing wanders when standing still
        if (location.hasBearing() && location.getSpeed() > 0.5) {
            heading = location.getBearing();
        }
        var latitude = location.getLatitude();
        var longitude = location.getLongitude();
        if (Instant.now().isAfter(logged.plusSeconds(30))) {
            logged = Instant.now();
            Diagnostics.log(
                this,
                String.format(
                    "GPS %.5f,%.5f ±%.0f m, %.1f m/s, heading %.0f°",
                    latitude,
                    longitude,
                    location.getAccuracy(),
                    location.getSpeed(),
                    heading
                )
            );
        }
        var place = picker.pick(
            places,
            latitude,
            longitude,
            location.getSpeed(),
            heading,
            Instant.now()
        );
        if (place != null) {
            show(
                place.title(),
                place.arrow(latitude, longitude, heading) + " " + place.artist(),
                place.album()
            );
        } else {
            show(
                "Places",
                places.size() + " located",
                "GPS on, none within " + (int) Picker.RANGE + " m"
            );
        }
    }

    private void show(String title, String artist, String album) {
        if (!shown.equals(title)) {
            shown = title;
            Diagnostics.log(this, "Showing " + title + " | " + artist);
        }
        if (!playing.equals(title + artist + album)) {
            playing = title + artist + album;
            session.setMetadata(
                new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .build()
            );
        }
    }

    @Override
    public void onDestroy() {
        Diagnostics.log(this, "Stopped");
        if (session != null) {
            getSystemService(LocationManager.class).removeUpdates(this);
            silence.release();
            session.release();
        }
        super.onDestroy();
    }
}
