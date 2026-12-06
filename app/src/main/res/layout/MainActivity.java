package com.example.luai;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText inputMessage;
    private TextView chatResponse;
    private Button sendButton;
    
    // مفتاح الـ API الخاص بك
    private static final String API_KEY = "AQ.Ab8RN6KuF2-_aNT_zfgFSSfv_hgU7jz3eCNFEPWbeg24ubIiaA";
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + API_KEY;

    private TextToSpeech tts;
    private OkHttpClient client;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inputMessage = findViewById(R.id.inputMessage);
        chatResponse = findViewById(R.id.chatResponse);
        sendButton = findViewById(R.id.sendButton);

        client = new OkHttpClient();

        // تهيئة محرك النص إلى كلام (TTS)
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ar", "SA"));
            }
        });

        sendButton.setOnClickListener(v -> {
            String prompt = inputMessage.getText().toString().trim();
            if (!prompt.isEmpty()) {
                callGeminiAPI(prompt);
            } else {
                Toast.makeText(MainActivity.this, "الرجاء إدخال نص أولاً", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void callGeminiAPI(String prompt) {
        chatResponse.setText("جاري التفكير...");

        try {
            JSONObject jsonBody = new JSONObject();
            JSONArray contentsArray = new JSONArray();
            JSONObject contentObj = new JSONObject();
            JSONArray partsArray = new JSONArray();
            JSONObject partObj = new JSONObject();

            partObj.put("text", prompt);
            partsArray.put(partObj);
            contentObj.put("parts", partsArray);
            contentsArray.put(contentObj);
            jsonBody.put("contents", contentsArray);

            RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.parse("application/json; charset=utf-8"));
            Request request = new Request.Builder()
                    .url(URL)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> chatResponse.setText("خطأ في الاتصال بالإنترنت"));
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        try {
                            String responseData = response.body().string();
                            JSONObject jsonResponse = new JSONObject(responseData);
                            String answer = jsonResponse.getJSONArray("candidates")
                                    .getJSONObject(0)
                                    .getJSONObject("content")
                                    .getJSONArray("parts")
                                    .getJSONObject(0)
                                    .getString("text");

                            runOnUiThread(() -> {
                                chatResponse.setText(answer);
                                tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, null);
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> chatResponse.setText("خطأ في تحليل البيانات"));
                        }
                    } else {
                        runOnUiThread(() -> chatResponse.setText("خطأ من الخادم: " + response.code()));
                    }
                }
            });

        } catch (Exception e) {
            chatResponse.setText("حدث خطأ غير متوقع");
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
