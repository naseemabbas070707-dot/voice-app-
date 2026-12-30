package com.abbas.voiceapp;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.LinearLayout;

public class HandsFree extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        Button start = new Button(this);
        start.setText("Sunna shuru karo");
        start.setOnClickListener(v -> begin());
        Button stop = new Button(this);
        stop.setText("Band karo");
        stop.setOnClickListener(v -> stopService(new Intent(this, Listener.class)));
        layout.addView(start);
        layout.addView(stop);
        setContentView(layout);
    }

    private void begin() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        } else if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } else {
            startForegroundService(new Intent(this, Listener.class));
        }
    }

    public static class Listener extends Service implements RecognitionListener {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private SpeechRecognizer recognizer;

        @Override
        public void onCreate() {
            super.onCreate();
            NotificationChannel channel = new NotificationChannel(
                    "listen", "Listening", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
            startForeground(1, new Notification.Builder(this, "listen")
                    .setContentTitle("Voice App sun rahi hai")
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .build());
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(this);
            listen();
        }

        private void listen() {
            recognizer.cancel();
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            recognizer.startListening(i);
        }

        private void again() {
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(this::listen, 1000);
        }

        private void handle(String text) {
            if (!text.contains("suno") && !text.contains("सुनो")) {
                return;
            }
            String[] extra = {"sunno", "suno", "सुनो", "kholo", "khol", "open", "खोलो", "ओपन"};
            for (String w : extra) {
                text = text.replace(w, "");
            }
            if (text.contains("torch") || text.contains("टॉर्च")) {
                torch(!(text.contains("band") || text.contains("off")
                        || text.contains("बंद")));
                return;
            }
            String name = text.replace("फेसबुक", "facebook")
                    .replace("व्हाट्सएप", "whatsapp")
                    .replace("यूट्यूब", "youtube")
                    .replace(",", "").trim();
            if (name.isEmpty()) {
                return;
            }
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
                String label = info.loadLabel(pm).toString().toLowerCase();
                if (label.contains(name) || name.contains(label)) {
                    Intent open = pm.getLaunchIntentForPackage(info.activityInfo.packageName);
                    if (open != null) {
                        startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        return;
                    }
                }
            }
        }

        private void torch(boolean on) {
            CameraManager cm = getSystemService(CameraManager.class);
            try {
                for (String id : cm.getCameraIdList()) {
                    Boolean flash = cm.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if (flash != null && flash) {
                        cm.setTorchMode(id, on);
                        return;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        @Override
        public void onResults(Bundle results) {
            java.util.ArrayList<String> list =
                    results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (list != null && !list.isEmpty()) {
                handle(list.get(0).toLowerCase());
            }
            again();
        }

        @Override public void onError(int error) { again(); }
        @Override public void onReadyForSpeech(Bundle p) { }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float r) { }
        @Override public void onBufferReceived(byte[] data) { }
        @Override public void onEndOfSpeech() { }
        @Override public void onPartialResults(Bundle p) { }
        @Override public void onEvent(int type, Bundle p) { }
        @Override public IBinder onBind(Intent i) { return null; }

        @Override
        public void onDestroy() {
            handler.removeCallbacksAndMessages(null);
            recognizer.destroy();
            super.onDestroy();
        }
    }
}
