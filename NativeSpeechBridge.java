package com.example.masareefi;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.util.ArrayList;
import java.util.Locale;

public class NativeSpeechBridge implements RecognitionListener {
    private final MainActivity activity;
    private final WebView webView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private boolean active = false;
    private boolean listening = false;

    NativeSpeechBridge(MainActivity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
    }

    @JavascriptInterface public void start() {
        handler.post(() -> {
            active = true;
            activity.requestAudioPermission();
        });
    }

    @JavascriptInterface public void stop() {
        handler.post(() -> {
            active = false;
            listening = false;
            handler.removeCallbacksAndMessages(null);
            if (recognizer != null) {
                try { recognizer.cancel(); recognizer.destroy(); } catch (Exception ignored) {}
                recognizer = null;
            }
        });
    }

    void startRecognitionNow() {
        if (!active) return;
        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            sendToast("خدمة التعرف على الصوت غير متاحة على الجهاز");
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
            recognizer.setRecognitionListener(this);
        }
        startListening();
    }

    private void startListening() {
        if (!active || recognizer == null || listening) return;
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, activity.getPackageName());
        try { listening = true; recognizer.startListening(intent); }
        catch (Exception e) { listening = false; scheduleRestart(700); }
    }

    private void scheduleRestart(long delay) {
        if (active) handler.postDelayed(() -> { if (active) startListening(); }, delay);
    }

    private void sendResult(String value, boolean isFinal) {
        if (value == null || value.trim().isEmpty()) return;
        final String safe = org.json.JSONObject.quote(value);
        final String js = "if(window.onMasareefiNativeSpeech){window.onMasareefiNativeSpeech(" + safe + "," + isFinal + ");}";
        activity.runOnUiThread(() -> webView.evaluateJavascript(js, null));
    }

    private void sendToast(String message) {
        activity.runOnUiThread(() -> android.widget.Toast.makeText(activity, message, android.widget.Toast.LENGTH_LONG).show());
    }

    @Override public void onReadyForSpeech(Bundle params) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float rmsdB) {}
    @Override public void onBufferReceived(byte[] buffer) {}
    @Override public void onEndOfSpeech() { listening = false; scheduleRestart(350); }
    @Override public void onError(int error) {
        listening = false;
        if (!active) return;
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { active = false; sendToast("اسمح للتطبيق باستخدام الميكروفون"); }
        else scheduleRestart(650);
    }
    @Override public void onResults(Bundle results) {
        listening = false;
        ArrayList<String> matches = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) sendResult(matches.get(0), true);
        scheduleRestart(300);
    }
    @Override public void onPartialResults(Bundle partialResults) {
        ArrayList<String> matches = partialResults == null ? null : partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) sendResult(matches.get(0), false);
    }
    @Override public void onEvent(int eventType, Bundle params) {}
}
