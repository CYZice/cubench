package com.cube.nanotimer.coach.server;

import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.coach.CoachPlan;
import com.cube.nanotimer.coach.PersonalCoachPlan;
import com.cube.nanotimer.drill.DrillSpec;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.Assert.assertEquals;

public class CoachServerTest {
  private static final String PAYLOAD = """
      {"schema_version":22,"puzzle":"3x3","method":"cfop",
       "windows":{"families":100,"cases":100,"drills":0},
       "cases":[{"code":"pll_gb","count":10,"mean_ms":4200,"std_dev_ms":500,
                 "best_ms":3500,"rejection_rate":0.0}]}
      """;

  private static final String DRAFT = """
      {"headline":"优先练习 PLL Gb","focus":[{"reason":"slow_case","codes":["pll_gb"],
       "evidence":[{"path":"cases.pll_gb.mean_ms","value":4200}],
       "text":"复习 Gb 的执行，先做几轮专项练习。","potential":4,"high_priority":true,
       "drill":{"type":"case_execution","cases":["pll_gb"]}}]}
      """;

  @Test public void validPlanUsesTheAndroidContract() {
    CoachPayload payload = CoachPayload.parse(PAYLOAD);
    JSONObject request = PersonalCoachPlan.request(payload, "deepseek-v4-flash");
    JSONArray messages = request.getJSONArray("messages");
    assertEquals(2, messages.length());
    assertEquals(payload.toJson(), messages.getJSONObject(1).getString("content"));
    assertEquals("json_object", request.getJSONObject("response_format").getString("type"));
    JSONObject completion = new JSONObject().put("choices", new JSONArray().put(
        new JSONObject().put("message", new JSONObject().put("content", DRAFT))));
    JSONObject reply = PersonalCoachPlan.result(payload, PersonalCoachPlan.draft(completion.toString()));
    assertEquals("ready", reply.getString("status"));
    CoachPlan plan = CoachPlan.parse(reply.getJSONObject("plan").toString());
    assertEquals(4, plan.getFocus().get(0).getPotential());
    DrillSpec drill = DrillSpec.fromJson(plan.getFocus().get(0).getDrill());
    assertEquals(DrillSpec.Type.CASE_EXECUTION, drill.getType());
    assertEquals("pll_gb", drill.getCases().get(0));
  }

  @Test(expected = IllegalArgumentException.class) public void rejectsInventedEvidence() {
    PersonalCoachPlan.result(CoachPayload.parse(PAYLOAD),
        new JSONObject(DRAFT.replace("4200", "3200")));
  }

  @Test(expected = IllegalArgumentException.class) public void rejectsUndealableCases() {
    PersonalCoachPlan.result(CoachPayload.parse(PAYLOAD),
        new JSONObject(DRAFT.replace("pll_gb", "pll_zz")));
  }

  @Test public void f2lDrillCaseDoesNotHaveToBeAStatisticsCode() {
    JSONObject draft = new JSONObject("""
        {"headline":"练习配对","focus":[{"reason":"slow_step","codes":["f2l"],
         "evidence":[{"path":"families.f2l.mean_ms","value":4500}],"text":"练基本配对。",
         "drill":{"type":"f2l_pair","cases":["pair_1"]}}]}
        """);
    CoachPayload payload = CoachPayload.parse(new JSONObject(PAYLOAD)
        .put("families", new JSONArray().put(new JSONObject()
            .put("code", "f2l").put("count", 100).put("mean_ms", 4500)
            .put("std_dev_ms", 350).put("best_ms", 3500).put("rejection_rate", 0)))
        .toString());
    CoachPlan plan = CoachPlan.parse(PersonalCoachPlan.result(payload, draft)
        .getJSONObject("plan").toString());
    DrillSpec drill = DrillSpec.fromJson(plan.getFocus().get(0).getDrill());
    assertEquals(DrillSpec.Type.F2L_PAIR, drill.getType());
    assertEquals("pair_1", drill.getCases().get(0));
  }

  @Test public void privateEndpointChecksDeviceAndSampleBeforeCallingModel() throws Exception {
    String device = UUID.randomUUID().toString();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    new CoachServer(device, "unused", "unused").routes(server);
    server.start();
    try {
      URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/plan");
      String body = new JSONObject().put("payload", new JSONObject(
          PAYLOAD.replace("\"cases\":100", "\"cases\":66"))).toString();
      HttpClient client = HttpClient.newHttpClient();
      HttpResponse<String> unauthorized = client.send(HttpRequest.newBuilder(uri)
          .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
          HttpResponse.BodyHandlers.ofString());
      assertEquals(401, unauthorized.statusCode());
      HttpResponse<String> thin = client.send(HttpRequest.newBuilder(uri).header("Coach-Id", device)
          .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
          HttpResponse.BodyHandlers.ofString());
      assertEquals(422, thin.statusCode());
      assertEquals("insufficient_data",
          new JSONObject(thin.body()).getJSONObject("error").getString("code"));
    } finally {
      server.stop(0);
    }
  }
}
