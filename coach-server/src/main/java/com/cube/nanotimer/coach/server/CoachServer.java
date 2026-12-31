package com.cube.nanotimer.coach.server;

import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.coach.CoachPayloadBuilder;
import com.cube.nanotimer.coach.PersonalCoachPlan;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

/** A single-owner plan endpoint. Terminate HTTPS at the reverse proxy. */
public final class CoachServer {
  private static final int MAX_BODY = 512 * 1024;
  private static final int RETRY_SECONDS = 30;
  private static final URI DEEPSEEK = URI.create("https://api.deepseek.com/chat/completions");
  private final String device;
  private final String key;
  private final String model;
  private final Semaphore slot = new Semaphore(1);
  private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
      .build();
  private long lastRequest;

  CoachServer(String device, String key, String model) {
    this.device = UUID.fromString(device).toString();
    this.key = key;
    this.model = model;
  }

  public static void main(String[] args) throws IOException {
    CoachServer coach = new CoachServer(required("CUBENCH_COACH_DEVICE_ID"),
        required("DEEPSEEK_API_KEY"), required("DEEPSEEK_MODEL"));
    String bind = System.getenv().getOrDefault("COACH_BIND", "127.0.0.1");
    int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    HttpServer server = HttpServer.create(new InetSocketAddress(bind, port), 16);
    coach.routes(server);
    server.setExecutor(Executors.newFixedThreadPool(4));
    server.start();
    System.out.println("Cubench Coach listening on " + bind + ":" + port);
  }

  void routes(HttpServer server) {
    server.createContext("/healthz", exchange -> respond(exchange, 200,
        new JSONObject().put("status", "ok")));
    server.createContext("/v1/plan", this::handle);
  }

  private void handle(HttpExchange exchange) throws IOException {
    try {
      if (!"/v1/plan".equals(exchange.getRequestURI().getPath())
          || !"POST".equals(exchange.getRequestMethod())) {
        error(exchange, 405, "payload_invalid");
        return;
      }
      String presented = exchange.getRequestHeaders().getFirst("Coach-Id");
      if (presented == null || !MessageDigest.isEqual(device.getBytes(StandardCharsets.UTF_8),
          presented.getBytes(StandardCharsets.UTF_8))) {
        error(exchange, 401, "unauthorized");
        return;
      }
      byte[] bytes = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
      if (bytes.length > MAX_BODY) {
        error(exchange, 413, "payload_too_large");
        return;
      }
      CoachPayload payload;
      try {
        JSONObject request = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        payload = CoachPayload.parse(request.getJSONObject("payload").toString());
        if (!"3x3".equals(payload.getPuzzle()) || !"cfop".equals(payload.getMethod())) {
          throw new IllegalArgumentException("Only 3x3 CFOP plans are supported");
        }
      } catch (JSONException | IllegalArgumentException e) {
        error(exchange, 400, "payload_invalid");
        return;
      }
      if (payload.getCaseWindow() < CoachPayloadBuilder.PLAN_FLOOR) {
        error(exchange, 422, "insufficient_data");
        return;
      }
      if (!slot.tryAcquire()) {
        busy(exchange);
        return;
      }
      try {
        if (System.currentTimeMillis() - lastRequest < RETRY_SECONDS * 1000L) {
          busy(exchange);
          return;
        }
        lastRequest = System.currentTimeMillis();
        try {
          respond(exchange, 200, PersonalCoachPlan.result(payload, generate(payload)));
        } catch (JSONException | IllegalArgumentException e) {
          error(exchange, 422, "plan_rejected");
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          error(exchange, 503, "upstream_unavailable");
        } catch (IOException e) {
          error(exchange, 503, "upstream_unavailable");
        }
      } finally {
        slot.release();
      }
    } finally {
      exchange.close();
    }
  }

  private JSONObject generate(CoachPayload payload) throws IOException, InterruptedException {
    JSONObject body = PersonalCoachPlan.request(payload, model);
    HttpRequest request = HttpRequest.newBuilder(DEEPSEEK).timeout(Duration.ofSeconds(90))
        .header("Authorization", "Bearer " + key).header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() != 200) {
      System.err.println("DeepSeek returned HTTP " + response.statusCode());
      throw new IOException("DeepSeek did not return a plan");
    }
    return PersonalCoachPlan.draft(response.body());
  }

  private static String required(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Set " + name);
    }
    return value;
  }

  private static void error(HttpExchange exchange, int status, String code) throws IOException {
    respond(exchange, status, new JSONObject().put("error", new JSONObject().put("code", code)));
  }

  private static void busy(HttpExchange exchange) throws IOException {
    respond(exchange, 429, new JSONObject().put("error", new JSONObject()
        .put("code", "rate_limited").put("retry_after_s", RETRY_SECONDS)));
  }

  private static void respond(HttpExchange exchange, int status, JSONObject body) throws IOException {
    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
    exchange.getResponseHeaders().set("Cache-Control", "no-store");
    exchange.sendResponseHeaders(status, bytes.length);
    try (var out = exchange.getResponseBody()) {
      out.write(bytes);
    }
  }
}
