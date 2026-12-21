package com.cube.nanotimer.gui;

import android.content.Context;

import com.cube.nanotimer.R;
import com.cube.nanotimer.gui.widget.SelectionHandler;
import com.cube.nanotimer.gui.widget.SelectorListDialog;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.util.view.PuzzleIcons;
import com.cube.nanotimer.util.view.SolveTypeIcons;
import com.cube.nanotimer.vo.CubeType;
import com.cube.nanotimer.vo.SolveType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class SolveTypePickers {
  private SolveTypePickers() {}

  static SelectorListDialog cubes(Context context, int id, List<CubeType> cubeTypes,
      Map<Integer, Integer> cubeTypeCounts, CubeType curCubeType, SelectionHandler handler) {
    ArrayList<String> names = new ArrayList<>();
    ArrayList<String> counts = new ArrayList<>();
    ArrayList<Integer> icons = new ArrayList<>();
    ArrayList<Integer> colors = new ArrayList<>();
    for (CubeType cubeType : cubeTypes) {
      names.add(cubeType.getName());
      counts.add(formatCount(cubeTypeCounts.get(cubeType.getId())));
      icons.add(PuzzleIcons.forCubeType(cubeType));
      colors.add(PuzzleIcons.colorForCubeType(cubeType));
    }
    return SelectorListDialog
      .newInstance(id, names, counts, icons, colors, cubeTypes.indexOf(curCubeType), null, 0, handler)
      .setHeader(context.getString(R.string.cube_type), cubeName(curCubeType),
        PuzzleIcons.forCubeType(curCubeType), PuzzleIcons.colorForCubeType(curCubeType));
  }

  static SelectorListDialog types(Context context, int id, List<SolveType> solveTypes,
      Map<Integer, Integer> solveTypeCounts, CubeType curCubeType, SolveType curSolveType,
      boolean edit, SelectionHandler handler) {
    ArrayList<String> names = new ArrayList<>();
    ArrayList<String> counts = new ArrayList<>();
    ArrayList<Integer> icons = new ArrayList<>();
    ArrayList<Integer> colors = new ArrayList<>();
    int selectedIndex = -1;
    for (int i = 0; i < solveTypes.size(); i++) {
      SolveType solveType = solveTypes.get(i);
      names.add(Utils.toSolveTypeLocalizedName(context, solveType.getName()));
      counts.add(formatCount(solveTypeCounts.get(solveType.getId())));
      icons.add(SolveTypeIcons.forSolveType(solveType));
      colors.add(SolveTypeIcons.colorForSolveType(solveType));
      if (curSolveType != null && curSolveType.getId() == solveType.getId()) {
        selectedIndex = i;
      }
    }
    return SelectorListDialog
      .newInstance(id, names, counts, icons, colors, selectedIndex,
        edit ? context.getString(R.string.edit_solve_types_dots) : null, R.drawable.ic_action_edit, handler)
      // Plural: the title under it is the puzzle these belong to, not the solve type in use, and
      // a singular eyebrow read as a label for it.
      .setHeader(context.getString(R.string.solve_types), cubeName(curCubeType),
        PuzzleIcons.forCubeType(curCubeType), PuzzleIcons.colorForCubeType(curCubeType));
  }

  private static String cubeName(CubeType cubeType) {
    return cubeType == null ? "" : cubeType.getName();
  }

  private static String formatCount(Integer count) {
    return count == null || count == 0 ? "" : String.valueOf(count);
  }
}
