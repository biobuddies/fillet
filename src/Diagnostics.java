package es.biobuddi.fillet;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Timestamped events, newest last, kept on the phone to show on screen and share. */
final class Diagnostics {

    private static boolean catching;

    private static File file(Context context) {
        return new File(context.getFilesDir(), "diagnostics.log");
    }

    /** Record a crash's stack trace before the process dies, for the next launch to show. */
    static synchronized void catchCrashes(Context context) {
        if (catching) {
            return;
        }
        catching = true;
        var application = context.getApplicationContext();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            var trace = new StringWriter();
            throwable.printStackTrace(new PrintWriter(trace));
            log(application, "Crash: " + trace);
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    /** Never throws: diagnostics must not become the failure. */
    static synchronized void log(Context context, String event) {
        var lines = new ArrayList<>(read(context));
        lines.add(LocalTime.now().truncatedTo(ChronoUnit.SECONDS) + " " + event);
        try {
            Files.write(
                file(context).toPath(),
                lines.subList(Math.max(0, lines.size() - 200), lines.size()),
                StandardCharsets.UTF_8
            );
        } catch (IOException exception) {
            // Nowhere better to report it
        }
    }

    static synchronized List<String> read(Context context) {
        try {
            return file(context).exists()
                ? Files.readAllLines(file(context).toPath(), StandardCharsets.UTF_8)
                : List.of();
        } catch (IOException exception) {
            return List.of(exception.toString());
        }
    }
}
