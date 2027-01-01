package com.cube.nanotimer.util.view;

import android.widget.TextView;
import com.cube.nanotimer.R;
import com.cube.nanotimer.cube.ScrambleFollowProgress;
import com.cube.nanotimer.cube.ScrambleFollower;
import com.cube.nanotimer.util.ScrambleFormatterService;
import com.cube.nanotimer.vo.CubeType;

/**
 * A scramble shown as a smart cube follows it: done moves grey, the next one yellow and grown, a
 * half turn a quarter in shown as its quarter left, and the undo once the cube strays. One piece so
 * the timer and the first-pair drill show a followed scramble the same way.
 */
public class FollowedScramble {

  public record Palette(int pending, int muted, int next, int undo) {}

  private final TextView textView;
  private final ScrambleFollowAnimator animator;
  private final HalfTurnHint halfTurnHint;
  private final Palette palette;

  /** @param rerender the owner's render, run once more when a half turn's hint is due */
  public FollowedScramble(TextView textView, Runnable rerender) {
    this(textView, rerender, null);
  }

  public FollowedScramble(TextView textView, Runnable rerender, Palette palette) {
    this.textView = textView;
    animator = palette == null ? new ScrambleFollowAnimator(textView)
        : new ScrambleFollowAnimator(textView, palette.next(), palette.muted());
    halfTurnHint = new HalfTurnHint(textView, rerender);
    this.palette = palette;
  }

  /** The scramble as far as the cube has followed it, or the moves that undo a stray. */
  public void show(String[] scramble, ScrambleFollowProgress progress, CubeType cubeType,
      int orientation) {
    if (progress.isWrong()) {
      animator.reset();
      String header = textView.getContext().getString(R.string.smart_cube_undo);
      textView.setText(palette == null
          ? ScrambleFormatterService.INSTANCE.formatReverseMoves(header, progress.getReverseMoves())
          : ScrambleFormatterService.INSTANCE.formatReverseMoves(header, progress.getReverseMoves(),
              palette.muted(), palette.undo()));
      return;
    }
    // The animator owns the per-move zoom; it sets the (already coloured) progress text itself.
    int doneCount = progress.getDoneCount();
    int halfLeft = progress.getHalfTurnLeft();
    boolean hint = halfTurnHint.ready(halfLeft == 0 ? null : doneCount + ":" + halfLeft);
    String[] shown = ScrambleFollower.withHalfTurnLeft(scramble, doneCount, hint ? halfLeft : 0);
    animator.show(palette == null
        ? ScrambleFormatterService.INSTANCE.formatScrambleWithProgress(shown, cubeType, orientation, doneCount)
        : ScrambleFormatterService.INSTANCE.formatScrambleWithProgress(shown, cubeType, orientation, doneCount,
            palette.muted(), palette.next(), palette.pending()), doneCount);
  }

  /** Anything but a followed scramble, which ends the follow's animation. */
  public void showText(CharSequence text) {
    animator.reset();
    textView.setText(text);
  }

  public void showText(int textRes) {
    showText(textView.getContext().getText(textRes));
  }
}
