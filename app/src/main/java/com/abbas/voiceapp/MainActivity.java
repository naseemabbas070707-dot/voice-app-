package com.abbas.voiceapp;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.RecognizerIntent;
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
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(40, 40, 40, 40);

        status = new TextView(this);
        status.setText("Button dabao aur bolo: WhatsApp kholo");
        status.setTextSize(20);
        status.setTextColor(Color.BLACK);
        status.setGravity(Gravity.CENTER);

        Button talk = new Button(this);
        talk.setText("Bolo");
        talk.setOnClickListener(v -> startListening());

        layout.addView(status);
        layout.addView(talk);
        setContentView(layout);

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        }
    }

    private void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo...");
        try {
            startActivityForResult(intent, REQ_SPEECH);
        } catch (Exception e) {
            status.setText("Is phone me speech recognition nahi mila");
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

    private void handleCommand(String text) {
        String[] fillers = {"kholo", "khol", "open", "खोलो", "खोल", "ओपन"};
        String name = text;
        for (String f : fillers) {
            name = name.replace(f, "");
        }
        name = name.trim();
        if (name.isEmpty()) {
            status.setText("Kaun si app? Dobara bolo");
            return;
        }
        openAppByName(name);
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
                    return;
                }
            }
        }
        status.setText("Ye app nahi mili: " + name);
    }
}
