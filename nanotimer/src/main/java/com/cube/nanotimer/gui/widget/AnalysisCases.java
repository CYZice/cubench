package com.cube.nanotimer.gui.widget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.cube.nanotimer.R;
import com.cube.nanotimer.cube.AnalysisReview;
import com.cube.nanotimer.util.helper.GUIUtils;
import com.cube.nanotimer.cases.CaseGroup;
import com.cube.nanotimer.cases.CaseSet;
import com.cube.nanotimer.cases.CaseSets;
import com.cube.nanotimer.gui.widget.cases.CaseFilterBar;
import com.cube.nanotimer.gui.widget.cases.CaseTile;
import com.cube.nanotimer.session.AlgorithmFigures;
import com.cube.nanotimer.session.CaseKnowledge;
import com.cube.nanotimer.session.MethodStatistics;
import com.cube.nanotimer.smartcube.step.CmllCases;
import com.cube.nanotimer.smartcube.step.LastLayerScrambles;
import com.cube.nanotimer.util.FormatterService;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.util.view.FlowLayout;
import com.cube.nanotimer.util.view.KnowledgeRingView;
import com.cube.nanotimer.util.view.StepPalette;
import com.cube.nanotimer.util.view.ViewSegments;
import com.cube.nanotimer.vo.CubeMethod;
import com.cube.nanotimer.vo.StepStats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * The Analysis hub's Cases tab: one step's whole set, the cases the window holds figures for
 * slowest first, and the rest of the set under them.
 *
 * <p><b>One step at a time, which is why there is no "all" segment.</b> A single ranking across the
 * families was drawn first and reads as a comparison it cannot make: an OLL and a PLL are different
 * lengths of work drawn from sets of different sizes, so the top of a mixed list says more about
 * which set has 57 cases in it than about which case to look at. Ranking is only meaningful inside
 * one set, so the tab opens on the method's first step and the segments switch between them.
 *
 * <p>The CFOP case list highlights one metric at a time. Its default is cumulative time above
 * the stage average ({@link MethodStatistics#getTimeLostMs}).
 *
 * <p><b>The set is shown whole, in two parts, and they run on two different clocks.</b> The table is
 * the cases that went in with one algorithm, each read over its own last solves (the tab's own
 * window, {@link com.cube.nanotimer.gui.AnalysisCaseWindow}) and only those, since a
 * two-look time is not the time of an algorithm the solver has; the section under it is the rest of
 * the set, and where each of those stands is read from every solve there has ever been. That is
 * not a "never seen" list: a case known cold that did not come up in the last hundred solves is in
 * it. Nothing there is ordered by what to learn first and nothing
 * is recommended — the list is a sort over the solver's own history, which is all it claims to be.
 *
 * <p><b>A case has two names, and each gets its own control.</b> A solve names a case by its number,
 * but a solver learns it by its shape, so both have to stay reachable. Ordering by the case itself is
 * the leftmost heading; narrowing to a shape is a picker beside the step segments. Neither can move
 * the other, so the two names never compete.
 *
 * <p>The shape picker sits below the stage selector so a long group label cannot push a stage
 * off the screen.
 */
public class AnalysisCases {

  /** The column the table opens ranked by: the slowest case of the set, first. */
  private static final int MEAN_COLUMN = 1;
  private static final int BEST_COLUMN = 2;

  /** The spread, which is the one column a case can be too new to have a figure for. */
  private static final int SPREAD_COLUMN = 3;

  // The last three are the step table's own columns, so a reader crossing tabs reads them once.
  // No count heading: the count rides on the case picture as a badge.
  private static final int[] HEADING_LABELS = {0,
      R.string.drill_summary_cell_mean, R.string.drill_summary_cell_best,
      R.string.drill_stats_column_spread};
  private static final boolean[] OPENS_DESCENDING = {true, true, true, true};

  private static final int CHART_DP = 44;

  private static final int OPAQUE = 255;

  private static final int[] CROSS_GROUPS = {R.string.analysis_cross_optimal,
      R.string.analysis_cross_one_two, R.string.analysis_cross_three_plus,
      R.string.analysis_cross_with_pair};
  private static final int[] CROSS_HEADINGS = {0, R.string.analysis_cross_actual,
      R.string.analysis_cross_shortest, R.string.analysis_cross_extra};
  private static final int CROSS_PAGE_SIZE = 8;

  /**
   * Every case the app has a picture and a set for, which is what this table may list, each against
   * its place in the set: an OLL by its number, a PLL by its letter, a CMLL in SpeedCubeDB's order,
   * which is the order every chart of them is printed in.
   */
  private static final Map<String, Integer> DRAWN = drawn();

  /**
   * The rest of the set, grouped in the order the known-algorithms screen already walks it: learnt,
   * learnt and slipping, not learnt, then nothing said either way. Not a learning order, which is
   * the one thing this section does not offer.
   */
  private static final CaseKnowledge.Status[] STANDINGS = {CaseKnowledge.Status.KNOWN,
      CaseKnowledge.Status.NEEDS_REVIEW, CaseKnowledge.Status.TO_LEARN, null};

  private static Map<String, Integer> drawn() {
    Map<String, Integer> order = new LinkedHashMap<String, Integer>();
    for (String code : CaseSets.F2L.cases()) {
      order.put(code, Integer.valueOf(order.size()));
    }
    for (String code : LastLayerScrambles.cases()) {
      order.put(code, Integer.valueOf(order.size()));
    }
    for (String code : CaseSets.CMLL.cases()) {
      order.put(code, Integer.valueOf(order.size()));
    }
    return order;
  }

  /** Told which case the reader asked to see, or that they asked where the plan is. */
  public interface Listener {
    void onCasePicked(String caseCode);

    void onFamilyPicked();

    /** @param family the step the tab shows, whose costliest cases the plan drills */
    void onRecommendedDrills(String family);
    void onLocalDrill(String family, List<String> codes);
  }

  private List<AnalysisReview.CrossExample> crossExamples = Collections.emptyList();
  private IntConsumer openCrossExample;

  private final Context context;
  private final View root;
  private final Listener listener;
  private final CaseTableHeadings headings;
  private final LinearLayout rows;
  private final View crossTable;
  private final LinearLayout crossRows;
  private final CaseTableHeadings crossHeadings;
  private final TextView crossMore;
  private int crossLimit = CROSS_PAGE_SIZE;

  private MethodStatistics statistics;
  private List<StepStats> timedCases;
  private StepPalette palette;
  private final Map<String, CaseKnowledge.Status> statuses =
      new LinkedHashMap<String, CaseKnowledge.Status>();
  private final List<String> families = new ArrayList<String>();
  private CubeMethod method;
  /** The step being read, which is null only until the first read says what the steps are. */
  private String family;
  /** The group the family is narrowed to, or null for all of it. */
  private CaseGroup group;
  public enum SolutionFilter {
    ALL(R.string.analysis_filter_all),
    NONSTANDARD(R.string.analysis_nonstandard_filter);

    final int label;

    SolutionFilter(int label) {
      this.label = label;
    }
  }

  private SolutionFilter solutionFilter = SolutionFilter.ALL;
  private Map<String, AlgorithmFigures> algorithmFigures = Collections.emptyMap();
  private boolean algorithmsReading;
  private Set<String> matchingSolutions = Collections.emptySet();
  private int[] crossCounts;
  private AnalysisReview localReview;
  private static final int TABLE_ORDER = 0;
  private static final int EXTRA_TIME = 4;
  private static final int ROTATIONS = 5;
  private static final int[] CASE_SORT_LABELS = {
      R.string.analysis_sort_lost,
      R.string.drill_summary_cell_mean,
      R.string.drill_summary_cell_best,
      R.string.drill_stats_column_spread,
      R.string.analysis_sort_rotations
  };
  private static final int[] CASE_SORTS = {
      EXTRA_TIME, MEAN_COLUMN, BEST_COLUMN, SPREAD_COLUMN, ROTATIONS
  };
  private int localSort = EXTRA_TIME;
  private List<String> drillCases = Collections.emptyList();
  private boolean crossReading;
  private boolean coachAvailable;

  public AnalysisCases(Context context, View root, Listener listener) {
    this.context = context;
    this.root = root;
    this.listener = listener;
    this.rows = root.findViewById(R.id.llCaseTableRows);
    headings = new CaseTableHeadings(root, HEADING_LABELS, OPENS_DESCENDING, MEAN_COLUMN,
        new CaseTableHeadings.Listener() {
          @Override
          public void onRanked(int column, boolean descending) {
            localSort = TABLE_ORDER;
            redraw();
          }
        });
    headings.setLabel(R.string.analysis_column_case);
    headings.rankableLabel(false); // a set opens at its first case, which is OLL 1 and PLL Aa
    headings.reserveChevron(true); // every case opens its algorithms, so every row carries one
    crossTable = root.findViewById(R.id.llAnalysisCrossTable);
    crossRows = crossTable.findViewById(R.id.llCaseTableRows);
    crossHeadings = new CaseTableHeadings(crossTable, CROSS_HEADINGS, OPENS_DESCENDING,
        SPREAD_COLUMN, (column, descending) -> showCrossRows());
    crossHeadings.setLabel(R.string.analysis_cross_records);
    crossHeadings.reserveChevron(true);
    crossMore = root.findViewById(R.id.tvAnalysisCrossMore);
    crossMore.setOnClickListener(v -> {
      crossLimit += CROSS_PAGE_SIZE;
      showCrossRows();
    });
    root.findViewById(R.id.llAnalysisRecommended).setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (drillCases.isEmpty()) {
          listener.onRecommendedDrills(family);
        } else {
          listener.onLocalDrill(family, drillCases);
        }
      }
    });
  }

  /** Opens on one family, for a reader who arrived by tapping that step rather than the tab. */
  public void setFamily(String family) {
    this.family = "f2l".equals(family) ? "pair" : family;
    localSort = EXTRA_TIME;
    group = null;
    solutionFilter = SolutionFilter.ALL;
  }

  public String getFamily() {
    return family;
  }

  public SolutionFilter getSolutionFilter() {
    return solutionFilter;
  }

  public void setSolutionFilter(SolutionFilter filter) {
    solutionFilter = filter;
  }

  public void setAlgorithmFigures(Map<String, AlgorithmFigures> figures, boolean reading) {
    algorithmFigures = figures == null ? Collections.emptyMap() : figures;
    algorithmsReading = reading;
  }

  public boolean showsCross() {
    return "cross".equals(family);
  }

  public void setCrossReview(AnalysisReview review, boolean reading, IntConsumer openExample) {
    localReview = review;
    crossExamples = review == null ? Collections.emptyList() : review.getCrosses();
    openCrossExample = openExample;
    crossCounts = review == null ? null : review.getCrossCounts();
    crossReading = reading;
    crossLimit = CROSS_PAGE_SIZE;
    if (statistics != null) redraw();
  }

  public void setCoachAvailable(boolean available) {
    coachAvailable = available;
    showRecommended();
  }

  /** Whether this tab has cases of that family to show, which is what a step row's chevron says. */
  public boolean holds(String family) {
    return families.contains(family) || ("f2l".equals(family) && families.contains("pair"));
  }

  /**
   * @param timedCases the latest occurrences of each pair or one-algorithm last-layer case
   */
  public void show(MethodStatistics statistics, List<StepStats> timedCases,
      List<CaseKnowledge> known, StepPalette palette, CubeMethod method) {
    this.statistics = statistics;
    this.timedCases = timedCases;
    this.palette = palette;
    statuses.clear();
    for (CaseKnowledge caseKnown : known) {
      statuses.put(caseKnown.getCode(), caseKnown.getStatus());
    }
    this.method = method;
    findFamilies();
    boolean anything = !families.isEmpty();
    // The heading strip goes with the rows it heads: an empty table still drew its label, four
    // blank sort headings that were still tappable, and a rule under them.
    root.findViewById(R.id.llAnalysisKnowledgeCard)
        .setVisibility(anything ? View.VISIBLE : View.GONE);
    root.findViewById(R.id.svAnalysisFamilies).setVisibility(anything ? View.VISIBLE : View.GONE);
    root.findViewById(R.id.svAnalysisCaseFilters).setVisibility(View.GONE);
    root.findViewById(R.id.llAnalysisCaseTable).setVisibility(anything ? View.VISIBLE : View.GONE);
    showRecommended();
    crossTable.setVisibility(View.GONE);
    crossMore.setVisibility(View.GONE);
    TextView empty = (TextView) root.findViewById(R.id.tvAnalysisCasesEmpty);
    empty.setVisibility(anything ? View.GONE : View.VISIBLE);
    empty.setText(emptyLine(method));
    root.findViewById(R.id.llAnalysisRestGroups)
        .setVisibility(anything ? View.VISIBLE : View.GONE);
    if (!anything) {
      root.findViewById(R.id.tvAnalysisLocalSummary).setVisibility(View.GONE);
      drillCases = Collections.emptyList();
      showRecommended();
      rows.removeAllViews();
      root.findViewById(R.id.tvAnalysisCasesNone).setVisibility(View.GONE);
      return;
    }
    redraw();
  }

  /**
   * Why this tab is empty, which only a method with no sets ever is: CFOP and Roux always list
   * theirs. A blind solve has no set to be dealt from, and a method whose steps this app has no
   * charts for cannot name a case however many solves it reads.
   */
  private int emptyLine(CubeMethod method) {
    if (method == CubeMethod.BLIND) {
      return R.string.analysis_cases_blind;
    }
    return R.string.analysis_cases_method;
  }

  /** The segments, the ring, the table and the rest of the set as the pick now leaves them. */
  private void redraw() {
    AlgorithmFigures figures = algorithmFigures.get("pair".equals(family) ? "f2l" : family);
    matchingSolutions = figures == null || solutionFilter == SolutionFilter.ALL
        ? Collections.emptySet() : figures.getNotStandardCases();
    if (!isRankedFamily()) {
      localSort = TABLE_ORDER;
    }
    drillCases = Collections.emptyList();
    showFamilies();
    showLocalSummary();
    showRecommended();
    if (showsCross()) {
      root.findViewById(R.id.llAnalysisCaseTable).setVisibility(View.GONE);
      root.findViewById(R.id.llAnalysisRestGroups).setVisibility(View.GONE);
      showCross();
      return;
    }
    crossTable.setVisibility(View.GONE);
    crossMore.setVisibility(View.GONE);
    ((TextView) root.findViewById(R.id.tvAnalysisCasesNone)).setText(filtersSolutions()
        ? algorithmsReading ? R.string.analysis_algorithms_reading : R.string.analysis_filter_no_matches
        : "pair".equals(family) ? R.string.analysis_pairs_none : R.string.analysis_cases_none);
    showKnowledge();
    showCases();
    showRest();
  }

  /**
   * The families the window holds cases of, in the order the method solves them.
   *
   * A named F2L pair belongs to its case regardless of slot. Cross uses move-efficiency groups
   * rather than a set of algorithm pictures.
   */
  private void findFamilies() {
    families.clear();
    // The method's sets are listed even with nothing read yet, so the tab shows what it will hold.
    families.addAll(caseFamiliesOf(method));
    // The method's own steps only. A part is coded by the algorithm that answered a case, so
    // taking parts as well would list one case twice, once as dealt and once as answered.
    for (StepStats step : statistics.getFamilies()) {
      if (!drawnCodes(step.getCode()).isEmpty() && !families.contains(step.getCode())) {
        families.add(step.getCode());
      }
    }
    // The table reads each case's own last solves, which can reach back past the hub's window
    for (StepStats stepCase : timedCases) {
      String of = MethodStatistics.familyOf(stepCase.getCode());
      if (DRAWN.containsKey(stepCase.getCode()) && !families.contains(of)) {
        families.add(of);
      }
    }
    if (!families.isEmpty() && !families.contains(family)) {
      // Nothing was asked for, or what was asked for is not a step this window can say anything
      // about. Either way the tab opens on the first step the method solves.
      setFamily(method == CubeMethod.CFOP ? "oll" : families.get(0));
    }
    if (group != null && !anyDrawn(group)) {
      group = null;
    }
  }

  private static List<String> caseFamiliesOf(CubeMethod method) {
    if (method == CubeMethod.CFOP) {
      return Arrays.asList("cross", "pair", "oll", "pll");
    }
    return method == CubeMethod.ROUX ? Collections.singletonList("cmll")
        : Collections.<String>emptyList();
  }

  private void showFamilies() {
    LinearLayout segments = root.findViewById(R.id.llAnalysisFamilies);
    LinearLayout filter = root.findViewById(R.id.llAnalysisGroupFilter);
    segments.removeAllViews();
    filter.removeAllViews();
    LayoutInflater inflater = LayoutInflater.from(context);
    for (String code : families) {
      addSegment(segments, inflater, code, "pair".equals(code) ? CaseSets.F2L.title()
          : Utils.toSmartCubeStepLocalizedName(context, code, 0));
    }
    if (isRankedFamily()) {
      int size = CASE_SORTS.length - ("pair".equals(family) ? 0 : 1);
      CharSequence[] labels = new CharSequence[size];
      int selected = 0;
      for (int i = 0; i < size; i++) {
        labels[i] = context.getText(CASE_SORT_LABELS[i]);
        if (CASE_SORTS[i] == localSort) selected = i;
      }
      TextView chip = CaseFilterBar.inflateChip(inflater, filter, R.layout.case_filter_chip);
      chip.setText(context.getString(R.string.analysis_sort_chip, labels[selected]));
      final int checked = selected;
      chip.setOnClickListener(v -> CaseFilterBar.analysisDialog(context)
          .setSingleChoiceItems(labels, checked, (dialog, which) -> {
            localSort = CASE_SORTS[which];
            dialog.dismiss();
            redraw();
          }).show());
      filter.addView(chip);
    }
    String figuresFamily = "pair".equals(family) ? "f2l" : family;
    if (!showsCross() && (algorithmFigures.containsKey(figuresFamily) || filtersSolutions()
        || (algorithmsReading && CaseSets.ofFamily(family) != null))) {
      addSolutionFilter(filter, inflater);
    }
    showGroupFilter(filter, inflater);
    root.findViewById(R.id.svAnalysisCaseFilters)
        .setVisibility(filter.getChildCount() == 0 ? View.GONE : View.VISIBLE);
  }

  private boolean filtersSolutions() {
    return solutionFilter != SolutionFilter.ALL;
  }

  private void addSolutionFilter(LinearLayout row, LayoutInflater inflater) {
    TextView chip = CaseFilterBar.inflateChip(inflater, row, R.layout.case_filter_chip);
    chip.setId(R.id.analysisSolutionFilter);
    chip.setText(context.getString(R.string.analysis_window_chip,
        context.getString(filtersSolutions() ? solutionFilter.label
            : R.string.analysis_filter_all_solutions)));
    chip.setSelected(filtersSolutions());
    chip.setOnClickListener(v -> {
      SolutionFilter[] filters = SolutionFilter.values();
      CharSequence[] labels = new CharSequence[filters.length];
      for (int i = 0; i < filters.length; i++) {
        labels[i] = context.getText(filters[i].label);
      }
      CaseFilterBar.analysisDialog(context)
          .setTitle(R.string.analysis_filter_solutions)
          .setSingleChoiceItems(labels, solutionFilter.ordinal(), (dialog, which) -> {
            setSolutionFilter(filters[which]);
            dialog.dismiss();
            redraw();
          })
          .show();
    });
    row.addView(chip);
  }

  private boolean isRankedFamily() {
    return method == CubeMethod.CFOP
        && ("pair".equals(family) || "oll".equals(family) || "pll".equals(family));
  }

  private void showLocalSummary() {
    TextView view = root.findViewById(R.id.tvAnalysisLocalSummary);
    String text = null;
    if (method == CubeMethod.CFOP && "pair".equals(family)) {
      com.cube.nanotimer.coach.F2lRotationFigure rotations =
          localReview == null ? null : localReview.getRotationFigure();
      if (rotations == null) {
        text = context.getString(crossReading ? R.string.analysis_cross_reading
            : R.string.analysis_rotation_none);
      } else {
        text = context.getString(R.string.analysis_rotation_summary, rotations.getRotatedPairs(),
            rotations.getPairs(), Math.round(100f * rotations.getRotatedPairs() / rotations.getPairs()),
            rotations.getSolves());
        if (rotations.getExcessMs() != null) {
          text += "\n" + context.getString(R.string.analysis_rotation_gap,
              rotations.getExcessMs() / 1000d);
        }
      }
    } else if (showsCross() && localReview != null && crossCounts != null) {
      int count = localReview.getOrdinaryCrossCount();
      if (count > 0) {
        double optimum = (double) localReview.getCrossOptimalMoves() / count;
        double extra = (double) localReview.getCrossExtraMoves() / count;
        text = context.getString(R.string.analysis_cross_local, optimum + extra, optimum,
            extra, count, crossCounts[3]);
      } else if (crossCounts[3] > 0) {
        text = context.getString(R.string.analysis_xcross_local, crossCounts[3]);
      }
    } else if (isRankedFamily() && localReview != null) {
      int one = localReview.looks(family, 1);
      int two = localReview.looks(family, 2);
      StepStats step = statistics.getFamily(family);
      List<String> lines = new ArrayList<>();
      if (one + two > 0) lines.add(context.getString(R.string.analysis_looks_local, one, two));
      if (step != null && step.getCount() > 0) {
        lines.add(context.getString(R.string.analysis_look_times,
            step.getMeanRecognitionMs() / 1000d, step.getMeanExecutionMs() / 1000d));
      }
      if ("pll".equals(family) && localReview.getAufCount() > 0) {
        lines.add(context.getString(R.string.analysis_auf_local,
            localReview.getMeanAufMs() / 1000d, localReview.getAufCount()));
      }
      if (!lines.isEmpty()) text = android.text.TextUtils.join("\n", lines);
    }
    view.setText(text);
    view.setVisibility(text == null ? View.GONE : View.VISIBLE);
  }

  private void showRecommended() {
    ((TextView) root.findViewById(R.id.tvAnalysisRecommendedLabel))
        .setText(drillCases.isEmpty() ? context.getString(R.string.analysis_recommended_drills)
            : context.getResources().getQuantityString(R.plurals.analysis_drill_ranked,
                drillCases.size(), drillCases.size()));
    root.findViewById(R.id.tvAnalysisRecommendedPlan)
        .setVisibility(drillCases.isEmpty() ? View.VISIBLE : View.GONE);
    root.findViewById(R.id.llAnalysisRecommended).setVisibility(
        !drillCases.isEmpty() || coachAvailable && method == CubeMethod.CFOP
            && ("oll".equals(family) || "pll".equals(family)) ? View.VISIBLE : View.GONE);
  }

  private void showCross() {
    boolean hasCrosses = !crossExamples.isEmpty();
    TextView empty = root.findViewById(R.id.tvAnalysisCasesNone);
    empty.setText(crossReading ? R.string.analysis_cross_reading : R.string.analysis_cross_none);
    empty.setVisibility(hasCrosses ? View.GONE : View.VISIBLE);
    root.findViewById(R.id.llAnalysisKnowledgeCard)
        .setVisibility(hasCrosses ? View.VISIBLE : View.GONE);
    crossTable.setVisibility(hasCrosses ? View.VISIBLE : View.GONE);
    if (hasCrosses) {
      showRing(crossCounts[0], crossCounts[1], crossCounts[2], crossExamples.size(),
          context.getResources().getQuantityString(R.plurals.analysis_cross_samples,
              crossExamples.size(), crossExamples.size()), CROSS_GROUPS);
    }
    showCrossRows();
  }

  private void showCrossRows() {
    List<AnalysisReview.CrossExample> ranked = new ArrayList<>(crossExamples);
    int column = crossHeadings.column();
    boolean descending = crossHeadings.descending();
    ranked.sort((a, b) -> {
      if (column != MEAN_COLUMN && a.turn.isXCross() != b.turn.isXCross()) {
        return a.turn.isXCross() ? 1 : -1;
      }
      int order = Integer.compare(crossValue(a, column), crossValue(b, column));
      return descending ? -order : order;
    });
    crossHeadings.refresh();
    crossRows.removeAllViews();
    LayoutInflater inflater = LayoutInflater.from(context);
    int ink = GUIUtils.themeColor(context, R.attr.timerInk, R.color.white);
    int muted = GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text);
    int limit = Math.min(crossLimit, ranked.size());
    for (int i = 0; i < limit; i++) {
      AnalysisReview.CrossExample example = ranked.get(i);
      int extra = example.turn.getExtraMoves();
      boolean withPair = example.turn.isXCross();
      int category = withPair ? 3 : extra == 0 ? 0 : extra <= 2 ? 1 : 2;
      CaseRow row = new CaseRow(CaseRow.inflate(inflater, crossRows));
      row.noCount().dot(crossColor(category))
          .name(context.getString(CROSS_GROUPS[category])).noMeter()
          .value(0, String.valueOf(example.turn.getTurnedMoves()), ink)
          .value(1, withPair ? "—" : String.valueOf(example.turn.getOptimalMoves()), ink)
          .value(2, withPair ? "—" : String.valueOf(extra), withPair ? muted : ink)
          .lead(column - 1).rank(column).chevron();
      ((TextView) row.view().findViewById(R.id.tvCaseRowName)).setMaxLines(2);
      row.view().setOnClickListener(v -> openCrossExample.accept(example.solve.getId()));
      crossRows.addView(row.view());
    }
    int more = Math.min(CROSS_PAGE_SIZE, ranked.size() - limit);
    crossMore.setVisibility(more == 0 ? View.GONE : View.VISIBLE);
    if (more > 0) {
      crossMore.setText(context.getResources().getQuantityString(
          R.plurals.case_sheet_show_more, more, more));
    }
  }

  private static int crossValue(AnalysisReview.CrossExample example, int column) {
    if (column == MEAN_COLUMN) {
      return example.turn.getTurnedMoves();
    }
    if (column == BEST_COLUMN) {
      return example.turn.getOptimalMoves();
    }
    return example.turn.getExtraMoves();
  }

  private int crossColor(int category) {
    int hue = GUIUtils.themeColor(context, R.attr.timerAccentInk, R.color.lightblue);
    int track = GUIUtils.themeColor(context, R.attr.practiceTrack, R.color.hero_inset);
    switch (category) {
      case 0: return hue;
      case 1: return ColorUtils.compositeColors(
          ColorUtils.setAlphaComponent(hue, KnowledgeRingView.REVIEW_ALPHA), track);
      case 2: return ColorUtils.compositeColors(
          ColorUtils.setAlphaComponent(hue, KnowledgeRingView.SEEN_ALPHA), track);
      default: return track;
    }
  }

  /**
   * The family's group filter, after the family chips behind a rule: one family's, never all of
   * them at once, since a group is how one set's cases are recognised.
   */
  private void showGroupFilter(LinearLayout row, LayoutInflater inflater) {
    CaseSet set = CaseSets.ofFamily(family);
    if (set == null) {
      return;
    }
    CaseFilterBar filter = new CaseFilterBar(context, set, new CaseFilterBar.Listener() {
      @Override
      public void onGroupPicked(CaseGroup picked) {
        group = picked;
        redraw();
      }
    }).forAnalysis().offer(drawnCodes(family))
        .matching(filtersSolutions() ? matchingSolutions : null).setGroup(group);
    if (!filter.hasGroups()) {
      return;
    }
    row.addView(filter.chip(inflater, row));
  }

  /** Whether the window drew any of the group's cases, which is what offers it. */
  private boolean anyDrawn(CaseGroup candidate) {
    for (String code : drawnCodes(family)) {
      if (candidate.contains(code)) {
        return true;
      }
    }
    return false;
  }

  private void addSegment(LinearLayout segments, LayoutInflater inflater, final String code,
      String label) {
    TextView cell = (TextView) inflater.inflate(R.layout.analysis_family_segment, segments, false);
    cell.setText(label);
    ViewSegments.style(cell, code.equals(family));
    cell.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (code.equals(family)) {
          return;
        }
        setFamily(code);
        redraw();
        listener.onFamilyPicked();
      }
    });
    segments.addView(cell);
  }

  /**
   * How far through the set the reader is. Only for a family whose set is closed and known: an F2L
   * slot has no list of cases to be a fraction of, and a ring against an unknown whole would be
   * inventing its own denominator.
   */
  private void showKnowledge() {
    List<String> set = "pair".equals(family) || filtersSolutions()
        ? Collections.emptyList() : closedSet();
    View card = root.findViewById(R.id.llAnalysisKnowledgeCard);
    card.setVisibility(set.isEmpty() ? View.GONE : View.VISIBLE);
    if (set.isEmpty()) {
      return;
    }
    int knownCount = 0;
    int reviewCount = 0;
    int toLearnCount = 0;
    for (String code : set) {
      CaseKnowledge.Status status = statuses.get(code);
      if (status == CaseKnowledge.Status.KNOWN) {
        knownCount++;
      } else if (status == CaseKnowledge.Status.NEEDS_REVIEW) {
        reviewCount++;
      } else if (status != null) {
        toLearnCount++;
      }
    }
    showRing(knownCount, reviewCount, toLearnCount, set.size(),
        context.getString(R.string.analysis_knowledge_of, set.size()),
        new int[] {R.string.known_algorithms_status_known, R.string.known_algorithms_status_review,
            R.string.known_algorithms_status_to_learn, R.string.analysis_knowledge_unseen});
  }

  private void showRing(int first, int second, int third, int total, CharSequence denominator,
      int[] labels) {
    int hue = GUIUtils.themeColor(context, R.attr.timerAccentInk, R.color.lightblue);
    ((KnowledgeRingView) root.findViewById(R.id.vAnalysisKnowledgeRing))
        .setCounts(first, second, third, total, hue);
    ((TextView) root.findViewById(R.id.tvAnalysisKnowledgeKnown))
        .setText(String.valueOf(first));
    ((TextView) root.findViewById(R.id.tvAnalysisKnowledgeOf))
        .setText(denominator);

    LinearLayout keys = root.findViewById(R.id.llAnalysisKnowledgeKeys);
    keys.removeAllViews();
    LayoutInflater inflater = LayoutInflater.from(context);
    int track = GUIUtils.themeColor(context, R.attr.practiceTrack, R.color.hero_inset);
    addArcKey(keys, inflater, hue, track, OPAQUE, labels[0], first);
    addArcKey(keys, inflater, hue, track, KnowledgeRingView.REVIEW_ALPHA, labels[1], second);
    addArcKey(keys, inflater, hue, track, KnowledgeRingView.SEEN_ALPHA, labels[2], third);
    addArcKey(keys, inflater, track, track, OPAQUE, labels[3], total - first - second - third);
  }

  /** One of the ring's arcs, named and counted beside the swatch that is drawn in that arc. */
  private void addArcKey(LinearLayout keys, LayoutInflater inflater, int color, int track, int alpha, int name,
      int count) {
    View key = addKey(keys, inflater, name, String.valueOf(count));
    key.findViewById(R.id.vAnalysisKeySwatch)
        .setBackgroundColor(ColorUtils.compositeColors(ColorUtils.setAlphaComponent(color, alpha), track));
  }

  private View addKey(LinearLayout keys, LayoutInflater inflater, int name, String count) {
    View key = inflater.inflate(R.layout.analysis_knowledge_key, keys, false);
    ((TextView) key.findViewById(R.id.tvAnalysisKeyName)).setText(name);
    ((TextView) key.findViewById(R.id.tvAnalysisKeyCount)).setText(count);
    keys.addView(key);
    return key;
  }

  /**
   * The whole set of cases the picked family is drawn from.
   *
   * <p><b>Read off the set itself, never off what the window happens to hold.</b> Whether a case
   * goes in unaided is a fact about the solver rather than about their last hundred solves, so a
   * ring counting only the families present in the window fell from "of 78" to "of 57" when a
   * window with no PLL in it was picked, and the reader watched their own known fraction move
   * because they touched a control about something else.
   */
  private List<String> closedSet() {
    List<String> set = new ArrayList<String>();
    for (String code : DRAWN.keySet()) {
      if (family.equals(MethodStatistics.familyOf(code))
          && matchesFilters(code)) {
        set.add(code);
      }
    }
    return set;
  }

  public List<String> rotationPracticeCases() {
    if (localReview == null || timedCases == null) {
      return Collections.emptyList();
    }
    List<StepStats> ranked = new ArrayList<>();
    for (StepStats step : timedCases) {
      if (DRAWN.containsKey(step.getCode()) && "pair".equals(MethodStatistics.familyOf(step.getCode()))) {
        ranked.add(step);
      }
    }
    ranked.sort((a, b) -> compareRotations(a.getCode(), b.getCode()));
    return practiceCases(ranked, ROTATIONS);
  }

  private int compareRotations(String a, String b) {
    int order = Long.compare(rotationValue(b), rotationValue(a));
    return order != 0 ? order : a.compareTo(b);
  }

  private long rotationValue(String code) {
    return localReview == null || localReview.rotationSamples(code) == 0
        ? -1 : localReview.rotatedPairs(code);
  }

  private List<String> practiceCases(List<StepStats> ranked, int sort) {
    List<String> selected = new ArrayList<>();
    for (StepStats step : ranked) {
      String code = step.getCode();
      boolean pair = "pair".equals(MethodStatistics.familyOf(code));
      int samples = sort == ROTATIONS
          ? localReview == null ? 0 : localReview.rotationSamples(code) : step.getCount();
      long priority = sort == ROTATIONS ? rotationValue(code) : statistics.getTimeLostMs(code);
      if (samples >= 5 && (sort != EXTRA_TIME && sort != ROTATIONS || priority > 0)
          && (!pair || com.cube.nanotimer.smartcube.step.CaseAlgorithms.pairPicture(code) != null)) {
        selected.add(code);
        if (selected.size() == 4) break;
      }
    }
    return selected;
  }

  private void showCases() {
    List<StepStats> cases = casesOf(family);
    final boolean singleMetric = localSort != TABLE_ORDER;
    final int column = singleMetric ? localSort : headings.column();
    final boolean descending = singleMetric || headings.descending();
    Collections.sort(cases, new Comparator<StepStats>() {
      @Override
      public int compare(StepStats a, StepStats b) {
        if (localSort == ROTATIONS) {
          return compareRotations(a.getCode(), b.getCode());
        }
        if (localSort == EXTRA_TIME) {
          int order = Long.compare(statistics.getTimeLostMs(b.getCode()),
              statistics.getTimeLostMs(a.getCode()));
          return order != 0 ? order : a.getCode().compareTo(b.getCode());
        }
        // A case that cannot quote the ranked column sits under the ones that can, whichever way
        // round it is turned, as it does on the step table.
        boolean quotableA = quotable(a, column);
        boolean quotableB = quotable(b, column);
        if (quotableA != quotableB) {
          return quotableA ? -1 : 1;
        }
        int order = Long.compare(value(a, column), value(b, column));
        return descending ? -order : order;
      }
    });

    drillCases = isRankedFamily() ? practiceCases(cases, localSort) : Collections.emptyList();
    showRecommended();
    rows.removeAllViews();
    root.findViewById(R.id.llAnalysisCaseTable)
        .setVisibility(cases.isEmpty() ? View.GONE : View.VISIBLE);
    boolean noResults = cases.isEmpty() && (!filtersSolutions() || closedSet().isEmpty());
    root.findViewById(R.id.tvAnalysisCasesNone)
        .setVisibility(noResults ? View.VISIBLE : View.GONE);
    LayoutInflater inflater = LayoutInflater.from(context);
    long slowest = 1;
    for (StepStats stepCase : cases) {
      slowest = Math.max(slowest,
          stepCase.getMeanRecognitionMs() + stepCase.getMeanExecutionMs());
    }
    float density = context.getResources().getDisplayMetrics().density;
    int chartPx = Math.round(CHART_DP * density);
    for (final StepStats stepCase : cases) {
      String code = stepCase.getCode();
      int hue = palette.colorForCase(code);
      CaseRow row = new CaseRow(CaseRow.inflate(inflater, rows));
      if ("pair".equals(family)) {
        row.count(String.valueOf(stepCase.getCount()));
        ((TextView) row.view().findViewById(R.id.tvCaseRowName)).setMaxLines(2);
      } else {
        row.noCount();
      }
      row.chartSize(chartPx)
          .chart(code)
          .name(rowName(code))
          .meter(stepCase.getMeanRecognitionMs(), stepCase.getMeanExecutionMs(), hue)
          .scaleBar((float) (stepCase.getMeanRecognitionMs() + stepCase.getMeanExecutionMs())
              / slowest)
          .value(0, FormatterService.INSTANCE.formatSolveTime(stepCase.getMeanMs()),
              GUIUtils.themeColor(context, R.attr.timerInk, R.color.white))
          .lead(0)
          .value(1, FormatterService.INSTANCE.formatSolveTime(stepCase.getBestMs()),
              GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text))
          .value(2, quotable(stepCase, SPREAD_COLUMN)
                  ? FormatterService.INSTANCE.formatSolveTime(stepCase.getStdDevMs())
                  : context.getString(R.string.NA),
              GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text))
          .rank(localSort == TABLE_ORDER ? column : -1)
          .chevron();
      List<String> notes = new ArrayList<>();
      int samples = localReview == null ? 0 : localReview.rotationSamples(code);
      if (singleMetric) {
        row.noCount();
        row.view().findViewById(R.id.llCaseRowMeter).setVisibility(View.GONE);
        row.view().findViewById(R.id.tvCaseRowValueTwo).setVisibility(View.GONE);
        row.view().findViewById(R.id.tvCaseRowValueThree).setVisibility(View.GONE);
        TextView primary = row.view().findViewById(R.id.tvCaseRowValueOne);
        primary.getLayoutParams().width = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
        primary.setSingleLine(false);
        primary.setMaxLines(1);
        primary.setAlpha(1f);
        if (localSort == EXTRA_TIME) {
          primary.setText(context.getString(R.string.analysis_rank_seconds,
              statistics.getTimeLostMs(code) / 1000d));
        } else if (localSort == ROTATIONS && samples > 0) {
          primary.setText(context.getString(R.string.analysis_rank_rotations,
              localReview.rotatedPairs(code), samples));
        } else {
          primary.setText(localSort == ROTATIONS || !quotable(stepCase, column)
              ? context.getString(R.string.NA)
              : FormatterService.INSTANCE.formatSolveTime(value(stepCase, column)));
        }
        notes.add(context.getResources().getQuantityString(R.plurals.analysis_rank_samples,
            stepCase.getCount(), stepCase.getCount()));
      }
      if ("pair".equals(family)) {
        if (samples == 0) {
          notes.add(context.getString(R.string.analysis_rotation_none));
        } else if (localSort != ROTATIONS) {
          notes.add(context.getString(R.string.analysis_rotation_row,
              localReview.rotatedPairs(code), samples));
        }
      }
      row.note(android.text.TextUtils.join("\n", notes));
      row.view().setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
          listener.onCasePicked(stepCase.getCode());
        }
      });
      rows.addView(row.view());
    }
    headings.refresh();
    View table = root.findViewById(R.id.llAnalysisCaseTable);
    table.findViewById(R.id.vCaseTableRule).setVisibility(
        localSort == TABLE_ORDER ? View.VISIBLE : View.GONE);
    ((View) table.findViewById(R.id.tvCaseTableLabel).getParent()).setVisibility(
        localSort == TABLE_ORDER ? View.VISIBLE : View.GONE);
  }

  /** A CMLL's name alone: the segment already says CMLL, and the prefix cut the longer names short. */
  private String rowName(String code) {
    if ("pair".equals(family)) {
      return "F2L " + com.cube.nanotimer.smartcube.step.CaseAlgorithms.pairCase(code);
    }
    String cmll = CmllCases.fullName(code);
    return cmll != null ? cmll : Utils.toSmartCubeCaseHeadline(context, code);
  }

  /**
   * The rest of the step's set: every case of it the table does not hold, grouped under where it
   * stands: a case this solve type only ever two-looked, or never met. Where it stands is read over
   * every solve of any type, so a case known from drills or another solve type is here as known.
   *
   * <p>A case with nothing behind it is grouped under the words the ring above already counts it
   * with, and never under anything reading as "you do not know this": absence is not evidence.
   *
   * <p><b>Nothing on this tab offers a drill.</b> A drill composed from a finding is the app saying
   * what to do next, which is what the plan is for; this tab says where the solver stands and stops
   * there. The case set is not withheld by it — every case is named, ranked and pictured, and the
   * drill picker composes any set of them by hand — so what the plan sells is the choosing.
   */
  private void showRest() {
    LinearLayout groups = root.findViewById(R.id.llAnalysisRestGroups);
    groups.removeAllViews();
    // The F2L library shows the full set; analysis only lists measured pairs.
    List<String> rest = "pair".equals(family) && !filtersSolutions()
        ? Collections.emptyList() : restOfSet();
    groups.setVisibility(rest.isEmpty() ? View.GONE : View.VISIBLE);
    LayoutInflater inflater = LayoutInflater.from(context);
    if (filtersSolutions()) {
      if (!rest.isEmpty()) {
        int label = rows.getChildCount() == 0 ? R.string.analysis_filter_matches
            : R.string.analysis_filter_other_matches;
        groups.addView(restGroup(inflater, groups, label, rest));
      }
      return;
    }
    for (CaseKnowledge.Status standing : STANDINGS) {
      List<String> group = new ArrayList<String>();
      for (String code : rest) {
        if (statuses.get(code) == standing) {
          group.add(code);
        }
      }
      if (!group.isEmpty()) {
        groups.addView(restGroup(inflater, groups, standingName(standing), group));
      }
    }
  }

  /** One standing's cases, in the order the set is printed in. */
  private View restGroup(LayoutInflater inflater, LinearLayout groups,
      int heading, List<String> group) {
    View view = inflater.inflate(R.layout.analysis_rest_group, groups, false);
    ((TextView) view.findViewById(R.id.tvAnalysisRestGroup))
        .setText(context.getString(R.string.known_algorithms_status_count,
            context.getString(heading), Integer.valueOf(group.size())));
    FlowLayout cases = view.findViewById(R.id.flAnalysisRestCases);
    for (final String code : group) {
      CaseSet set = CaseSets.ofCase(code);
      View cell = CaseTile.inflate(inflater, cases, R.layout.analysis_rest_cell)
          .show(set, code).view();
      if (set == CaseSets.CMLL) {
        cell.setMinimumWidth(context.getResources() // FlowLayout measures cells to their content
            .getDimensionPixelSize(R.dimen.analysis_rest_cell_cmll_width));
      } else {
        cell.findViewById(R.id.tvCaseTileShape).setVisibility(View.GONE); // the number is unique
      }
      cell.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
          listener.onCasePicked(code);
        }
      });
      cases.addView(cell);
    }
    return view;
  }

  /**
   * Where a case stands, in the words the known-algorithms screen already says it in, except for the
   * cases nothing is known about: those take the ring's own label, because the ring on this screen
   * counts exactly them in its third arc and two names for one set on one screen read as two sets.
   * The known-algorithms screen calls them "nothing to say yet", which is truer of a case only ever
   * drilled cleanly, but that screen has no ring beside it to disagree with.
   */
  private static int standingName(CaseKnowledge.Status standing) {
    if (standing == CaseKnowledge.Status.KNOWN) {
      return R.string.known_algorithms_status_known;
    }
    if (standing == CaseKnowledge.Status.NEEDS_REVIEW) {
      return R.string.known_algorithms_status_review;
    }
    return standing == CaseKnowledge.Status.TO_LEARN ? R.string.known_algorithms_status_to_learn
        : R.string.analysis_knowledge_unseen;
  }

  private boolean matchesFilters(String code) {
    return (group == null || group.contains(code))
        && (!filtersSolutions() || matchingSolutions.contains(code));
  }

  /** The set the segments and the picker leave, less every case the table above already holds. */
  private List<String> restOfSet() {
    List<String> rest = new ArrayList<String>(closedSet());
    for (StepStats stepCase : casesOf(family)) {
      rest.remove(stepCase.getCode());
    }
    return rest;
  }

  /** The picked family's cases the window put in with one algorithm, narrowed to the picked group. */
  private List<StepStats> casesOf(String picked) {
    List<StepStats> cases = new ArrayList<StepStats>();
    for (StepStats stepCase : timedCases) {
      String code = stepCase.getCode();
      if (DRAWN.containsKey(code) && picked.equals(MethodStatistics.familyOf(code))
          && matchesFilters(code)) {
        cases.add(stepCase);
      }
    }
    return cases;
  }

  /** One family's cases that the app has a picture and a set for, from the window or the table. */
  private List<String> drawnCodes(String family) {
    List<String> drawn = new ArrayList<String>();
    for (StepStats stepCase : statistics.getCases(family)) {
      if (DRAWN.containsKey(stepCase.getCode())) {
        drawn.add(stepCase.getCode());
      }
    }
    for (StepStats stepCase : timedCases) {
      String code = stepCase.getCode();
      if (DRAWN.containsKey(code) && family.equals(MethodStatistics.familyOf(code))
          && !drawn.contains(code)) {
        drawn.add(code);
      }
    }
    return "pair".equals(family) ? CaseSets.F2L.cases() : drawn;
  }

  /**
   * Whether this case has a figure in that column. Only the spread can be missing: a case read
   * once has none, since 0.00 off one solve would read as the steadiest case there is. Its mean and
   * best are real figures and rank with the rest.
   */
  private boolean quotable(StepStats stepCase, int column) {
    return column != SPREAD_COLUMN || stepCase.getCount() >= 2;
  }

  private long value(StepStats stepCase, int column) {
    if (column == CaseTableHeadings.LABEL_COLUMN) {
      return DRAWN.get(stepCase.getCode()).longValue();
    }
    switch (column) {
      case 1:
        return stepCase.getMeanMs();
      case 2:
        return stepCase.getBestMs();
      case SPREAD_COLUMN:
        return stepCase.getStdDevMs();
      default:
        return stepCase.getCount();
    }
  }
}
