package com.cube.nanotimer.services.db;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LegacyCubeScoresTest {
  @Test
  public void stopsAtFirstSolvedStateEvenIfMoreTurnsFollow() {
    assertEquals(1100, LegacyCubeScores.confirmedDuration(
        "R U2", "[y] U@0 x'@100 U@180 R'@1100 U'@1250 U@1350", 1100, false));
  }

  @Test
  public void ignoresSplitsThatDoNotConfirmTheFirstSolvedState() {
    assertEquals(0, LegacyCubeScores.confirmedDuration(
        "R U2", "U2@0 R'@1100 U'@1250 U@1350", 1350, false));
    assertEquals(0, LegacyCubeScores.confirmedDuration(
        "R U2", "U2@0 L'@1100", 1100, false));
  }

  @Test
  public void earlierCandidateOnlyRevisitsTracesWithTrailingTurns() {
    assertEquals(1100, LegacyCubeScores.confirmedDuration(
        "R U2", "U2@0 R'@1100 U'@1250", 1100, true));
    assertEquals(0, LegacyCubeScores.confirmedDuration(
        "R U2", "U2@0 R'@1100", 1100, true));
  }
}
