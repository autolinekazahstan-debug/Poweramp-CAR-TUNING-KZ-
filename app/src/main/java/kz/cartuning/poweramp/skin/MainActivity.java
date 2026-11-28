package kz.cartuning.player;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.util.UnstableApi;

import java.util.ArrayList;
import java.util.Locale;

@UnstableApi
public final class MainActivity extends Activity {
    private static final int RED = Color.rgb(255, 35, 54);
    private static final int BG = Color.rgb(9, 9, 11);
    private static final int PANEL = Color.rgb(22, 20, 23);
    private static final int MUTED = Color.rgb(160, 153, 157);
    private static final int REQUEST_AUDIO = 41;
    private static final int REQUEST_VISUALIZER = 42;

    private final ArrayList<Track> tracks = new ArrayList<>();
    private final Handler handler = new Handler();
    private ExoPlayer player;
    private final CarDspProcessor carDsp = new CarDspProcessor();
    private Equalizer equalizer;
    private BassBoost bassBoost;
    private Virtualizer virtualizer;
    private Visualizer visualizer;
    private SpectrumView spectrumView;
    private LinearLayout root;
    private LinearLayout trackList;
    private TextView nowTitle;
    private TextView nowArtist;
    private TextView playButton;
    private SeekBar progress;
    private TextView elapsed;
    private TextView duration;
    private int currentIndex = -1;
    private boolean showingVisualizer = false;

