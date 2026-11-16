package com.darktile.openhubx.util;

import android.content.Context;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.darktile.openhubx.R;

import java.util.Date;
import java.util.Locale;

/** Colour, label and duration text for Actions runs, jobs and steps. */
public final class ActionsStatus {

    private ActionsStatus() {}

    @ColorRes
    public static int colorRes(@Nullable String status, @Nullable String conclusion) {
        if (!"completed".equals(status)) return R.color.material_amber_700;
        if (conclusion == null) return R.color.material_grey_500;
        switch (conclusion) {
            case "success": return R.color.material_green_600;
            case "failure":
            case "timed_out":
            case "startup_failure": return R.color.material_red_600;
            case "action_required": return R.color.material_amber_700;
            default: return R.color.material_grey_500;
        }
    }

    /** "success", "in progress", "timed out", ... */
    @NonNull
    public static String label(@Nullable String status, @Nullable String conclusion) {
        String s = "completed".equals(status) && conclusion != null ? conclusion : status;
        return s == null ? "" : s.replace('_', ' ');
    }

    /** Sets a coloured dot that shows the state at a glance. */
    public static void bindDot(@NonNull TextView dot, @Nullable String status,
                               @Nullable String conclusion) {
        dot.setText("\u25CF");
        dot.setTextColor(ContextCompat.getColor(dot.getContext(), colorRes(status, conclusion)));
        dot.setContentDescription(label(status, conclusion));
    }

    /** "1m 23s", or "" when the start is unknown. Runs still going count up to now. */
    @NonNull
    public static String duration(@Nullable Date start, @Nullable Date end) {
        if (start == null) return "";
        long ms = (end == null ? System.currentTimeMillis() : end.getTime()) - start.getTime();
        long s = Math.max(0, ms / 1000);
        if (s < 60) return String.format(Locale.getDefault(), "%ds", s);
        if (s < 3600) return String.format(Locale.getDefault(), "%dm %ds", s / 60, s % 60);
        return String.format(Locale.getDefault(), "%dh %dm", s / 3600, (s % 3600) / 60);
    }

    @NonNull
    public static String timeAgo(@NonNull Context context, @Nullable Date date) {
        return date == null ? "" : StringUtils.getNewsTimeStr(context, date);
    }
}
