package com.cube.nanotimer.gui;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuItemCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.view.ViewStub;
import android.view.animation.OvershootInterpolator;
import android.animation.ValueAnimator;
import android.widget.ImageView;
import android.widget.TextView;
import com.cube.nanotimer.App;
import com.cube.nanotimer.Options;
import com.cube.nanotimer.Options.BigCubesNotation;
import com.cube.nanotimer.Options.InspectionMode;
import com.cube.nanotimer.R;
import com.cube.nanotimer.SoundManager;
import com.cube.nanotimer.cube.SmartCubeGate;
import com.cube.nanotimer.cube.CaseBotches;
import com.cube.nanotimer.cube.LiveCubeView;
import com.cube.nanotimer.cube.ScrambleFollower;
import com.cube.nanotimer.cube.SmartCubeChip;
import com.cube.nanotimer.cube.SmartCubeManager;
import com.cube.nanotimer.cube.SolveBreakdown;
import com.cube.nanotimer.cube.SmartCubeSolveController;
import com.cube.nanotimer.cube.SolveSolution;
import com.cube.nanotimer.cube.SolveStepConverter;
import com.cube.nanotimer.cube.SolveTypeMethod;
import com.cube.nanotimer.gui.widget.HistoryDetailDialog;
import com.cube.nanotimer.gui.widget.InAppReviewManager;
import com.cube.nanotimer.gui.widget.ResultListener;
import com.cube.nanotimer.gui.widget.SessionDetailDialog;
import com.cube.nanotimer.gui.widget.SmartCubeConnectDialog;
import com.cube.nanotimer.gui.widget.SolveStepBar;
import com.cube.nanotimer.gui.widget.SpotlightOverlay;
import com.cube.nanotimer.gui.widget.StepSplitsView;
import com.cube.nanotimer.gui.widget.TimeChangedHandler;
import com.cube.nanotimer.gui.widget.dialog.AddNewTimeDialog;
import com.cube.nanotimer.gui.widget.dialog.BlindSetupPrompt;
import com.cube.nanotimer.gui.widget.dialog.PreferredMethodPrompt;
import com.cube.nanotimer.gui.widget.dialog.CrossSolverDialog;
import com.cube.nanotimer.gui.widget.dialog.ScrambleViewDialog;
import com.cube.nanotimer.scrambler.ScramblerService;
import com.cube.nanotimer.scrambler.randomstate.RandomStateGenEvent;
import com.cube.nanotimer.scrambler.randomstate.RandomStateGenEvent.State;
import com.cube.nanotimer.scrambler.randomstate.RandomStateGenListener;
import com.cube.nanotimer.services.db.DataCallback;
import com.cube.nanotimer.session.CubeSession;
import com.cube.nanotimer.smartcube.cube.StopPenalty;
import com.cube.nanotimer.smartcube.drill.LayerRotation;
import com.cube.nanotimer.smartcube.model.CubeConnectionListener;
import com.cube.nanotimer.smartcube.model.DiscoveredCube;
import com.cube.nanotimer.util.FormatterService;
import com.cube.nanotimer.util.RankVerdict;
import com.cube.nanotimer.util.ScrambleFormatterService;
import com.cube.nanotimer.util.ScrambleViewNotation;
import com.cube.nanotimer.util.YesNoListener;
import com.cube.nanotimer.util.coach.CoachPlanWorker;
import com.cube.nanotimer.util.helper.DialogUtils;
import com.cube.nanotimer.util.helper.GUIUtils;
import com.cube.nanotimer.util.helper.ScreenUtils;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.util.view.DigitalTextView;
import com.cube.nanotimer.util.view.EnterAnimation;
import com.cube.nanotimer.util.view.FocusDot;
import com.cube.nanotimer.util.view.FocusTransition;
import com.cube.nanotimer.util.view.InspectionRingView;
import com.cube.nanotimer.util.view.ParticleView;
import com.cube.nanotimer.util.view.PuzzleIcons;
import com.cube.nanotimer.util.view.FollowedScramble;
import com.cube.nanotimer.util.view.ScrambleStatePreview;
import com.cube.nanotimer.util.view.SolveStepBars;
import com.cube.nanotimer.util.view.SolveTypeIcons;
import com.cube.nanotimer.smartcube.step.StepDetector;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector;
import com.cube.nanotimer.smartcube.step.RouxStepDetector;
import com.cube.nanotimer.smartcube.step.LblStepDetector;
import com.cube.nanotimer.smartcube.step.BlindStepDetector;
import com.cube.nanotimer.vo.CubeMethod;
import com.cube.nanotimer.vo.CubeType;
import com.cube.nanotimer.vo.ScrambleType;
import com.cube.nanotimer.vo.SessionTimes;
import com.cube.nanotimer.vo.SolveAverages;
import com.cube.nanotimer.vo.SolveStep;
import com.cube.nanotimer.vo.SolveTime;
import com.cube.nanotimer.vo.SolveType;
import com.cube.nanotimer.vo.TimerQuickAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

public class TimerActivity extends NanoTimerActivity implements ResultListener, TimeChangedHandler {

  private enum TimerState {STOPPED, RUNNING, INSPECTING}

  private TextView tvTimer;
  private TextView tvScramble;
  private View scrambleLoading; // the spinner that stands in for a scramble not generated yet
  private TextView tvBanner;
  private View identityRow;
  private View identityStrip;
  private ViewGroup layout;
  private View timerBox;
  private View scrambleBox;
  private View sessionLayout;
  private FocusDot focusDot;
  private View focusPool; // the light the number stands in while the room is dark
  private TextView tvVerdictChip;

  private CubeType cubeType;
  private SolveType solveType;
  private String[] currentScramble;
  private String currentHolding = ""; // the rotation that stands the scramble's last layer on top
  private SolveTime lastSolveTime;
  private List<SolveStep> lastSolveSteps = Collections.emptyList(); // the cube's breakdown of lastSolveTime, if it saw it
  private String lastSolveMoves = ""; // its moves, which outlive the breakdown when no method matched
  private String lastSolveGyroTrack; // the small rotations it was turned with, null without a gyro
  private String lastSolveCube; // the cube that recorded it, for reconstruction reports
  private CubeMethod lastSolveMethod; // the method its milestones fitted, null when they fitted none
  private Integer lastSolveStoppedStep; // the step it stopped in, null when the cube saw it finish
  // What the step bar and the line under it are showing, kept so a rotation can draw them again:
  // the views are rebuilt from scratch, and the solve they described is not re-read from anywhere.
  private List<SolveStep> shownSteps = Collections.emptyList();
  private String[] shownStepNames;
  private int shownDoneCount; // of the shown steps, how many are solved rather than still to come
  private List<long[]> shownPauses = Collections.emptyList(); // the stops paled in the first step
  private CharSequence shownStats;
  private boolean discardWhenSaved; // discard confirmed while the solve was still being saved
  private boolean recordPending; // the stopped solve is still waiting on the cube before it is saved
  private int pendingWrites;
  private String autoPenaltyReason; // why the cube marked the last solve, null when it did not
  private ValueAnimator solveFlourish; // the finish flash, kept so a late verdict can call it off
  private boolean skipRecordPanel; // suppress the record panel on the next refresh (a discard-bound stop, or a delete)
  private boolean fastSolvePending; // the solve being saved beat half the PB, so it is asked about before it is celebrated
  private boolean lastSolveHintDue; // the solve being saved is the first the cube timed: point at Last solve once it lands
  private SpotlightOverlay lastSolveHint;
  private OnBackPressedCallback lastSolveHintBack;
  private CubeSession cubeSession;
  private SolveAverages solveAverages;
  private SolveAverages prevSolveAverages;
  private int currentOrientation;
  private List<Long> stepsTimes = new ArrayList<Long>();
  private long stepStartTs;
  private boolean hasNewSession;
  private SolveAverageCallback solveAverageCallback = new SolveAverageCallback();

  private int historySolvesCount;
  private ColorStateList defaultTimerTextColor;
  private static final int MIN_TIMES_FOR_RECORD_NOTIFICATION = 12;
  private static final double FAST_SOLVE_RATIO = 0.5; // a time under this share of the PB is asked about
  private static final int MIN_WINDOW_SUCCESSES_FOR_VERDICT = 5;

  private final long REFRESH_INTERVAL = 30;
  private Timer timer;
  private Timer holdToStartTimer;
  private Handler timerHandler = new Handler();
  private final Object holdToStartTimerSync = new Object();
  private final Object timerSync = new Object();
  private long timerStartTs;
  private volatile long holdToStartTs;
  private final long HOLD_TO_START_MIN_DURATION = 500;
  private volatile TimerState timerState = TimerState.STOPPED;
  private boolean showMenu = true;
  private SmartCubeChip smartCubeChip;
  private LiveCubeView liveCube;
  private ScrambleStatePreview statePreview; // the target state below the timer in portrait
  // The gap changes hands as a cube comes and goes. Added in onResume, which replays the current
  // connection at once, so the gap is settled before anything is drawn in it.
  private final CubeConnectionListener statePreviewOwner = c -> refreshStatePreviewOwner();
  private boolean timerFocused; // the screen has stood down for a solve, so the preview has too
  private SmartCubeSolveController solveController;
  private SolveStepBar solveStepBar;
  private boolean finishedCfopBreakdown;
  private View stepBreakdown; // the bar and its stats as one block, so a solve can move both
  private StepSplitsView stepSplits;
  private CubeMethod splitColumnsMethod;
  private TextView tvSolveStats; // "N moves · X.X TPS" shown under the bar after a smart-cube solve
  private ParticleView particleView; // full-screen confetti overlay, fired on a personal best
  private InspectionRingView inspectionRing; // full-screen overlay, drawn only while inspecting
  private FocusTransition focusTransition; // the ring leaving and the digits arriving, as one move
  private FollowedScramble followedScramble; // the scramble's text, as a cube follows it
  private boolean oversteppedInspection = false;
  private boolean reviewRequested = false; // at most one review request per timer session

  private long lastTimerStartTs;
  private long lastTimerStopTs;
  private boolean ignoreActionUp;
  private final long START_STOP_DELAY = 150; // to avoid stopping timer too quickly after a start
  private final long STOP_START_DELAY = 500; // to avoid starting timer too quickly after a stop

  private int inspectionTime;
  private int lastInspectionSecond = -1; // the ring is redrawn far oftener than the count changes
  private InspectionMode inspectionMode;
  private boolean soundsEnabled;
  private boolean keepScreenOnWhenTimerOff;

  private boolean lightTimer;
  private int groundColor;
  private int pushedGroundColor;
  private int groundAbove = 0; // what the bar and the status bar were last given, 0 when unpainted
  private boolean surfacePressed; // and whether there is one on it

  private RandomStateGenListener randomStateGenListener = new RandomStateGenListener() {
    @Override
    public void onStateUpdate(RandomStateGenEvent event) {
      // Only this puzzle's own scrambles can end the wait, so the rest are not worth a look. The
      // idle event that closes a run is the backstop, for a batch that finished without one.
      boolean mayBeReady = event.getState() == State.IDLE
          || (event.getState() == State.GENERATED && isOurGeneration(event));
      if (mayBeReady && getAndDisplayNewScramble()) {
        ScramblerService.INSTANCE.removeRandomStateGenListener(this);
      }
    }
  };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    lightTimer = MainTabs.isLight(this);
    setTheme(lightTimer ? R.style.NanoTimerTimerLightTheme : R.style.NanoTimerTimerTheme);
    super.onCreate(savedInstanceState);
    WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    bars.setAppearanceLightStatusBars(lightTimer);
    bars.setAppearanceLightNavigationBars(lightTimer);
    setContentView(R.layout.timer_screen);
    setVolumeControlStream(AudioManager.STREAM_MUSIC);
    currentOrientation = getResources().getConfiguration().orientation;

    cubeType = (CubeType) getIntent().getSerializableExtra("cubeType");
    solveType = (SolveType) getIntent().getSerializableExtra("solveType");
    historySolvesCount = getIntent().getIntExtra("solvesCount", 0);
    if (cubeType == null || solveType == null) {
      finish();
      return;
    }
    cubeSession = new CubeSession();
    App.INSTANCE.getService().getSolveAverages(solveType, solveAverageCallback);

    smartCubeChip = new SmartCubeChip(this::openSmartCubeConnect,
        timerColor(R.attr.timerAccentInk), timerColor(R.attr.timerInk));
    solveController = new SmartCubeSolveController(new SolveControllerListener());
    liveCube = new LiveCubeView(layoutTouchListener, false);
    statePreview = new ScrambleStatePreview(this, layoutTouchListener);
    initActionBar();

    readTimerOptions();

    addOverlays();
    initViews();

    defaultTimerTextColor = tvTimer.getTextColors();
    resetTimer();
    setDefaultBannerText();

    refreshSession();

    generateScramble();

    getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
      @Override
      public void handleOnBackPressed() {
        if (timerState == TimerState.RUNNING) {
          stopTimer(false);
          resetTimer();
        } else if (timerState == TimerState.INSPECTING) { // for automatic inspection mode
          stopInspectionTimer();
          resetTimer();
        } else {
          if (timer != null) {
            timer.cancel();
            timer.purge();
          }
          moveTaskToBack(true);
        }
      }
    });
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    if (cubeType != intent.getSerializableExtra("cubeType")
        || !solveType.equals(intent.getSerializableExtra("solveType"))
        || lightTimer != MainTabs.isLight(this)) {
      recreate();
      return;
    }
    historySolvesCount = intent.getIntExtra("solvesCount", 0);
    App.INSTANCE.getService().getSolveAverages(solveType, solveAverageCallback);
    refreshSession();
    refreshLastSolveFromHistory();
  }

  private void readTimerOptions() {
    inspectionTime = Options.INSTANCE.getInspectionTime();
    inspectionMode = Options.INSTANCE.getInspectionMode();
    soundsEnabled = Options.INSTANCE.isInspectionSoundsEnabled();
    keepScreenOnWhenTimerOff = Options.INSTANCE.isKeepTimerScreenOnWhenTimerOff();
  }

  private void refreshSession() {
    if (solveType.hasSteps()) {
      return;
    }
    App.INSTANCE.getService().getSessionTimes(solveType, new DataCallback<SessionTimes>() {
      @Override
      public void onData(SessionTimes data) {
        runOnUiThread(() -> cubeSession = new CubeSession(data.getTimes(), data.getDnfTimes()));
      }
    });
    App.INSTANCE.getService().getSessionStart(solveType, new DataCallback<Long>() {
      @Override
      public void onData(Long data) {
        runOnUiThread(() -> {
          hasNewSession = data != null && data > 0;
          supportInvalidateOptionsMenu();
        });
      }
    });
  }

  private void refreshLastSolveFromHistory() {
    final SolveTime shown = lastSolveTime;
    if (shown == null) {
      return;
    }
    App.INSTANCE.getService().getSolveTime(shown.getId(), new DataCallback<SolveTime>() {
      @Override
      public void onData(SolveTime saved) {
        runOnUiThread(() -> {
          if (lastSolveTime != shown || timerState != TimerState.STOPPED || recordPending) {
            return;
          }
          if (saved == null) {
            setLastSolveTime(null);
            resetTimer();
            hideStepBreakdown();
            clearVerdict();
          } else if (saved.getTime() != shown.getTime() || saved.isPlusTwo() != shown.isPlusTwo()
              || saved.isDNF() != shown.isDNF()) {
            // The lookup returns the editable fields, not the recorded moves or splits.
            shown.setTime(saved.getTime());
            shown.setPlusTwo(saved.isPlusTwo(), false);
            shown.setTimeBeforeDnf(saved.getTimeBeforeDnf());
            tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(shown));
            setTimerTextColor(shown.getTime());
            clearVerdict();
          }
          if (saved != null) {
            shown.setComment(saved.getComment());
            supportInvalidateOptionsMenu();
          }
        });
      }
    });
  }

  @Override
  protected void onResume() {
    super.onResume();
    readTimerOptions();
    if (timerState == TimerState.STOPPED) {
      setKeepScreenOn(keepScreenOnWhenTimerOff);
    }
    smartCubeChip.start();
    solveController.start();
    liveCube.start();
    statePreview.start();
    SmartCubeManager.INSTANCE.addConnectionListener(statePreviewOwner);
    askCubeQuestions();
    renderStatePreview(); // and so may what the picture under the scramble is drawn as
  }

  @Override
  protected void onPause() {
    super.onPause();
    smartCubeChip.stop();
    solveController.stop();
    liveCube.stop();
    statePreview.stop();
    SmartCubeManager.INSTANCE.removeConnectionListener(statePreviewOwner);
  }

  @Override
  protected void onDestroy() {
    ScramblerService.INSTANCE.removeRandomStateGenListener(randomStateGenListener);
    // A Timer thread outlives the screen: left running it ticks into a dead activity forever.
    cancelTimer();
    synchronized (holdToStartTimerSync) {
      stopHoldToStartTimer();
    }
    if (liveCube != null) { // onCreate finishes early without a solve type, and never builds one
      liveCube.destroy();
    }
    if (statePreview != null) {
      statePreview.destroy();
    }
    if (focusDot != null) {
      focusDot.hide();
    }
    if (focusTransition != null) { // nothing left to fade on a screen that is going
      focusTransition.ringGone();
    }
    super.onDestroy();
  }

  private class SolveControllerListener implements SmartCubeSolveController.Listener {
    @Override
    public void onCubeAutoStart() {
      if (timerState == TimerState.INSPECTING) {
        stopInspectionTimer();
        startTimer();
      } else if (timerState == TimerState.STOPPED) {
        startTimer();
      }
    }

    @Override
    public void onCubeAutoStop() {
      if (timerState != TimerState.RUNNING) {
        return;
      }
      if (!solveType.hasSteps()) {
        stopTimer(true);
      } else if (stepsTimes.size() == solveType.getSteps().length - 1) {
        // Only the last step can end on solved: stopping from an earlier one would have to invent
        // times for the steps that were never tapped. Behind on taps, the user simply taps as before.
        nextSolveStep();
        stopTimer(true);
      }
    }

    @Override
    public void onScrambleFollowChanged() {
      renderScramble();
      reserveStepBreakdownSpace();
      refreshLiveCubeVeil(); // fires on the first followed move, which is when it must go up
    }
  }

  private void renderScramble() {
    if (currentScramble == null) {
      followedScramble.showText("");
      showScrambleLoading(true);
      return;
    }
    showScrambleLoading(false);
    switch (solveController.getFollowMode()) {
      case NEEDS_SOLVE:
        followedScramble.showText(R.string.smart_cube_solve_first);
        break;
      case SOLVING:
        followedScramble.showText(R.string.smart_cube_solving);
        break;
      case FOLLOWING:
        if (solveController.isReadyToSolve()) {
          // A blind attempt is opened by the tap alone, so the prompt has to ask for one.
          followedScramble.showText(solveType.isBlind()
              ? R.string.smart_cube_ready_to_memo : R.string.smart_cube_ready_to_solve);
        } else {
          followedScramble.show(currentScramble, solveController, cubeType, currentOrientation);
        }
        break;
      default:
        followedScramble.showText(ScrambleFormatterService.INSTANCE.formatScramble(
            currentScramble, cubeType, currentOrientation));
        break;
    }
  }

  /**
   * The bar names what is being timed. The strip rides in it rather than under it, which gives the
   * screen back the row it used to stand in; its empty space still starts and stops the timer, so
   * the bar is not a dead zone the way a plain toolbar is.
   */
  private void initActionBar() {
    groundAbove = 0; // a fresh bar and root wear the theme's colour until they are told otherwise
    ActionBar actionBar = getSupportActionBar();
    actionBar.setDisplayHomeAsUpEnabled(!showMenu);
    actionBar.setTitle("");
    actionBar.setDisplayShowCustomEnabled(true);
    View strip = getLayoutInflater().inflate(R.layout.timer_identity_strip, null);
    actionBar.setCustomView(strip,
        new ActionBar.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

    Toolbar decorToolbar = findToolbar(getWindow().getDecorView());
    if (decorToolbar != null) {
      if (lightTimer) {
        decorToolbar.setPopupTheme(R.style.NanoTimerTimerLightPopup);
      }
      decorToolbar.setOnTouchListener(layoutTouchListener);
      // The platform holds a title 16dp clear of the navigation button. The strip is a good deal
      // wider than a title, and on a long puzzle name that gap is what ellipsizes it.
      decorToolbar.setContentInsetStartWithNavigation(0);
    }
  }

  private Toolbar findToolbar(View view) {
    if (view instanceof Toolbar) {
      return (Toolbar) view;
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        Toolbar found = findToolbar(group.getChildAt(i));
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  /**
   * The two things drawn over the whole screen rather than in it. Both are non-clickable, so the
   * timer stays one tap target, and both idle drawing nothing. {@code setContentView} empties the
   * content parent, so a rotation has to put them back.
   */
  private void addOverlays() {
    // First, so the ring and the confetti are over it rather than under it. It is a wash and not a
    // surface: no edge anywhere in it, and nothing to catch a press, so the ground under it keeps
    // repainting through it as the finger goes down and comes up.
    focusPool = new View(this);
    focusPool.setBackgroundResource(R.drawable.timer_focus_pool);
    focusPool.setAlpha(0f);
    addContentView(focusPool, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    particleView = new ParticleView(this); // the personal-best confetti
    addContentView(particleView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    inspectionRing = new InspectionRingView(this, timerColor(R.attr.timerAccentInk),
        timerColor(R.attr.timerWarningInk), timerColor(R.attr.timerDangerInk),
        timerColor(R.attr.timerDivider));
    addContentView(inspectionRing, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    focusTransition = new FocusTransition(inspectionRing); // a rotation brings a new ring with it
  }

  private void initViews() {
    tvTimer = (TextView) findViewById(R.id.tvTimer);
    tvScramble = (TextView) findViewById(R.id.tvScramble);
    scrambleLoading = findViewById(R.id.scrambleLoading);
    tvBanner = (TextView) findViewById(R.id.tvBanner);
    identityRow = findViewById(R.id.identityRow);
    identityStrip = findViewById(R.id.identityStrip);
    timerBox = findViewById(R.id.timerBox);
    scrambleBox = findViewById(R.id.scrambleBox);
    sessionLayout = findViewById(R.id.sessionLayout);
    if (focusDot != null) { // a rotation leaves the old one animating a view that is gone
      focusDot.hide();
    }
    focusDot = new FocusDot(findViewById(R.id.focusDot));
    int accent = lightTimer ? timerColor(R.attr.timerAccentInk) : getResources().getColor(identityColor());
    focusDot.setColor(accent);
    tvVerdictChip = (TextView) findViewById(R.id.tvVerdictChip);
    solveStepBar = (SolveStepBar) findViewById(R.id.solveStepBar);
    solveStepBar.setOnClickListener(view -> {
      if (finishedCfopBreakdown && lastSolveTime != null && canSwitchTimerPage()) {
        openLastSolve();
      }
    });
    int[] stepColors = SolveStepBars.stepColors(this,
        lightTimer ? R.array.timer_light_step_colors : R.array.solve_step_colors);
    solveStepBar.setPalette(stepColors, timerColor(R.attr.timerInk));
    stepBreakdown = findViewById(R.id.stepBreakdown);
    stepSplits = (StepSplitsView) findViewById(R.id.stepSplits);
    tvSolveStats = (TextView) findViewById(R.id.tvSolveStats);
    followedScramble = new FollowedScramble(tvScramble, this::renderScramble,
        new FollowedScramble.Palette(timerColor(R.attr.timerInk), timerColor(R.attr.timerMutedInk),
            timerColor(R.attr.timerNextMoveInk), timerColor(R.attr.timerDangerInk)));

    if (currentOrientation == Configuration.ORIENTATION_PORTRAIT && cubeType == CubeType.SEVEN_BY_SEVEN
        && tvTimer instanceof DigitalTextView) {
      ((DigitalTextView) tvTimer).reduceBaseTextSize(5);
    }

    Float scrambleTextSize = getCubeTypeScrambleTextSize();
    if (scrambleTextSize != null) {
      tvScramble.setTextSize(TypedValue.COMPLEX_UNIT_PX, scrambleTextSize);
    }

    splitColumnsMethod = null;
    if (solveType.hasSteps()) {
      solveStepBar.prepareLegend(solveType.getSteps().length);
    }
    renderCompactAverages();
    fillIdentityStrip();
    findViewById(R.id.cubeTypeRow).setOnClickListener(view -> openCubePicker());
    findViewById(R.id.solveTypeRow).setOnClickListener(view -> openSolveTypePicker());

    layout = (ViewGroup) findViewById(R.id.mainLayout);
    layout.setOnTouchListener(layoutTouchListener);
    MainTabs.bind(this, R.id.tabTimer, null, () -> openHistory(false), () -> openHistory(true));
    updateHistoryTab();

    // The cube takes the same listener the action bar does, so it is not a dead zone either.
    liveCube.bind((ViewStub) findViewById(R.id.stubLiveCube));
    statePreview.bind((ViewStub) findViewById(R.id.stubStatePreview),
        findViewById(R.id.statePreviewCell), findViewById(R.id.timerTopSpace),
        findViewById(R.id.statePreviewFoot));
    refreshStatePreviewOwner(); // a rotation is a new gap, and it may already be the cube's
    renderStatePreview(); // a rotation arrives with a scramble already in hand
    if (timerState == TimerState.STOPPED) {
      setKeepScreenOn(keepScreenOnWhenTimerOff);
    } else {
      setKeepScreenOn(true);
    }
    // A rotation mid solve rebuilds the screen in its resting state, so put the focus back.
    applyFocus(timerState != TimerState.STOPPED, standsInForDigits());
  }

  /**
   * A solve is the one thing this screen exists for, so while one runs it is all that is on screen:
   * the digits, the cross that abandons them, and nothing else. Hidden rather than removed — the
   * block below carries the layout's weight, and taking it out would slide the time down mid solve.
   *
   * @param standIn draw the breathing dot instead of the digits, for a solve timed without them
   */
  private void applyFocus(boolean on, boolean standIn) {
    boolean inspecting = (timerState == TimerState.INSPECTING);
    if (on) {
      focusTransition.panelsOut(identityStrip, scrambleBox, sessionLayout);
    } else {
      focusTransition.panelsIn(identityStrip, scrambleBox, sessionLayout);
    }
    focusTransition.lightsDown(focusPool, on);
    if (tvTimer instanceof DigitalTextView) {
      ((DigitalTextView) tvTimer).setQuietFraction(on); // the hundredths are a blur while it runs
    }
    // The ring carries the count while inspecting, and the dot stands in for a solve timed blind.
    timerFocused = on;
    findViewById(R.id.mainTabBar).setVisibility(on ? View.INVISIBLE : View.VISIBLE);
    refreshStatePreviewSuppression(); // a panel like the rest, and it stands down with them
    refreshStatePreviewOwner(); // and so does the cube, which draws in the same gap
    tvTimer.setVisibility(on && (standIn || inspecting) ? View.INVISIBLE : View.VISIBLE);
    groundColor = timerColor(on ? R.attr.timerFocusPaper : R.attr.timerPaper);
    pushedGroundColor = timerColor(on ? R.attr.timerFocusPress : R.attr.timerPress);
    applyGround();
    if (on && standIn) {
      focusDot.show();
    } else {
      focusDot.hide();
    }
    if (inspecting) {
      inspectionRing.start(inspectionTime); // told what it counts before it is opened out
      focusTransition.ringIn();
    } else {
      focusTransition.ringOut();
    }
    // The digits arrive as the ring leaves; a solve ending wants them as they are, at once.
    if (on && tvTimer.getVisibility() == View.VISIBLE) {
      focusTransition.digitsIn(tvTimer);
    } else {
      focusTransition.digitsRest(tvTimer);
    }
    centreOnSurface(on);
  }

  private void openHistory(boolean statistics) {
    if (canSwitchTimerPage()) {
      MainTabs.show(this, new Intent(this, MainScreenActivity.class)
          .putExtra(MainTabs.EXTRA_STATISTICS, statistics));
    }
  }

  private boolean canSwitchTimerPage() {
    return timerState == TimerState.STOPPED && !surfacePressed && !recordPending && pendingWrites == 0;
  }

  private void openCubePicker() {
    if (!canSwitchTimerPage()) {
      return;
    }
    App.INSTANCE.getService().getCubeTypes(false, new DataCallback<List<CubeType>>() {
      @Override
      public void onData(List<CubeType> puzzles) {
        App.INSTANCE.getService().getSolvesCountPerCubeType(new DataCallback<Map<Integer, Integer>>() {
          @Override
          public void onData(Map<Integer, Integer> counts) {
            runOnUiThread(() -> {
              if (canShowTypePicker() && getSupportFragmentManager().findFragmentByTag("dialog") == null) {
                DialogUtils.showFragment(TimerActivity.this, SolveTypePickers.cubes(TimerActivity.this,
                    0, puzzles, counts, cubeType, (id, position) -> {
                      if (position >= 0 && puzzles.get(position) != cubeType) {
                        changePuzzle(puzzles.get(position));
                      }
                    }));
              }
            });
          }
        });
      }
    });
  }

  private void openSolveTypePicker() {
    if (!canSwitchTimerPage()) {
      return;
    }
    App.INSTANCE.getService().getSolveTypes(cubeType, new DataCallback<List<SolveType>>() {
      @Override
      public void onData(List<SolveType> types) {
        App.INSTANCE.getService().getSolvesCountPerSolveType(cubeType, new DataCallback<Map<Integer, Integer>>() {
          @Override
          public void onData(Map<Integer, Integer> counts) {
            runOnUiThread(() -> {
              if (canShowTypePicker() && getSupportFragmentManager().findFragmentByTag("dialog") == null) {
                DialogUtils.showFragment(TimerActivity.this, SolveTypePickers.types(TimerActivity.this,
                    0, types, counts, cubeType, solveType, false, (id, position) -> {
                      if (position >= 0 && types.get(position).getId() != solveType.getId()) {
                        SolveType selection = types.get(position);
                        changeTimerSelection(cubeType, selection, counts);
                      }
                    }));
              }
            });
          }
        });
      }
    });
  }

  private boolean canShowTypePicker() {
    return canSwitchTimerPage() && getLifecycle().getCurrentState().isAtLeast(
        androidx.lifecycle.Lifecycle.State.RESUMED) && !getSupportFragmentManager().isStateSaved();
  }

  private void changePuzzle(CubeType puzzle) {
    App.INSTANCE.getService().getSolveTypes(puzzle, new DataCallback<List<SolveType>>() {
      @Override
      public void onData(List<SolveType> types) {
        if (!types.isEmpty()) {
          App.INSTANCE.getService().getSolvesCountPerSolveType(puzzle, new DataCallback<Map<Integer, Integer>>() {
            @Override
            public void onData(Map<Integer, Integer> counts) {
              runOnUiThread(() -> changeTimerSelection(puzzle, types.get(0), counts));
            }
          });
        }
      }
    });
  }

  private void changeTimerSelection(CubeType puzzle, SolveType selection, Map<Integer, Integer> counts) {
    if (!canShowTypePicker()) {
      return;
    }
    Utils.setCurrentCubeType(this, puzzle);
    Utils.setCurrentSolveType(this, selection);
    Intent intent = new Intent(getIntent());
    intent.putExtra("cubeType", puzzle);
    intent.putExtra("solveType", selection);
    Integer count = counts.get(selection.getId());
    intent.putExtra("solvesCount", count == null ? 0 : count);
    setIntent(intent);
    recreate();
  }

  private void updateHistoryTab() {
    findViewById(R.id.tabHistory).setEnabled(!recordPending && pendingWrites == 0);
    updateStepBarAction();
  }

  private void updateStepBarAction() {
    boolean openable = finishedCfopBreakdown && lastSolveTime != null
        && timerState == TimerState.STOPPED && !recordPending && pendingWrites == 0;
    solveStepBar.setClickable(openable);
    solveStepBar.setFocusable(openable);
    solveStepBar.setContentDescription(openable ? getText(R.string.last_solve) : null);
  }

  /**
   * The digits sit at the centre of the band the layout leaves them, which is above the middle of
   * the screen once the block below is only holding its place. While the screen is stripped down
   * they take the middle of the <b>screen</b> instead, and the ring and the pool of light take the
   * same point, so a solve and the inspection before it do not sit in different places.
   *
   * <p>The screen, not the content: the content starts under the action bar and the status bar, so
   * centring on it put the number some 54dp low — far enough to read as a number that had not
   * quite arrived. A translation rather than a layout change: nothing below is measured again, so
   * the digits still cannot drift mid solve.
   */
  private void centreOnSurface(boolean on) {
    if (!on) {
      // Back to where the layout keeps them. The ring holds its own centre until it has finished
      // leaving, which it owns.
      focusTransition.digitsTo(timerBox, 0f, 0f);
      parkStepBreakdown(); // back to the gap, before the finished solve is drawn in it
      return;
    }
    if (layout.getWidth() > 0) {
      centreNow(false); // in this frame, so the digits are never drawn where the layout left them
      return;
    }
    layout.post(new Runnable() { // nothing is measured yet: the first layout, or after a rotation
      @Override
      public void run() {
        if (timerState != TimerState.STOPPED) { // the solve ended before the layout settled
          centreNow(true); // a screen being rebuilt has no movement to make
        }
      }
    });
  }

  /**
   * Puts the digits and the ring on the middle of the surface. Sideways the timer has only half
   * the screen, and in a solve the other half is empty, so the box moves across as well as down.
   */
  private void centreNow(boolean settle) {
    int[] at = new int[2];
    View decor = getWindow().getDecorView();
    float centreX = decor.getWidth() / 2f;
    float centreY = decor.getHeight() / 2f;
    centreOverlay(focusPool, centreX, centreY);
    timerBox.getLocationInWindow(at);
    // The box may be part way through a move of its own, so take its translation back out: what is
    // wanted is where it has to end up, not a step on from wherever it happens to be.
    float restX = at[0] - timerBox.getTranslationX();
    float restY = at[1] - timerBox.getTranslationY();
    float toX = centreX - (restX + timerBox.getWidth() / 2f);
    float toY = centreY - (restY + timerBox.getHeight() / 2f);
    if (settle) {
      focusTransition.digitsAt(timerBox, toX, toY);
    } else {
      focusTransition.digitsTo(timerBox, toX, toY);
    }
    inspectionRing.getLocationInWindow(at);
    inspectionRing.setCenterY(centreY - at[1]);
    parkStepBreakdown();
  }

  /**
   * Keeps the step breakdown under the digits while a solve runs, and hands it back to the gap when
   * one ends.
   *
   * <p>A solve type timed in steps colours the bar in as it goes, and the bar lives in the gap under
   * the scramble — which is where the digits move to when the screen strips down, so the bar was
   * drawn straight across the time. Moved rather than hidden: which steps are done and which are
   * left is the one thing besides the time worth reading mid solve.
   *
   * <p>Set rather than animated, and re-read whenever the block changes size — a rotation, or the
   * finished solve replacing the running one. Sliding it into place would be movement for its own
   * sake.
   */
  private void parkStepBreakdown() {
    if (stepBreakdown == null) {
      return;
    }
    if (!timerFocused || layout.getWidth() == 0) {
      focusTransition.digitsAt(stepBreakdown, 0f, 0f);
      return;
    }
    int[] at = new int[2];
    View decor = getWindow().getDecorView();
    float centreX = decor.getWidth() / 2f;
    float centreY = decor.getHeight() / 2f;
    // Where the digits end up, not where they are: the move may still be running.
    float digitsBottom = centreY + timerBox.getHeight() / 2f;
    stepBreakdown.getLocationInWindow(at);
    float restLeft = at[0] - stepBreakdown.getTranslationX();
    float restTop = at[1] - stepBreakdown.getTranslationY();
    // Across as well as down: sideways the digits cross into the half of the screen the statistics
    // hold, and a bar left behind in the timer's own column would not be under them any more.
    focusTransition.digitsAt(stepBreakdown,
        centreX - (restLeft + stepBreakdown.getWidth() / 2f), digitsBottom - restTop);
  }

  /**
   * Puts a full-screen overlay's own centre on a point. They are added to the content parent, which
   * begins under the action bar, so left alone they sit as low as the digits used to.
   */
  private static void centreOverlay(View overlay, float centreX, float centreY) {
    if (overlay == null || overlay.getWidth() == 0) {
      return;
    }
    int[] at = new int[2];
    overlay.getLocationInWindow(at);
    overlay.setTranslationX(centreX - (at[0] - overlay.getTranslationX() + overlay.getWidth() / 2f));
    overlay.setTranslationY(centreY - (at[1] - overlay.getTranslationY() + overlay.getHeight() / 2f));
  }

  // Held as state rather than only reacted to: the ground changes under a finger that never moved,
  // since in the hold and release mode the whole inspection is one press.
  private void applyGround() {
    int color = surfacePressed ? pushedGroundColor : groundColor;
    layout.setBackgroundColor(color);
    applyGroundAbove(color);
  }

  private int timerColor(int attribute) {
    TypedValue color = new TypedValue();
    getTheme().resolveAttribute(attribute, color, true);
    return color.data;
  }

  /**
   * The bar and the two system bars take the same ground as the screen. Without this they sit as
   * strips of the colour the screen had before it stood down for a solve, and a hold that lasts a
   * whole inspection shows them for as long as the finger is there.
   *
   * Both routes are needed. From API 35 the app draws behind the system bars, so what shows there
   * is the root, which sits outside the inset padding; below that the bars are the system's own and
   * only the window colours will move them.
   */
  private void applyGroundAbove(int color) {
    if (color == groundAbove) {
      return; // a press sets the ground on every down and up; the window only wants the changes
    }
    groundAbove = color;
    ActionBar actionBar = getSupportActionBar();
    if (actionBar != null) {
      actionBar.setBackgroundDrawable(new ColorDrawable(color));
    }
    View root = findViewById(R.id.timerScreenRoot);
    if (root != null) {
      root.setBackgroundColor(color);
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      int dark = ContextCompat.getColor(this, R.color.graybg);
      getWindow().setStatusBarColor(lightTimer && Build.VERSION.SDK_INT < 23 ? dark : color);
      getWindow().setNavigationBarColor(lightTimer && Build.VERSION.SDK_INT < 26 ? dark : color);
    }
  }

  /** True while a solve is being timed with the time itself kept back. */
  private boolean standsInForDigits() {
    return timerState == TimerState.RUNNING && !Options.INSTANCE.isShowTimeWhenRunning();
  }

  /**
   * The hue this screen wears. A plain solve type takes the app accent, which says nothing about
   * what is being timed, so under one the puzzle lends its own.
   */
  private int identityColor() {
    int color = SolveTypeIcons.colorForSolveType(solveType);
    return color == R.color.solvetype_plain ? PuzzleIcons.colorForCubeType(cubeType) : color;
  }

  private Float getCubeTypeScrambleTextSize() {
    Float size;
    switch (cubeType) {
      case TWO_BY_TWO:
        size = 24f;
        break;
      case THREE_BY_THREE:
        size = currentOrientation == Configuration.ORIENTATION_PORTRAIT ? 27f : 25f;
        break;
      case PYRAMINX:
      case SKEWB:
      case FTO:
        size = 22f;
        break;
      case FOUR_BY_FOUR:
      case FIVE_BY_FIVE:
      case SQUARE1:
        size = 21f;
        break;
      case CLOCK:
        size = 20f;
        break;
      // Seven lines whatever happens — the scramble comes ready split — so sideways, where the
      // column is half as tall, the only way they all fit on the screen is smaller.
      case MEGAMINX:
        size = (currentOrientation == Configuration.ORIENTATION_PORTRAIT) ? 18f : 13f;
        break;
      // The two puzzles whose scramble is long enough to leave no room for the state preview: a
      // notch smaller here is what buys the diagram its band. See ScrambleStatePreview.
      case SIX_BY_SIX:
        size = 16f;
        break;
      case SEVEN_BY_SEVEN:
        size = 13.5f;
        break;
      default:
        size = null;
        break;
    }
    if (Options.INSTANCE.getBigCubesNotation() == BigCubesNotation.RWUWFW) {
      // adjust size otherwise it is too large, and causes a bug when going from landscape mode to portrait mode
      switch (cubeType) {
        case FOUR_BY_FOUR:
        case FIVE_BY_FIVE:
        case SIX_BY_SIX:
        case SEVEN_BY_SEVEN:
          size -= 2;
      }
    }
    return size;
  }

  /** Names the puzzle and the solve type, each in its own colour, as the rest of the app does. */
  private void fillIdentityStrip() {
    ImageView mark = (ImageView) findViewById(R.id.imgCubeType);
    mark.setImageResource(PuzzleIcons.forCubeType(cubeType));
    mark.setColorFilter(lightTimer ? timerColor(R.attr.timerAccentInk)
        : getResources().getColor(PuzzleIcons.colorForCubeType(cubeType)));

    ((TextView) findViewById(R.id.tvCubeType)).setText(cubeType.getName());

    TextView name = (TextView) findViewById(R.id.tvSolveType);
    name.setTextColor(timerColor(R.attr.timerMutedInk));
    name.setText(Utils.toSolveTypeLocalizedName(this, solveType.getName()));
  }

  /**
   * The strip is the screen's banner. At rest it names what is being timed; while a hold is being
   * counted down it says that instead, which is the feedback the action bar title used to carry.
   */
  private void showBanner(CharSequence text, int textColor) {
    tvBanner.setText(text);
    tvBanner.setTextColor(textColor);
    tvBanner.setVisibility(View.VISIBLE);
    identityRow.setVisibility(View.INVISIBLE);
    // Even mid inspection: a hold has nowhere else to speak. Whole, too, since the strip may be
    // part way through standing down for the solve.
    identityStrip.animate().cancel();
    identityStrip.setAlpha(1f);
    identityStrip.setVisibility(View.VISIBLE);
  }

  private void setDefaultBannerText() {
    tvBanner.setVisibility(View.INVISIBLE);
    identityRow.setVisibility(View.VISIBLE);
    identityStrip.setVisibility(timerState == TimerState.STOPPED ? View.VISIBLE : View.INVISIBLE);
  }

  @Override
  public boolean onPrepareOptionsMenu(Menu menu) {
    // The label says which way the tap goes; a DNF with no time to restore keeps offering "DNF".
    menu.findItem(R.id.itDNF).setTitle(
        (lastSolveTime != null && lastSolveTime.canUndoDNF()) ? R.string.undo_dnf : R.string.DNF);
    menu.findItem(R.id.itSessionDetails).setVisible(showMenu && hasNewSession);
    menu.findItem(R.id.itCrossSolver).setVisible(showMenu && isCrossSolverAvailable());
    menu.findItem(R.id.itScrambleView).setVisible(showMenu && ScrambleViewNotation.getRenderKey(cubeType) != null);
    return super.onPrepareOptionsMenu(menu);
  }

  private boolean isCrossSolverAvailable() {
    return cubeType == CubeType.THREE_BY_THREE && scramblesTheWholeCube();
  }

  /** Whether the solve type scrambles the whole cube, rather than a last layer or an F2L case.
   * A null scramble type is the ordinary one, and by far the commonest: it means the full scramble. */
  private boolean scramblesTheWholeCube() {
    ScrambleType scrambleType = solveType.getScrambleType();
    return scrambleType == null || scrambleType.isDefault();
  }

  /** Whether this solve type's solves are meant to finish on a solved cube. */
  private boolean endsSolved() {
    ScrambleType scrambleType = solveType.getScrambleType();
    return scrambleType == null || scrambleType.endsSolved();
  }

  @Override
  @SuppressLint("RestrictedApi")
  public boolean onCreateOptionsMenu(Menu menu) {
    getMenuInflater().inflate(R.menu.timer_menu, menu);
    if (menu instanceof MenuBuilder) {
      ((MenuBuilder) menu).setOptionalIconsVisible(true);
    }
    for (int i = 0; i < menu.size(); i++) {
      MenuItem item = menu.getItem(i);
      item.setVisible(showMenu);
      if (lightTimer && item.getIcon() != null) {
        MenuItemCompat.setIconTintList(item, ColorStateList.valueOf(timerColor(R.attr.timerInk)));
      }
    }
    menu.findItem(R.id.itDrills).setVisible(showMenu && SmartCubeGate.ENABLED);
    if (solveType.hasSteps()) {
      menu.findItem(R.id.itSessionDetails).setVisible(false);
      menu.findItem(R.id.itNewSession).setVisible(false);
      menu.findItem(R.id.itAddTime).setVisible(false);
    }
    setUpQuickAction(menu);
    // The chip stays available between solves, including before the first connection.
    MenuItem smartCubeItem = menu.findItem(R.id.itSmartCube);
    smartCubeChip.bind(smartCubeItem, smartCubeItem != null ? smartCubeItem.getActionView() : null);
    return true;
  }

  /** Promotes the solve type's chosen action to the action bar; the rest stay in the overflow menu. */
  private void setUpQuickAction(Menu menu) {
    int itemId = getQuickActionItemId();
    if (itemId == 0) {
      return;
    }
    menu.findItem(itemId).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
  }

  /** The menu item to promote, or 0 when the solve type wants none or its choice does not apply here. */
  private int getQuickActionItemId() {
    switch (solveType.getQuickAction()) {
      case SCRAMBLE_VIEW:
        return ScrambleViewNotation.getRenderKey(cubeType) != null ? R.id.itScrambleView : 0;
      case PLUS_TWO:
        return R.id.itPlusTwo;
      case DNF:
        return R.id.itDNF;
      case DELETE:
        return R.id.itDelete;
      case LAST_SOLVE:
        return R.id.itLastSolve;
      case ADD_TIME:
        return solveType.hasSteps() ? 0 : R.id.itAddTime;
      case CROSS_SOLVER:
        return isCrossSolverAvailable() ? R.id.itCrossSolver : 0;
      default:
        return 0;
    }
  }

  private void openSmartCubeConnect() {
    DialogUtils.showFragment(this, new SmartCubeConnectDialog());
  }

  private void showMenuButton(boolean show) {
    if (this.showMenu != show) {
      this.showMenu = show;
      supportInvalidateOptionsMenu();

      // The navigation slot stays live through a run, as a cross: phones without a back button
      // still need a way to abandon a solve.
      Drawable cancel = show ? null : ContextCompat.getDrawable(this, R.drawable.ic_cancel_solve);
      if (cancel != null) {
        cancel.mutate().setTint(timerColor(R.attr.timerInk));
      }
      getSupportActionBar().setHomeAsUpIndicator(cancel);
      getSupportActionBar().setDisplayHomeAsUpEnabled(!show);

      // The menu items go with it (the loop in onCreateOptionsMenu), so the rest of the bar is
      // empty during a run and stays a tap target rather than a row of dead controls.
      smartCubeChip.setSuppressed(!show);
      refreshLiveCubeVeil();
    }
  }

  /**
   * A blind attempt is not to be watched, so the live cube is covered for the whole of one: from
   * the first scramble move applied to the cube, through the memorisation and the execution, until
   * the solve ends. The scramble is the part that matters most — what the mirror would otherwise
   * show is the case the solver is about to memorise.
   *
   * <p>Between attempts the cover comes off, which is where a mirror earns its keep: checking the
   * cube is where the app thinks it is. Nothing is covered for a sighted solve type.
   */
  private void refreshLiveCubeVeil() {
    liveCube.setObscured(
        solveType.isBlind() && (!showMenu || solveController.isAttemptUnderway()));
  }

  /** A stop tap like any other: it ends the solve, and only then asks whether to keep the time. */
  private void cancelPressed() {
    if (solveType.hasSteps() && stepsTimes.size() < solveType.getSteps().length - 1) {
      stopTimer(false);
      resetTimer();
      return;
    }
    if (solveType.hasSteps()) {
      nextSolveStep(); // the tap closes the last step, exactly as it would anywhere else on screen
    }
    // Don't show the record panel for a solve that will probably get canceled
    skipRecordPanel = true;
    stopTimer(true);
    if (timerState == TimerState.STOPPED) { // a stop too soon after the start is ignored
      confirmDiscardSolve();
    } else {
      skipRecordPanel = false; // nothing was stopped, so no solve is coming to suppress
    }
  }

  /** Offers to throw away the solve that was just stopped and saved. */
  private void confirmDiscardSolve() {
    DialogUtils.showDestructiveConfirmDialog(this, R.string.discard_solve_title, R.string.discard_solve_confirmation,
        R.string.discard_solve, R.string.keep_solve, new YesNoListener() {
          @Override
          public void onYes() {
            if (lastSolveTime != null && !recordPending) {
              deleteLastSolve();
            } else {
              // Not written yet — and while a record is pending, lastSolveTime is still the solve
              // before it, which must not be the one discarded. Drop this one when it lands.
              discardWhenSaved = true;
            }
          }
        });
  }

  private boolean isSuspiciouslyFast(long time) {
    Long best = (solveAverages == null) ? null : solveAverages.getBestOfLifetime();
    return time > 0 && best != null && best > 0 && time < best * FAST_SOLVE_RATIO;
  }

  /**
   * A time far under the PB is usually a start and stop by accident, so it is not celebrated until
   * the user says it was real. Its averages were held back and are only shown with the answer.
   */
  private void confirmFastSolve() {
    Long best = (prevSolveAverages == null) ? null : prevSolveAverages.getBestOfLifetime();
    String message = getString(R.string.fast_solve_confirmation, FormatterService.INSTANCE.formatSolveTime(best));
    AlertDialog dialog = DialogUtils.showDestructiveConfirmDialog(this, R.string.discard_solve_title, message,
        R.string.discard_solve, R.string.keep_solve, new YesNoListener() {
          @Override
          public void onYes() {
            deleteLastSolve();
          }

          @Override
          public void onNo() {
            keepFastSolve();
          }
        });
    dialog.setOnCancelListener(d -> keepFastSolve());
  }

  private void keepFastSolve() {
    // A solve already under way (a smart cube's first turn) will announce its own verdict.
    refreshAvgFields(timerState == TimerState.STOPPED, true);
  }

  private void deleteLastSolve() {
    if (lastSolveTime == null) {
      DialogUtils.showShortInfoMessage(this, R.string.no_solve_for_action);
      return;
    }
    forgetRecordsOfDeletedSolve();
    CaseBotches.record(lastSolveTime);
    App.INSTANCE.getService().deleteTime(lastSolveTime, trackWrite());
    cubeSession.deleteLast();
    historySolvesCount--;
    resetTimer();
    hideStepBreakdown(); // the breakdown belonged to the solve that is now gone
  }

  private void openLastSolve() {
    if (lastSolveTime != null) {
      DialogUtils.showFragment(this, HistoryDetailDialog.newInstance(lastSolveTime, cubeType, this));
    } else {
      DialogUtils.showShortInfoMessage(this, R.string.no_solve_for_action);
    }
  }

  /**
   * A cube-timed solve is mostly read in its details, so the first one on a solve type puts Last
   * solve in the bar, once per type: a user who sets the button back afterwards keeps their choice.
   */
  private void putLastSolveInBar() {
    if (Options.INSTANCE.isLastSolveButtonSet(solveType.getId())) {
      return;
    }
    Options.INSTANCE.setLastSolveButtonSet(solveType.getId());
    if (solveType.getQuickAction() == TimerQuickAction.LAST_SOLVE) {
      return;
    }
    solveType.setQuickAction(TimerQuickAction.LAST_SOLVE);
    App.INSTANCE.getService().updateSolveTypeQuickAction(solveType, null);
    supportInvalidateOptionsMenu();
  }

  /**
   * After the first solve a cube timed, points at Last solve, where its breakdown, reconstruction
   * and replay live. Shown once.
   */
  private void showLastSolveHint() {
    if (lastSolveHint != null || timerState != TimerState.STOPPED || isFinishing()) {
      return;
    }
    Options.INSTANCE.setLastSolveHintSeen(true);
    CharSequence text = getString(R.string.last_solve_hint);
    // Gives up when the bar has no room for the button: the hint is not worth a dimmed screen.
    lastSolveHint = SpotlightOverlay.show(this,
        () -> finishedCfopBreakdown ? solveStepBar : findViewById(R.id.itLastSolve), text, () -> {
      dismissLastSolveHint();
      openLastSolve();
    }, this::dismissLastSolveHint);
    lastSolveHintBack = new OnBackPressedCallback(true) {
      @Override
      public void handleOnBackPressed() {
        dismissLastSolveHint();
      }
    };
    getOnBackPressedDispatcher().addCallback(this, lastSolveHintBack);
  }

  private void dismissLastSolveHint() {
    if (lastSolveHint == null) {
      return;
    }
    lastSolveHint.dismiss();
    lastSolveHint = null;
    lastSolveHintBack.remove();
    lastSolveHintBack = null;
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getItemId() == android.R.id.home && timerState != TimerState.STOPPED) {
      // The cross: a stop tap like any other, which then asks whether to keep the time.
      if (timerState == TimerState.RUNNING) {
        cancelPressed();
      } else {
        stopInspectionTimer();
        resetTimer();
      }
      return true;
    }
    if (timerState == TimerState.STOPPED) {
      switch (item.getItemId()) {
        case R.id.itDrills:
          if (canSwitchTimerPage()) {
            startActivity(new Intent(this, DrillSetupActivity.class));
          }
          return true;
        case R.id.itPlusTwo:
          if (lastSolveTime == null) {
            DialogUtils.showShortInfoMessage(this, R.string.no_solve_for_action);
          } else if (!lastSolveTime.isDNF()) {
            boolean isPlusTwo = !lastSolveTime.isPlusTwo();
            autoPenaltyReason = null; // a mark set by hand is the user's, whatever the cube read
            lastSolveTime.setPlusTwo(isPlusTwo, true);
            save(lastSolveTime);
            tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(lastSolveTime));
            setTimerTextColor(lastSolveTime.getTime());
            cubeSession.setLastAsPlusTwo(isPlusTwo);
          }
          break;
        case R.id.itDNF:
          if (lastSolveTime == null) {
            DialogUtils.showShortInfoMessage(this, R.string.no_solve_for_action);
          } else {
            toggleLastSolveDNF();
          }
          break;
        case R.id.itDelete:
          deleteLastSolve();
          break;
        case R.id.itLastSolve:
          openLastSolve();
          break;
        case R.id.itSessionDetails:
          DialogUtils.showFragment(this, SessionDetailDialog.newInstance(solveType));
          break;
        case R.id.itNewSession:
          DialogUtils.showYesNoConfirmation(this, getString(R.string.new_session_confirmation), new YesNoListener() {
            @Override
            public void onYes() {
              App.INSTANCE.getService().startNewSession(solveType, System.currentTimeMillis(), null);
              cubeSession.clearSession();
              if (!hasNewSession) {
                hasNewSession = true;
              }
            }
          });
          break;
        case R.id.itAddTime:
          if (currentScramble != null) {
            String scramble = ScrambleFormatterService.INSTANCE.formatScrambleAsSingleLine(currentScramble, cubeType);
            AddNewTimeDialog dialog = AddNewTimeDialog.newInstance(solveType, scramble);
            DialogUtils.showFragment(this, dialog);
          } else {
            DialogUtils.showShortInfoMessage(this, R.string.can_not_add_time_while_generating);
          }
          break;
        case R.id.itCrossSolver:
          if (currentScramble != null) {
            String scramble = ScrambleFormatterService.INSTANCE.formatScrambleAsSingleLine(currentScramble, cubeType);
            DialogUtils.showFragment(this, CrossSolverDialog.newInstance(scramble));
          } else {
            DialogUtils.showShortInfoMessage(this, R.string.cross_no_scramble);
          }
          break;
        case R.id.itScrambleView:
          openScrambleView();
          break;
      }
    }
    return super.onOptionsItemSelected(item);
  }

  /** Every assignment goes through here so the DNF item's label follows the solve it acts on. */
  private void setLastSolveTime(SolveTime solveTime) {
    lastSolveTime = solveTime;
    updateStepBarAction();
    supportInvalidateOptionsMenu();
  }

  /**
   * Marks the last solve as a DNF, or takes that DNF back when it still knows the time it
   * replaced. A DNF with nothing to restore is left alone: the tap does nothing.
   */
  private void toggleLastSolveDNF() {
    autoPenaltyReason = null; // a mark set by hand is the user's, whatever the cube read
    if (lastSolveTime.canUndoDNF()) {
      lastSolveTime.undoDNF();
      cubeSession.setLastTime(lastSolveTime.getTime(), lastSolveTime.getTimeBeforeDnf());
    } else if (!lastSolveTime.isDNF()) {
      lastSolveTime.setDNF();
      cubeSession.setLastAsDNF();
    } else {
      return;
    }
    save(lastSolveTime);
    tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(lastSolveTime));
    setTimerTextColor(lastSolveTime.getTime());
    supportInvalidateOptionsMenu(); // the menu item now offers the other direction
  }

  @Override
  public void onTimeChanged(final SolveTime solveTime) {
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        setLastSolveTime(solveTime);
        tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(solveTime));
        setTimerTextColor(solveTime.getTime());
        cubeSession.setLastTime(solveTime.getTime(), solveTime.getTimeBeforeDnf());
        App.INSTANCE.getService().getSolveAverages(solveType, solveAverageCallback);
      }
    });
  }

  @Override
  public void onBlindMethodChanged(SolveType changed) {
    if (changed.getId() == solveType.getId()) {
      // Read again at the next solve's start.
      solveType.setBlindMethod(changed.getBlindMethodOverride());
    }
  }

  @Override
  public void onTimeDeleted(SolveTime solveTime) {
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        forgetRecordsOfDeletedSolve();
        cubeSession.deleteLast();
        historySolvesCount--;
        resetTimer();
        hideStepBreakdown(); // the breakdown belonged to the solve that is now gone
        App.INSTANCE.getService().getSolveAverages(solveType, solveAverageCallback);
      }
    });
  }

  // Opens the scramble diagram for the current scramble.
  private void openScrambleView() {
    if (currentScramble != null) {
      String key = ScrambleViewNotation.getRenderKey(cubeType);
      String moves = ScrambleViewNotation.toCubingNotation(currentScramble, cubeType);
      String readable = ScrambleFormatterService.INSTANCE.formatScrambleAsSingleLine(currentScramble, cubeType);
      // When the diagram can't be drawn (a Clock pin notation), the dialog shows
      // this text; nudge the user toward the notation that does render.
      String fallback = (moves == null && cubeType == CubeType.CLOCK)
          ? getString(R.string.scramble_view_clock_notation_hint) + "\n\n" + readable
          : readable;
      DialogUtils.showFragment(this, ScrambleViewDialog.newInstance(key, moves, fallback,
          ScrambleViewNotation.get3DPuzzleId(cubeType), currentHolding));
    } else {
      DialogUtils.showShortInfoMessage(this, R.string.scramble_view_no_scramble);
    }
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    if (newConfig.orientation != currentOrientation) {
      currentOrientation = newConfig.orientation;
      CharSequence timerText = tvTimer.getText(); // spans and all: a marked time keeps its mark

      setContentView(R.layout.timer_screen);
      addOverlays();
      initActionBar(); // a fresh strip: the one in the bar was scaled for the other orientation
      initViews();

      if (timerState == TimerState.STOPPED) {
        tvTimer.setText(timerText);
      }
      renderScramble();
      restoreStepBreakdown();

      if (solveAverages != null) {
        refreshAvgFields(false, false);
      }
    }
  }

  @Override
  public void onResult(Object... params) {
    final SolveAverages solveAverages = (SolveAverages) params[0];
    runOnUiThread(new Runnable() {
      @Override
      public void run() {
        hideStepBreakdown();
        lastSolveSteps = Collections.emptyList(); // a hand-entered time is now the last solve, and no cube saw it
        lastSolveMoves = "";
        lastSolveGyroTrack = null;
        lastSolveCube = null;
        lastSolveMethod = null;
        lastSolveStoppedStep = null;
        long time = solveAverages.getSolveTime().getTime();
        addTimeToUI(solveAverages.getSolveTime());
        // The hand-entered solve is the one the verdict and the menu now speak of, so it is the
        // one the timer has to show.
        tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(solveAverages.getSolveTime()));
        setTimerTextColor(time);
        generateScramble();
      }
    });
    solveAverageCallback.onData(solveAverages);
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_SPACE && event.getRepeatCount() == 0) {
      onTouchEvent(MotionEvent.ACTION_DOWN);
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_SPACE && event.getRepeatCount() == 0) {
      onTouchEvent(MotionEvent.ACTION_UP);
      return true;
    }
    return super.onKeyUp(keyCode, event);
  }

  private void startTimer() {
    dismissLastSolveHint(); // a cube's first turn can start a solve under it
    long curTime = System.currentTimeMillis();
    // A discard still waiting on its save is dropped rather than carried into this solve, so a
    // save that never lands can never take the wrong time with it.
    discardWhenSaved = false;
    resetTimerText();
    lastTimerStartTs = curTime;
    if (curTime - lastTimerStopTs < STOP_START_DELAY) {
      return;
    }
    timerStartTs = curTime;
    if (solveType.hasSteps()) {
      stepsTimes.clear();
      stepStartTs = timerStartTs;
    }
    timerState = TimerState.RUNNING; // set before the screen stands down: the focus state reads it
    timerStarted();
    if (solveType.hasSteps()) {
      showStepsSoFar(); // after timerStarted, which clears the last solve's bar off the screen
    }
    cancelTimer();
    timer = new Timer();
    if (Options.INSTANCE.isShowTimeWhenRunning()) {
      TimerTask timerTask = new TimerTask() {
        public void run() {
          timerHandler.post(new Runnable() {
            public void run() {
              synchronized (timerSync) {
                if (timerState == TimerState.RUNNING) {
                  updateTimerText(System.currentTimeMillis() - timerStartTs);
                }
              }
            }
          });
        }
      };
      timer.schedule(timerTask, 1, REFRESH_INTERVAL);
    }
    solveController.onTimerStarted();
  }

  private void stopTimer(boolean save) {
    long curTime = System.currentTimeMillis();
    if (curTime - lastTimerStartTs < START_STOP_DELAY) {
      return;
    }
    lastTimerStopTs = curTime;
    final long solveDuration = (curTime - timerStartTs);
    timerState = TimerState.STOPPED;
    if (timer != null) {
      timer.cancel();
      timer.purge();
    }
    timerStopped();
    long time = solveDuration;
    if (oversteppedInspection) {
      time += SolveTime.PLUS_TWO_PENALTY_MS; // started the solve after inspection ran out (official inspection mode)
      oversteppedInspection = false;
    }
    // update time once more to get the ms right
    // (as all ms do not necessarily appear when timing, some are skipped due to refresh interval)
    updateTimerText(time);
    playSolveCompletionFlourish(time);
    // The time is shown the instant the solve ends; what the cube read of it can land a moment
    // later, since a slice ending the solve is only confirmed once the gyro has settled past it.
    final long timeToSave = time;
    recordPending = true;
    updateHistoryTab();
    solveController.onTimerStopped(() -> recordStoppedSolve(solveDuration, timeToSave, save));
  }

  /**
   * The half of a stop that needs the cube's reading of the solve, so it can run a moment late.
   * The new scramble is generated here too: applying it resets the trackers this reads.
   *
   * @param solveDuration what the timer measured, before any penalty
   * @param timeToSave what gets stored, penalty included
   */
  private void recordStoppedSolve(long solveDuration, long timeToSave, boolean save) {
    recordPending = false;
    captureSolveDetails(solveDuration);
    finishedCfopBreakdown = save && !solveType.hasSteps()
        && lastSolveMethod == CubeMethod.CFOP && !lastSolveSteps.isEmpty();
    if (save) {
      saveTime(timeToSave, autoPenalty());
    } else {
      CaseBotches.record(newSolveTime(timeToSave)); // abandoned unsaved: its case may still have gone wrong
    }
    updateHistoryTab();
    generateScramble();
  }

  /**
   * What the cube's reading of the stop costs the solve, or nothing where it does not apply.
   *
   * <p>Only a solve meant to end solved is judged. The scramble types that leave an intermediate
   * block are drilled to a stop with the rest of the cube scrambled, so they would be called a DNF
   * every time by a rule written for solves that are meant to finish (see
   * {@link ScrambleType#endsSolved()}).
   */
  private StopPenalty autoPenalty() {
    if (!Options.INSTANCE.isSmartCubeAutoPenalty() || !endsSolved()) {
      return StopPenalty.none();
    }
    return solveController.getStopPenalty();
  }

  // A small pop and accent flash on the time when a smart cube stops the solve, so the finish
  // registers as an event. Tap-timed solves are left exactly as they were, and a DNF gets nothing.
  private void playSolveCompletionFlourish(long time) {
    if (time < 0 || !solveController.isCubeDriven()) {
      return;
    }
    tvTimer.animate().cancel();
    tvTimer.setScaleX(1.18f);
    tvTimer.setScaleY(1.18f);
    tvTimer.animate().scaleX(1f).scaleY(1f).setDuration(300).setInterpolator(new OvershootInterpolator());

    final int accent = timerColor(R.attr.timerAccentInk);
    final int endColor = defaultTimerTextColor.getDefaultColor();
    solveFlourish = ValueAnimator.ofFloat(0f, 1f);
    solveFlourish.setDuration(500);
    solveFlourish.addUpdateListener(a -> tvTimer.setTextColor(
        GUIUtils.getColorCodeBetween(accent, endColor, (float) a.getAnimatedValue())));
    solveFlourish.start();
  }

  /** The finish was not one: a solve the cube marks is not celebrated, even half a flourish in. */
  private void stopSolveCompletionFlourish() {
    if (solveFlourish != null) {
      solveFlourish.cancel();
      solveFlourish = null;
    }
    tvTimer.animate().cancel();
    tvTimer.setScaleX(1f);
    tvTimer.setScaleY(1f);
  }

  private void startInspectionTimer() {
    long curTime = System.currentTimeMillis();
    if (curTime - lastTimerStopTs < STOP_START_DELAY) {
      return;
    }
    timerStartTs = curTime;
    oversteppedInspection = false;
    enableScreenRotationChanges(false);
    timerState = TimerState.INSPECTING; // set before the screen stands down: the focus state reads it
    timerStarted();
    resetTimerText();
    prevSolveAverages = null;
    cancelTimer();
    timer = new Timer();
    TimerTask timerTask = new TimerTask() {
      public void run() {
        timerHandler.post(new Runnable() {
          public void run() {
            updateInspection();
          }
        });
      }
    };
    lastInspectionSecond = -1;
    timer.schedule(timerTask, 1, REFRESH_INTERVAL); // the ring sweeps; the second below still steps
  }

  private void stopInspectionTimer() {
    if (timer != null) {
      timer.cancel();
      timer.purge();
    }
    setDefaultBannerText();
    timerState = TimerState.STOPPED;
    enableScreenRotationChanges(true);
    timerStopped();
  }

  /**
   * Used to fix a problem in the way android handles its views, when the layout is clicked during "Hold and release" inspection.
   * When the orientation changes, the views are re-created and the layout is no longer considered as clicked.
   * This is the reason why the orientation should not be allowed to change during inspection.
   */
  private void enableScreenRotationChanges(boolean enable) {
    ScreenUtils.enableScreenRotationChanges(this, enable);
  }

  private void nextSolveStep() {
    long ts = System.currentTimeMillis();
    if (stepsTimes.size() < solveType.getSteps().length) {
      long time = ts - stepStartTs;
      stepsTimes.add(time);
      showStepsSoFar();
    }
    stepStartTs = ts;
  }

  /**
   * Colours the bar in as the solve goes, one segment per step taken. Every step is drawn from the
   * start, the ones still to come greyed out, so the bar says what is left as well as what is done.
   * The same bar then stays for the finished solve, so the steps are read the same way throughout
   * rather than in a list that gives way to something else at the end.
   */
  private void showStepsSoFar() {
    drawStepBar(SolveBreakdown.inProgress(stepsTimes.toArray(new Long[0]), solveType.getSteps().length),
        stepNames(), stepsTimes.size(), Collections.<long[]>emptyList());
  }

  private void resetTimer() {
    synchronized (timerSync) {
      if (timer != null) {
        timer.cancel();
        timer.purge();
      }
      setLastSolveTime(null);
      lastSolveSteps = Collections.emptyList();
      lastSolveMoves = "";
      lastSolveGyroTrack = null;
      lastSolveCube = null;
      lastSolveMethod = null;
      lastSolveStoppedStep = null;
      timerStartTs = 0;
      resetTimerText();
    }
  }

  private void resetTimerText() {
    String defaultText = FormatterService.INSTANCE.formatSolveTime(0L);
    tvTimer.setText(defaultText);
    setTimerTextColor(0L);
  }


  private void saveTime(long time) {
    saveTime(time, StopPenalty.none());
  }

  /**
   * @param time what the timer measured, before anything the cube has to say about it
   * @param penalty what the state the cube was stopped in earns the solve, applied here so the
   *     stored solve is the judged one and the reading it was judged on is stored with it
   */
  private void saveTime(long time, StopPenalty penalty) {
    SolveTime solveTime = newSolveTime(time);
    applyAutoPenalty(solveTime, penalty);
    // A cross-button stop already asks; asking twice would be the same question.
    fastSolvePending = !skipRecordPanel && isSuspiciouslyFast(solveTime.getTime());
    boolean cubeTimed = time > 0 && !lastSolveMoves.isEmpty();
    if (cubeTimed && !finishedCfopBreakdown) {
      putLastSolveInBar();
    }
    lastSolveHintDue = cubeTimed && !Options.INSTANCE.isLastSolveHintSeen();

    addTimeToUI(solveTime);
    save(solveTime);
    if (solveTime.getSmartcubeStoppedStep() != null) {
      CaseBotches.recordKept(solveTime); // kept though it stopped short: its case is otherwise left out
    }

    if (solveTime.getTime() > 0 && !reviewRequested) { // ask for a review after a completed solve, never after a DNF
      reviewRequested = true;
      InAppReviewManager.maybeRequestReview(this, historySolvesCount);
    }
  }

  /** The solve just stopped, with what the cube recorded of it, before any penalty. */
  private SolveTime newSolveTime(long time) {
    SolveTime solveTime = new SolveTime();
    solveTime.setTime(time);
    solveTime.setTimestamp(System.currentTimeMillis());
    solveTime.setSolveType(solveType);

    String scramble = "";
    if (currentScramble != null) { // should never be null here, but let's make sure
      scramble = ScrambleFormatterService.INSTANCE.formatScrambleAsSingleLine(currentScramble, cubeType);
    }

    solveTime.setScramble(scramble);
    if (solveType.hasSteps()) {
      solveTime.setStepsTimes(stepsTimes.toArray(new Long[0]));
    }
    // A solve the timer measured, which a hand-entered DNF is not: that one has nothing of its own
    // to keep. A solve the cube calls a DNF does, and it is the one worth keeping a reading of.
    if (time > 0) {
      // A solve type with its own steps is read through those alone, so the method's are not
      // recorded: nothing would ever show them, and stored is worth keeping equal to shown.
      if (!lastSolveSteps.isEmpty() && !solveType.hasSteps()) {
        solveTime.setSmartcubeMethod(lastSolveMethod);
        solveTime.setSmartcubeSteps(lastSolveSteps);
        solveTime.setSmartcubeStoppedStep(lastSolveStoppedStep); // null unless it stopped short
      }
      if (!lastSolveMoves.isEmpty()) { // the cube timed it, whether or not a method matched
        solveTime.setSmartcubeMoves(lastSolveMoves);
        solveTime.setSmartcubeGyroTrack(lastSolveGyroTrack); // null unless the cube has a gyro
        solveTime.setSmartcubeCube(lastSolveCube);
      }
    }
    return solveTime;
  }

  /** Stores a solve, new or marked again: either can change what the next coach plan waits for. */
  private void save(SolveTime solveTime) {
    App.INSTANCE.getService().saveTime(solveTime, trackWrite());
    CoachPlanWorker.onSolveSaved(this, solveType);
  }

  private DataCallback<SolveAverages> trackWrite() {
    pendingWrites++;
    updateHistoryTab();
    return new DataCallback<SolveAverages>() {
      @Override
      public void onData(SolveAverages data) {
        runOnUiThread(() -> {
          pendingWrites--;
          solveAverageCallback.onData(data);
          updateHistoryTab();
        });
      }
    };
  }

  /**
   * Marks the solve with what the cube read of its stop, and puts the reason where the solve is:
   * a penalty handed out by the app has to arrive saying why, next to the menu that takes it back.
   */
  private void applyAutoPenalty(SolveTime solveTime, StopPenalty penalty) {
    autoPenaltyReason = null;
    if (penalty.isDnf()) {
      solveTime.setDNF(); // which keeps the time it replaced, so the solve can still be read
      autoPenaltyReason = getString(R.string.verdict_auto_dnf);
    } else if (penalty.isPlusTwo()) {
      solveTime.setPlusTwo(true, true);
      autoPenaltyReason = getString(R.string.verdict_auto_plus_two);
    } else {
      return;
    }
    // The time was shown the moment the solve ended; the cube's reading of it lands a moment later.
    stopSolveCompletionFlourish();
    tvTimer.setText(FormatterService.INSTANCE.formatMarkedSolveTime(solveTime));
    setTimerTextColor(solveTime.getTime());
  }

  private void addTimeToUI(SolveTime solveTime) {
    if (cubeSession != null) {
      // Added as it was timed and then marked, so the session holds the time behind a DNF exactly
      // as it does for one marked by hand.
      Long beforeDnf = solveTime.getTimeBeforeDnf();
      cubeSession.addTime(beforeDnf != null ? beforeDnf : solveTime.getTime());
      if (solveTime.isDNF()) {
        cubeSession.setLastAsDNF();
      }
      historySolvesCount++;
    }
  }


  // Keep a DNF distinct from a valid result without changing the recorded time.
  private void setTimerTextColor(long time) {
    if (time < 0) {
      tvTimer.setTextColor(timerColor(R.attr.timerDangerInk));
    } else {
      tvTimer.setTextColor(defaultTimerTextColor);
    }
  }

  private synchronized void updateTimerText(long curTime) {
    tvTimer.setText(FormatterService.INSTANCE.formatSolveTime(curTime));
    setTimerTextColor(curTime);
  }

  private synchronized void updateInspection() {
    if (timerState != TimerState.INSPECTING) {
      return; // a tick posted just before the inspection timer was cancelled
    }
    long curTime = System.currentTimeMillis() - timerStartTs;
    final int officialInspectionDnfTime = 2;
    inspectionRing.setElapsed(curTime);
    int seconds = (int) (curTime / 1000);
    if (seconds == lastInspectionSecond) {
      return; // everything below happens once a second, whatever the ring is drawn at
    }
    lastInspectionSecond = seconds;
    boolean automaticMode = (inspectionMode == InspectionMode.AUTOMATIC);
    SoundManager soundManager = App.INSTANCE.getSoundManager();

    if (soundsEnabled) {
      if (Options.INSTANCE.getInspectionSoundsType() == Options.InspectionSoundsType.CLASSIC) {
        if (inspectionTime > 0 && seconds > 0 && seconds >= inspectionTime - 3
        && (seconds < inspectionTime || (automaticMode && seconds == inspectionTime) || (inspectionMode == InspectionMode.OFFICIAL && seconds < inspectionTime + officialInspectionDnfTime))) {
          soundManager.playSound(this, R.raw.beep);
        }
      } else if (Options.INSTANCE.getInspectionSoundsType() == Options.InspectionSoundsType.OFFICIAL) {
        if (seconds == 8) {
          soundManager.playSound(this, R.raw.eight);
        } else if (seconds == 12) {
          soundManager.playSound(this, R.raw.twelve);
        } else if (automaticMode && seconds == inspectionTime) {
          soundManager.playSound(this, R.raw.beep);
        }
      }
    }

    boolean mustDnfTime = false;
    if (seconds >= inspectionTime) {
      if (automaticMode) {
        stopInspectionTimer();
        startTimer();
      } else if (inspectionMode == InspectionMode.OFFICIAL) {
        if (seconds == inspectionTime + officialInspectionDnfTime) {
          mustDnfTime = true;
        } else if (seconds >= inspectionTime) {
          inspectionRing.setLabel(getString(R.string.plus_two));
          oversteppedInspection = true;
        }
      } else {
        if (inspectionTime > 0) {
          mustDnfTime = true;
        }
      }
    }

    if (mustDnfTime) {
      stopInspectionTimer(); // which puts the ground back, even with the finger still down
      if (inspectionMode == InspectionMode.OFFICIAL) {
        synchronized (holdToStartTimerSync) {
          stopHoldToStartTimer();
          holdToStartTs = 0;
        }
        ignoreActionUp = true;
      }
      updateTimerText(-1); // DNF
      App.INSTANCE.getSoundManager().playSound(this, R.raw.error);
      saveTime(-1);
      generateScramble();
    }
  }

  private void startHoldToStartTimer() {
    stopHoldToStartTimer(); // a press whose release never came would otherwise tick on forever
    holdToStartTs = System.currentTimeMillis();
    holdToStartTimer = new Timer();
    final Handler timerHandler = new Handler();
    TimerTask timerTask = new TimerTask() {
      public void run() {
        timerHandler.post(new Runnable() {
          @Override
          public void run() {
            synchronized (holdToStartTimerSync) {
              if (holdToStartTs > 0) {
                long remainingHoldTime = Math.max(0, HOLD_TO_START_MIN_DURATION - (System.currentTimeMillis() - holdToStartTs));
                showBanner(String.format("%.1f", ((float) remainingHoldTime / 1000)),
                    timerColor(R.attr.timerInk));
                if (remainingHoldTime == 0) {
                  stopHoldToStartTimer();
                  showBanner(getString(R.string.timer_release_to_start), timerColor(R.attr.timerReadyInk));
                }
              }
            }
          }
        });
      }
    };
    holdToStartTimer.schedule(timerTask, 1, REFRESH_INTERVAL);
  }

  private void cancelTimer() {
    if (timer != null) {
      timer.cancel();
      timer.purge();
    }
    timerHandler.removeCallbacksAndMessages(null); // ticks already posted would still run
  }

  private void stopHoldToStartTimer() {
    if (holdToStartTimer != null) {
      holdToStartTimer.cancel();
      holdToStartTimer.purge();
      holdToStartTimer = null;
    }
  }

  /**
   * Puts the next scramble on screen, or the spinner in its place until there is one. Puzzles with
   * a random-state solver are never given a random-move scramble to fill the gap, and the app ships
   * a pool of ordinary ones for whichever has not been generated yet, so the wait is rare: a
   * special scramble type (last layer, F2L), which has no shipped pool, or one whose pool has run
   * out before generation caught up.
   */
  private void generateScramble() {
    if (cubeType == null) {
      return;
    }
    currentScramble = null; // the one just used is spent: no tap may start a solve on it
    ScramblerService.INSTANCE.removeRandomStateGenListener(randomStateGenListener);
    if (getAndDisplayNewScramble(false)) {
      return; // straight out of memory, in the same breath: the spinner is never drawn
    }
    showScrambleWait();
    new Thread(new Runnable() {
      @Override
      public void run() { // the scramble file may have to be read, which the UI thread may not do
        if (!getAndDisplayNewScramble(true)) {
          ScramblerService.INSTANCE.addRandomStateGenListener(randomStateGenListener);
        }
      }
    }).start();
  }

  /** Nothing to solve until a scramble arrives: the screen says so, and a tap does nothing. */
  private void showScrambleWait() {
    renderScramble();
    renderStatePreview(); // the picture belonged to the scramble that has just been used up
  }

  private void showScrambleLoading(boolean loading) {
    scrambleLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    tvScramble.setVisibility(loading ? View.GONE : View.VISIBLE);
  }

  /** Whether an event is about the scrambles this screen is waiting for. */
  private boolean isOurGeneration(RandomStateGenEvent event) {
    if (event.getCubeType() != cubeType) {
      return false;
    }
    ScrambleType generating = event.getScrambleType();
    if (generating == null || generating.isDefault()) {
      return scramblesTheWholeCube();
    }
    return generating.equals(solveType.getScrambleType());
  }

  private boolean getAndDisplayNewScramble() {
    return getAndDisplayNewScramble(true);
  }

  private boolean getAndDisplayNewScramble(boolean fromFile) {
    boolean foundScramble = false;
    String[] scramble = ScramblerService.INSTANCE.getScramble(cubeType, solveType.getScrambleType(), fromFile);
    if (scramble != null) {
      String face = lastLayerFace();
      currentScramble = LayerRotation.toFace(scramble, face);
      currentHolding = LayerRotation.toTop(face);
      runOnUiThread(new Runnable() {
        @Override
        public void run() {
          boolean is3x3 = (cubeType == CubeType.THREE_BY_THREE);
          boolean followable = is3x3 && ScrambleFollower.canFollow(currentScramble);
          solveController.setScramble(currentScramble, is3x3, followable, solveType.isBlind(),
              endsSolved(), SolveTypeMethod.of(solveType), solveType);
          refreshStatePreviewOwner(); // the puzzle it is for is what decides whose gap it is
          renderStatePreview();
        }
      });
      foundScramble = true;
    }
    return foundScramble;
  }

  /**
   * The scramble drawn as the state it leaves the puzzle in. Kept out of {@link #renderScramble},
   * which a cube follow calls once per move: the diagram is the scramble's, not the progress's, and
   * redrawing it per move would be a page rebuild per turn.
   */
  private void renderStatePreview() {
    statePreview.show(cubeType, currentScramble, solveType.isBlind(), currentHolding);
  }

  /** Where this solve type's scramble leaves its last layer: U for any that leaves none. */
  private String lastLayerFace() {
    ScrambleType scrambleType = solveType.getScrambleType();
    return scrambleType != null && scrambleType.hasLastLayer()
        ? Options.INSTANCE.getLastLayerFace() : "U";
  }

  /** Hide the scramble diagram along with the surrounding content during a solve. */
  private void refreshStatePreviewSuppression() {
    statePreview.setSuppressed(timerFocused);
  }

  /**
   * Who the cube region belongs to: the live cube while one is driving the solve, the
   * diagram otherwise. Never both — side by side neither was large enough to read, and a cube that
   * enforces the scramble move by move leaves the picture of it nothing to say.
   *
   * <p>Driving, not merely connected: on a puzzle the cube cannot follow, a mirror of a 3x3 is not
   * a picture of anything on screen, and the diagram of the scramble in hand is worth more.
   */
  private void refreshStatePreviewOwner() {
    boolean cubeHasGap = solveController.isCubeDriven();
    statePreview.setReplaced(cubeHasGap);
    // The cube stands down for a solve like the panels around it, and whenever the gap is not its.
    liveCube.setSuppressed(timerFocused || !cubeHasGap);
    renderCompactAverages();
  }

  /**
   * The one-time questions a cube's readings need: the method for a sighted type, if the connect
   * sheet missed asking it, and how the cube is held and shot from for a blind one, which most
   * solvers never open.
   *
   * <p>Asked as the screen opens, never when a cube connects while it is open: an auto-connect
   * landing then would put the dialog under the hand about to start. A skip is asked next time.
   */
  private void askCubeQuestions() {
    // Never over a running attempt. A cube connecting mid-memorisation would otherwise put a modal
    // dialog over the timer, and the tap meant to stop it would land on the dialog instead.
    if (timerState != TimerState.STOPPED || solveType == null
        || !SmartCubeManager.INSTANCE.isConnected()) {
      return;
    }
    if (solveType.isBlind()) {
      BlindSetupPrompt.askOnce(this, solveType);
    } else {
      PreferredMethodPrompt.askOnce(this);
    }
  }

  private void timerStarted() {
    setKeepScreenOn(true);
    showMenuButton(false);
    clearVerdict();
    hideStepBreakdown();
    applyFocus(true, standsInForDigits());
  }

  /** The model, plus the Bluetooth name that tells two cubes of one model apart. */
  private static String describeCube(DiscoveredCube cube) {
    if (cube == null) {
      return null;
    }
    String name = cube.getName();
    return name == null || name.equals(cube.getModelName())
        ? cube.getModelName() : cube.getModelName() + " (" + name + ")";
  }

  private void captureSolveDetails(long solveDuration) {
    lastSolveSteps = SolveStepConverter.toSolveSteps(solveController.getStepTimes());
    lastSolveMethod = solveController.getMethod();
    lastSolveStoppedStep = solveController.getStoppedStep();
    lastSolveMoves = solveController.getSolveMoves(); // captured before the early return: a solve with no breakdown still has moves
    lastSolveGyroTrack = solveController.getGyroTrack();
    lastSolveCube = describeCube(SmartCubeManager.INSTANCE.getConnectedDevice());
    if (solveType.hasSteps()) {
      showManualStepBreakdown();
      return;
    }
    if (lastSolveSteps.isEmpty()) {
      hideStepBreakdown();
      return;
    }
    List<SolveStep> breakdown = SolveBreakdown.withTail(lastSolveSteps, lastSolveStoppedStep,
        solveDuration, lastSolveMoves, lastSolveMethod);
    SolveSolution solution = SolveSolution.from(lastSolveMoves, breakdown, lastSolveMethod);
    List<SolveStep> shown = SolveBreakdown.withoutTail(breakdown);
    drawStepBar(shown, null, shown.size(),
        SolveStepBars.paledPauses(solution, breakdown, lastSolveMethod));
    solveStepBar.animateIn();
    showSolveStats(solution);
  }

  /**
   * On a solve type with its own steps, those steps are the breakdown: the bar draws them, under the
   * names they were given. The method's own steps are still recorded, but they say nothing this
   * screen is about — the user's split replaces them wherever the solve is shown.
   */
  private void showManualStepBreakdown() {
    List<SolveStep> steps = SolveBreakdown.fromStepTimes(stepsTimes.toArray(new Long[0]));
    if (steps.isEmpty()) { // the solve ended before a step was taken
      hideStepBreakdown();
      return;
    }
    drawStepBar(steps, stepNames(), steps.size(), Collections.<long[]>emptyList());
    solveStepBar.animateIn();
    // The steps were timed by tapping, so there are only moves to count when a cube drove them too;
    // with none, this hides itself and the bar stands alone.
    showSolveStats(SolveSolution.from(lastSolveMoves, steps, lastSolveMethod));
  }

  private String[] stepNames() {
    String[] names = new String[solveType.getSteps().length];
    for (int i = 0; i < names.length; i++) {
      names[i] = solveType.getSteps()[i].getName();
    }
    return names;
  }

  // Reveals the solve's move count and total turn rate under the bar when moves were recorded.
  private void showSolveStats(SolveSolution solution) {
    shownStats = solution.isEmpty() ? null : solveStats(solution);
    if (shownStats == null) {
      // The rule the resting screen reserves this line by. INVISIBLE whatever the solve type, one
      // no cube ever counts gained a blank line the moment a solve landed, shifting the block.
      tvSolveStats.setVisibility(solveType.hasSteps() && solveController.isCubeDriven() ? View.INVISIBLE : View.GONE);
      return;
    }
    tvSolveStats.setText(shownStats);
    tvSolveStats.setAlpha(0f);
    tvSolveStats.setVisibility(View.VISIBLE);
    tvSolveStats.animate().alpha(1f).setDuration(250);
  }

  private CharSequence solveStats(SolveSolution solution) {
    StringBuilder stats = new StringBuilder()
        .append(getString(R.string.breakdown_moves_count, solution.getMoveCount())).append(" · ")
        .append(getString(R.string.breakdown_tps, FormatterService.INSTANCE.formatTps(solution.getTps())));
    // A blind solve is executed as a run of algorithms, and how many it took is a number the solver
    // reads their solve by. A sighted method's parts are not that -- an F2L is four pairs by
    // definition, so counting them says nothing.
    if (lastSolveMethod == CubeMethod.BLIND && solution.getPartCount() > 0) {
      stats.append(" · ").append(getString(R.string.breakdown_algs, solution.getPartCount()));
    }
    return stats;
  }

  /**
   * Draws the bar, and remembers what it drew so a rotation can put the same thing back.
   *
   * @param doneCount how many of the steps are solved; the rest draw as the empty slots of a solve
   *     still running
   * @param pauses the stops to pale as thinking; empty for the user's own steps
   */
  private void drawStepBar(List<SolveStep> steps, String[] stepNames, int doneCount,
      List<long[]> pauses) {
    shownSteps = steps;
    shownStepNames = stepNames;
    shownDoneCount = doneCount;
    shownPauses = pauses;
    solveStepBar.setSteps(steps, stepNames, doneCount, pauses);
    solveStepBar.setVisibility(View.VISIBLE);
    // The legend can wrap to another row, so where the block is parked has to be read again.
    stepBreakdown.post(parkBreakdown);
  }

  private final Runnable parkBreakdown = new Runnable() {
    @Override
    public void run() {
      parkStepBreakdown();
    }
  };

  /**
   * Puts the breakdown back after the layout was rebuilt for a new orientation. Without this a
   * rotation mid-solve or after one leaves an empty legend where the solve's steps were.
   */
  private void restoreStepBreakdown() {
    if (shownSteps.isEmpty()) {
      reserveStepBreakdownSpace();
      return;
    }
    solveStepBar.setSteps(shownSteps, shownStepNames, shownDoneCount, shownPauses);
    solveStepBar.setVisibility(View.VISIBLE);
    if (shownStats != null) {
      tvSolveStats.setText(shownStats);
      tvSolveStats.setVisibility(View.VISIBLE);
    }
  }

  private void hideStepBreakdown() {
    finishedCfopBreakdown = false;
    updateStepBarAction();
    shownSteps = Collections.emptyList();
    shownStepNames = null;
    shownPauses = Collections.emptyList();
    shownStats = null;
    solveStepBar.setVisibility(breakdownRidesInGap() ? View.INVISIBLE : View.GONE);
    tvSolveStats.animate().cancel();
    // Only a cube counts moves. Leave the line out on ordinary taps and before smart results.
    boolean reserveStats = solveType.hasSteps() && solveController.isCubeDriven();
    if (reserveStats && tvSolveStats.length() == 0) {
      tvSolveStats.setText(" ");
    }
    tvSolveStats.setVisibility(reserveStats ? View.INVISIBLE : View.GONE);
  }

  /** Keep the bar's height reserved where it rides in the gap, so a solve never shifts the layout. */
  private void reserveStepBreakdownSpace() {
    if (solveStepBar.getVisibility() != View.VISIBLE) { // never hide the solve just finished
      hideStepBreakdown();
    }
  }

  /**
   * Custom steps reserve a legend for tap-by-tap progress. The smart cube's summary instead
   * occupies space only once a completed solve has a breakdown.
   */
  private boolean breakdownRidesInGap() {
    return solveType.hasSteps();
  }

  /**
   * A deleted solve takes its records with it: the panel goes and the cells it lit go back to
   * their normal colour. The refresh the deletion triggers is not allowed to announce a record
   * either, since dropping a bad solve can leave an average better than it was.
   */
  private void forgetRecordsOfDeletedSolve() {
    clearVerdict();
    skipRecordPanel = true;
  }

  private void clearVerdict() {
    tvVerdictChip.setVisibility(View.INVISIBLE);
  }

  private void timerStopped() {
    setKeepScreenOn(keepScreenOnWhenTimerOff);
    showMenuButton(true);
    applyFocus(false, false);
  }

  private void setKeepScreenOn(boolean keepOn) {
    layout.setKeepScreenOn(keepOn);
  }

  /**
   * @param showNotifications false while a deletion or a discard is settling, so nothing is announced
   * @param forNewSolve true only when a solve has just landed, which is when the verdict speaks
   */
  private void refreshAvgFields(boolean showNotifications, boolean forNewSolve) {
    renderCompactAverages();

    if (showNotifications && forNewSolve) {
      List<RecordInfo> records = new ArrayList<>();
      if (!solveType.hasSteps()) {
        recordIfImproved(records, getString(R.string.record_label_lifetime), 0,
            solveAverages.getBestOfLifetime(),
            prevSolveAverages == null ? null : prevSolveAverages.getBestOfLifetime());
        if (solveType.isBlind()) {
          recordIfImproved(records, getString(R.string.mo3_label), 1, solveAverages.getBestOf3(),
              prevSolveAverages == null ? null : prevSolveAverages.getBestOf3());
        } else {
          recordIfImproved(records, getString(R.string.ao5_label), 2, solveAverages.getBestOf5(),
              prevSolveAverages == null ? null : prevSolveAverages.getBestOf5());
          recordIfImproved(records, getString(R.string.ao12_label), 3, solveAverages.getBestOf12(),
              prevSolveAverages == null ? null : prevSolveAverages.getBestOf12());
          recordIfImproved(records, getString(R.string.ao50_label), 4, solveAverages.getBestOf50(),
              prevSolveAverages == null ? null : prevSolveAverages.getBestOf50());
          recordIfImproved(records, getString(R.string.ao100_label), 5, solveAverages.getBestOf100(),
              prevSolveAverages == null ? null : prevSolveAverages.getBestOf100());
        }
      }
      List<RecordInfo> toNotify = filterRecordsForNotification(records);
      showVerdict(toNotify);
      celebratePbIfAny(toNotify);
    }
  }

  // Confetti for an actual personal best only (the lifetime best single, never an average), and
  // only among the records the notification setting lets through — so "never notify" stays quiet.
  private void celebratePbIfAny(List<RecordInfo> records) {
    if (particleView == null) {
      return;
    }
    for (RecordInfo r : records) {
      if (r.isPB) {
        particleView.burst();
        return;
      }
    }
  }

  // Applies the "New record announcement" setting: ANY passes every record, PB_ONLY only the
  // lifetime best single, NEVER none. Gates the chip, the lit tile and the confetti, not the flash.
  private List<RecordInfo> filterRecordsForNotification(List<RecordInfo> records) {
    switch (Options.INSTANCE.getRecordNotificationMode()) {
      case NEVER:
        return new ArrayList<RecordInfo>();
      case PB_ONLY:
        List<RecordInfo> pbOnly = new ArrayList<RecordInfo>();
        for (RecordInfo r : records) {
          if (r.isPB) {
            pbOnly.add(r);
          }
        }
        return pbOnly;
      default:
        return records;
    }
  }

  private void renderCompactAverages() {
    SolveAverages stats = solveAverages == null ? new SolveAverages() : solveAverages;
    boolean smartCube = solveController.isCubeDriven();
    findViewById(R.id.timerSummaryStats).setVisibility(smartCube ? View.GONE : View.VISIBLE);
    stepSplits.setVisibility(smartCube ? View.VISIBLE : View.GONE);
    if (smartCube) {
      CubeMethod method = SolveTypeMethod.of(solveType);
      if (splitColumnsMethod != method) {
        stepSplits.setStepNames(smartCubePhaseNames(method), SolveStepBars.stepColors(this,
            lightTimer ? R.array.timer_light_step_colors : R.array.solve_step_colors));
        splitColumnsMethod = method;
      }
      SolveAverages splits = stats.getSmartCubeSplits(method);
      stepSplits.setAverages(splits == null ? new SolveAverages() : splits);
      return;
    }
    boolean blind = solveType.isBlind();
    setTimerStat(R.id.tvTimerShort, blind ? R.string.mo3_label : R.string.ao5_label,
        blind ? stats.getMeanOf3() : stats.getAvgOf5());
    setTimerStat(R.id.tvTimerTwelve, R.string.ao12_label, stats.getAvgOf12());
    setTimerStat(R.id.tvTimerFifty, R.string.ao50_label, stats.getAvgOf50());
    setTimerStat(R.id.tvTimerHundred, R.string.ao100_label, stats.getAvgOf100());
    setTimerStat(R.id.tvTimerMean, R.string.timer_mean, stats.getAvgOfLifetime());
    setTimerStat(R.id.tvTimerBest, R.string.timer_best, stats.getBestOfLifetime());
    setTimerStat(R.id.tvTimerWorst, R.string.timer_worst, stats.getWorstOfLifetime());
    ((TextView) findViewById(R.id.tvTimerCount)).setText(getString(R.string.timer_compact_average,
        getString(R.string.timer_count), String.valueOf(historySolvesCount)));
  }

  private String[] smartCubePhaseNames(CubeMethod method) {
    StepDetector detector;
    switch (method) {
      case BLIND:
        detector = new BlindStepDetector();
        break;
      case ROUX:
        detector = new RouxStepDetector();
        break;
      case LBL:
        detector = new LblStepDetector();
        break;
      default:
        detector = new CFOPStepDetector();
    }
    String[] names = new String[detector.stepCount()];
    for (int i = 0; i < names.length; i++) {
      names[i] = detector.stepName(i).toUpperCase(java.util.Locale.ROOT);
    }
    return names;
  }

  private void setTimerStat(int viewId, int label, Long value) {
    ((TextView) findViewById(viewId)).setText(formatCompactAverage(label, value));
  }

  private String formatCompactAverage(int label, Long value) {
    return getString(R.string.timer_compact_average, getString(label),
        FormatterService.INSTANCE.formatSolveTime(value, "—"));
  }

  private void recordIfImproved(List<RecordInfo> records, String label, int priority,
      Long value, Long previousValue) {
    if (historySolvesCount > MIN_TIMES_FOR_RECORD_NOTIFICATION && previousValue != null
        && value != null && value < previousValue) {
      records.add(new RecordInfo(label, value, previousValue, priority, priority == 0));
    }
  }

  private void showVerdict(List<RecordInfo> records) {
    Collections.sort(records, new Comparator<RecordInfo>() {
      @Override
      public int compare(RecordInfo a, RecordInfo b) {
        return Integer.compare(a.priority, b.priority);
      }
    });
    // Explain an automatic mark before announcing a record.
    if (autoPenaltyReason != null && lastSolveTime != null
        && (lastSolveTime.isDNF() || lastSolveTime.isPlusTwo())) {
      showVerdictChip(autoPenaltyReason, timerColor(R.attr.timerDangerInk));
      return;
    }
    RecordInfo best = records.isEmpty() ? null : records.get(0);
    if (best != null && best.isPB) { // gold is for a lifetime best alone, or it stops meaning anything
      showVerdictChip(getString(R.string.verdict_personal_best, recordBeat(best), recordPrevious(best)), timerColor(R.attr.timerWarningInk));
      tvTimer.setTextColor(timerColor(R.attr.timerWarningInk));
      return;
    }
    // Use the same rank-first ordering as the solve details.
    if (solveAverages != null && RankVerdict.isNotable(solveAverages.getRank(), solveAverages.getRankedCount())) {
      showVerdictChip(RankVerdict.text(this, solveAverages.getRank()), timerColor(R.attr.timerAccentInk));
      return;
    }
    if (best != null) {
      showVerdictChip(getString(R.string.verdict_record, best.label, recordBeat(best), recordPrevious(best)), timerColor(R.attr.timerReadyInk));
      return;
    }
    // The timer itself reads DNF, so a chip saying it again is the same word twice. It returns
    // rather than falling through: a DNF is the session's worst, and that is not the news.
    if (lastSolveTime != null && lastSolveTime.isDNF()) {
      tvVerdictChip.setVisibility(View.INVISIBLE);
      return;
    }
    if (isWindowExtreme(true)) {
      showVerdictChip(getString(R.string.verdict_window_best, windowSize()) + againstAverage(), timerColor(R.attr.timerReadyInk));
      return;
    }
    if (isWindowExtreme(false)) {
      showVerdictChip(getString(R.string.verdict_window_worst, windowSize()) + againstAverage(), timerColor(R.attr.timerDangerInk));
      return;
    }
    tvVerdictChip.setVisibility(View.INVISIBLE);
  }

  private String recordBeat(RecordInfo record) {
    return FormatterService.INSTANCE.formatSolveTime(record.previous - record.value);
  }

  private String recordPrevious(RecordInfo record) {
    return FormatterService.INSTANCE.formatSolveTime(record.previous);
  }

  /**
   * Whether the solve just finished is the best or worst of the recent window.
   * Under five successes the window is asked nothing: among three or four times almost every solve
   * is an extreme, and a chip that fires that often is not news. Nor is a solve type timed in steps,
   * whose session is never loaded, so what it holds is only this sitting.
   */
  private boolean isWindowExtreme(boolean best) {
    if (cubeSession == null || solveType.hasSteps()
        || cubeSession.getSuccesses().size() < MIN_WINDOW_SUCCESSES_FOR_VERDICT) {
      return false;
    }
    boolean blind = solveType.isBlind();
    return (best ? cubeSession.getBestTimeInd(blind) : cubeSession.getWorstTimeInd(blind)) == 0;
  }

  /** The same count the bars are headed with, so the chip names what is drawn under it. */
  private int windowSize() {
    return (cubeSession == null) ? 0 : cubeSession.getTimes().size();
  }

  /** How the solve sat against the Ao12, which is the line the bars below draw. */
  private String againstAverage() {
    Long average = (solveAverages == null) ? null : solveAverages.getAvgOf12();
    if (average == null || average <= 0 || lastSolveTime == null || lastSolveTime.getTime() <= 0) {
      return "";
    }
    long delta = lastSolveTime.getTime() - average;
    String amount = FormatterService.INSTANCE.formatSolveTime(Math.abs(delta));
    return " · " + getString(
        delta < 0 ? R.string.verdict_under_average : R.string.verdict_over_average, amount);
  }

  private void showVerdictChip(CharSequence text, int color) {
    tvVerdictChip.setText(text);
    tvVerdictChip.setTextColor(color);
    tvVerdictChip.setBackgroundTintList(ColorStateList.valueOf(color));
    tvVerdictChip.setVisibility(View.VISIBLE);
    EnterAnimation.stagger(tvVerdictChip); // it arrives with the screen rather than appearing in it
  }

  private static class RecordInfo {
    final String label;
    final long value;
    final long previous;
    final int priority; // lower = shown first
    final boolean isPB; // true for the lifetime best single (PB), false for average records

    RecordInfo(String label, long value, long previous, int priority, boolean isPB) {
      this.label = label;
      this.value = value;
      this.previous = previous;
      this.priority = priority;
      this.isPB = isPB;
    }
  }

  private boolean onTouchEvent(int parMotionEventAction) {
    if (currentScramble == null) {
      // don't allow to do anything if there is no scramble (can happen for special scramble types when scrambles are not yet generated)
      return false;
    }

    // A followed smart-cube scramble starts on the first solve turn. Keep manual stops
    // and the separate split timer available, but don't arm a second start from the screen.
    if (timerState != TimerState.RUNNING && !solveType.hasSteps() && solveController.ownsTimerStart()) {
      cancelSurfacePress();
      return false;
    }

    // change bg color
    if (parMotionEventAction == MotionEvent.ACTION_DOWN) {
      if (System.currentTimeMillis() - lastTimerStopTs >= STOP_START_DELAY) {
        surfacePressed = true;
        applyGround();
      } else {
        return false; // to avoid receiving the ACTION_UP
      }
    } else if (parMotionEventAction == MotionEvent.ACTION_CANCEL) {
      cancelSurfacePress();
    } else if (parMotionEventAction == MotionEvent.ACTION_UP) {
      surfacePressed = false;
      applyGround();
      if (ignoreActionUp) {
        ignoreActionUp = false;
        return true;
      }
    }
    // handle timer start/stop
    if (timerState == TimerState.RUNNING && parMotionEventAction == MotionEvent.ACTION_DOWN) {
      if (solveType.hasSteps()) {
        nextSolveStep();
        if (stepsTimes.size() == solveType.getSteps().length) {
          stopTimer(true);
        }
      } else {
        stopTimer(true);
      }
      ignoreActionUp = true; // to avoid starting timer again when releasing
    } else if (!solveType.hasInspection()) {
      if (parMotionEventAction == MotionEvent.ACTION_UP) {
        // the solve type inspects before nothing: a release starts the solve straight away
        startTimer();
      }
    } else if (inspectionMode == InspectionMode.HOLD_AND_RELEASE) {
      if (timerState == TimerState.STOPPED && parMotionEventAction == MotionEvent.ACTION_DOWN) {
        startInspectionTimer();
      } else if (timerState == TimerState.INSPECTING && parMotionEventAction == MotionEvent.ACTION_UP) {
        stopInspectionTimer();
        startTimer();
      }
    } else if (inspectionMode == InspectionMode.AUTOMATIC) {
      if (timerState == TimerState.STOPPED && parMotionEventAction == MotionEvent.ACTION_UP) {
        startInspectionTimer();
      } else if (timerState == TimerState.INSPECTING && parMotionEventAction == MotionEvent.ACTION_UP) {
        stopInspectionTimer();
        startTimer();
      }
    } else if (inspectionMode == InspectionMode.OFFICIAL) {
      if (parMotionEventAction == MotionEvent.ACTION_DOWN && ignoreActionUp) {
        ignoreActionUp = false;
      }
      if (timerState == TimerState.STOPPED && parMotionEventAction == MotionEvent.ACTION_UP && inspectionTime > 0) {
        startInspectionTimer();
      } else if (timerState == TimerState.INSPECTING || inspectionTime == 0) {
        synchronized (holdToStartTimerSync) {
          if (parMotionEventAction == KeyEvent.ACTION_DOWN) {
            startHoldToStartTimer();
          } else if (parMotionEventAction == MotionEvent.ACTION_UP) {
            stopHoldToStartTimer();
            if (holdToStartTs > 0 && System.currentTimeMillis() - holdToStartTs > HOLD_TO_START_MIN_DURATION) {
              stopInspectionTimer();
              startTimer();
              setDefaultBannerText();
            } else {
              setDefaultBannerText(); // still inspecting, and the ring is what says so
            }
            holdToStartTs = 0;
          }
        }
      }
    }
    return true;
  }

  private void cancelSurfacePress() {
    if (surfacePressed) {
      surfacePressed = false;
      applyGround();
    }
    synchronized (holdToStartTimerSync) {
      if (holdToStartTimer != null || holdToStartTs > 0) {
        stopHoldToStartTimer();
        holdToStartTs = 0;
        setDefaultBannerText();
      }
    }
  }

  private class SolveAverageCallback extends DataCallback<SolveAverages> {
    @Override
    public synchronized void onData(final SolveAverages data) {
      runOnUiThread(new Runnable() {
        @Override
        public void run() {
          prevSolveAverages = solveAverages;
          solveAverages = data;
          // Read before the discard below, which sets the flag again for the refresh its own delete triggers.
          boolean showNotifications = !skipRecordPanel;
          skipRecordPanel = false;
          if (data.getSolveTime() != null) { // a plain averages refresh carries no solve; keep the one we have
            setLastSolveTime(data.getSolveTime());
            if (discardWhenSaved) { // the solve the user already chose to discard has now been saved
              discardWhenSaved = false;
              deleteLastSolve();
            }
          }
          boolean hintDue = lastSolveHintDue && data.getSolveTime() != null;
          if (data.getSolveTime() != null) {
            lastSolveHintDue = false;
          }
          if (fastSolvePending && data.getSolveTime() != null) {
            fastSolvePending = false;
            confirmFastSolve(); // the fields refresh with the answer, so nothing is lit before it
          } else {
            refreshAvgFields(showNotifications, data.getSolveTime() != null);
            // Not over a question about the solve: the next cube solve gets the hint instead.
            if (hintDue && showNotifications && lastSolveTime != null) {
              showLastSolveHint();
            }
          }
        }
      });
    }
  }

  private OnTouchListener layoutTouchListener = new OnTouchListener() {
    @Override
    public boolean onTouch(View view, MotionEvent motionEvent) {
      return onTouchEvent(motionEvent.getAction());
    }
  };

}
