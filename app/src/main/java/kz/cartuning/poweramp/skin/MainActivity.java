package kz.cartuning.poweramp.skin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Launches the installed Poweramp player with this skin selected.
 * Audio playback, DSP, equalizer and visualizers remain inside the original Poweramp app.
 */
public final class MainActivity extends Activity {
    private static final String POWERAMP_PACKAGE = "com.maxmpz.audioplayer";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent launch = getPackageManager().getLaunchIntentForPackage(POWERAMP_PACKAGE);
        if (launch == null) {
            Toast.makeText(this, "Сначала установи Poweramp.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Intent player = new Intent(Intent.ACTION_MAIN);
        player.setClassName(POWERAMP_PACKAGE, "com.maxmpz.audioplayer.StartupActivity");
        player.putExtra("theme_pak", getPackageName());
        player.putExtra("theme_id", R.style.CarTuningKZ);

        try {
            startActivity(player);
        } catch (RuntimeException error) {
            // Fallback: at least open the original player if its startup activity changed.
            startActivity(launch);
            Toast.makeText(this, "Poweramp открыт. Если тема не применилась автоматически, выбери CAR TUNING KZ — RED в настройках оформления.", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
