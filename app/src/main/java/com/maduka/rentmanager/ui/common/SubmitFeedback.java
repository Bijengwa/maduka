package com.maduka.rentmanager.ui.common;

import android.app.Activity;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.Button;

import androidx.core.content.ContextCompat;

import com.maduka.rentmanager.R;

/** Loading, success, and failure treatment for a primary submit button. */
public final class SubmitFeedback {
    private static final long SUCCESS_HOLD_MS = 800;

    private SubmitFeedback() {}

    public static void setBusy(Button button, boolean busy) {
        if (button == null) return;
        if (busy) {
            if (button.getTag(R.id.tag_button_label) == null) {
                button.setTag(R.id.tag_button_label, button.getText().toString());
            }
            Drawable spinner = ContextCompat.getDrawable(button.getContext(), R.drawable.avd_busy);
            if (spinner != null) {
                spinner = spinner.mutate();
                int size = Math.round(16f * button.getResources().getDisplayMetrics().density);
                spinner.setBounds(0, 0, size, size);
                button.setCompoundDrawablesRelative(spinner, null, null, null);
                button.setCompoundDrawablePadding(Math.round(8f * button.getResources().getDisplayMetrics().density));
                if (spinner instanceof Animatable) ((Animatable) spinner).start();
            }
            button.setText(R.string.action_working);
            button.setEnabled(false);
            button.setAlpha(0.72f);
        } else {
            Object label = button.getTag(R.id.tag_button_label);
            if (label != null) button.setText(label.toString());
            button.setTag(R.id.tag_button_label, null);
            button.setCompoundDrawablesRelative(null, null, null, null);
            button.setEnabled(true);
            button.setAlpha(1f);
        }
    }

    public static void invalid(Activity activity, View anchor, String message) {
        Motion.shake(anchor);
        MadukaToast.show(activity, message, MadukaToast.Kind.BAD);
    }

    public static void fail(Activity activity, Button button, View anchor, String message) {
        setBusy(button, false);
        Motion.shake(anchor != null ? anchor : button);
        MadukaToast.show(activity, message, MadukaToast.Kind.BAD);
    }

    public static void succeed(Activity activity, Button button, String message, Runnable after) {
        if (button != null) {
            button.setCompoundDrawablesRelative(null, null, null, null);
            button.setEnabled(false);
            button.setAlpha(1f);
            button.setText(message);
        }
        MadukaToast.show(activity, message, MadukaToast.Kind.OK);
        if (after == null) return;
        View postTarget = button != null ? button : activity.findViewById(android.R.id.content);
        if (postTarget == null) {
            after.run();
            return;
        }
        postTarget.postDelayed(() -> {
            if (!activity.isFinishing()) after.run();
        }, SUCCESS_HOLD_MS);
    }
}
