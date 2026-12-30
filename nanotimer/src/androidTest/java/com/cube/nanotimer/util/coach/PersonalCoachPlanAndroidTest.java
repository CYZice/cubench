package com.cube.nanotimer.util.coach;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.coach.CoachPlan;
import com.cube.nanotimer.coach.PersonalCoachPlan;
import com.cube.nanotimer.drill.DrillSpec;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class PersonalCoachPlanAndroidTest {
  private static final String PAYLOAD = """
      {"schema_version":22,"puzzle":"3x3","method":"cfop",
       "families":[{"code":"cross","count":100,"mean_ms":3000,"std_dev_ms":400,
                    "best_ms":2400,"rejection_rate":0}],
       "cases":[{"code":"pll_gb","count":10,"mean_ms":4200,"std_dev_ms":500,
                 "best_ms":3500,"rejection_rate":0}]}
      """;

  @Test
  public void generatedPlanAcceptsCrossDrillWithoutCases() throws Exception {
    DrillSpec drill = parseDrill("""
        {"headline":"练习十字","focus":[{"reason":"unplanned_cross","codes":["cross"],
         "evidence":[{"path":"families.cross.mean_ms","value":3000}],"text":"先观察十字。",
         "drill":{"type":"cross","cases":[]}}]}
        """);
    assertEquals(DrillSpec.Type.CROSS, drill.getType());
  }

  @Test
  public void generatedPlanAcceptsExecutionDrillWithCitedCase() throws Exception {
    DrillSpec drill = parseDrill("""
        {"headline":"练习 PLL Gb","focus":[{"reason":"slow_case","codes":["pll_gb"],
         "evidence":[{"path":"cases.pll_gb.mean_ms","value":4200}],"text":"复习 Gb 的执行。",
         "drill":{"type":"case_execution","cases":["pll_gb"]}}]}
        """);
    assertEquals(DrillSpec.Type.CASE_EXECUTION, drill.getType());
    assertEquals("pll_gb", drill.getCases().get(0));
  }

  private static DrillSpec parseDrill(String draft) throws Exception {
    JSONObject response = new JSONObject().put("choices", new JSONArray().put(
        new JSONObject().put("message", new JSONObject().put("content", draft))));
    JSONObject reply = PersonalCoachPlan.result(CoachPayload.parse(PAYLOAD),
        PersonalCoachPlan.draft(response.toString()));
    assertEquals("ready", reply.getString("status"));
    CoachPlan plan = CoachPlan.parse(reply.getJSONObject("plan").toString());
    return DrillSpec.fromJson(plan.getFocus().get(0).getDrill());
  }
}
