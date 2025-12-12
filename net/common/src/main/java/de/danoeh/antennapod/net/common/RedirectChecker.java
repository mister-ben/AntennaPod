package de.danoeh.antennapod.net.common;

import android.util.Log;
import androidx.annotation.Nullable;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.internal.http.StatusLine;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.Collections;

public abstract class RedirectChecker {
    private static final String TAG = "RedirectChecker";

    @Nullable
    public static String getNewUrlIfPermanentRedirect(Response response) {
        // detect 301 Moved permanently and 308 Permanent Redirect
        ArrayList<Response> responses = new ArrayList<>();
        while (response != null) {
            responses.add(response);
            response = response.priorResponse();
        }
        if (responses.size() < 2) {
            return null;
        }
        Collections.reverse(responses);
        int firstCode = responses.get(0).code();
        String firstUrl = responses.get(0).request().url().toString();
        String secondUrl = responses.get(1).request().url().toString();
        if (firstCode == HttpURLConnection.HTTP_MOVED_PERM || firstCode == StatusLine.HTTP_PERM_REDIRECT) {
            Log.d(TAG, "Detected permanent redirect from " + firstUrl + " to " + secondUrl);
            return secondUrl;
        } else if (secondUrl.equals(firstUrl.replace("http://", "https://"))) {
            Log.d(TAG, "Treating http->https non-permanent redirect as permanent: " + firstUrl);
            return secondUrl;
        }
        return null;
    }

    @Nullable
    public static String getNewUrlIfPermanentRedirect(String downloadUrl) {
        try {
            Request httpReq = new Request.Builder().url(downloadUrl).head().build();
            Response response = AntennapodHttpClient.getHttpClient().newCall(httpReq).execute();
            return RedirectChecker.getNewUrlIfPermanentRedirect(response);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String resolveStreamUrl(String initialUrl) {
        try {
            Request request = new Request.Builder()
                    .url(initialUrl).head().build();
            try (Response response = AntennapodHttpClient.getHttpClient().newCall(request).execute()) {
                // The response.request().url() will contain the final URL after following redirects
                String newUrl = response.request().url().toString();
                if (!initialUrl.equals(newUrl)) {
                    Log.d("StreamResolver", initialUrl + "\nredirected to\n" + newUrl);
                }
                return newUrl;
            }
        } catch (Exception e) {
            Log.e("StreamResolver", "Failed to resolve URL", e);
            return initialUrl; // Fallback to original if resolution fails
        }
    }
}
