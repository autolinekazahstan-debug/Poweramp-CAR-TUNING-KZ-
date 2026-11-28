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
import android.widget.HorizontalScrollView;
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
        root.setPadding(dp(18), dp(16), dp(18), dp(10));
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brandStack = new LinearLayout(this);
        brandStack.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("CAR TUNING", 21, Color.WHITE, true);
        brand.setLetterSpacing(0.10f);
        TextView sub = text("KZ  /  HIGH FIDELITY AUDIO", 9, RED, true);
        sub.setLetterSpacing(0.18f);
        brandStack.addView(brand);
        brandStack.addView(sub);
        header.addView(brandStack, new LinearLayout.LayoutParams(0, -2, 1));
        TextView status = text("●  DSP READY", 9, 0xFFFF6672, true);
        status.setLetterSpacing(0.08f);
        header.addView(status);
        TextView settings = text("⋮", 27, Color.WHITE, true);
        settings.setPadding(dp(14), 0, 0, 0);
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings);
        root.addView(header);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(14), dp(13), dp(14), dp(13));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF351018, 0xFF191014, 0xFF101014});
        heroBg.setCornerRadius(dp(22));
        heroBg.setStroke(dp(1), 0xFF54212B);
        hero.setBackground(heroBg);
        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView mode = text("NOW PLAYING  /  RED EDITION", 9, 0xFFFF7A83, true);
        mode.setLetterSpacing(0.14f);
        heroTop.addView(mode, new LinearLayout.LayoutParams(0, -2, 1));
        TextView quality = text("FLAC  ·  HI-RES", 9, 0xFFD8BFC3, true);
        heroTop.addView(quality);
        hero.addView(heroTop);

        CoverArtView cover = new CoverArtView(this);
        LinearLayout.LayoutParams coverP = new LinearLayout.LayoutParams(-1, dp(154));
        coverP.topMargin = dp(12);
        coverP.bottomMargin = dp(10);
        hero.addView(cover, coverP);

        TextView heroCaption = text("BUILT FOR THE DRIVE", 10, 0xFFE9DADD, true);
        heroCaption.setLetterSpacing(0.22f);
        hero.addView(heroCaption);
        TextView heroDetail = text("Precision sound. Deep impact. Total control.", 11, 0xFFBBA8AC, false);
        LinearLayout.LayoutParams detailP = wrap();
        detailP.topMargin = dp(3);
        hero.addView(heroDetail, detailP);
        LinearLayout.LayoutParams heroP = new LinearLayout.LayoutParams(-1, -2);
        heroP.topMargin = dp(18);
        heroP.bottomMargin = dp(14);
        root.addView(hero, heroP);

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(0, dp(2), 0, dp(12));
        Button library = tab("LIBRARY", true);
        Button visual = tab("VISUALS", false);
        Button eq = tab("DSP STUDIO", false);
        nav.addView(library, new LinearLayout.LayoutParams(0, dp(40), 1));
        nav.addView(visual, new LinearLayout.LayoutParams(0, dp(40), 1));
        nav.addView(eq, new LinearLayout.LayoutParams(0, dp(40), 1));
        library.setOnClickListener(v -> showLibrary());
        visual.setOnClickListener(v -> showVisualizer());
        eq.setOnClickListener(v -> showEqualizer());
        root.addView(nav);

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        trackList = new LinearLayout(this);
        trackList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(trackList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout playerPanel = new LinearLayout(this);
        playerPanel.setOrientation(LinearLayout.VERTICAL);
        playerPanel.setPadding(dp(14), dp(12), dp(14), dp(10));
        GradientDrawable dockBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF242024, 0xFF141216});
        dockBg.setCornerRadius(dp(18));
        dockBg.setStroke(dp(1), 0xFF393137);
        playerPanel.setBackground(dockBg);
        LinearLayout songLine = new LinearLayout(this);
        songLine.setGravity(Gravity.CENTER_VERTICAL);
        View liveDot = new View(this);
        liveDot.setBackground(round(RED, 5));
        songLine.addView(liveDot, new LinearLayout.LayoutParams(dp(7), dp(7)));
        LinearLayout songNames = new LinearLayout(this);
        songNames.setOrientation(LinearLayout.VERTICAL);
        songNames.setPadding(dp(10), 0, 0, 0);
        nowTitle = text("SELECT A TRACK", 14, Color.WHITE, true);
        nowArtist = text("Your local music library", 10, MUTED, false);
        songNames.addView(nowTitle);
        songNames.addView(nowArtist);
        songLine.addView(songNames, new LinearLayout.LayoutParams(0, -2, 1));
        TextView queue = text("QUEUE  ≡", 9, 0xFFE9A1A8, true);
        queue.setOnClickListener(v -> {
            if (tracks.isEmpty()) {
                Toast.makeText(this, "Медиатека пока пуста", Toast.LENGTH_SHORT).show();
                return;
            }
            String[] items = new String[tracks.size()];
            for (int i = 0; i < tracks.size(); i++) {
                Track item = tracks.get(i);
                items[i] = String.format(Locale.getDefault(), "%02d  %s  —  %s",
                        i + 1, item.title, item.artist);
            }
            new AlertDialog.Builder(this).setTitle("PLAY QUEUE").setItems(items,
                    (dialog, which) -> playTrack(which)).show();
        });
        songLine.addView(queue);
        playerPanel.addView(songLine);

        progress = new SeekBar(this);
        progress.setPadding(0, dp(3), 0, 0);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
        progress.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFFA1A9));
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user && player != null) player.seekTo(p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        playerPanel.addView(progress);
        LinearLayout times = new LinearLayout(this);
        elapsed = text("0:00", 9, MUTED, false);
        duration = text("0:00", 9, MUTED, false);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1));
        times.addView(duration);
        playerPanel.addView(times);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        TextView shuffle = control("⤨", 20);
        TextView prev = control("Ⅱ◀", 19);
        playButton = control("▶", 25);
        playButton.setTextColor(Color.WHITE);
        playButton.setBackground(round(0xFFB30D22, 28));
        TextView next = control("▶Ⅱ", 19);
        TextView repeat = control("↻", 20);
        controls.addView(shuffle, new LinearLayout.LayoutParams(0, dp(46), 1));
        controls.addView(prev, new LinearLayout.LayoutParams(0, dp(46), 1));
        controls.addView(playButton, new LinearLayout.LayoutParams(dp(58), dp(46)));
        controls.addView(next, new LinearLayout.LayoutParams(0, dp(46), 1));
        controls.addView(repeat, new LinearLayout.LayoutParams(0, dp(46), 1));
        prev.setOnClickListener(v -> previous());
        next.setOnClickListener(v -> next());
        playButton.setOnClickListener(v -> togglePlayback());
        shuffle.setOnClickListener(v -> {
            if (player != null) player.setShuffleModeEnabled(!player.getShuffleModeEnabled());
            Toast.makeText(this, player != null && player.getShuffleModeEnabled() ? "Shuffle on" : "Shuffle off", Toast.LENGTH_SHORT).show();
        });
        repeat.setOnClickListener(v -> {
            if (player != null) {
                int modeValue = player.getRepeatMode() == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ALL : Player.REPEAT_MODE_OFF;
                player.setRepeatMode(modeValue);
                Toast.makeText(this, modeValue == Player.REPEAT_MODE_ALL ? "Repeat all" : "Repeat off", Toast.LENGTH_SHORT).show();
            }
        });
        playerPanel.addView(controls);
        LinearLayout.LayoutParams dockP = new LinearLayout.LayoutParams(-1, -2);
        dockP.topMargin = dp(10);
        root.addView(playerPanel, dockP);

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
        scroll.setFillViewport(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(14), dp(18), dp(18));
        panel.setBackgroundColor(0xFF0D0B0E);
        scroll.addView(panel);

        LinearLayout engineCard = new LinearLayout(this);
        engineCard.setOrientation(LinearLayout.VERTICAL);
        engineCard.setPadding(dp(15), dp(14), dp(15), dp(14));
        GradientDrawable engineBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF39121D, 0xFF1D1118, 0xFF121116});
        engineBg.setCornerRadius(dp(18));
        engineBg.setStroke(dp(1), 0xFF64202D);
        engineCard.setBackground(engineBg);
        LinearLayout engineTop = new LinearLayout(this);
        engineTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView engineName = text("CAR DSP  /  SOUND LAB", 12, Color.WHITE, true);
        engineName.setLetterSpacing(0.10f);
        engineTop.addView(engineName, new LinearLayout.LayoutParams(0, -2, 1));
        TextView live = text("● LIVE", 9, 0xFFFF7B86, true);
        engineTop.addView(live);
        engineCard.addView(engineTop);
        TextView engineInfo = text("10-BAND DIGITAL EQUALIZER  ·  REAL-TIME PCM", 9, 0xFFD5B9BF, true);
        LinearLayout.LayoutParams infoP = wrap(); infoP.topMargin = dp(7);
        engineCard.addView(engineInfo, infoP);
        TextView headroom = text("PREAMP / HEADROOM CONTROL", 9, 0xFFBDA8AE, true);
        LinearLayout.LayoutParams headP = wrap(); headP.topMargin = dp(13);
        engineCard.addView(headroom, headP);
        TextView preampTitle = text(String.format(Locale.US, "%.1f dB", carDsp.getPreampDb()), 12, Color.WHITE, true);
        engineCard.addView(preampTitle);
        SeekBar preamp = new SeekBar(this);
        preamp.setMax(18);
        preamp.setProgress(Math.max(0, Math.min(18, Math.round(carDsp.getPreampDb() + 12))));
        preamp.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFFF5264));
        preamp.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        preamp.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean from) {
                float db = value - 12;
                preampTitle.setText(String.format(Locale.US, "%.1f dB", db));
                if (from) carDsp.setPreampDb(db);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        engineCard.addView(preamp);
        panel.addView(engineCard);

        TextView presetTitle = text("SOUND SIGNATURES", 10, 0xFFFF6875, true);
        presetTitle.setLetterSpacing(0.14f);
        LinearLayout.LayoutParams sectionP = wrap(); sectionP.topMargin = dp(18); sectionP.bottomMargin = dp(8);
        panel.addView(presetTitle, sectionP);
        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        String[] presetNames = {"PURE", "DEEP BASS", "ROCK", "VOCAL", "ELECTRO"};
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
            LinearLayout.LayoutParams presetP = new LinearLayout.LayoutParams(-2, dp(38));
            presetP.rightMargin = dp(7);
            presets.addView(preset, presetP);
            preset.setOnClickListener(v -> {
                for (int band = 0; band < CarDspProcessor.BANDS; band++) {
                    carDsp.setBandGainDb(band, presetValues[presetIndex][band], 48000);
                }
                showEqualizer();
            });
        }
        presetScroll.addView(presets);
        panel.addView(presetScroll);

        TextView curveTitle = text("FREQUENCY RESPONSE", 10, 0xFFFF6875, true);
        curveTitle.setLetterSpacing(0.14f);
        LinearLayout.LayoutParams curveTitleP = wrap(); curveTitleP.topMargin = dp(18); curveTitleP.bottomMargin = dp(8);
        panel.addView(curveTitle, curveTitleP);
        EqCurveView curve = new EqCurveView(this);
        LinearLayout.LayoutParams curveP = new LinearLayout.LayoutParams(-1, dp(142));
        curveP.bottomMargin = dp(10);
        panel.addView(curve, curveP);

        TextView bandsTitle = text("10-BAND GRAPHIC EQ", 10, 0xFFFF6875, true);
        bandsTitle.setLetterSpacing(0.14f);
        LinearLayout.LayoutParams bandsP = wrap(); bandsP.topMargin = dp(10); bandsP.bottomMargin = dp(9);
        panel.addView(bandsTitle, bandsP);
        String[] labels = {"31 Hz","63 Hz","125 Hz","250 Hz","500 Hz","1 kHz","2 kHz","4 kHz","8 kHz","16 kHz"};
        for (int band = 0; band < CarDspProcessor.BANDS; band++) {
            final int bandIndex = band;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(5), dp(10), dp(5));
            row.setBackground(round(0xFF19161B, 10));
            TextView label = text(labels[band], 10, 0xFFE9E0E3, true);
            row.addView(label, new LinearLayout.LayoutParams(dp(52), -2));
            SeekBar slider = new SeekBar(this);
            slider.setMax(24);
            slider.setProgress(Math.max(0, Math.min(24, Math.round(carDsp.getBandGainDb(band) + 12))));
            slider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFFF4055));
            slider.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFFB1B8));
            row.addView(slider, new LinearLayout.LayoutParams(0, dp(34), 1));
            TextView value = text(String.format(Locale.US, "%+.0f", carDsp.getBandGainDb(band)), 10, 0xFFFF9AA3, true);
            value.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            row.addView(value, new LinearLayout.LayoutParams(dp(35), -2));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean from) {
                    float db = p - 12;
                    value.setText(String.format(Locale.US, "%+.0f", db));
                    if (from) {
                        carDsp.setBandGainDb(bandIndex, db, 48000);
                        curve.invalidate();
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
            LinearLayout.LayoutParams rowP = new LinearLayout.LayoutParams(-1, -2);
            rowP.bottomMargin = dp(5);
            panel.addView(row, rowP);
        }
        TextView deviceTitle = text("DEVICE EFFECTS", 10, 0xFFFF6875, true);
        LinearLayout.LayoutParams deviceP = wrap(); deviceP.topMargin = dp(18); deviceP.bottomMargin = dp(8);
        panel.addView(deviceTitle, deviceP);
        addEffectControl(panel, "BASS BOOST", bassBoost != null, value -> {
            if (bassBoost != null) bassBoost.setStrength((short)value);
        });
        addEffectControl(panel, "STEREO VIRTUALIZER", virtualizer != null, value -> {
            if (virtualizer != null) virtualizer.setStrength((short)value);
        });
        new AlertDialog.Builder(this).setTitle("DSP STUDIO  /  CAR TUNING KZ").setView(scroll)
                .setPositiveButton("DONE", null).show();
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

    private final class CoverArtView extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(3);
        CoverArtView(Activity context) { super(context); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            c.save();
            p.setShader(new android.graphics.LinearGradient(0, 0, w, h,
                    new int[]{0xFF6D1023, 0xFF210E19, 0xFF090B10},
                    null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setColor(0x22FFFFFF);
            for (int i = 0; i < 8; i++) {
                float y = h * (0.15f + i * 0.105f);
                c.drawLine(w * 0.52f, y, w, y - h * 0.20f, p);
            }
            float cx = w * 0.50f, cy = h * 0.50f, r = Math.min(h * 0.40f, w * 0.22f);
            p.setColor(0xFF08090D); c.drawCircle(cx, cy, r * 1.22f, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            for (int i = 0; i < 9; i++) {
                p.setColor(i % 2 == 0 ? 0xFF4B4249 : 0xFF211D24);
                c.drawCircle(cx, cy, r * (0.48f + i * 0.085f), p);
            }
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(0xFFB20D27); c.drawCircle(cx, cy, r * 0.36f, p);
            p.setColor(0xFFFFA1A9); c.drawCircle(cx, cy, r * 0.08f, p);
            p.setColor(0xFFFFE4E6);
            p.setTextSize(dp(10)); p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            c.drawText("CAR TUNING  /  AUDIO PERFORMANCE", dp(13), h - dp(13), p);
            p.setTextSize(dp(8)); p.setColor(0xFFD9BFC4);
            c.drawText("RED EDITION", w - dp(88), dp(18), p);
            c.restore();
        }
    }

    private final class EqCurveView extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(3);
        EqCurveView(Activity context) { super(context); }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            canvas.drawRoundRect(0, 0, w, h, dp(12), dp(12), paintWith(0xFF171319));
            float left = dp(10), right = w - dp(10), top = dp(12), bottom = h - dp(16);
            paint.setColor(0xFF3B3038); paint.setStrokeWidth(dp(1));
            for (int i = 0; i <= 4; i++) {
                float y = top + (bottom - top) * i / 4f;
                canvas.drawLine(left, y, right, y, paint);
            }
            float zero = (top + bottom) / 2f;
            paint.setColor(0xFF65515A);
            canvas.drawLine(left, zero, right, zero, paint);
            android.graphics.Path path = new android.graphics.Path();
            for (int i = 0; i < CarDspProcessor.BANDS; i++) {
                float x = left + (right - left) * i / (CarDspProcessor.BANDS - 1f);
                float y = zero - (carDsp.getBandGainDb(i) / 12f) * ((bottom - top) / 2f);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f * getResources().getDisplayMetrics().density);
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            paint.setColor(0xFFFF4B60);
            canvas.drawPath(path, paint);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            for (int i = 0; i < CarDspProcessor.BANDS; i++) {
                float x = left + (right - left) * i / (CarDspProcessor.BANDS - 1f);
                float y = zero - (carDsp.getBandGainDb(i) / 12f) * ((bottom - top) / 2f);
                paint.setColor(0xFFFFB0B8); canvas.drawCircle(x, y, 3.5f * getResources().getDisplayMetrics().density, paint);
            }
            paint.setTextSize(dp(8)); paint.setColor(0xFF9D8E95);
            canvas.drawText("+12", left, dp(9), paint);
            canvas.drawText("0", left, zero - dp(3), paint);
            canvas.drawText("-12 dB", left, h - dp(2), paint);
        }
        private android.graphics.Paint paintWith(int color) {
            android.graphics.Paint p = new android.graphics.Paint(3);
            p.setColor(color);
            return p;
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
