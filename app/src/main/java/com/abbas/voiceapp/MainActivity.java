package com.abbas.voiceapp;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_SPEECH = 100;
    private static final int REQ_MIC = 101;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(40, 40, 40, 40);

        status = new TextView(this);
        status.setText("Bolo: torch jalao, ya WhatsApp kholo");
        status.setTextSize(20);
        status.setTextColor(Color.BLACK);
        status.setGravity(Gravity.CENTER);

        Button talk = new Button(this);
        talk.setText("Bolo");
        talk.setOnClickListener(v -> startListening());

        layout.addView(status);
        layout.addView(talk);
        setContentView(layout);

        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("hi", "IN"));
            }
        });

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        } else if (savedInstanceState == null) {
            startListening();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode == REQ_MIC && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) {
            startListening();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.shutdown();
        }
        super.onDestroy();
    }

    private void startListening() {
        handler.removeCallbacksAndMessages(null);
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo...");
        try {
            startActivityForResult(intent, REQ_SPEECH);
        } catch (Exception e) {
            status.setText("Speech recognition nahi mila");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String heard = results.get(0);
                status.setText("Suna: " + heard);
                handleCommand(heard.toLowerCase());
            }
        }
    }

    private void say(String text) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u");
    }

    private void done(String text) {
        say(text);
        handler.postDelayed(this::finish, 2500);
    }

    private boolean has(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }

    private void handleCommand(String text) {
        if (has(text, "torch", "flashlight", "flash light", "टॉर्च", "टार्च", "फ्लैश")) {
            boolean off = has(text, "band", "off", "bujha", "बंद", "ऑफ", "बुझा");
            setTorch(!off);
            return;
        }
        String[] fillers = {"kholo", "khol", "open", "karo", "खोलो", "खोल", "ओपन", "करो"};
        String name = text;
        for (String f : fillers) {
            name = name.replace(f, "");
        }
        name = name.replace("व्हाट्सएप", "whatsapp")
                .replace("फेसबुक", "facebook")
                .replace("यूट्यूब", "youtube")
                .replace("कैमरा", "camera")
                .replace("क्रोम", "chrome")
                .trim();
        if (name.isEmpty()) {
            say("कौन सी ऐप? दोबारा बोलिए");
            return;
        }
        openAppByName(name);
    }

    private void setTorch(boolean on) {
        CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (flash != null && flash) {
                    cm.setTorchMode(id, on);
                    status.setText(on ? "Torch on" : "Torch off");
                    done(on ? "टॉर्च जल गई" : "टॉर्च बंद हो गई");
                    return;
                }
            }
            say("इस फ़ोन में टॉर्च नहीं मिली");
        } catch (Exception e) {
            status.setText("Torch error: " + e.getMessage());
            say("टॉर्च नहीं चली");
        }
    }

    private void openAppByName(String name) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);

        for (ResolveInfo info : apps) {
            String label = info.loadLabel(pm).toString().toLowerCase();
            if (label.contains(name) || name.contains(label)) {
                Intent launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName);
                if (launch != null) {
                    status.setText("Khol raha hoon: " + label);
                    startActivity(launch);
                    done("ठीक है, " + label);
                    return;
                }
            }
        }
        status.setText("Ye app nahi mili: " + name);
        say("ये ऐप नहीं मिली");
    }
}
