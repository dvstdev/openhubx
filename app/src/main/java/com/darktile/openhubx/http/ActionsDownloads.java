package com.darktile.openhubx.http;

import androidx.annotation.NonNull;

import com.darktile.openhubx.AppConfig;
import com.darktile.openhubx.AppData;
import com.darktile.openhubx.auth.GhAppTokenRefresher;
import com.darktile.openhubx.http.error.HttpForbiddenError;
import com.darktile.openhubx.http.error.UnauthorizedError;
import com.darktile.openhubx.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Blocking helpers for Actions files. Call them off the main thread.
 * Artifact zips need a signed link: GitHub returns it as a 302 that we read instead of follow,
 * so a download manager can fetch it without our token.
 */
public final class ActionsDownloads {

    /** Keep only the end of a log; failures are almost always near the end. */
    public static final int LOG_TAIL_BYTES = 512 * 1024;

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*[A-Za-z]");
    private static final Pattern TIMESTAMP =
            Pattern.compile("(?m)^\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d(\\.\\d+)?Z ");

    private static OkHttpClient noRedirectClient;

    private ActionsDownloads() {}

    /** Returns the short-lived signed URL of an artifact zip. */
    @NonNull
    public static String resolveArtifactUrl(@NonNull String owner, @NonNull String repo,
                                            long artifactId) throws Exception {
        String token = AppData.INSTANCE.getAccessToken();
        if (StringUtils.isBlank(token)) throw new UnauthorizedError();
        if (!token.startsWith("Basic")) token = GhAppTokenRefresher.INSTANCE.ensureFresh(token);
        String auth = token.startsWith("Basic") ? token : "token " + token;

        HttpUrl url = HttpUrl.get(AppConfig.GITHUB_API_BASE_URL).newBuilder()
                .addPathSegment("repos").addPathSegment(owner).addPathSegment(repo)
                .addPathSegment("actions").addPathSegment("artifacts")
                .addPathSegment(String.valueOf(artifactId)).addPathSegment("zip")
                .build();
        Request request = new Request.Builder().url(url)
                .header("Authorization", auth)
                .header("Accept", "application/vnd.github+json")
                .build();
        try (Response response = client().newCall(request).execute()) {
            String location = response.header("Location");
            if (response.isRedirect() && !StringUtils.isBlank(location)) return location;
            if (response.code() == 401) throw new UnauthorizedError();
            if (response.code() == 403) throw new HttpForbiddenError();
            throw new IOException("HTTP " + response.code());
        }
    }

    /**
     * Reads a log body and keeps the last {@link #LOG_TAIL_BYTES}. A cut log starts with
     * {@code cutNote} on its own line.
     */
    @NonNull
    public static String readLogTail(@NonNull ResponseBody body, @NonNull String cutNote)
            throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        boolean cut = false;
        byte[] buf = new byte[16 * 1024];
        try (InputStream in = body.byteStream()) {
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > 2 * LOG_TAIL_BYTES) {
                    byte[] all = out.toByteArray();
                    out.reset();
                    out.write(all, all.length - LOG_TAIL_BYTES, LOG_TAIL_BYTES);
                    cut = true;
                }
            }
        }
        byte[] all = out.toByteArray();
        int start = Math.max(0, all.length - LOG_TAIL_BYTES);
        cut |= start > 0;
        String text = new String(all, start, all.length - start, StandardCharsets.UTF_8);
        if (cut) {
            int firstLine = text.indexOf('\n');
            if (firstLine >= 0) text = text.substring(firstLine + 1);
            return cutNote + "\n\n" + cleanLog(text);
        }
        return cleanLog(text);
    }

    /** Drops ANSI colour codes and the per-line timestamps GitHub prefixes. */
    @NonNull
    public static String cleanLog(@NonNull String raw) {
        String text = ANSI.matcher(raw).replaceAll("");
        text = TIMESTAMP.matcher(text).replaceAll("");
        return text.replace("\uFEFF", "");
    }

    private static synchronized OkHttpClient client() {
        if (noRedirectClient == null) {
            noRedirectClient = new OkHttpClient.Builder()
                    .connectTimeout(AppConfig.HTTP_TIME_OUT, TimeUnit.MILLISECONDS)
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .build();
        }
        return noRedirectClient;
    }
}
