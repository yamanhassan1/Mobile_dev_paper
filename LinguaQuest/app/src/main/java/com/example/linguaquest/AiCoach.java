package com.example.linguaquest;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import org.json.*;

/** Calls the Hugging Face chat endpoint on an OkHttp background thread. */
public class AiCoach {
    public interface Listener { void onSuccess(String text); void onFailure(String reason); }
    private static final OkHttpClient client = new OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build();

    public static void ask(List<String> words, Listener listener) {
        try {
            String prompt = "For each English word give its meaning, one example sentence and a short study tip. "
                    + "Plain text only. Words: " + String.join(", ", words);
            JSONObject body = new JSONObject().put("model", BuildConfig.HF_MODEL).put("max_tokens", 900)
                    .put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", prompt)));
            Request request = new Request.Builder().url("https://router.huggingface.co/v1/chat/completions")
                    .header("Authorization", "Bearer " + BuildConfig.HF_API_KEY)
                    .post(RequestBody.create(body.toString(), MediaType.get("application/json"))).build();
            client.newCall(request).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) { listener.onFailure("Offline or timed out"); }
                @Override public void onResponse(Call call, Response response) {
                    try (Response r = response) {
                        if (!r.isSuccessful()) { listener.onFailure("AI error " + r.code()); return; }
                        listener.onSuccess(new JSONObject(r.body().string()).getJSONArray("choices")
                                .getJSONObject(0).getJSONObject("message").getString("content"));
                    } catch (IOException | JSONException e) { listener.onFailure("Invalid AI response"); }
                }
            });
        } catch (JSONException e) { listener.onFailure("Could not build request"); }
    }
}
