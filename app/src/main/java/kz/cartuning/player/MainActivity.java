package kz.cartuning.player;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_AUDIO = 410;
    private static final int BG = Color.rgb(9, 8, 11);
    private static final int PANEL = Color.rgb(24, 15, 19);
    private static final int RED = Color.rgb(255, 38, 56);
    private ExoPlayer player;
    private final ArrayList<Track> tracks = new ArrayList<>();
    private TextView nowTitle, nowArtist, playButton, status;
    private LinearLayout trackList;
    private SeekBar progress;
    private boolean seeking;

    private static class Track {
        final long id; final String title; final String artist;
        Track(long id, String title, String artist) { this.id=id; this.title=title; this.artist=artist; }
        Uri uri() { return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id); }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        player = new ExoPlayer.Builder(this).build();
        player.addListener(new Player.Listener() {
            @Override public void onIsPlayingChanged(boolean isPlaying) {
                if (playButton != null) playButton.setText(isPlaying ? "Ⅱ" : "▶");
                if (status != null) status.setText(isPlaying ? "AUDIO ENGINE • PLAYING" : "AUDIO ENGINE • READY");
            }
            @Override public void onMediaItemTransition(MediaItem item, int reason) { updateNowPlaying(); }
        });
        buildUi();
        requestLibrary();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(color);
        t.setTextSize(size); t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL)); return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root = column(); root.setPadding(dp(20), dp(22), dp(20), dp(24));
        scroll.addView(root); setContentView(scroll);

        LinearLayout top = row();
        TextView brand = label("CAR TUNING", 22, Color.WHITE); brand.setTypeface(null, Typeface.BOLD);
        TextView kz = label("  KZ", 22, RED); kz.setTypeface(null, Typeface.BOLD);
        top.addView(brand); top.addView(kz); root.addView(top);
        TextView sub = label("AUDIO ENGINE  •  HI-FI MUSIC PLAYER", 10, 0xFFB8AAB0);
        sub.setLetterSpacing(0.12f); root.addView(sub);
        TextView statusLine = label("━━━━━━━━━━━━━━━━━━━━━━━━━━━━", 10, RED); root.addView(statusLine);

        LinearLayout hero = column(); hero.setPadding(dp(18),dp(18),dp(18),dp(18));
        hero.setBackgroundColor(PANEL); LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin=dp(20); root.addView(hero,hp);
        TextView disc = label("◉", 74, RED); disc.setGravity(Gravity.CENTER); hero.addView(disc);
        TextView heroTitle = label("NOW PLAYING", 11, RED); heroTitle.setGravity(Gravity.CENTER); hero.addView(heroTitle);
        nowTitle = label("Выберите музыку", 20, Color.WHITE); nowTitle.setTypeface(null,Typeface.BOLD); nowTitle.setGravity(Gravity.CENTER);
        hero.addView(nowTitle);
        nowArtist = label("Ваша музыкальная библиотека", 13, 0xFFB8AAB0); nowArtist.setGravity(Gravity.CENTER); hero.addView(nowArtist);
        progress = new SeekBar(this); progress.setMax(1000); progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));
        hero.addView(progress);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean user) { seeking=user; }
            public void onStartTrackingTouch(SeekBar b) { seeking=true; }
            public void onStopTrackingTouch(SeekBar b) { if(player.getDuration()>0) player.seekTo(player.getDuration()*b.getProgress()/1000); seeking=false; }
        });
        LinearLayout controls = row(); controls.setGravity(Gravity.CENTER); hero.addView(controls);
        Button prev = control("|◀"); prev.setOnClickListener(v -> player.seekToPrevious());
        playButton = label("▶", 34, RED); playButton.setGravity(Gravity.CENTER); playButton.setOnClickListener(v -> {
            if(player.isPlaying()) player.pause(); else player.play();
        });
        Button next = control("▶|"); next.setOnClickListener(v -> player.seekToNext());
        controls.addView(prev); controls.addView(playButton,new LinearLayout.LayoutParams(dp(90),dp(64))); controls.addView(next);

        LinearLayout eqCard = column(); eqCard.setPadding(dp(16),dp(14),dp(16),dp(14)); eqCard.setBackgroundColor(PANEL);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1,-2); ep.topMargin=dp(16); root.addView(eqCard,ep);
        TextView eqTitle = label("DSP  /  EQUALIZER",16,Color.WHITE); eqTitle.setTypeface(null,Typeface.BOLD); eqCard.addView(eqTitle);
        TextView eqSub = label("10-BAND • PARAMETRIC ENGINE • BASS STUDIO",10,RED); eqCard.addView(eqSub);
        TextView eqHint = label("Полосы эквалайзера и собственная DSP-обработка — следующий модуль сборки.",12,0xFFB8AAB0);
        eqHint.setPadding(0,dp(10),0,0); eqCard.addView(eqHint);
        Button library = control("МОЯ МУЗЫКА"); library.setOnClickListener(v -> requestLibrary());
        Button presets = control("SOUND PROFILES"); presets.setOnClickListener(v -> showProfiles());
        root.addView(library); root.addView(presets);
        TextView listHeader = label("MUSIC LIBRARY",16,Color.WHITE); listHeader.setTypeface(null,Typeface.BOLD);
        listHeader.setPadding(0,dp(20),0,dp(8)); root.addView(listHeader);
        status = label("AUDIO ENGINE • INITIALIZING",10,RED); root.addView(status);
        trackList = column(); root.addView(trackList);
    }
    private Button control(String text) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.WHITE);
        b.setTextSize(12); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF32151C));
        return b;
    }
    private void requestLibrary() {
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{permission},REQ_AUDIO); return;
        }
        loadTracks();
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_AUDIO && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) loadTracks();
        else Toast.makeText(this,"Разреши доступ к аудиофайлам, чтобы загрузить музыку.",Toast.LENGTH_LONG).show();
    }
    private void loadTracks() {
        tracks.clear(); trackList.removeAllViews();
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
        String selection = MediaStore.Audio.Media.IS_MUSIC + "!= 0";
        try(Cursor c=getContentResolver().query(collection,projection,selection,null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")) {
            if(c!=null) while(c.moveToNext()) tracks.add(new Track(c.getLong(0),c.getString(1),c.getString(2)));
        } catch(Exception e) { Toast.makeText(this,"Не удалось прочитать медиатеку",Toast.LENGTH_SHORT).show(); }
        for(int i=0;i<tracks.size();i++) {
            final int index=i; Track tr=tracks.get(i);
            TextView item=label(tr.title+"\n"+(tr.artist==null?"Unknown artist":tr.artist),14,Color.WHITE);
            item.setPadding(dp(12),dp(12),dp(12),dp(12)); item.setBackgroundColor(i%2==0?0xFF151116:BG);
            item.setOnClickListener(v -> playAt(index)); trackList.addView(item);
        }
        status.setText(String.format(Locale.US,"AUDIO ENGINE • %d TRACKS",tracks.size()));
    }
    private void playAt(int index) {
        ArrayList<MediaItem> queue=new ArrayList<>();
        for(Track t:tracks) queue.add(MediaItem.fromUri(t.uri()));
        player.setMediaItems(queue,index,0); player.prepare(); player.play(); updateNowPlaying();
    }
    private void updateNowPlaying() {
        int i=player.getCurrentMediaItemIndex();
        if(i>=0 && i<tracks.size()) { nowTitle.setText(tracks.get(i).title); nowArtist.setText(tracks.get(i).artist); }
    }
    private void showProfiles() {
        String[] names={"FLAT","CAR BASS","STUDIO","LIVE","NIGHT DRIVE","VOCAL","ELECTRONIC"};
        new android.app.AlertDialog.Builder(this).setTitle("SOUND PROFILES")
            .setItems(names,(d,w)->Toast.makeText(this,names[w]+" — DSP profile будет подключён в следующем этапе.",Toast.LENGTH_SHORT).show()).show();
    }
    @Override protected void onDestroy() { if(player!=null) player.release(); super.onDestroy(); }
}
