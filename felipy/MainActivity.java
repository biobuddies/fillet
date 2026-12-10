package es.biobuddi.felipy;

import android.app.Activity;
import android.os.Bundle;
import android.system.ErrnoException;
import android.system.Os;
import android.view.WindowInsets;
import android.widget.TextView;

/** Show the greeting Python returns. */
public class MainActivity extends Activity {

    static native String greet();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        // zipimport reads the standard library and felipy.py straight out of the APK
        var assets = getApplicationInfo().sourceDir + "/assets";
        try {
            Os.setenv("PYTHONHOME", assets, true);
            Os.setenv("PYTHONPATH", assets, true);
        } catch (ErrnoException exception) {
            throw new RuntimeException(exception);
        }
        System.loadLibrary("felipy");
        var text = new TextView(this);
        text.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars());
            view.setPadding(bars.left + 48, bars.top + 48, bars.right + 48, bars.bottom + 48); // px
            return insets;
        });
        text.setText(greet());
        setContentView(text);
    }
}
