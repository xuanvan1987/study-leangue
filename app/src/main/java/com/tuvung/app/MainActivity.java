package com.tuvung.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;
import java.util.*;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady;
    private SpeechRecognizer rec;
    private int session;
    private ValueCallback<android.net.Uri[]> picker;

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 9 && picker != null) {
            picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            picker = null;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        tts = new TextToSpeech(this, s -> ttsReady = s == TextToSpeech.SUCCESS);
        tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onError(String id) {}
            public void onDone(String id) {
                runOnUiThread(() -> web.evaluateJavascript("window.__tts && window.__tts()", null));
            }
        });
        web = new WebView(this);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<android.net.Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                try { startActivityForResult(p.createIntent(), 9); }
                catch (Exception e) { picker = null; return false; }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
        askPermissions();
    }

    private void askPermissions() {
        List<String> p = new ArrayList<>();
        p.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33) {
            p.add(Manifest.permission.POST_NOTIFICATIONS);
            p.add(Manifest.permission.READ_MEDIA_AUDIO);
            p.add(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            p.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }
        requestPermissions(p.toArray(new String[0]), 1);
    }

    private void emit(int id, String type, String data) {
        if (id != session) return;
        web.evaluateJavascript("window.__rec(" + id + ",'" + type + "'," + JSONObject.quote(data) + ")", null);
    }

    private void stopRec() {
        if (rec != null) { rec.destroy(); rec = null; }
    }

    private void startRec(int id, String lang) {
        stopRec();
        session = id;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2);
            emit(id, "error", "not-allowed"); emit(id, "end", "");
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            emit(id, "error", "service-not-allowed"); emit(id, "end", "");
            return;
        }
        tts.stop();
        rec = SpeechRecognizer.createSpeechRecognizer(this);
        rec.setRecognitionListener(new RecognitionListener() {
            public void onResults(Bundle b) {
                ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (r == null || r.isEmpty()) emit(id, "error", "no-speech");
                else emit(id, "result", r.get(0));
                emit(id, "end", "");
            }
            public void onError(int e) { emit(id, "error", "code-" + e); emit(id, "end", ""); }
            public void onReadyForSpeech(Bundle b) {}
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int t, Bundle b) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        rec.startListening(i);
    }

    private class Bridge {
        @JavascriptInterface
        public String getReminder() { return Reminder.get(MainActivity.this); }
        @JavascriptInterface
        public void setReminder(boolean on, int h, int m) {
            Reminder.set(MainActivity.this, on, h, m);
            if (on && Build.VERSION.SDK_INT >= 33)
                runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3));
        }
        @JavascriptInterface
        public void speak(String text, float rate, String lang, String want, float pitch) {
            runOnUiThread(() -> {
                if (!ttsReady) return;
                if (tts.setLanguage(Locale.forLanguageTag(lang)) < 0) {
                    android.widget.Toast.makeText(MainActivity.this, "Máy chưa có giọng đọc này. Hãy tải thêm.", android.widget.Toast.LENGTH_LONG).show();
                    try { startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); } catch (Exception e) {}
                    return;
                }
                tts.setSpeechRate(rate);
                android.speech.tts.Voice found = null;
                Set<android.speech.tts.Voice> all = tts.getVoices();
                if (all != null) for (String w : want.split(",")) {
                    for (android.speech.tts.Voice v : all)
                        if (found == null && !w.isEmpty() && v.getName().startsWith(w) && !v.isNetworkConnectionRequired()) found = v;
                }
                if (found != null) tts.setVoice(found);
                tts.setPitch(found != null ? 1f : pitch);
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "w");
            });
        }
        @JavascriptInterface
        public void cancel() { runOnUiThread(() -> tts.stop()); }
        @JavascriptInterface
        public void listen(int id, String lang) { runOnUiThread(() -> startRec(id, lang)); }
        @JavascriptInterface
        public void abort() { runOnUiThread(() -> { session = 0; stopRec(); }); }
    }

    @Override
    protected void onPause() { super.onPause(); tts.stop(); session = 0; stopRec(); }

    @Override
    protected void onDestroy() { stopRec(); tts.shutdown(); web.destroy(); super.onDestroy(); }
}
