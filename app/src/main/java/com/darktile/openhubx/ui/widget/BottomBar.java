package com.darktile.openhubx.ui.widget;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.coordinatorlayout.widget.CoordinatorLayout;

import com.darktile.openhubx.R;
import com.darktile.openhubx.ui.activity.MainActivity;
import com.darktile.openhubx.ui.activity.SearchActivity;

/**
 * The main page's pill bar on other pages. It hides on scroll down and shows on scroll up.
 * Search opens here; Profile, Discover and More go back to the main page with that card open.
 */
public final class BottomBar {

    private BottomBar() {}

    /** Adds the bar to the CoordinatorLayout that holds the page's view_pager or container. */
    public static void attach(@NonNull Activity activity) {
        CoordinatorLayout parent = contentCoordinator(activity);
        if (parent == null || parent.findViewById(R.id.bn_bar) != null) return;
        View bar = activity.getLayoutInflater().inflate(R.layout.layout_bn_bar, parent, false);
        CoordinatorLayout.LayoutParams lp = new CoordinatorLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.bottomMargin = activity.getResources().getDimensionPixelSize(R.dimen.bn_bar_margin_bottom);
        lp.setBehavior(new com.google.android.material.behavior.HideBottomViewOnScrollBehavior<>());
        parent.addView(bar, lp);
        wire(activity, bar);
    }

    /** Sets the bar's taps. */
    public static void wire(@NonNull Activity activity, @NonNull View bar) {
        bar.findViewById(R.id.bn_search).setOnClickListener(v -> SearchActivity.show(activity));
        for (int id : new int[]{R.id.bn_profile, R.id.bn_discover, R.id.bn_more}) {
            bar.findViewById(id).setOnClickListener(v -> MainActivity.showBottomBarButton(activity, id));
        }
    }

    private static CoordinatorLayout contentCoordinator(Activity activity) {
        View content = activity.findViewById(R.id.view_pager);
        if (content == null) content = activity.findViewById(R.id.container);
        ViewParent p = content == null ? null : content.getParent();
        return p instanceof CoordinatorLayout ? (CoordinatorLayout) p : null;
    }
}