    private final Runnable progressTask = new Runnable() {
        @Override public void run() {
            if (player != null && progress != null && player.getDuration() > 0) {
                progress.setMax((int) Math.min(Integer.MAX_VALUE, player.getDuration()));
                progress.setProgress((int) player.getCurrentPosition());
                elapsed.setText(time(player.getCurrentPosition()));
                duration.setText(time(player.getDuration()));
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        player = new ExoPlayer.Builder(this, new CarAudioRenderersFactory(this, carDsp)).build();
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY) initEffects();
            }
            @Override public void onIsPlayingChanged(boolean isPlaying) {
                if (playButton != null) playButton.setText(isPlaying ? "Ⅱ" : "▶");
            }
            @Override public void onMediaItemTransition(MediaItem item, int reason) {
                syncNowPlaying();
            }
        });
        buildShell();
        requestAudioAccess();
        handler.post(progressTask);
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(14), dp(18), dp(10));
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("CAR TUNING", 22, Color.WHITE, true);
        TextView kz = text("KZ", 22, RED, true);
        header.addView(brand);
        header.addView(kz);
        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView settings = text("⋮", 28, Color.WHITE, true);
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings);
        root.addView(header);

        TextView tagline = text("HIGH FIDELITY  •  RED EDITION", 10, RED, true);
        tagline.setLetterSpacing(0.18f);
        LinearLayout.LayoutParams tagp = wrap();
        tagp.topMargin = dp(3);
        root.addView(tagline, tagp);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        tabs.setPadding(0, dp(16), 0, dp(12));
        Button library = tab("ТРЕКИ", true);
        Button visual = tab("ВИЗУАЛИЗАТОР", false);
        Button eq = tab("ЭКВАЛАЙЗЕР", false);
        tabs.addView(library, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(visual, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(eq, new LinearLayout.LayoutParams(0, dp(42), 1));
        library.setOnClickListener(v -> showLibrary());
        visual.setOnClickListener(v -> showVisualizer());
        eq.setOnClickListener(v -> showEqualizer());
        root.addView(tabs);

        ScrollView scroll = new ScrollView(this);
        trackList = new LinearLayout(this);
        trackList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(trackList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout playerPanel = new LinearLayout(this);
        playerPanel.setOrientation(LinearLayout.VERTICAL);
        playerPanel.setPadding(dp(14), dp(12), dp(14), dp(10));
        playerPanel.setBackground(round(PANEL, 18));
        nowTitle = text("Выбери музыку", 15, Color.WHITE, true);
        nowArtist = text("Локальная медиатека устройства", 12, MUTED, false);
        playerPanel.addView(nowTitle);
        playerPanel.addView(nowArtist);
        progress = new SeekBar(this);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
        progress.setThumbTintList(android.content.res.ColorStateList.valueOf(RED));
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user && player != null) player.seekTo(p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        playerPanel.addView(progress);
        LinearLayout times = new LinearLayout(this);
        elapsed = text("0:00", 10, MUTED, false);
        duration = text("0:00", 10, MUTED, false);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1));
        times.addView(duration);
        playerPanel.addView(times);
        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        TextView prev = control("|◀", 22);
        playButton = control("▶", 28);
        TextView next = control("▶|", 22);
        controls.addView(prev, new LinearLayout.LayoutParams(dp(70), dp(52)));
        controls.addView(playButton, new LinearLayout.LayoutParams(dp(84), dp(52)));
        controls.addView(next, new LinearLayout.LayoutParams(dp(70), dp(52)));
        prev.setOnClickListener(v -> previous());
        next.setOnClickListener(v -> next());
        playButton.setOnClickListener(v -> togglePlayback());
        playerPanel.addView(controls);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
        pp.topMargin = dp(10);
        root.addView(playerPanel, pp);

        setContentView(root);
        showLibrary();
    }

    private void requestAudioAccess() {
        String audio = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        ArrayList<String> needed = new ArrayList<>();
        if (checkSelfPermission(audio) != PackageManager.PERMISSION_GRANTED) needed.add(audio);
        if (!needed.isEmpty()) requestPermissions(needed.toArray(new String[0]), REQUEST_AUDIO);
        else loadTracks();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == REQUEST_AUDIO) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) loadTracks();
            else Toast.makeText(this, "Разреши доступ к аудиофайлам, чтобы показать музыку.", Toast.LENGTH_LONG).show();
        } else if (request == REQUEST_VISUALIZER) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) attachVisualizer();
            else Toast.makeText(this, "Для спектра нужно разрешение Android на захват аудиосессии.", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadTracks() {
        tracks.clear();
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = { MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        try (Cursor cursor = getContentResolver().query(collection, projection, selection, null,
                MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            if (cursor != null) {
                int id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int length = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                while (cursor.moveToNext()) {
                    long mediaId = cursor.getLong(id);
                    Uri uri = ContentUris.withAppendedId(collection, mediaId);
                    tracks.add(new Track(uri, cursor.getString(title), cursor.getString(artist), cursor.getLong(length)));
                }
            }
        } catch (SecurityException ignored) {}
        showLibrary();
    }

    private void showLibrary() {
        showingVisualizer = false;
        trackList.removeAllViews();
        if (tracks.isEmpty()) {
            TextView empty = text("МУЗЫКА ПОЯВИТСЯ ЗДЕСЬ", 16, Color.WHITE, true);
            empty.setGravity(Gravity.CENTER);
            trackList.addView(empty, new LinearLayout.LayoutParams(-1, dp(140)));
            TextView hint = text("Добавь аудиофайлы в память телефона и разреши доступ к музыке.", 13, MUTED, false);
            hint.setGravity(Gravity.CENTER);
            trackList.addView(hint);
            return;
        }
        TextView count = text("МОЯ МУЗЫКА  /  " + tracks.size() + " ТРЕКОВ", 11, RED, true);
        LinearLayout.LayoutParams cp = wrap(); cp.bottomMargin = dp(8);
        trackList.addView(count, cp);
        for (int i = 0; i < tracks.size(); i++) {
            final int index = i;
            Track track = tracks.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackground(round(PANEL, 12));
            TextView number = text(String.format(Locale.US, "%02d", i + 1), 12, RED, true);
            row.addView(number, new LinearLayout.LayoutParams(dp(38), -2));
            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            TextView name = text(track.title, 14, Color.WHITE, true);
            TextView artist = text(track.artist, 11, MUTED, false);
            names.addView(name); names.addView(artist);
            row.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(text(time(track.duration), 11, MUTED, false));
            row.setOnClickListener(v -> playTrack(index));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = dp(7);
            trackList.addView(row, rp);
        }
    }

    private void showVisualizer() {
        showingVisualizer = true;
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_VISUALIZER);
        }
        trackList.removeAllViews();
        TextView heading = text("LIVE SPECTRUM", 13, RED, true);
        trackList.addView(heading);
        spectrumView = new SpectrumView(this);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, dp(230));
        vp.topMargin = dp(24);
        vp.bottomMargin = dp(20);
        trackList.addView(spectrumView, vp);
        TextView info = text("Спектр в реальном времени от аудиосессии плеера", 12, MUTED, false);
        info.setGravity(Gravity.CENTER);
        trackList.addView(info);
        if (player != null && player.isPlaying()) attachVisualizer();
    }

    private void showEqualizer() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(10), dp(16), dp(10));
        scroll.addView(panel);
        panel.addView(text("ГОТОВЫЕ ПРЕСЕТЫ", 11, RED, true));
        LinearLayout presets = new LinearLayout(this);
        String[] presetNames = {"FLAT", "BASS", "ROCK", "VOCAL", "ELECTRO"};
        float[][] presetValues = {
                {0,0,0,0,0,0,0,0,0,0},
                {5,4,3,1,0,0,0,1,2,2},
                {4,3,1,0,-1,1,3,4,4,3},
                {-2,-1,0,2,4,4,3,1,0,-1},
                {4,3,0,-2,-1,2,4,3,2,1}
        };
        for (int p = 0; p < presetNames.length; p++) {
            final int presetIndex = p;
            Button preset = tab(presetNames[p], false);
            presets.addView(preset, new LinearLayout.LayoutParams(0, dp(38), 1));
            preset.setOnClickListener(v -> {
                for (int band = 0; band < CarDspProcessor.BANDS; band++) {
                    carDsp.setBandGainDb(band, presetValues[presetIndex][band], 48000);
                }
                showEqualizer();
            });
        }
        panel.addView(presets);
        TextView preampTitle = text("PREAMP  •  " + String.format(Locale.US, "%.1f dB", carDsp.getPreampDb()), 12, Color.WHITE, true);
        panel.addView(preampTitle);
        SeekBar preamp = new SeekBar(this);
        preamp.setMax(18);
        preamp.setProgress(Math.max(0, Math.min(18, Math.round(carDsp.getPreampDb() + 12))));
        preamp.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
        preamp.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean from) {
                float db = value - 12;
                preampTitle.setText("PREAMP  •  " + String.format(Locale.US, "%.1f dB", db));
                if (from) carDsp.setPreampDb(db);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(preamp);
        String[] labels = {"31 Hz","63 Hz","125 Hz","250 Hz","500 Hz","1 kHz","2 kHz","4 kHz","8 kHz","16 kHz"};
        for (int band = 0; band < CarDspProcessor.BANDS; band++) {
            final int bandIndex = band;
            TextView label = text(labels[band] + "  •  " + String.format(Locale.US, "%.1f dB", carDsp.getBandGainDb(band)), 12, Color.WHITE, true);
            panel.addView(label);
            SeekBar slider = new SeekBar(this);
            slider.setMax(24);
            slider.setProgress(Math.max(0, Math.min(24, Math.round(carDsp.getBandGainDb(band) + 12))));
            slider.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int value, boolean from) {
                    float db = value - 12;
                    label.setText(labels[bandIndex] + "  •  " + String.format(Locale.US, "%.1f dB", db));
                    if (from) carDsp.setBandGainDb(bandIndex, db, 48000);
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
            panel.addView(slider);
        }
        addEffectControl(panel, "DEVICE BASS BOOST", bassBoost != null, value -> {
            if (bassBoost != null) bassBoost.setStrength((short)value);
        });
        addEffectControl(panel, "DEVICE VIRTUALIZER", virtualizer != null, value -> {
            if (virtualizer != null) virtualizer.setStrength((short)value);
        });
        new AlertDialog.Builder(this).setTitle("CAR TUNING KZ  •  DSP STUDIO").setView(scroll)
                .setPositiveButton("ГОТОВО", null).show();
    }

    private interface StrengthSetter { void set(int value); }
    private void addEffectControl(LinearLayout parent, String title, boolean available, StrengthSetter setter) {
        if (!available) return;
        parent.addView(text(title, 12, RED, true));
        SeekBar bar = new SeekBar(this);
        bar.setMax(1000);
        bar.setProgress(350);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { if (user) setter.set(p); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        parent.addView(bar);
    }

    private void playTrack(int index) {
        if (index < 0 || index >= tracks.size()) return;
        currentIndex = index;
        Track t = tracks.get(index);
        player.setMediaItem(MediaItem.fromUri(t.uri));
        player.prepare();
        player.play();
        syncNowPlaying();
    }

    private void initEffects() {
        releaseEffects();
        try {
            int session = player.getAudioSessionId();
            if (session == 0) return;
            equalizer = new Equalizer(0, session); equalizer.setEnabled(true);
            try { bassBoost = new BassBoost(0, session); bassBoost.setEnabled(true); } catch (Exception ignored) {}
            try { virtualizer = new Virtualizer(0, session); virtualizer.setEnabled(true); } catch (Exception ignored) {}
            attachVisualizer();
        } catch (Exception ignored) {
            Toast.makeText(this, "Некоторые DSP-эффекты не поддерживаются этим устройством.", Toast.LENGTH_SHORT).show();
        }
    }

    private void attachVisualizer() {
        if (player == null || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        try {
            if (visualizer != null) visualizer.release();
            visualizer = new Visualizer(player.getAudioSessionId());
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override public void onWaveFormDataCapture(Visualizer v, byte[] data, int rate) {
                    // Waveform capture is disabled; FFT data below drives the spectrum bars.
                }
                @Override public void onFftDataCapture(Visualizer v, byte[] data, int rate) {
                    if (spectrumView != null && showingVisualizer) spectrumView.setFft(data);
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true);
            visualizer.setEnabled(true);
        } catch (Exception ignored) {}
    }

    private void releaseEffects() {
        if (visualizer != null) { try { visualizer.release(); } catch (Exception ignored) {} visualizer = null; }
        if (equalizer != null) { try { equalizer.release(); } catch (Exception ignored) {} equalizer = null; }
        if (bassBoost != null) { try { bassBoost.release(); } catch (Exception ignored) {} bassBoost = null; }
        if (virtualizer != null) { try { virtualizer.release(); } catch (Exception ignored) {} virtualizer = null; }
    }

    private void syncNowPlaying() {
        if (currentIndex >= 0 && currentIndex < tracks.size()) {
            Track t = tracks.get(currentIndex);
            nowTitle.setText(t.title);
            nowArtist.setText(t.artist);
        }
        if (playButton != null) playButton.setText(player.isPlaying() ? "Ⅱ" : "▶");
    }
    private void togglePlayback() {
        if (player == null) return;
        if (player.isPlaying()) player.pause();
        else if (player.getMediaItemCount() > 0) player.play();
        else if (!tracks.isEmpty()) playTrack(0);
        syncNowPlaying();
    }
    private void next() { if (!tracks.isEmpty()) playTrack((currentIndex + 1 + tracks.size()) % tracks.size()); }
    private void previous() {
        if (player != null && player.getCurrentPosition() > 3000) player.seekTo(0);
        else if (!tracks.isEmpty()) playTrack((currentIndex - 1 + tracks.size()) % tracks.size());
    }

    private void showSettings() {
        new AlertDialog.Builder(this).setTitle("CAR TUNING KZ")
                .setItems(new String[]{"Обновить медиатеку", "Эквалайзер и DSP", "О проекте"}, (d, which) -> {
                    if (which == 0) loadTracks();
                    else if (which == 1) showEqualizer();
                    else new AlertDialog.Builder(this).setMessage("Самостоятельный музыкальный плеер CAR TUNING KZ. Первая версия проекта.")
                            .setPositiveButton("OK", null).show();
                }).show();
    }

    private Button tab(String title, boolean active) {
        Button b = new Button(this);
        b.setText(title); b.setTextSize(9); b.setAllCaps(false);
        b.setTextColor(active ? Color.WHITE : MUTED);
        b.setBackground(round(active ? 0xFF8F0715 : PANEL, 10));
        return b;
    }
    private TextView control(String title, int size) {
        TextView t = text(title, size, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        return t;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }
    private LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(-1, -2); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private String time(long millis) {
        long s = Math.max(0, millis / 1000);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(progressTask);
        releaseEffects();
        if (player != null) player.release();
        super.onDestroy();
    }

    private static final class Track {
        final Uri uri; final String title; final String artist; final long duration;
        Track(Uri uri, String title, String artist, long duration) {
            this.uri = uri; this.title = title == null ? "Unknown track" : title;
            this.artist = artist == null ? "Unknown artist" : artist; this.duration = duration;
        }
    }

    private final class SpectrumView extends View {
        private byte[] waveform = new byte[0];
        private final android.graphics.Paint paint = new android.graphics.Paint(3);
        SpectrumView(Activity context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        void setFft(byte[] data) { waveform = data.clone(); postInvalidate(); }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            canvas.drawColor(0xFF10090C);
            paint.setColor(0xFF3A1118); paint.setStrokeWidth(1);
            for (int i = 1; i < 5; i++) canvas.drawLine(0, h * i / 5f, w, h * i / 5f, paint);
            int bars = 44; float gap = dp(3); float bw = (w - gap * (bars - 1)) / bars;
            for (int i = 0; i < bars; i++) {
                float amplitude = 0.08f;
                if (waveform.length > 0) {
                    int bins = Math.max(1, waveform.length / 2 - 1);
                    int bin = Math.min(bins, Math.max(1, (int)(Math.pow((i + 1) / (double)bars, 2.0) * bins)));
                    int idx = 2 * bin;
                    float re = waveform[idx];
                    float im = waveform[idx + 1];
                    amplitude = Math.min(1f, (float)Math.sqrt(re * re + im * im) / 180f);
                }
                float bh = Math.max(dp(5), amplitude * h * 0.88f);
                float left = i * (bw + gap);
                paint.setColor(i % 3 == 0 ? 0xFFFF6570 : RED);
                canvas.drawRoundRect(left, (h - bh) / 2, left + bw, (h + bh) / 2, dp(3), dp(3), paint);
            }
        }
    }
}
