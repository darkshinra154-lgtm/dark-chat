package com.darkchat.app.data;

import androidx.annotation.NonNull;
import com.darkchat.app.BuildConfig;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Pure Java 17 Supabase client (GoTrue Auth + PostgREST) for CodeAssist Android builds.
 * Replace SUPABASE_URL and SUPABASE_ANON_KEY in app/build.gradle before building in CodeAssist.
 */
public class DarkChatSupabaseRepository {
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient client = new OkHttpClient();
    private final String baseUrl = BuildConfig.SUPABASE_URL.replaceAll("/+$", "");
    private final String anonKey = BuildConfig.SUPABASE_ANON_KEY;
    private String accessToken = "";

    public interface JsonCallback {
        void onSuccess(String body);
        void onError(String message);
    }

    public boolean isConfigured() {
        return baseUrl.startsWith("http")
            && anonKey.length() > 20
            && !baseUrl.contains("YOUR_SUPABASE_URL");
    }

    public void setAccessToken(String token) {
        this.accessToken = token != null ? token : "";
    }

    public void signInWithEmail(String email, String password, JsonCallback callback) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("email", email.trim());
            payload.put("password", password);
            Request req = new Request.Builder()
                .url(baseUrl + "/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .post(RequestBody.create(payload.toString(), JSON))
                .build();
            execute(req, callback);
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    public void fetchConversations(String userId, JsonCallback callback) {
        try {
            String filter = URLEncoder.encode("{" + userId + "}", StandardCharsets.UTF_8.name());
            Request req = new Request.Builder()
                .url(baseUrl + "/rest/v1/conversations?member_uids=cs." + filter + "&order=updated_at.desc&limit=50")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer " + accessToken)
                .get()
                .build();
            execute(req, callback);
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    public void sendMessage(
        String conversationId,
        String senderUid,
        String senderName,
        JSONArray memberUids,
        String bodyText,
        JsonCallback callback
    ) {
        try {
            JSONObject msg = new JSONObject();
            msg.put("conversation_id", conversationId);
            msg.put("sender_uid", senderUid);
            msg.put("sender_name", senderName);
            msg.put("member_uids", memberUids);
            msg.put("body", bodyText.trim());
            msg.put("kind", "text");
            Request req = new Request.Builder()
                .url(baseUrl + "/rest/v1/messages")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer " + accessToken)
                .addHeader("Prefer", "return=minimal")
                .post(RequestBody.create(msg.toString(), JSON))
                .build();
            execute(req, callback);
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    private void execute(Request req, JsonCallback callback) {
        client.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    String body = r.body() != null ? r.body().string() : "";
                    if (r.isSuccessful()) {
                        callback.onSuccess(body);
                    } else {
                        callback.onError("HTTP " + r.code() + ": " + body);
                    }
                }
            }
        });
    }
}
