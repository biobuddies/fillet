package es.biobuddi.fillet;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.autofill.AutofillManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.stream.Collectors;

/** List hard-coded profiles, offering the autofill service setting when Fillet is not it. */
public class EnableActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        var text = new TextView(this);
        text.setText(
            Profile.ALL.stream()
                .map(profile -> profile.label() + "\n" + String.join("\n", profile.associations()))
                .collect(Collectors.joining("\n\n"))
        );
        var layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 48, 48, 48); // px
        layout.addView(text);
        // Opening settings unasked pushed people away from their own password manager
        if (!getSystemService(AutofillManager.class).hasEnabledAutofillServices()) {
            var button = new Button(this);
            button.setText("Use Fillet for autofill");
            button.setOnClickListener(view ->
                startActivity(
                    new Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).setData(
                        Uri.parse("package:" + getPackageName())
                    )
                )
            );
            layout.addView(button);
        }
        setContentView(layout);
    }
}
