package com.cube.nanotimer.gui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;

import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.TouchDelegate;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AbsListView.OnScrollListener;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.cube.nanotimer.cube.SolveTypeMethod;
import com.cube.nanotimer.vo.StepStats;
import com.cube.nanotimer.util.view.StepPalette;
import com.cube.nanotimer.session.MethodStatistics;
import com.cube.nanotimer.cube.StepPauses;
import com.cube.nanotimer.App;
import com.cube.nanotimer.Options;
import com.cube.nanotimer.R;
import com.cube.nanotimer.cube.SmartCubeChip;
import com.cube.nanotimer.cube.SmartCubeGate;
import com.cube.nanotimer.cases.CaseSet;
import com.cube.nanotimer.cases.CaseSets;
import com.cube.nanotimer.gui.widget.AboutDialog;
import com.cube.nanotimer.gui.widget.CoachPurchaseSheet;
import com.cube.nanotimer.gui.widget.ReleaseNotes;
import com.cube.nanotimer.gui.widget.SmartCubeConnectDialog;
import com.cube.nanotimer.gui.widget.HistoryDetailDialog;
import com.cube.nanotimer.gui.widget.HistoryHelpDialog;
import com.cube.nanotimer.gui.widget.ResultListener;
import com.cube.nanotimer.gui.widget.SelectionHandler;
import com.cube.nanotimer.gui.widget.SelectorHelpHandler;
import com.cube.nanotimer.gui.widget.SelectorFragmentDialog;
import com.cube.nanotimer.gui.widget.SelectorListDialog;
import com.cube.nanotimer.gui.widget.SolveNavigator;
import com.cube.nanotimer.gui.widget.TimeChangedHandler;
import com.cube.nanotimer.services.db.DataCallback;
import com.cube.nanotimer.util.FormatterService;
import com.cube.nanotimer.util.YesNoListener;
import com.cube.nanotimer.util.backup.BackupRestorer;
import com.cube.nanotimer.util.chart.ChartData;
import com.cube.nanotimer.util.chart.ChartUtils;
import com.cube.nanotimer.util.coach.CoachBeta;
import com.cube.nanotimer.util.coach.CoachInvitation;
import com.cube.nanotimer.util.coach.CoachBetaLook;
import com.cube.nanotimer.util.coach.CoachClient;
import com.cube.nanotimer.util.coach.CoachPlans;
import com.cube.nanotimer.util.exportimport.ErrorListener;
import com.cube.nanotimer.util.exportimport.csvimport.CSVImporter;
import com.cube.nanotimer.util.helper.DialogUtils;
import com.cube.nanotimer.util.helper.TimeColorScale;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.util.view.HeroStat;
import com.cube.nanotimer.util.view.PuzzleIcons;
import com.cube.nanotimer.util.view.SolveTypeIcons;
import com.cube.nanotimer.util.view.SolveStepBarView;
import com.cube.nanotimer.util.view.SolveStepBars;
import com.cube.nanotimer.vo.CubeMethod;
import com.cube.nanotimer.vo.CubeType;
import com.cube.nanotimer.vo.SolveAverages;
import com.cube.nanotimer.vo.SolveHistory;
import com.cube.nanotimer.vo.SolveTime;
import com.cube.nanotimer.vo.SolveTimeAverages;
import com.cube.nanotimer.vo.SolveType;
import com.cube.nanotimer.vo.TimesSort;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MainScreenActivity extends DrawerLayoutActivity implements SelectionHandler, SelectorHelpHandler, ResultListener, TimeChangedHandler, SolveNavigator {

  private ListView lvHistory;
  private TextView tvCubeType;
  private TextView tvSolveType;
  private TextView tvSolvesCount;
  private ImageView imgCubeType;
  private View heroStatsRow;
  private View historyGraphs;
  private LineChart statisticsTrend;
  private int trendRequest;
  private long trendSolveTypeId = -1;
  private View stepBarBlock;
  private SolveStepBarView heroStepBar;
  private Map<String, Long> heroStepPauses = new HashMap<>();
  private long heroPauseSolveTypeId = -1;
  private int stepBarRequest;
  private View tvNoSolves;
  private boolean lightTheme;
  private boolean openTimerOnStart;
  private boolean statisticsSelected;
  private boolean timerRequested;
  private boolean showingTimer;
  private TimerPane timerPane;
  private static final String STATE_TIMER_SELECTED = "timerSelected";
  private boolean timerSelectionReady;

  private CubeType curCubeType;
  private SolveType curSolveType;
  private final List<CubeType> cubeTypes = new ArrayList<>();
  private final List<SolveType> solveTypes = new ArrayList<>();

  // Lifetime solve counts, kept fresh so a picker opens with its figures already in hand.
  private final Map<Integer, Integer> cubeTypeCounts = new HashMap<>();
  private final Map<Integer, Integer> solveTypeCounts = new HashMap<>();

  // What the cells were last drawn from, so re-picking a statistic redraws them without a query.
  private SolveAverages shownAverages;

  private int solvesCount;
  private int currentOrientation;
  private TimesSort timesSort = TimesSort.TIMESTAMP;
  private final List<TimesSort> sortOptions = new ArrayList<>(); // the rows of the open sort picker
  private boolean refreshingHistory;

  private final List<SolveTime> liHistory = new ArrayList<>();
  private final List<HistoryRow> historyRows = new ArrayList<>();
  private int historyColumns = 3;
  private int historyGeneration;
  private final Handler timeAgoHandler = new Handler();
  /**
   * The drawer's entries, by their place in {@code R.array.mainscreen_menu_items}. Named because the
   * rows on screen are not these: a build without the smart cube drops three of them, and the
   * section labels are rows that are no entry at all, so an index counted off the screen would mean
   * a different entry depending on both.
   */
  private static final int MENU_GRAPHS = 0;
  /** The algorithm library: outside the smart cube section, since it works without one. */
  private static final int MENU_ALGORITHMS = 1;
  private static final int MENU_DRILLS = 2;
  private static final int MENU_ANALYSIS = 3;
  private static final int MENU_COACHING = 4;
  private static final int MENU_SETTINGS = 5;
  private static final int MENU_IMPORT_EXPORT = 6;
  private static final String COACH_INVITE_TAG = "coach_invite";
  private static final int MENU_ABOUT = 7;

  /** A row that names the group under it rather than leading anywhere, and cannot be tapped. */
  private static final int MENU_HEADER = -1;
  private static final float UNAVAILABLE_ROW_ALPHA = 0.4f;

  /** Which entry each row of the drawer is, in order. {@link #MENU_HEADER} for a group label. */
  private int[] menuEntries;

  private View historySortBar;
  private TextView tvHistoryGroup;
  private TextView tvHistorySort;

  private HistoryListAdapter historyListAdapter;
  private MenuListAdapter menuListAdapter;
  /** Redraws the drawer's Coaching row when a new beta status arrives. */
  private final CoachBeta.Listener betaListener = new CoachBeta.Listener() {
    @Override
    public void onBetaChanged() {
      if (menuListAdapter != null) {
        menuListAdapter.notifyDataSetChanged();
      }
      maybeInviteToCoach();
    }
  };
  private SmartCubeChip smartCubeChip;
  private boolean coachInviteCounting;

  private int requestedPageAt = -1;

  // History time color gradient (green=fast → white=median → red=slow), recomputed once
  // per data load over the last N solves (N = Options.getColorSampleSize()).
  private TimeColorScale timeColorScale;
  private int recordColor;
  private int timeInk;
  private int[] stepColors;


  private static final int ID_CUBETYPE = 1;
  private static final int ID_SOLVETYPE = 2;
  private static final int ID_IMPORTEXPORT = 3;
  private static final int ID_SORT = 5;
  /** One id per statistics cell, so a pick comes back knowing which cell asked. */
  private static final int ID_STAT_CELL = 10;

  private static final int[] STAT_CELL_IDS = { R.id.statCellOne, R.id.statCellTwo, R.id.statCellThree };
  private static final int[] STAT_KEY_IDS = { R.id.tvStatKeyOne, R.id.tvStatKeyTwo, R.id.tvStatKeyThree };
  private static final int[] STAT_VALUE_IDS =
    { R.id.tvStatValueOne, R.id.tvStatValueTwo, R.id.tvStatValueThree };

  private static final int IMPORT_REQUEST_CODE = 1;
  private static final int ANALYSIS_REQUEST_CODE = 2;

  /** What the picker offers: a backup zip, or a CSV. Everything else is noise to scroll past. */
  private static final String[] IMPORTABLE_MIME_TYPES = {
    "text/*", "application/zip", "application/x-zip-compressed", "application/octet-stream" };

  /** Number of solves in the recent trend window. */

  /** Refreshes the date headings when a day rolls over. */
  private static final long TIME_AGO_TICK_MS = 30000;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    lightTheme = MainTabs.isLight(this);
    setTheme(lightTheme ? R.style.CubenchHistoryLightTheme : R.style.CubenchHistoryTheme);
    super.onCreate(savedInstanceState);
    WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    bars.setAppearanceLightStatusBars(lightTheme);
    bars.setAppearanceLightNavigationBars(lightTheme);
    applyHistoryBarColors();

    openTimerOnStart = savedInstanceState == null ? Intent.ACTION_MAIN.equals(getIntent().getAction())
        : savedInstanceState.getBoolean(STATE_TIMER_SELECTED);
    setContentView(R.layout.mainscreen_screen);
    currentOrientation = getResources().getConfiguration().orientation;

    setVolumeControlStream(AudioManager.STREAM_MUSIC);

    curCubeType = Utils.getCurrentCubeType(this);
    curSolveType = new SolveType(Utils.getCurrentSolveTypeId(this), "", false, null, curCubeType.getId());

    statisticsSelected = savedInstanceState == null
        ? getIntent().getBooleanExtra(MainTabs.EXTRA_STATISTICS, false)
        : savedInstanceState.getBoolean(MainTabs.EXTRA_STATISTICS);
    initViews();

    getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
      @Override
      public void handleOnBackPressed() {
        DrawerLayout drawer = findViewById(R.id.drawerLayout);
        if (showingTimer) {
          timerPane.handleBack();
        } else if (drawer.isDrawerVisible(GravityCompat.START)) {
          closeDrawer();
        } else if (timerSelectionReady || curSolveType != null) {
          requestTimer();
        } else {
          moveTaskToBack(true);
        }
      }
    });
  }

  @Override
  protected void initViews() {
    super.initViews();
    timeInk = MainTabs.color(this, R.attr.timerInk);
    recordColor = MainTabs.color(this, R.attr.historyRecordInk);
    timeColorScale = lightTheme
        ? new TimeColorScale(MainTabs.color(this, R.attr.timerReadyInk), timeInk,
            MainTabs.color(this, R.attr.timerDangerInk), MainTabs.color(this, R.attr.timerMutedInk))
        : new TimeColorScale(this);
    stepColors = SolveStepBars.stepColors(this,
        lightTheme ? R.array.timer_light_step_colors : R.array.solve_step_colors);

    tvCubeType = (TextView) findViewById(R.id.tvCubeType);
    tvSolveType = (TextView) findViewById(R.id.tvSolveType);
    tvSolvesCount = (TextView) findViewById(R.id.tvSolvesCount);
    imgCubeType = (ImageView) findViewById(R.id.imgCubeType);
    heroStatsRow = findViewById(R.id.historyStatsRow);
    historyGraphs = findViewById(R.id.openHistoryGraphs);
    statisticsTrend = findViewById(R.id.statisticsTrend);
    statisticsTrend.setNoDataText(getString(R.string.no_data_found));
    statisticsTrend.setNoDataTextColor(MainTabs.color(this, R.attr.timerMutedInk));
    statisticsTrend.getDescription().setEnabled(false);
    Legend trendLegend = statisticsTrend.getLegend();
    trendLegend.setTextColor(timeInk);
    trendLegend.setForm(Legend.LegendForm.LINE);
    trendLegend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
    trendLegend.setDrawInside(false);
    statisticsTrend.getXAxis().setPosition(com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM);
    statisticsTrend.getXAxis().setGranularity(1f);
    statisticsTrend.getXAxis().setDrawGridLines(false);
    statisticsTrend.getXAxis().setAvoidFirstLastClipping(true);
    statisticsTrend.getXAxis().setTextColor(timeInk);
    statisticsTrend.getAxisRight().setEnabled(false);
    statisticsTrend.getAxisLeft().setTextColor(timeInk);
    statisticsTrend.getAxisLeft().setGridColor(MainTabs.color(this, R.attr.timerDivider));
    statisticsTrend.getAxisLeft().setDrawAxisLine(false);
    statisticsTrend.getAxisLeft().setLabelCount(4);
    statisticsTrend.setDragEnabled(true);
    statisticsTrend.setScaleXEnabled(true);
    statisticsTrend.setScaleYEnabled(false);
    statisticsTrend.setPinchZoom(true);
    statisticsTrend.setDoubleTapToZoomEnabled(false);
    statisticsTrend.setHighlightPerDragEnabled(false);
    statisticsTrend.setMaxHighlightDistance(24f);
    statisticsTrend.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
      @Override
      public void onValueSelected(Entry entry, Highlight highlight) {
        statisticsTrend.highlightValue(null, false);
        if (entry.getData() instanceof SolveTime) {
          DialogUtils.showFragment(MainScreenActivity.this, HistoryDetailDialog.newInstance(
              (SolveTime) entry.getData(), curCubeType, MainScreenActivity.this));
        }
      }

      @Override
      public void onNothingSelected() {
      }
    });
    stepBarBlock = findViewById(R.id.stepBarBlock);
    heroStepBar = findViewById(R.id.heroStepBar);
    tvNoSolves = findViewById(R.id.tvNoSolves);

    findViewById(R.id.cubeTypeRow).setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View view) {
        openCubeTypePicker();
      }
    });
    findViewById(R.id.solveTypeRow).setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View view) {
        openSolveTypePicker();
      }
    });
    historyGraphs.setOnClickListener(view -> openGraph());
    findViewById(R.id.openAllStatistics).setOnClickListener(view -> openStatPicker(-1));
    findViewById(R.id.openSmartAnalysis).setOnClickListener(view -> openAnalysis());
    findViewById(R.id.openAlgorithmLibrary).setOnClickListener(view -> openAlgorithmLibrary());
    bindAlgorithmShortcut(R.id.openF2lAlgorithms, CaseSets.F2L);
    bindAlgorithmShortcut(R.id.openOllAlgorithms, CaseSets.OLL);
    bindAlgorithmShortcut(R.id.openPllAlgorithms, CaseSets.PLL);
    bindAlgorithmShortcut(R.id.openCmllAlgorithms, CaseSets.CMLL);
    for (int cell = 0; cell < STAT_CELL_IDS.length; cell++) {
      final int cellIndex = cell;
      findViewById(STAT_CELL_IDS[cell]).setOnClickListener(new OnClickListener() {
        @Override
        public void onClick(View view) {
          openStatPicker(cellIndex);
        }
      });
    }

    initHistoryList();

    ((TextView) findViewById(R.id.tvDrawerVersion)).setText("v" + Utils.getAppVersion(this));

    menuListAdapter = new MenuListAdapter(this, R.id.lvMenuItems, buildMenu());
    ListView lvMenuItems = (ListView) findViewById(R.id.lvMenuItems);
    lvMenuItems.setAdapter(menuListAdapter);
    lvMenuItems.setOnItemClickListener(new OnItemClickListener() {
      @Override
      public void onItemClick(AdapterView<?> adapterView, View view, int i, long l) {
        closeDrawer();
        onMenuItemClick(menuEntries[i]);
      }
    });

    smartCubeChip = new SmartCubeChip(this::openSmartCubeConnect,
        MainTabs.color(this, R.attr.timerAccentInk), timeInk);

    showSelectedPane();
    selectStatistics(statisticsSelected);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    selectStatistics(intent.getBooleanExtra(MainTabs.EXTRA_STATISTICS, false));
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putBoolean(MainTabs.EXTRA_STATISTICS, statisticsSelected);
    state.putBoolean(STATE_TIMER_SELECTED, showingTimer || openTimerOnStart);
  }

  private void selectStatistics(boolean selected) {
    statisticsSelected = selected;
    findViewById(R.id.recordsPane).setVisibility(selected ? View.GONE : View.VISIBLE);
    findViewById(R.id.statisticsPane).setVisibility(selected ? View.VISIBLE : View.GONE);
    MainTabs.bind(findViewById(R.id.drawerLayout), selected ? R.id.tabStatistics : R.id.tabHistory, this::requestTimer,
        () -> selectStatistics(false), () -> selectStatistics(true));
    if (selected) {
      refreshStatisticsTrend();
      refreshStepBar();
    }
  }

  private void requestTimer() {
    timerRequested = true;
    openRequestedTimer();
  }

  private void openRequestedTimer() {
    if (timerSelectionReady && (openTimerOnStart || timerRequested) && !isFinishing()
        && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
      openTimerOnStart = false;
      timerRequested = false;
      if (timerPane == null || !timerPane.isFor(curCubeType, curSolveType)) {
        changeTimerSelection(curCubeType, curSolveType, solvesCount);
      } else {
        timerPane.refreshRecords(solvesCount);
        showingTimer = true;
        showSelectedPane();
        timerPane.resume();
      }
    }
  }

  void changeTimerSelection(CubeType puzzle, SolveType type, int count) {
    android.widget.FrameLayout container = findViewById(R.id.timerPaneHost);
    if (timerPane != null) {
      timerPane.destroy();
      container.removeView(timerPane.view());
    }
    timerPane = new TimerPane(this, puzzle, type, count);
    container.addView(timerPane.view());
    showingTimer = true;
    showSelectedPane();
    timerPane.resume();
  }

  void showHistoryFromTimer(boolean statistics) {
    timerPane.pause();
    showingTimer = false;
    selectStatistics(statistics);
    showSelectedPane();
    applyHistoryBarColors();
    refreshSavedSelection();
  }

  private void showSelectedPane() {
    findViewById(R.id.timerPaneHost).setVisibility(showingTimer ? View.VISIBLE : View.GONE);
    findViewById(R.id.drawerLayout).setVisibility(showingTimer || openTimerOnStart
        ? View.GONE : View.VISIBLE);
  }

  private void applyHistoryBarColors() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      int paper = MainTabs.color(this, R.attr.timerPaper);
      int dark = ContextCompat.getColor(this, R.color.graybg);
      getWindow().setStatusBarColor(lightTheme && Build.VERSION.SDK_INT < 23 ? dark : paper);
      getWindow().setNavigationBarColor(lightTheme && Build.VERSION.SDK_INT < 26 ? dark : paper);
    }
  }

  private void refreshSavedSelection() {
    curCubeType = Utils.getCurrentCubeType(this);
    int selectedId = Utils.getCurrentSolveTypeId(this);
    if (curSolveType == null || curSolveType.getId() != selectedId) {
      curSolveType = new SolveType(selectedId, "", false, null, curCubeType.getId());
    }
    refreshCubeTypes();
  }

  @Override
  public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
    return (showingTimer && timerPane.onKeyDown(keyCode, event)) || super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp(int keyCode, android.view.KeyEvent event) {
    return (showingTimer && timerPane.onKeyUp(keyCode, event)) || super.onKeyUp(keyCode, event);
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    getMenuInflater().inflate(R.menu.mainscreen_menu, menu);

    // Bound to the item and not only to its view: an action view that is GONE still leaves the item
    // holding its width in the bar, and the gate has to take the whole item away.
    MenuItem smartCubeItem = menu.findItem(R.id.itSmartCube);
    smartCubeChip.bind(smartCubeItem, smartCubeItem != null ? smartCubeItem.getActionView() : null);
    smartCubeChip.setConnectedOnlyItem(menu.findItem(R.id.itDrills));
    return super.onCreateOptionsMenu(menu);
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getItemId() == R.id.itDrills) {
      startActivity(new Intent(this, DrillSetupActivity.class));
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  private void openSmartCubeConnect() {
    DialogUtils.showFragment(this, new SmartCubeConnectDialog());
  }

  private void openCubeTypePicker() {
    if (timerSelectionReady) {
      DialogUtils.showFragment(this, SolveTypePickers.cubes(this, ID_CUBETYPE,
          cubeTypes, cubeTypeCounts, curCubeType, this));
    }
  }

  private void openSolveTypePicker() {
    if (timerSelectionReady) {
      DialogUtils.showFragment(this, SolveTypePickers.types(this, ID_SOLVETYPE,
          solveTypes, solveTypeCounts, curCubeType, curSolveType, true, this));
    }
  }

  /**
   * The rows the drawer shows, and their labels, filling in {@link #menuEntries} as it goes. An
   * entry left out here takes its row with it rather than leaving a gap, which is why the rows and
   * the entries are two different numbers everywhere below.
   */
  private String[] buildMenu() {
    String[] labels = getResources().getStringArray(R.array.mainscreen_menu_items);
    List<String> shown = new ArrayList<>();
    List<Integer> entries = new ArrayList<>();
    boolean sectionOpened = false;
    for (int entry = 0; entry < labels.length; entry++) {
      if (entry == MENU_COACHING && !AnalysisActivity.COACH_ENTRY_VISIBLE) {
        continue;
      }
      if (isSmartCubeEntry(entry)) {
        // The section shows whether or not a cube has ever been connected: it is how somebody who
        // does not own one finds out the feature exists. Only a build without it drops the rows.
        if (!SmartCubeGate.ENABLED) {
          continue;
        }
        if (!sectionOpened) {
          sectionOpened = true;
          entries.add(MENU_HEADER);
          shown.add(getString(R.string.menu_section_smartcube));
        }
      }
      if (entry == MENU_SETTINGS) {
        entries.add(MENU_HEADER);
        shown.add(getString(R.string.menu_section_app));
      }
      entries.add(entry);
      shown.add(entry == MENU_ABOUT && getResources().getBoolean(R.bool.github_updates_enabled)
          ? getString(R.string.about_and_updates) : labels[entry]);
    }
    menuEntries = new int[entries.size()];
    for (int row = 0; row < menuEntries.length; row++) {
      menuEntries[row] = entries.get(row);
    }
    return shown.toArray(new String[0]);
  }

  private static boolean isSmartCubeEntry(int entry) {
    return entry == MENU_ANALYSIS || entry == MENU_DRILLS || entry == MENU_COACHING;
  }

  private void openAnalysis() {
    openAnalysis(AnalysisActivity.TAB_SOLVE);
  }

  private void openAlgorithmLibrary() {
    startActivity(new Intent(this, LibraryActivity.class));
  }

  private void bindAlgorithmShortcut(int viewId, CaseSet set) {
    findViewById(viewId).setOnClickListener(view -> startActivity(new Intent(this, CaseSetActivity.class)
        .putExtra(CaseSetActivity.EXTRA_SET, set.id())));
  }

  /** A hub row the current solve type cannot open: dimmed and untappable, but still listed. */
  private boolean isUnavailableHubEntry(int entry) {
    if (entry != MENU_ANALYSIS && entry != MENU_COACHING) {
      return false;
    }
    // The coach plans two-handed CFOP only; once plans are on, it opens theirs from any type.
    return entry == MENU_COACHING
        ? !CoachPlans.carriedByAny() && !CoachPlans.eligible(curSolveType)
        : !AnalysisActivity.canAnalyse(curSolveType);
  }

  /** Opens the plan of the solve type the plans are written for, whichever type is on screen. */
  private void openCoach() {
    if (!CoachPlans.carriedByAny()
        || (curSolveType != null && CoachPlans.carriedBy(curSolveType))) {
      openAnalysis(AnalysisActivity.TAB_PLAN);
      return;
    }
    App.INSTANCE.getService().getSolveTypes(CubeType.THREE_BY_THREE,
        new DataCallback<List<SolveType>>() {
          @Override
          public void onData(List<SolveType> solveTypes) {
            final SolveType flagged = CoachPlans.flagged(solveTypes);
            runOnUiThread(new Runnable() {
              @Override
              public void run() {
                openAnalysis(AnalysisActivity.TAB_PLAN, flagged != null ? flagged : curSolveType);
              }
            });
          }
        });
  }

  private void openAnalysis(int tab) {
    openAnalysis(tab, curSolveType);
  }

  private void openAnalysis(int tab, SolveType solveType) {
    Intent i = new Intent(this, AnalysisActivity.class);
    i.putExtra(AnalysisActivity.EXTRA_SOLVE_TYPE, solveType);
    i.putExtra(AnalysisActivity.EXTRA_TAB, tab);
    startActivityForResult(i, ANALYSIS_REQUEST_CODE);
  }

  private void openGraph() {
    Intent i = new Intent(this, GraphActivity.class);
    i.putExtra("cubeType", curCubeType);
    i.putExtra("solveType", curSolveType);
    startActivity(i);
  }

  private void initHistoryList() {
    initHistorySortBar();
    lvHistory = findViewById(R.id.lvHistory);
    historyRows.clear();
    historyListAdapter = new HistoryListAdapter();
    lvHistory.setAdapter(historyListAdapter);
    lvHistory.setItemsCanFocus(true);
    lvHistory.addOnLayoutChangeListener((view, left, top, right, bottom,
        oldLeft, oldTop, oldRight, oldBottom) -> {
      int available = right - left - lvHistory.getPaddingLeft() - lvHistory.getPaddingRight();
      float cellWidth = 100 * getResources().getDisplayMetrics().density;
      int columns = Math.max(2, Math.min(6, (int) (available / cellWidth)));
      if (historyColumns != columns) {
        historyColumns = columns;
        onHistoryChanged();
      }
    });
    lvHistory.setOnScrollListener(new OnScrollListener() {
      @Override
      public void onScrollStateChanged(AbsListView view, int scrollState) {
      }

      @Override
      public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
        showGroupOf(firstVisibleItem);
        if (visibleItemCount > 0 && firstVisibleItem + visibleItemCount >= totalItemCount) {
          loadNextHistoryPage();
        }
      }
    });
  }

  private void loadNextHistoryPage() {
    int loaded = liHistory.size();
    if (refreshingHistory || !timerSelectionReady || loaded == 0
        || loaded == requestedPageAt || loaded >= solvesCount) {
      return;
    }
    SolveType selection = curSolveType;
    TimesSort sort = timesSort;
    int generation = historyGeneration;
    SolveTime last = liHistory.get(loaded - 1);
    long from = sort.isAverage() ? loaded
        : sort == TimesSort.TIME ? last.getTime() : last.getTimestamp();
    requestedPageAt = loaded;
    App.INSTANCE.getService().getPagedHistory(selection, from, sort, new DataCallback<SolveHistory>() {
      @Override
      public void onData(SolveHistory data) {
        runOnUiThread(() -> {
          if (isDestroyed() || generation != historyGeneration
              || selection != curSolveType || sort != timesSort || liHistory.size() != loaded) {
            return;
          }
          setSolvesCount(data.getSolvesCount());
          liHistory.addAll(data.getSolveTimes());
          onHistoryChanged();
        });
      }
    });
  }

  private void onMenuItemClick(int index) {
    switch (index) {
      case MENU_SETTINGS:
        startActivity(new Intent(this, OptionsActivity.class));
        break;
      case MENU_GRAPHS:
        selectStatistics(true);
        break;
      case MENU_ALGORITHMS:
        openAlgorithmLibrary();
        break;
      case MENU_ANALYSIS:
        openAnalysis();
        break;
      case MENU_DRILLS:
        startActivity(new Intent(this, DrillSetupActivity.class));
        break;
      case MENU_COACHING:
        // The coach has no screen of its own: what it would say is the hub's third tab.
        openCoach();
        break;
      case MENU_IMPORT_EXPORT:
        ArrayList<String> items = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.import_export)));
        ArrayList<Integer> icons = new ArrayList<>(Arrays.asList(R.drawable.import_icon, R.drawable.export_icon));
        DialogUtils.showFragment(this, SelectorFragmentDialog.newInstance(ID_IMPORTEXPORT, items, icons, null, true, this));
        break;
      case MENU_ABOUT:
        DialogUtils.showFragment(this, AboutDialog.newInstance());
        break;
    }
  }

  @Override
  protected void onResume() {
    super.onResume();

    if (lightTheme != MainTabs.isLight(this)) {
      recreate();
      return;
    }
    showSelectedPane();
    smartCubeChip.start();
    invalidateOptionsMenu();
    if (showingTimer) {
      timerPane.resume();
    } else {
      refreshSavedSelection();
    }

    startTimeAgoTicks();
    CoachBeta.addListener(betaListener);
    CoachClient coach = CoachClient.configured(this);
    if (coach != null) {
      coach.checkBetaIfStale(); // a newcomer learns of the beta from the drawer's Coaching row
    }
  }

  /** Opens the coach's invitation by itself, once, when {@link CoachInvitation} says it's time. */
  private void maybeInviteToCoach() {
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        final CoachClient coach = CoachClient.configured(MainScreenActivity.this);
        final CoachBeta beta = CoachBeta.of(MainScreenActivity.this);
        final SolveType solveType = curSolveType;
        // Never in the same run as the news sheet or the release notes: one announcement per start.
        if (coachInviteCounting || coach == null || ReleaseNotes.announcedThisLaunch()
            || !CoachInvitation.mayInvite(MainScreenActivity.this, coach, beta, solveType)) {
          return;
        }
        coachInviteCounting = true;
        App.INSTANCE.getService().getCoachSolveCount(solveType, CubeMethod.CFOP,
            new DataCallback<Integer>() {
              @Override
              public void onData(final Integer count) {
                runOnUiThread(new Runnable() {
                  @Override
                  public void run() {
                    coachInviteCounting = false;
                    if (CoachInvitation.due(count) && canInviteNow()
                        && CoachInvitation.mayInvite(MainScreenActivity.this, coach, beta, curSolveType)) {
                      beta.invitationShown();
                      CoachPurchaseSheet.newInvitation(curSolveType, count)
                          .show(getSupportFragmentManager(), COACH_INVITE_TAG);
                    }
                  }
                });
              }
            });
      }
    });
  }

  /** On screen, and with no other sheet or dialog up that the invitation would land on. */
  private boolean canInviteNow() {
    if (!getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
      return false;
    }
    for (Fragment fragment : getSupportFragmentManager().getFragments()) {
      if (fragment instanceof DialogFragment) {
        return false;
      }
    }
    return true;
  }

  @Override
  protected void onPostResume() {
    super.onPostResume();
    openRequestedTimer();
  }

  @Override
  protected void onDestroy() {
    if (timerPane != null) {
      timerPane.destroy();
    }
    super.onDestroy();
  }

  @Override
  protected void onPause() {
    if (showingTimer) {
      timerPane.pause();
    }
    super.onPause();
    CoachBeta.removeListener(betaListener);
    smartCubeChip.stop();
    timeAgoHandler.removeCallbacksAndMessages(null);
  }

  /**
   * Date headings can change after midnight even when the record screen stays open.
   */
  private void startTimeAgoTicks() {
    timeAgoHandler.removeCallbacksAndMessages(null);
    timeAgoHandler.postDelayed(new Runnable() {
      @Override
      public void run() {
        if (timesSort == TimesSort.TIMESTAMP && !liHistory.isEmpty()) {
          onHistoryChanged();
        }
        timeAgoHandler.postDelayed(this, TIME_AGO_TICK_MS);
      }
    }, TIME_AGO_TICK_MS);
  }

  /**
   * The activity keeps itself across a rotation, so the layout for the new orientation has to be
   * put up by hand: laid out as in portrait, the card alone is taller than a landscape screen.
   */
  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    if (newConfig.orientation == currentOrientation) {
      return;
    }
    currentOrientation = newConfig.orientation;
    smartCubeChip.stop();
    if (timerPane != null) {
      ((ViewGroup) timerPane.view().getParent()).removeView(timerPane.view());
    }
    setContentView(R.layout.mainscreen_screen);
    if (timerPane != null) {
      ((ViewGroup) findViewById(R.id.timerPaneHost)).addView(timerPane.view());
      timerPane.onConfigurationChanged(newConfig);
    }
    initViews();
    invalidateOptionsMenu(); // the toolbar is a new one, so its items are rebuilt onto it

    smartCubeChip.start();
    refreshCubeTypes();
  }

  private void refreshCubeTypes() {
    timerSelectionReady = false;
    App.INSTANCE.getService().getCubeTypes(false, new DataCallback<List<CubeType>>() {
      @Override
      public void onData(List<CubeType> data) {
        cubeTypes.clear();
        cubeTypes.addAll(data);

        if (!cubeTypes.isEmpty()) {
          CubeType defaultCubeType = null;
          CubeType newCubeType = null;

          for (CubeType ct : cubeTypes) {
            if (curCubeType != null && curCubeType.getId() == ct.getId()) {
              newCubeType = ct;
            }
            if (ct.getId() == CubeType.THREE_BY_THREE.getId()) {
              defaultCubeType = ct;
            }
          }

          setCurCubeType(newCubeType != null ? newCubeType : defaultCubeType != null ? defaultCubeType : cubeTypes.get(0));
        } else {
          setCurCubeType(null);
        }
        refreshSolveTypes();
      }
    });
    App.INSTANCE.getService().getSolvesCountPerCubeType(new DataCallback<Map<Integer, Integer>>() {
      @Override
      public void onData(Map<Integer, Integer> counts) {
        cubeTypeCounts.clear();
        cubeTypeCounts.putAll(counts);
      }
    });
  }

  private void refreshSolveTypes() {
    timerSelectionReady = false;
    if (curCubeType != null) {
      App.INSTANCE.getService().getSolvesCountPerSolveType(curCubeType, new DataCallback<Map<Integer, Integer>>() {
        @Override
        public void onData(Map<Integer, Integer> counts) {
          solveTypeCounts.clear();
          solveTypeCounts.putAll(counts);
        }
      });
      App.INSTANCE.getService().getSolveTypes(curCubeType, new DataCallback<List<SolveType>>() {
        @Override
        public void onData(List<SolveType> data) {
          solveTypes.clear();
          solveTypes.addAll(data);
          SolveType newCurSolveType = null;

          if (!solveTypes.isEmpty()) {
            boolean foundType = false;
            if (curSolveType != null) {
              for (SolveType st : solveTypes) {
                if (curSolveType.getId() == st.getId()) {
                  newCurSolveType = st;
                  foundType = true;
                }
              }
            }
            if (!foundType) {
              newCurSolveType = solveTypes.get(0);
            }
          }
          setCurSolveType(newCurSolveType);
          refreshHero();
          refreshHistory();
          if (!openTimerOnStart && !showingTimer) {
            maybeInviteToCoach();
          }
        }
      });
    } else {
      solveTypes.clear();
      solveTypeCounts.clear();
      setCurSolveType(null);
      refreshHero();
      refreshHistory();
    }
  }

  /** Names what is selected, then asks for the numbers that describe it. */
  private void refreshHero() {
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        tvCubeType.setText(curCubeType != null ? curCubeType.getName() : "");
        int puzzleColor = lightTheme ? MainTabs.color(MainScreenActivity.this, R.attr.timerAccentInk)
          : ContextCompat.getColor(MainScreenActivity.this, PuzzleIcons.colorForCubeType(curCubeType));
        imgCubeType.setImageResource(PuzzleIcons.forCubeType(curCubeType));
        imgCubeType.setColorFilter(puzzleColor, PorterDuff.Mode.SRC_IN);
        tvSolveType.setText(curSolveType == null ? getString(R.string.NA)
            : Utils.toSolveTypeLocalizedName(MainScreenActivity.this, curSolveType.getName()));
        historyGraphs.setVisibility(curSolveType != null ? View.VISIBLE : View.GONE);
        findViewById(R.id.openAllStatistics)
            .setVisibility(curSolveType != null ? View.VISIBLE : View.GONE);
        updateStatisticsAnalysisLinks();
        heroStatsRow.setVisibility(curSolveType != null ? View.VISIBLE : View.GONE);
        if (statisticsSelected) {
          refreshStepBar();
        }
      }
    });
    refreshStatCells();
  }

  private void refreshStepBar() {
    final int request = ++stepBarRequest;
    // The bar is a door into the hub, so it closes wherever the hub does.
    if (!SmartCubeGate.ENABLED || !AnalysisActivity.canAnalyse(curSolveType)) {
      runOnUiThread(new Runnable() {
        @Override
        public void run() {
          stepBarBlock.setVisibility(View.GONE);
        }
      });
      return;
    }
    final SolveType solveType = curSolveType;
    // The same window the hub reads over, so the bar and the screen it opens say the same thing.
    AnalysisWindow window =
        AnalysisWindow.of(Options.INSTANCE.getAnalysisWindow(AnalysisWindow.HUNDRED.ordinal()));
    int solves = window.solves();
    runOnUiThread(() -> {
      if (request == stepBarRequest && curSolveType == solveType) {
        ((TextView) findViewById(R.id.tvHistoryStepScope)).setText(
            getString(R.string.history_step_scope, getString(window.getLabelId())));
      }
    });
    final CubeMethod method = SolveTypeMethod.of(solveType);
    App.INSTANCE.getService().getMethodStatistics(solveType, method, solves,
      new DataCallback<MethodStatistics>() {
        @Override
        public void onData(final MethodStatistics statistics) {
          runOnUiThread(new Runnable() {
            @Override
            public void run() {
              if (request != stepBarRequest || curSolveType != solveType) {
                return; // the user moved on while this was loading
              }
              if (heroPauseSolveTypeId != solveType.getId()) {
                // another type's stops say nothing about this one's
                heroStepPauses = new HashMap<String, Long>();
              }
              showStepBar(statistics);
            }
          });
          // Read after the bar is up: a solve not read before costs a replay
          StepPauses.read(solveType, method, solves, new DataCallback<Map<String, Long>>() {
            @Override
            public void onData(final Map<String, Long> pauses) {
              runOnUiThread(new Runnable() {
                @Override
                public void run() {
                  if (request != stepBarRequest || curSolveType != solveType) {
                    return;
                  }
                  heroPauseSolveTypeId = solveType.getId();
                  heroStepPauses = pauses;
                  showStepBar(statistics);
                }
              });
            }
          });
        }
      });
  }

  private void updateStatisticsAnalysisLinks() {
    boolean supported = SmartCubeGate.ENABLED && AnalysisActivity.canAnalyse(curSolveType);
    findViewById(R.id.statisticsAnalysis).setVisibility(supported ? View.VISIBLE : View.GONE);
  }

  private void showStepBar(MethodStatistics statistics) {
    List<StepStats> families = statistics.getFamilies();
    stepBarBlock.setVisibility(families.isEmpty() ? View.GONE : View.VISIBLE);
    findViewById(R.id.statisticsNoSplits).setVisibility(families.isEmpty() ? View.VISIBLE : View.GONE);
    if (families.isEmpty()) {
      return;
    }
    List<String> codes = new ArrayList<>();
    for (StepStats step : families) {
      codes.add(step.getCode());
    }
    // The method's own step order, so a Roux first block is the colour a cross is.
    StepPalette palette = StepPalette.of(this, codes);
    int[] colors = new int[families.size()];
    for (int i = 0; i < families.size(); i++) {
      colors[i] = palette.colorFor(families.get(i).getCode());
    }
    heroStepBar.setSteps(SolveStepBars.averages(families, heroStepPauses), colors);
    LinearLayout values = findViewById(R.id.statisticsStepValues);
    values.removeAllViews();
    for (int i = 0; i < families.size(); i++) {
      StepStats step = families.get(i);
      View row = getLayoutInflater().inflate(R.layout.statistics_step_value, values, false);
      ((TextView) row.findViewById(R.id.statStepName)).setText(
          Utils.toSmartCubeStepLocalizedName(this, step.getCode(), i));
      ((TextView) row.findViewById(R.id.statStepTime)).setText(
          FormatterService.INSTANCE.formatSolveTime(step.getMeanMs()));
      row.findViewById(R.id.statStepColor).setBackgroundColor(colors[i]);
      values.addView(row);
    }
  }

  /**
   * The three cells, each showing whichever statistic it was last set to. Which one that is belongs
   * to the user: the windows worth watching are not the same for a solver chasing an Ao5 and one
   * counting blind successes, and no default is right for both.
   */
  private void refreshStatCells() {
    if (curSolveType == null) {
      return;
    }
    final SolveType solveType = curSolveType;
    App.INSTANCE.getService().getSolveAverages(solveType, new DataCallback<SolveAverages>() {
      @Override
      public void onData(final SolveAverages averages) {
        runOnUiThread(new Runnable() {
          @Override
          public void run() {
            if (curSolveType == null || curSolveType.getId() != solveType.getId()) {
              return; // the user moved on while this was loading
            }
            shownAverages = averages;
            showStatCells();
          }
        });
      }
    });
  }

  /** Draws the cells from the averages already loaded, so a re-pick lands without another query. */
  private void showStatCells() {
    if (curSolveType == null) {
      return;
    }
    boolean blind = curSolveType.isBlind();
    for (int cell = 0; cell < STAT_CELL_IDS.length; cell++) {
      HeroStat stat = Options.INSTANCE.getHeroStat(cell, blind);
      ((TextView) findViewById(STAT_KEY_IDS[cell])).setText(stat.label(this));
      String value = stat.value(this, shownAverages);
      ((TextView) findViewById(STAT_VALUE_IDS[cell]))
          .setText(getString(R.string.NA).equals(value) ? "—" : value);
    }
  }

  /**
   * The statistics this solve type has to offer, each with what it currently stands at, so the
   * picker is also the one place they can all be read at once.
   */
  @Override
  public void onSelectorHelp(int id) {
    if (id >= ID_STAT_CELL && id < ID_STAT_CELL + STAT_CELL_IDS.length) {
      DialogUtils.showFragment(this,
          HistoryHelpDialog.newInstance(curSolveType != null && curSolveType.isBlind()));
    }
  }

  private void openStatPicker(int cell) {
    if (curSolveType == null) {
      return;
    }
    boolean blind = curSolveType.isBlind();
    List<HeroStat> options = HeroStat.optionsFor(curSolveType);
    ArrayList<String> names = new ArrayList<>();
    ArrayList<String> values = new ArrayList<>();
    ArrayList<Integer> icons = new ArrayList<>();
    ArrayList<Integer> colors = new ArrayList<>();
    for (HeroStat stat : options) {
      names.add(stat.label(this));
      values.add(stat.value(this, shownAverages));
      icons.add(0);
      colors.add(SolveTypeIcons.colorForSolveType(curSolveType));
    }
    boolean all = cell < 0;
    SelectorListDialog dialog = SelectorListDialog
      .newInstance(ID_STAT_CELL + cell, names, values, icons, colors,
        all ? -1 : options.indexOf(Options.INSTANCE.getHeroStat(cell, blind)), null, 0,
        all ? null : this)
      .setHeader(getString(all ? R.string.history_all_statistics : R.string.stat_to_show),
        Utils.toSolveTypeLocalizedName(this, curSolveType.getName()),
        SolveTypeIcons.forSolveType(curSolveType), SolveTypeIcons.colorForSolveType(curSolveType))
      .setNote(blind ? getString(R.string.blind_averages_note) : null);
    DialogUtils.showFragment(this, all ? dialog.setReadOnly() : dialog.setHelp());
  }

  private void statPicked(int cell, int position) {
    if (curSolveType == null) {
      return;
    }
    List<HeroStat> options = HeroStat.optionsFor(curSolveType);
    if (position < 0 || position >= options.size()) {
      return; // dismissed without choosing
    }
    Options.INSTANCE.setHeroStat(cell, curSolveType.isBlind(), options.get(position));
    showStatCells();
  }

  public void refreshHistory() {
    timerSelectionReady = false;
    requestedPageAt = -1;
    final int generation = ++historyGeneration;
    refreshRecentTimes();
    final SolveType selection = curSolveType;
    final TimesSort sort = timesSort;
    if (selection != null) {
      refreshingHistory = true;
      App.INSTANCE.getService().getPagedHistory(selection, sort, new DataCallback<SolveHistory>() {
        @Override
        public void onData(final SolveHistory data) {
          runOnUiThread(new Runnable() {
            @Override
            public void run() {
              if (isDestroyed() || generation != historyGeneration || selection != curSolveType || sort != timesSort
                  || curCubeType == null || selection.getCubeTypeId() != curCubeType.getId()) {
                return;
              }
              setSolvesCount(data.getSolvesCount());
              liHistory.clear();
              liHistory.addAll(data.getSolveTimes());
              onHistoryChanged();
              lvHistory.setSelection(0);
              refreshingHistory = false;
              timerSelectionReady = true;
              openRequestedTimer();
            }
          });
        }
      });
    } else {
      runOnUiThread(new Runnable() {
        @Override
        public void run() {
          if (generation != historyGeneration || curSolveType != null) {
            return;
          }
          setSolvesCount(0);
          liHistory.clear();
          onHistoryChanged();
          refreshingHistory = false;
          openTimerOnStart = false;
          timerRequested = false;
          showSelectedPane();
        }
      });
    }
  }

  /** Updates the current group's trend without flashing an empty chart on tab changes. */
  private void refreshStatisticsTrend() {
    int request = ++trendRequest;
    SolveType selection = curSolveType;
    long selectionId = selection == null ? -1 : selection.getId();
    if (selectionId != trendSolveTypeId) {
      statisticsTrend.clear();
      trendSolveTypeId = selectionId;
    }
    if (selection == null || selection.getId() <= 0) {
      return;
    }
    App.INSTANCE.getService().getHistory(selection, 0,
        new DataCallback<SolveHistory>() {
          @Override
          public void onData(SolveHistory history) {
            runOnUiThread(() -> {
              if (request != trendRequest || curSolveType != selection) {
                return;
              }
              List<SolveTime> solves = new ArrayList<>(history.getSolveTimes());
              Collections.reverse(solves);
              List<Entry> points = new ArrayList<>();
              for (int i = 0; i < solves.size(); i++) {
                SolveTime solve = solves.get(i);
                if (solve.getTime() > 0) {
                  points.add(new Entry(i + 1, solve.getTime() / 1000f, solve));
                }
              }
              if (points.isEmpty()) {
                statisticsTrend.clear();
              } else {
                LineDataSet series = new LineDataSet(points, getString(R.string.times));
                int accent = MainTabs.color(MainScreenActivity.this, R.attr.timerAccentInk);
                series.setColor(accent);
                series.setCircleColor(accent);
                series.setCircleRadius(2f);
                series.setDrawCircleHole(false);
                series.setDrawValues(false);
                LineData trend = new LineData(series);
                if (!selection.isBlind()) {
                  addTrendAverage(trend, solves, 5, R.string.ao5, R.color.graph_ao5, false);
                }
                addTrendAverage(trend, solves, 12, R.string.ao12, R.color.graph_ao12, selection.isBlind());
                statisticsTrend.getXAxis().setAxisMinimum(1f);
                statisticsTrend.getXAxis().setAxisMaximum(Math.max(2, solves.size()));
                statisticsTrend.setData(trend);
                statisticsTrend.fitScreen();
                statisticsTrend.invalidate();
              }
            });
          }
        });
  }

  private void addTrendAverage(LineData trend, List<SolveTime> solves, int size, int label, int color,
      boolean blind) {
    List<Entry> points = new ArrayList<>();
    for (ChartData point : ChartUtils.rollingAverages(solves, size, blind)) {
      points.add(new Entry(point.getSolveIndex() + 1, point.getData() / 1000f));
    }
    if (!points.isEmpty()) {
      LineDataSet average = new LineDataSet(points, getString(label));
      average.setColor(ContextCompat.getColor(this, color));
      average.setDrawCircles(false);
      average.setDrawValues(false);
      average.setHighlightEnabled(false);
      trend.addDataSet(average);
    }
  }

  private void refreshRecentTimes() {
    if (statisticsSelected) {
      refreshStatisticsTrend();
    }
    if (curSolveType == null) {
      timeColorScale.setTimes(null);
      return;
    }
    final int sampleSize = Options.INSTANCE.getColorSampleSize();
    final SolveType solveType = curSolveType;
    App.INSTANCE.getService().getLastSolveTimes(solveType, sampleSize, new DataCallback<List<Long>>() {
      @Override
      public void onData(final List<Long> times) {
        runOnUiThread(new Runnable() {
          @Override
          public void run() {
            if (curSolveType == null || curSolveType.getId() != solveType.getId()) {
              return; // the user moved on while this was loading
            }
            timeColorScale.setTimes(times);
            if (historyListAdapter != null) {
              historyListAdapter.notifyDataSetChanged();
            }
          }
        });
      }
    });
  }

  /**
   * The list's heading, pinned over it. It carries the one choice the list offers, which order the
   * rows are in: the drawer was no place for it, since what it changes is the screen behind the
   * drawer. The bar is as tall as the heading it replaces and the rows run behind it, so at the top
   * of the list it stands exactly where the first row draws its own heading.
   */
  private void initHistorySortBar() {
    historySortBar = findViewById(R.id.historySortBar);
    tvHistoryGroup = (TextView) findViewById(R.id.tvHistoryGroup);
    tvHistorySort = (TextView) findViewById(R.id.tvHistorySort);
    final View toggle = findViewById(R.id.historySortToggle);
    toggle.setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View v) {
        openSortPicker();
      }
    });
    // The toggle takes the whole height of the bar, measured on each layout: the bar starts out hidden.
    historySortBar.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                 int oldLeft, int oldTop, int oldRight, int oldBottom) {
        Rect hit = new Rect();
        toggle.getHitRect(hit);
        hit.top = 0;
        hit.bottom = bottom - top;
        hit.right = right - left;
        historySortBar.setTouchDelegate(new TouchDelegate(hit, toggle));
      }
    });
    showGroupOf(0);
  }

  /**
   * Names the group the row at the top of the list belongs to, and the order to switch to. Called on
   * every scroll event, so it writes only when the answer has changed.
   */
  private void showGroupOf(int firstVisibleItem) {
    // Never hidden over an empty list: an average sort can empty it, and the bar is the way back.
    String group = firstVisibleItem >= 0 && firstVisibleItem < historyRows.size()
        ? historyRows.get(firstVisibleItem).group : "";
    if (!group.contentEquals(tvHistoryGroup.getText())) {
      tvHistoryGroup.setText(group);
    }
    String order = sortLabel(timesSort);
    if (!order.contentEquals(tvHistorySort.getText())) {
      tvHistorySort.setText(order);
    }
  }

  private void onHistoryChanged() {
    rebuildHistoryRows();
    historyListAdapter.notifyDataSetChanged();
    tvNoSolves.setVisibility(liHistory.isEmpty() ? View.VISIBLE : View.GONE);
    heroStatsRow.setVisibility(liHistory.isEmpty() ? View.GONE : View.VISIBLE);
    showGroupOf(lvHistory.getFirstVisiblePosition());
  }

  private void rebuildHistoryRows() {
    historyRows.clear();
    Calendar calendar = Calendar.getInstance();
    long today = dayStart(calendar, System.currentTimeMillis());
    calendar.add(Calendar.DAY_OF_YEAR, -1);
    long yesterday = calendar.getTimeInMillis();
    int start = 0;
    while (start < liHistory.size()) {
      int end = liHistory.size();
      String group = "";
      if (timesSort == TimesSort.TIMESTAMP) {
        long day = dayStart(calendar, liHistory.get(start).getTimestamp());
        group = dayLabel(day, today, yesterday);
        end = start + 1;
        while (end < liHistory.size()
            && dayStart(calendar, liHistory.get(end).getTimestamp()) == day) {
          end++;
        }
      }
      for (int index = start; index < end; index += historyColumns) {
        historyRows.add(new HistoryRow(index, Math.min(historyColumns, end - index),
            group, index == start));
      }
      start = end;
    }
  }

  private static final class HistoryRow {
    final int start;
    final int count;
    final String group;
    final boolean hasHeading;

    HistoryRow(int start, int count, String group, boolean hasHeading) {
      this.start = start;
      this.count = count;
      this.group = group;
      this.hasHeading = hasHeading;
    }
  }

  private String dayLabel(long day, long today, long yesterday) {
    if (day == today) {
      return getString(R.string.today);
    }
    if (day == yesterday) {
      return getString(R.string.yesterday);
    }
    return FormatterService.INSTANCE.formatDate(day);
  }

  private static long dayStart(Calendar calendar, long timestamp) {
    calendar.setTimeInMillis(timestamp);
    calendar.set(Calendar.HOUR_OF_DAY, 0);
    calendar.set(Calendar.MINUTE, 0);
    calendar.set(Calendar.SECOND, 0);
    calendar.set(Calendar.MILLISECOND, 0);
    return calendar.getTimeInMillis();
  }

  @Override
  public void onResult(Object... params) {
    refreshHistory();
    refreshSolveTypes();
  }

  /** Date, best times, then the best averages: every average for a normal type, only the Mo3 for a blind one. */
  private void openSortPicker() {
    if (curSolveType == null) {
      return;
    }
    boolean blind = curSolveType.isBlind();
    sortOptions.clear();
    sortOptions.addAll(Arrays.asList(TimesSort.TIMESTAMP, TimesSort.TIME, TimesSort.AVG5));
    if (!blind) {
      sortOptions.addAll(Arrays.asList(TimesSort.AVG12, TimesSort.AVG50, TimesSort.AVG100));
    }
    ArrayList<String> names = new ArrayList<>();
    ArrayList<Integer> icons = new ArrayList<>();
    ArrayList<Integer> colors = new ArrayList<>();
    ArrayList<String> tileLabels = new ArrayList<>();
    ArrayList<String> figures = new ArrayList<>();
    for (TimesSort sort : sortOptions) {
      names.add(sort == TimesSort.TIMESTAMP ? getString(R.string.sort_by_date) : sortLabel(sort));
      icons.add(sort == TimesSort.TIMESTAMP ? R.drawable.ic_sort_date
        : sort == TimesSort.TIME ? R.drawable.ic_sort_best : 0);
      colors.add(sort == TimesSort.TIMESTAMP ? R.color.lightblue
        : sort == TimesSort.TIME ? R.color.new_record : R.color.green_soft);
      tileLabels.add(sort.isAverage() ? String.valueOf(shownSize(sort)) : "");
      figures.add(sortRecord(sort));
    }
    DialogUtils.showFragment(this, SelectorListDialog
      .newInstance(ID_SORT, names, null, icons, colors, sortOptions.indexOf(timesSort), null, 0, this)
      .setTileLabels(tileLabels)
      .setFigures(figures)
      .setHeader(getString(R.string.sort_by), Utils.toSolveTypeLocalizedName(this, curSolveType.getName()),
        SolveTypeIcons.forSolveType(curSolveType), SolveTypeIcons.colorForSolveType(curSolveType)));
  }

  /** The label of a sort in the sort bar and the picker: "By date", "Best times", "Best Ao12". */
  private String sortLabel(TimesSort sort) {
    if (sort.isAverage()) {
      return getString(R.string.sort_best_average, getString(averageLabel(shownSize(sort))));
    }
    return getString(sort == TimesSort.TIMESTAMP ? R.string.sort_by_date : R.string.best_times);
  }

  /** The average size to display for a sort: the avg5 column holds the Mo3 on a blind type. */
  private int shownSize(TimesSort sort) {
    boolean blind = curSolveType != null && curSolveType.isBlind();
    return blind && sort == TimesSort.AVG5 ? 3 : sort.getAverageSize();
  }

  /** The best value for a sort, shown in the picker, or "" if there is none yet. */
  private String sortRecord(TimesSort sort) {
    if (shownAverages == null || sort == TimesSort.TIMESTAMP) {
      return "";
    }
    Long record;
    switch (sort) {
      case TIME: record = shownAverages.getBestOfLifetime(); break;
      case AVG5: record = shownSize(sort) == 3 ? shownAverages.getBestOf3() : shownAverages.getBestOf5(); break;
      case AVG12: record = shownAverages.getBestOf12(); break;
      case AVG50: record = shownAverages.getBestOf50(); break;
      default: record = shownAverages.getBestOf100(); break;
    }
    return record == null || record <= 0 ? "" : FormatterService.INSTANCE.formatSolveTime(record);
  }

  /** The average shown on a row in an average sort, null in the other sorts. */
  private Long sortedAverage(SolveTime st) {
    if (!timesSort.isAverage() || !(st instanceof SolveTimeAverages)) {
      return null;
    }
    SolveTimeAverages sta = (SolveTimeAverages) st;
    switch (timesSort) {
      case AVG5: return sta.getAvgOf5();
      case AVG12: return sta.getAvgOf12();
      case AVG50: return sta.getAvgOf50();
      default: return sta.getAvgOf100();
    }
  }

  private void setSortMode(TimesSort timesSort) {
    if (this.timesSort != timesSort) {
      this.timesSort = timesSort;
      refreshHistory();
    }
    showGroupOf(lvHistory.getFirstVisiblePosition());
  }

  @Override
  public void itemSelected(int id, int position) {
    if (position >= 0) {
      if (id == ID_CUBETYPE) {
        if (position < cubeTypes.size() && !cubeTypes.get(position).equals(curCubeType)) {
          setCurCubeType(cubeTypes.get(position));
          refreshSolveTypes();
        }
      } else if (id == ID_SOLVETYPE) {
        if (position < solveTypes.size()) {
          setCurSolveType(solveTypes.get(position));
          refreshHero();
          refreshHistory();
        } else {
          // solve types shortcut
          Intent i = new Intent(this, SolveTypesActivity.class);
          i.putExtra("cubeType", curCubeType);
          startActivity(i);
        }
      } else if (id == ID_SORT) {
        if (position < sortOptions.size()) {
          setSortMode(sortOptions.get(position));
        }
      } else if (id >= ID_STAT_CELL && id < ID_STAT_CELL + STAT_CELL_IDS.length) {
        statPicked(id - ID_STAT_CELL, position);
      } else if (id == ID_IMPORTEXPORT) {
        if (position == 0) {
          pickFileToImport();
        } else if (position == 1) {
          startActivity(new Intent(this, ExportActivity.class));
        }
      }
    }
  }

  /**
   * One way in for both files the app can read, because the user has a file rather than a category.
   * The mime types narrow the picker to the two kinds worth offering, but they do not decide
   * anything: providers are free to get a type wrong, so what the file is, is read off its content.
   */
  private void pickFileToImport() {
    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
      .addCategory(Intent.CATEGORY_OPENABLE)
      .setType("*/*")
      .putExtra(Intent.EXTRA_MIME_TYPES, IMPORTABLE_MIME_TYPES);
    try {
      startActivityForResult(intent, IMPORT_REQUEST_CODE);
    } catch (ActivityNotFoundException e) {
      // no document picker on this device (stripped ROM)
      DialogUtils.showInfoMessage(this, R.string.import_no_file_picker);
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == ANALYSIS_REQUEST_CODE && resultCode == RESULT_OK) {
      refreshHistory();
      refreshHero();
      return;
    }
    if (requestCode != IMPORT_REQUEST_CODE || resultCode != RESULT_OK
        || data == null || data.getData() == null) {
      return;
    }
    Uri uri = data.getData();
    if (BackupRestorer.looksLikeABackup(this, uri)) {
      new BackupRestorer(this).restoreFrom(uri);
    } else {
      importCSV(uri);
    }
  }

  private void importCSV(Uri uri) {
    InputStream inputStream;
    try {
      inputStream = getContentResolver().openInputStream(uri);
    } catch (IOException e) {
      inputStream = null;
    }
    if (inputStream == null) {
      DialogUtils.showOkDialog(this, getString(R.string.import_error),
        getString(R.string.no_import_data_found));
      return;
    }
    new CSVImporter(this, this, new ErrorListener() {
      @Override
      public void onError(final String message) {
        runOnUiThread(new Runnable() {
          @Override
          public void run() {
            DialogUtils.showOkDialog(MainScreenActivity.this, getString(R.string.import_error), message);
          }
        });
      }
    }).importData(inputStream);
  }

  private void setSolvesCount(int solvesCount) {
    this.solvesCount = solvesCount;
    // The empty list already says when there are no solves.
    tvSolvesCount.setText(getResources().getQuantityString(
        R.plurals.export_solves_count, solvesCount, solvesCount));
  }

  private void setCurCubeType(CubeType cubeType) {
    this.curCubeType = cubeType;
    Utils.setCurrentCubeType(this, cubeType);
  }

  private void setCurSolveType(SolveType solveType) {
    this.curSolveType = solveType;
    if (solveType != null && solveType.isBlind() && timesSort.isAverage() && timesSort != TimesSort.AVG5) {
      timesSort = TimesSort.TIMESTAMP; // a blind type is only sorted by its Mo3
    }
    Utils.setCurrentSolveType(this, solveType);
    refreshMenu(); // the hub's rows depend on which type is picked
  }

  /**
   * The drawer rebuilt around the current pick. A new adapter rather than a cleared one: this one
   * is backed by the array it was built from, which cannot be emptied. On the UI thread because the
   * pick can land on the callback's own thread, and the rows and {@link #menuEntries} are read
   * together.
   */
  private void refreshMenu() {
    if (menuListAdapter == null) {
      return;
    }
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        menuListAdapter = new MenuListAdapter(MainScreenActivity.this, R.id.lvMenuItems,
            buildMenu());
        ((ListView) findViewById(R.id.lvMenuItems)).setAdapter(menuListAdapter);
      }
    });
  }

  /** Found by id rather than by position, so a solve deleted meanwhile cannot hand back its seat. */
  @Override
  public SolveTime getNeighbourSolve(SolveTime solveTime, int direction) {
    for (int i = 0; i < liHistory.size(); i++) {
      if (liHistory.get(i).getId() == solveTime.getId()) {
        int neighbour = i + direction;
        return neighbour >= 0 && neighbour < liHistory.size() ? liHistory.get(neighbour) : null;
      }
    }
    return null;
  }

  @Override
  public void onTimeChanged(SolveTime solveTime) {
    runOnUiThread(() -> {
      for (SolveTime st : liHistory) {
        if (st.getId() == solveTime.getId()) {
          updateListTime(st);
          return;
        }
      }
      // A plotted solve can be outside the loaded records page or hidden by its sort.
      refreshHistory();
      refreshHero();
    });
  }

  @Override
  public void onBlindMethodChanged(SolveType changed) {
    List<SolveType> copies = new ArrayList<>(solveTypes);
    copies.add(curSolveType);
    for (SolveTime st : liHistory) {
      copies.add(st.getSolveType());
    }
    for (SolveType copy : copies) {
      if (copy != null && copy.getId() == changed.getId()) {
        copy.setBlindMethod(changed.getBlindMethodOverride());
      }
    }
  }

  @Override
  public void onTimeDeleted(final SolveTime solveTime) {
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        for (Iterator<SolveTime> it = liHistory.iterator(); it.hasNext(); ) {
          SolveTime st = it.next();
          if (st.getId() == solveTime.getId()) {
            it.remove();
            onHistoryChanged();
            setSolvesCount(solvesCount - 1);
            // The deleted solve may have been the record, or in the window the trend is drawn on.
            refreshHero();
            refreshRecentTimes();
            return;
          }
        }
        refreshHistory();
        refreshHero();
      }
    });
  }

  private void updateListTime(final SolveTime solveTime) {
    App.INSTANCE.getService().getSolveTime(solveTime.getId(), new DataCallback<SolveTime>() {
      @Override
      public void onData(final SolveTime data) {
        runOnUiThread(new Runnable() {
          @Override
          public void run() {
            solveTime.setTime(data.getTime());
            solveTime.setPlusTwo(data.isPlusTwo(), false);
            solveTime.setPb(data.isPb());
            solveTime.setComment(data.getComment());
            solveTime.setTimeBeforeDnf(data.getTimeBeforeDnf()); // or reopening the sheet offers to undo a DNF that is gone
            historyListAdapter.notifyDataSetChanged();
            refreshHero();
            refreshRecentTimes();
          }
        });
      }
    });
  }

  /** The Coaching row's tag as the last beta status says, PREMIUM in a build with no coach. */
  private CoachBetaLook.Drawer drawerTag() {
    CoachBetaLook look = CoachBetaLook.of(this);
    return look == null ? CoachBetaLook.Drawer.PREMIUM : look.drawer();
  }

  /** Light-blue "Beta" while the coach is free in beta, amber "Premium" otherwise. */
  private void showCoachTag(TextView pill, CoachBetaLook.Drawer tag) {
    pill.setVisibility(tag == null ? View.GONE : View.VISIBLE);
    if (tag == null) {
      return;
    }
    boolean beta = tag != CoachBetaLook.Drawer.PREMIUM;
    pill.setBackgroundResource(beta ? R.drawable.beta_tag : R.drawable.premium_tag);
    pill.setText(beta ? R.string.coach_beta_tag : R.string.menu_premium_tag);
    pill.setTextColor(ContextCompat.getColor(this, beta ? R.color.on_accent : R.color.graybg));
  }

  private class MenuListAdapter extends ArrayAdapter<String> {
    private LayoutInflater inflater;
    private String[] objects;

    public MenuListAdapter(Context context, int id, String[] objects) {
      super(context, id, objects);
      inflater = (LayoutInflater) getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
      this.objects = objects;
    }

    @Override
    public int getViewTypeCount() {
      return 2;
    }

    @Override
    public int getItemViewType(int position) {
      return menuEntries[position] == MENU_HEADER ? 1 : 0;
    }

    /** A group label leads nowhere, so it takes no touch and no highlight; nor does a dimmed row. */
    @Override
    public boolean isEnabled(int position) {
      return menuEntries[position] != MENU_HEADER && !isUnavailableHubEntry(menuEntries[position]);
    }

    @Override
    public boolean areAllItemsEnabled() {
      return false;
    }

    public View getView(final int position, View convertView, ViewGroup parent) {
      if (menuEntries[position] == MENU_HEADER) {
        return headerView(position, convertView, parent);
      }
      View view = convertView;
      if (view == null) {
        view = inflater.inflate(R.layout.menu_item_with_icon, parent, false);
      }

      if (position >= 0 && position < objects.length) {
        boolean coaching = menuEntries[position] == MENU_COACHING;
        CoachBetaLook.Drawer tag = coaching ? drawerTag() : null;
        showCoachTag((TextView) view.findViewById(R.id.tvMenuPremium), tag);
        ImageView icon = (ImageView) view.findViewById(R.id.imgIcon);
        Integer imageResource = null;
        switch (menuEntries[position]) {
          case MENU_SETTINGS:
            imageResource = R.drawable.menu_settings;
            break;
          case MENU_GRAPHS:
            imageResource = R.drawable.menu_graph;
            break;
          case MENU_ALGORITHMS:
            imageResource = R.drawable.menu_algorithms;
            break;
          case MENU_ANALYSIS:
            imageResource = R.drawable.menu_analysis;
            break;
          case MENU_DRILLS:
            imageResource = R.drawable.ic_menu_drill;
            break;
          case MENU_COACHING:
            imageResource = R.drawable.menu_coach;
            break;
          case MENU_IMPORT_EXPORT:
            imageResource = R.drawable.menu_import_export;
            break;
          case MENU_ABOUT:
            imageResource = R.drawable.menu_about;
            break;
        }
        if (imageResource != null) {
          icon.setImageResource(imageResource);
        }

        TextView tvName = (TextView) view.findViewById(R.id.tvText);
        tvName.setTextColor(timeInk);
        tvName.setText(objects[position]);

        // Dimmed rather than left out, so the section does not change shape with the solve type.
        boolean unavailable = isUnavailableHubEntry(menuEntries[position]);
        float alpha = unavailable ? UNAVAILABLE_ROW_ALPHA : 1f;
        tvName.setAlpha(alpha);
        view.findViewById(R.id.menuGlyphTile).setAlpha(alpha);
        view.findViewById(R.id.tvMenuPremium).setAlpha(alpha);
        TextView tvSubtext = (TextView) view.findViewById(R.id.tvSubtext);
        tvSubtext.setTextColor(MainTabs.color(MainScreenActivity.this, R.attr.timerMutedInk));
        // A dimmed row says why; otherwise the beta says it is free, to a newcomer only.
        boolean free = tag == CoachBetaLook.Drawer.BETA_FREE;
        tvSubtext.setVisibility(unavailable || free ? View.VISIBLE : View.GONE);
        tvSubtext.setText(unavailable ? coaching ? R.string.menu_coach_unavailable
            : R.string.menu_hub_unavailable : R.string.coach_beta_drawer_free);
      }
      return view;
    }

    /** The label naming the group of rows under it. */
    private View headerView(int position, View convertView, ViewGroup parent) {
      View view = convertView;
      if (view == null) {
        view = inflater.inflate(R.layout.menu_section_header, parent, false);
      }
      TextView label = view.findViewById(R.id.tvMenuSection);
      label.setTextColor(MainTabs.color(MainScreenActivity.this, R.attr.timerMutedInk));
      label.setText(position < objects.length ? objects[position] : "");
      return view;
    }
  }

  /** "Ao5 · Ao12 PB" for the averages that are new bests at a solve, or "" if there are none. */
  private String averageRecordsLabel(List<Integer> sizes) {
    StringBuilder names = new StringBuilder();
    for (int size : sizes) {
      if (names.length() > 0) {
        names.append(" · ");
      }
      names.append(getString(averageLabel(size)));
    }
    return names.length() == 0 ? "" : getString(R.string.record_label_average, names);
  }

  private static int averageLabel(int size) {
    switch (size) {
      case 3: return R.string.mo3_label;
      case 12: return R.string.ao12_label;
      case 50: return R.string.ao50_label;
      case 100: return R.string.ao100_label;
      default: return R.string.ao5_label;
    }
  }

  private class HistoryListAdapter extends BaseAdapter {
    private final LayoutInflater inflater = getLayoutInflater();

    @Override
    public int getCount() {
      return historyRows.size();
    }

    @Override
    public HistoryRow getItem(int position) {
      return historyRows.get(position);
    }

    @Override
    public long getItemId(int position) {
      return liHistory.get(getItem(position).start).getId();
    }

    @Override
    public boolean areAllItemsEnabled() {
      return false; // individual cells are the click targets
    }

    @Override
    public boolean isEnabled(int position) {
      return false;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
      View row = convertView == null
          ? inflater.inflate(R.layout.history_grid_row, parent, false) : convertView;
      HistoryRow group = getItem(position);
      row.findViewById(R.id.dayHeader).setVisibility(group.hasHeading ? View.VISIBLE : View.GONE);
      ((TextView) row.findViewById(R.id.tvDayLabel)).setText(group.group);
      row.findViewById(R.id.rowDivider).setVisibility(group.hasHeading ? View.GONE : View.VISIBLE);

      ViewGroup cells = row.findViewById(R.id.historyGridCells);
      if (cells.getChildCount() != historyColumns) {
        cells.removeAllViews();
        for (int i = 0; i < historyColumns; i++) {
          inflater.inflate(R.layout.history_list_item, cells, true);
        }
      }
      for (int i = 0; i < historyColumns; i++) {
        View cell = cells.getChildAt(i);
        cell.setVisibility(i < group.count ? View.VISIBLE : View.INVISIBLE);
        if (i < group.count) {
          bindCell(cell, liHistory.get(group.start + i));
        }
      }
      return row;
    }

    private void bindCell(View cell, SolveTime solve) {
      TextView time = cell.findViewById(R.id.tvTime);
      Long average = sortedAverage(solve);
      boolean singleRecord = average == null && solve.isPb();
      boolean averageRecord = average != null && solve.getAverageRecords().contains(shownSize(timesSort));
      time.setText(average == null ? FormatterService.INSTANCE.formatRowSolveTime(solve)
          : FormatterService.INSTANCE.formatSolveTime(average));
      time.setTextColor(average == null ? (singleRecord ? recordColor : timeColorScale.colorFor(solve))
          : (averageRecord ? recordColor : timeInk));

      boolean commented = solve.getComment() != null && !solve.getComment().trim().isEmpty();
      cell.findViewById(R.id.imgComment).setVisibility(commented ? View.VISIBLE : View.GONE);
      SolveStepBarView bar = cell.findViewById(R.id.rowStepBar);
      bar.setVisibility((solve.hasSteps() || solve.hasSmartcubeBreakdown())
          && SolveStepBars.paintRow(bar, solve, stepColors) ? View.VISIBLE : View.GONE);

      String records = averageRecordsLabel(solve.getAverageRecords());
      String description = time.getText() + ", "
          + FormatterService.INSTANCE.formatDateTimeToMinute(solve.getTimestamp());
      if (singleRecord) {
        description += ", " + getString(R.string.record_label_lifetime);
      }
      if (!records.isEmpty()) {
        description += ", " + records;
      }
      if (commented) {
        description += ", " + getString(R.string.comment);
      }
      cell.setContentDescription(description);
      cell.setOnClickListener(view -> {
        if (timerSelectionReady && !refreshingHistory) {
          DialogUtils.showFragment(MainScreenActivity.this, HistoryDetailDialog.newInstance(
              solve, curCubeType, MainScreenActivity.this, MainScreenActivity.this));
        }
      });
    }
  }
}
