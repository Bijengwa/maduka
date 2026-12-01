package com.maduka.rentmanager.ui.common;

import android.animation.ObjectAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.maduka.rentmanager.R;

/** Short, native-feeling motion. Durations stay under a third of a second. */
public final class Motion {
    private Motion() {}

    public static void shake(View view) {
        if (view == null) return;
        view.animate().cancel();
        float distance = 7f * view.getResources().getDisplayMetrics().density;
        ObjectAnimator anim = ObjectAnimator.ofFloat(view, View.TRANSLATION_X,
                0f, distance, -distance, distance * 0.65f, -distance * 0.65f, 0f);
        anim.setDuration(320);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    /** Fade/slide a banner in. Repeating a visible banner pulses it so a second failure is obvious. */
    public static void reveal(View view) {
        if (view == null) return;
        int gen = nextGen(view);
        view.animate().cancel();
        float offset = 8f * view.getResources().getDisplayMetrics().density;
        if (view.getVisibility() == View.VISIBLE) {
            view.setTranslationY(0f);
            view.setAlpha(0.45f);
            view.animate().alpha(1f).setDuration(160).withEndAction(() -> finishReveal(view, gen)).start();
            return;
        }
        view.setVisibility(View.VISIBLE);
        view.setAlpha(0f);
        view.setTranslationY(-offset);
        view.animate().alpha(1f).translationY(0f).setDuration(180)
                .withEndAction(() -> finishReveal(view, gen)).start();
    }

    public static void hide(View view) {
        if (view == null || view.getVisibility() != View.VISIBLE) return;
        int gen = nextGen(view);
        view.animate().cancel();
        view.animate().alpha(0f).setDuration(120).withEndAction(() -> {
            if (!Integer.valueOf(gen).equals(view.getTag(R.id.tag_motion_gen))) return;
            view.setVisibility(View.GONE);
            view.setAlpha(1f);
            view.setTranslationY(0f);
        }).start();
    }

    private static void finishReveal(View view, int gen) {
        if (!Integer.valueOf(gen).equals(view.getTag(R.id.tag_motion_gen))) return;
        view.setAlpha(1f);
        view.setTranslationY(0f);
    }

    private static int nextGen(View view) {
        Object current = view.getTag(R.id.tag_motion_gen);
        int next = (current instanceof Integer ? (Integer) current : 0) + 1;
        view.setTag(R.id.tag_motion_gen, next);
        return next;
    }

    /** Filter chips: swap the pill and give the newly selected one a quick settle. */
    public static void styleChip(TextView chip, boolean selected) {
        boolean wasSelected = Boolean.TRUE.equals(chip.getTag(R.id.tag_chip_selected));
        chip.setTag(R.id.tag_chip_selected, selected);
        chip.setBackgroundResource(selected ? R.drawable.shape_pill_selected : R.drawable.shape_pill_unselected);
        chip.setTextColor(ContextCompat.getColor(chip.getContext(),
                selected ? R.color.md_accent_300 : R.color.md_neutral_500));
        if (selected && !wasSelected) {
            chip.animate().cancel();
            chip.setScaleX(0.94f);
            chip.setScaleY(0.94f);
            chip.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
        }
    }

    public static void staggerIn(ViewGroup group) {
        float offset = 8f * group.getResources().getDisplayMetrics().density;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(offset);
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(36L * i)
                    .setDuration(180)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }
}
