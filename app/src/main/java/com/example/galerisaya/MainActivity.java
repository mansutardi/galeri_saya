package com.example.galerisaya;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.VideoView;
import android.media.MediaPlayer;

import java.util.ArrayList;

public class MainActivity extends Activity {
    private final ArrayList<Item> photos = new ArrayList<>();
    private final ArrayList<Item> videos = new ArrayList<>();
    private final ArrayList<Item> audios = new ArrayList<>();

    private LinearLayout root;
    private int currentTab = 0;
    private int videoIndex = 0;
    private VideoView videoView;
    private MediaPlayer audioPlayer;

    private static class Item {
        Uri uri;
        String name;

        Item(Uri uri, String name) {
            this.uri = uri;
            this.name = name;
        }
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(17, 17, 22));
        getWindow().setNavigationBarColor(Color.rgb(17, 17, 22));

        if (hasMediaPermission()) {
            loadMedia();
            showHome();
        } else {
            requestMediaPermission();
        }
    }

    private boolean hasMediaPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO)
                    == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestMediaPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[] {
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            }, 10);
        } else {
            requestPermissions(new String[] {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }, 10);
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 10 && hasMediaPermission()) {
            loadMedia();
            showHome();
        } else {
            showMessage("Izin media diperlukan untuk menampilkan file.");
        }
    }

    private void loadMedia() {
        photos.clear();
        videos.clear();
        audios.clear();

        readItems(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME, photos);

        readItems(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME, videos);

        readItems(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME, audios);
    }

    private void readItems(Uri collection, String idColumn, String nameColumn,
                           ArrayList<Item> destination) {
        String[] projection = { idColumn, nameColumn };
        String sortOrder = nameColumn + " ASC";

        try (Cursor cursor = getContentResolver().query(
                collection, projection, null, null, sortOrder)) {
            if (cursor == null) return;

            int idIndex = cursor.getColumnIndexOrThrow(idColumn);
            int nameIndex = cursor.getColumnIndexOrThrow(nameColumn);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idIndex);
                String name = cursor.getString(nameIndex);
                Uri uri = ContentUris.withAppendedId(collection, id);
                destination.add(new Item(uri, name == null ? "Media" : name));
            }
        } catch (Exception ignored) {
            // Jika suatu jenis media tidak tersedia, tab lain tetap bisa dipakai.
        }
    }

    private void showHome() {
        stopPlayers();
        currentTab = 0;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17, 17, 22));

        TextView title = new TextView(this);
        title.setText("Galeri Saya");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setPadding(18, 18, 18, 10);
        root.addView(title);

        LinearLayout tabs = new LinearLayout(this);
        String[] labels = {"Foto", "Video", "Audio"};
        for (int i = 0; i < labels.length; i++) {
            final int selected = i;
            Button button = new Button(this);
            button.setText(labels[i]);
            button.setAllCaps(false);
            button.setOnClickListener(v -> showTab(selected));
            tabs.addView(button, new LinearLayout.LayoutParams(0, 52, 1));
        }
        root.addView(tabs);

        FrameLayout content = new FrameLayout(this);
        content.setId(android.R.id.content);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
        showTab(currentTab);
    }

    private void showTab(int tab) {
        currentTab = tab;
        if (root == null) return;

        FrameLayout content = root.findViewById(android.R.id.content);
        content.removeAllViews();

        if (tab == 2) {
            showAudioList(content);
            return;
        }

        ArrayList<Item> items = tab == 0 ? photos : videos;
        if (items.isEmpty()) {
            showEmpty(content, "Belum ada media di perangkat.");
            return;
        }

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setVerticalSpacing(4);
        grid.setHorizontalSpacing(4);
        grid.setPadding(4, 4, 4, 4);
        grid.setAdapter(new ArrayAdapter<Item>(this, 0, items) {
            @Override
            public View getView(int position, View convertView,
                                android.view.ViewGroup parent) {
                FrameLayout cell = new FrameLayout(MainActivity.this);
                cell.setBackgroundColor(Color.rgb(38, 38, 46));

                ImageView image = new ImageView(MainActivity.this);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                image.setImageURI(items.get(position).uri);
                cell.addView(image, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

                if (tab == 1) {
                    TextView play = new TextView(MainActivity.this);
                    play.setText("▶");
                    play.setTextSize(28);
                    play.setTextColor(Color.WHITE);
                    play.setGravity(Gravity.CENTER);
                    cell.addView(play, new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT));
                }
                return cell;
            }
        });

        grid.setOnItemClickListener((parent, view, position, id) -> {
            if (tab == 0) showPhoto(items.get(position));
            else showVideo(position);
        });
        content.addView(grid);
    }

    private void showPhoto(Item item) {
        ImageView image = new ImageView(this);
        image.setBackgroundColor(Color.BLACK);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageURI(item.uri);
        image.setOnClickListener(v -> showHome());
        setContentView(image);
    }

    private void showVideo(int start) {
        stopPlayers();
        videoIndex = start;
        playVideoAtCurrentIndex();
    }

    private void playVideoAtCurrentIndex() {
        if (videoIndex < 0 || videoIndex >= videos.size()) {
            showHome();
            return;
        }

        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);

        videoView = new VideoView(this);
        videoView.setVideoURI(videos.get(videoIndex).uri);
        videoView.setOnPreparedListener(MediaPlayer::start);
        screen.addView(videoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        TextView caption = new TextView(this);
        caption.setText((videoIndex + 1) + " dari " + videos.size()
                + "\nGeser ke atas/bawah untuk pindah video");
        caption.setTextColor(Color.WHITE);
        caption.setTextSize(15);
        caption.setPadding(18, 12, 18, 24);
        FrameLayout.LayoutParams captionParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        screen.addView(caption, captionParams);

        screen.setOnTouchListener(new View.OnTouchListener() {
            float startY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startY = event.getY();
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    float distance = event.getY() - startY;
                    if (Math.abs(distance) > 80) {
                        videoIndex += distance < 0 ? 1 : -1;
                        playVideoAtCurrentIndex();
                    }
                    return true;
                }
                return true;
            }
        });

        setContentView(screen);
    }

    private void showAudioList(FrameLayout content) {
        if (audios.isEmpty()) {
            showEmpty(content, "Belum ada audio di perangkat.");
            return;
        }

        ListView list = new ListView(this);
        ArrayList<String> names = new ArrayList<>();
        for (Item item : audios) names.add("♫  " + item.name);

        list.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, names));
        list.setOnItemClickListener((parent, view, position, id) ->
                playAudio(position));
        content.addView(list);
    }

    private void playAudio(int index) {
        stopPlayers();
        try {
            audioPlayer = new MediaPlayer();
            audioPlayer.setDataSource(this, audios.get(index).uri);
            audioPlayer.setOnPreparedListener(MediaPlayer::start);
            audioPlayer.prepareAsync();
            showMessage("Memutar: " + audios.get(index).name);
        } catch (Exception e) {
            showMessage("Audio tidak dapat diputar.");
        }
    }

    private void showEmpty(FrameLayout content, String message) {
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextColor(Color.WHITE);
        text.setGravity(Gravity.CENTER);
        content.addView(text, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void showMessage(String message) {
        android.widget.Toast.makeText(this, message,
                android.widget.Toast.LENGTH_LONG).show();
    }

    private void stopPlayers() {
        if (videoView != null) {
            videoView.stopPlayback();
            videoView = null;
        }
        if (audioPlayer != null) {
            try {
                audioPlayer.stop();
                audioPlayer.release();
            } catch (Exception ignored) { }
            audioPlayer = null;
        }
    }

    @Override
    protected void onDestroy() {
        stopPlayers();
        super.onDestroy();
    }
}
