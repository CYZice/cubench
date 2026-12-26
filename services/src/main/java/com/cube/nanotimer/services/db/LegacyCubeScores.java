package com.cube.nanotimer.services.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.cube.nanotimer.session.TimesStatistics;
import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.model.Face;
import com.cube.nanotimer.vo.CubeType;
import com.cube.nanotimer.vo.SolveTime;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Corrects legacy cube scores and retains the original unpenalized time. */
final class LegacyCubeScores {
  private static final int[] AVERAGE_SIZES = {5, 12, 50, 100};
  private static final String FACE_TURN = "[URFDLB]['2]?";
  private static final Pattern SCRAMBLE_TURN = Pattern.compile(FACE_TURN);
  private static final Pattern TURN = Pattern.compile("(" + FACE_TURN + "|[xyz]['2]?)@(-?[0-9]+)");

  private LegacyCubeScores() {
  }

  static void correct(SQLiteDatabase db, boolean onlyTrailingTurns) {
    // Legacy records do not store how the timer was stopped. Use the completed trace as the
    // score for standard smart-cube solves, only when all four saved splits confirm its endpoint.
    String query = "SELECT h.id, h.solvetype_id, h.time, h.plustwo, h.scramble, h.smartcube_moves, SUM(s.time)"
        + " FROM timehistory h JOIN solvetype t ON t.id = h.solvetype_id"
        + " JOIN smartcube_solvestep s ON s.timehistory_id = h.id AND s.sub_index IS NULL"
        + " WHERE h.time > 0 AND h.smartcube_method = 'CFOP' AND h.smartcube_stopped_step IS NULL"
        + " AND h.smartcube_cube <> '' AND h.scramble <> ''"
        + " AND h.score_before_cube_correction IS NULL"
        + " AND COALESCE(t.blind, 0) = 0 AND t.cubetype_id = ? AND t.scrambletype IS NULL"
        + " AND NOT EXISTS (SELECT 1 FROM solvetypestep p WHERE p.solvetype_id = t.id)"
        + " GROUP BY h.id HAVING COUNT(*) = 4 AND COUNT(DISTINCT s.step_index) = 4"
        + " AND MIN(s.step_index) = 0 AND MAX(s.step_index) = 3 AND MIN(s.time) >= 0";
    List<ContentValues> corrections = new ArrayList<>();
    List<String> ids = new ArrayList<>();
    Set<Integer> types = new TreeSet<>();
    try (Cursor cursor = db.rawQuery(query, new String[] {String.valueOf(CubeType.THREE_BY_THREE.getId())})) {
      while (cursor.moveToNext()) {
        long duration = confirmedDuration(
            cursor.getString(4), cursor.getString(5), cursor.getLong(6), onlyTrailingTurns);
        if (duration <= 0) {
          continue;
        }
        long penalty = cursor.getInt(3) == 1 ? SolveTime.PLUS_TWO_PENALTY_MS : 0;
        long oldTime = cursor.getLong(2);
        if (oldTime <= penalty || duration + penalty == oldTime) {
          continue;
        }
        ContentValues values = new ContentValues();
        values.put(DB.COL_TIMEHISTORY_SCORE_BEFORE_CUBE_CORRECTION, oldTime - penalty);
        values.put(DB.COL_TIMEHISTORY_TIME, duration + penalty);
        corrections.add(values);
        ids.add(cursor.getString(0));
        types.add(cursor.getInt(1));
      }
    }
    for (int i = 0; i < corrections.size(); i++) {
      db.update(DB.TABLE_TIMEHISTORY, corrections.get(i), "id = ?", new String[] {ids.get(i)});
    }
    for (int type : types) {
      rebuildStatistics(db, type);
    }
  }

  static long confirmedDuration(String scramble, String trace, long splitsMs, boolean onlyTrailingTurns) {
    if (scramble == null || trace == null || splitsMs <= 0
        || splitsMs > Integer.MAX_VALUE - SolveTime.PLUS_TWO_PENALTY_MS) {
      return 0;
    }
    CubieCube cube = new CubieCube();
    for (String token : scramble.trim().split("\\s+")) {
      if (!SCRAMBLE_TURN.matcher(token).matches()) {
        return 0;
      }
      apply(cube, token);
    }
    if (trace.startsWith("[")) {
      int end = trace.indexOf(']');
      if (end < 0) {
        return 0;
      }
      trace = trace.substring(end + 1);
    }
    long last = -1;
    long firstSolved = -1;
    for (String token : trace.trim().split(" +")) {
      Matcher turn = TURN.matcher(token);
      if (!turn.matches()) {
        return 0;
      }
      String notation = turn.group(1);
      if ("xyz".indexOf(notation.charAt(0)) >= 0) {
        continue;
      }
      long offset;
      try {
        offset = Long.parseLong(turn.group(2));
      } catch (NumberFormatException ignored) {
        return 0;
      }
      if ((last < 0 && offset != 0) || offset < last) {
        return 0;
      }
      last = offset;
      if (firstSolved < 0) {
        apply(cube, notation);
        if (cube.isSolved()) {
          firstSolved = offset;
        }
      }
    }
    return firstSolved == splitsMs && (!onlyTrailingTurns || last > firstSolved) ? firstSolved : 0;
  }

  private static void apply(CubieCube cube, String notation) {
    Face face = Face.valueOf(notation.substring(0, 1));
    cube.applyMove(face, notation.endsWith("'"));
    if (notation.endsWith("2")) {
      cube.applyMove(face, false);
    }
  }

  private static void rebuildStatistics(SQLiteDatabase db, int type) {
    String[] args = {String.valueOf(type)};
    List<Integer> ids = new ArrayList<>();
    List<Long> times = new ArrayList<>();
    try (Cursor cursor = db.rawQuery("SELECT id, time FROM timehistory WHERE solvetype_id = ?"
        + " ORDER BY timestamp, id", args)) {
      while (cursor.moveToNext()) {
        ids.add(cursor.getInt(0));
        times.add(cursor.getLong(1));
      }
    }
    LinkedList<Long> window = new LinkedList<>();
    ContentValues values = new ContentValues();
    long best = Long.MAX_VALUE;
    for (int i = 0; i < times.size(); i++) {
      long time = times.get(i);
      window.addFirst(time);
      if (window.size() > 100) {
        window.removeLast();
      }
      TimesStatistics stats = new TimesStatistics(window);
      for (int j = 0; j < AVERAGE_SIZES.length; j++) {
        values.put(AverageRecordsStore.COLUMNS[j], stats.getAverageOf(AVERAGE_SIZES[j]));
      }
      boolean improved = time > 0 && time < best;
      values.put(DB.COL_TIMEHISTORY_PB, improved && i >= DB.MIN_TIMES_BEFORE_PB_FLAG ? 1 : 0);
      if (improved) {
        best = time;
      }
      db.update(DB.TABLE_TIMEHISTORY, values, "id = ?", new String[] {String.valueOf(ids.get(i))});
    }
    AverageRecordsStore.update(db, type, Long.MIN_VALUE);
  }
}
