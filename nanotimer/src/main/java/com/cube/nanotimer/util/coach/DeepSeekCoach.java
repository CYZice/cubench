package com.cube.nanotimer.util.coach;

import android.content.Context;
import android.util.AtomicFile;

import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.coach.PersonalCoachPlan;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONException;
import org.json.JSONObject;

/** One manual DeepSeek request; the key stays in the app's private, non-backed-up directory. */
final class DeepSeekCoach {
  private static final String ENDPOINT = "https://api.deepseek.com/chat/completions";
  private static final String MODEL = "deepseek-v4-flash";

  private final AtomicFile keyFile;

  DeepSeekCoach(Context context) {
    keyFile = new AtomicFile(new File(context.getNoBackupFilesDir(), "deepseek-coach-key"));
  }

  boolean hasKey() {
    return keyFile.getBaseFile().isFile();
  }

  void saveKey(String key) throws IOException {
    FileOutputStream out = keyFile.startWrite();
    try {
      out.write(key.getBytes(StandardCharsets.UTF_8));
      keyFile.finishWrite(out);
    } catch (IOException e) {
      keyFile.failWrite(out);
      throw e;
    }
  }

  CoachReply requestPlan(CoachPayload payload) throws IOException {
    String key;
    try {
      key = new String(keyFile.readFully(), StandardCharsets.UTF_8);
    } catch (FileNotFoundException e) {
      return CoachReply.refused(CoachRefusal.UNAUTHORIZED);
    }

    HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
    try {
      byte[] body = PersonalCoachPlan.request(payload, MODEL)
          .put("thinking", new JSONObject().put("type", "disabled"))
          .toString().getBytes(StandardCharsets.UTF_8);
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(15_000);
      connection.setReadTimeout(90_000);
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setRequestProperty("Authorization", "Bearer " + key);
      connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      connection.setFixedLengthStreamingMode(body.length);
      try (OutputStream out = connection.getOutputStream()) {
        out.write(body);
      }
      int status = connection.getResponseCode();
      switch (status) {
        case 401:
        case 403:
          return CoachReply.refused(CoachRefusal.UNAUTHORIZED);
        case 402:
          return CoachReply.refused(CoachRefusal.SPEND_CAP_REACHED);
        case 429:
          return CoachReply.refused(CoachRefusal.RATE_LIMITED);
        case 200:
          try (InputStream in = connection.getInputStream()) {
            ByteArrayOutputStream response = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) {
              response.write(buffer, 0, count);
            }
            JSONObject draft = PersonalCoachPlan.draft(response.toString("UTF-8"));
            return CoachReply.parse(200, PersonalCoachPlan.result(payload, draft).toString());
          }
        default:
          return CoachReply.refused(CoachRefusal.UPSTREAM_UNAVAILABLE);
      }
    } catch (JSONException | IllegalArgumentException e) {
      return CoachReply.refused(CoachRefusal.PLAN_REJECTED);
    } finally {
      connection.disconnect();
    }
  }
}
