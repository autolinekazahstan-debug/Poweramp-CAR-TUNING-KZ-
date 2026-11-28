package kz.cartuning.poweramp.skin;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public final class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView label = new TextView(this);
        label.setText("CAR TUNING KZ\n\nУстановлена тема для Poweramp.\nОткройте Poweramp → Настройки → Оформление и выберите CAR TUNING KZ — RED.");
        label.setTextColor(0xFFFFFFFF);
        label.setTextSize(18);
        label.setGravity(Gravity.CENTER);
        label.setPadding(28, 28, 28, 28);
        label.setBackgroundColor(0xFF100000);
        setContentView(label);
    }
}
