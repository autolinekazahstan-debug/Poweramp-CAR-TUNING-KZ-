package kz.cartuning.poweramp.skin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int RED = Color.rgb(229, 9, 20);
    private static final int BACKGROUND = Color.rgb(12, 7, 8);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(32), dp(28), dp(32));
        root.setBackgroundColor(BACKGROUND);

        TextView brand = new TextView(this);
        brand.setText("CAR TUNING KZ");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(30);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand, matchWrap());

        TextView edition = new TextView(this);
        edition.setText("RED EDITION  •  POWERAMP SKIN");
        edition.setTextColor(RED);
        edition.setTextSize(12);
        edition.setLetterSpacing(0.12f);
        edition.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams editionParams = matchWrap();
        editionParams.topMargin = dp(10);
        root.addView(edition, editionParams);

        View line = new View(this);
        line.setBackgroundColor(0xFF4A1118);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(72), dp(3));
        lineParams.gravity = Gravity.CENTER;
        lineParams.topMargin = dp(28);
        lineParams.bottomMargin = dp(28);
        root.addView(line, lineParams);

        TextView title = new TextView(this);
        title.setText("ТВОЯ МУЗЫКА. ТВОЙ СТИЛЬ.");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView description = new TextView(this);
        description.setText("Красно-чёрное оформление для Poweramp. Аудиодвижок, эквалайзер, DSP и визуализаторы остаются в оригинальном Poweramp.");
        description.setTextColor(0xFFB8AEB0);
        description.setTextSize(14);
        description.setGravity(Gravity.CENTER);
        description.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.topMargin = dp(14);
        root.addView(description, descriptionParams);

        Button open = new Button(this);
        open.setText("ОТКРЫТЬ POWERAMP");
        open.setTextColor(Color.WHITE);
        open.setAllCaps(false);
        open.setTextSize(15);
        open.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        GradientDrawable buttonBackground = new GradientDrawable();
        buttonBackground.setColor(RED);
        buttonBackground.setCornerRadius(dp(14));
        open.setBackground(buttonBackground);
        open.setOnClickListener(v -> openPoweramp());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        buttonParams.topMargin = dp(30);
        root.addView(open, buttonParams);

        TextView instructions = new TextView(this);
        instructions.setText("Чтобы включить оформление: Poweramp → Настройки → Оформление → выбери CAR TUNING KZ — RED.");
        instructions.setTextColor(0xFF8E8587);
        instructions.setTextSize(12);
        instructions.setGravity(Gravity.CENTER);
        instructions.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams instructionsParams = matchWrap();
        instructionsParams.topMargin = dp(22);
        root.addView(instructions, instructionsParams);

        setContentView(root);
    }

    private void openPoweramp() {
        Intent launch = getPackageManager().getLaunchIntentForPackage("com.maxmpz.audioplayer");
        if (launch == null) {
            Toast.makeText(this, "Сначала установи Poweramp.", Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(launch);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
