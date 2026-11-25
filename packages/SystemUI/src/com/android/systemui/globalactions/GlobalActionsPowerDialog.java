/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.systemui.globalactions;

import android.annotation.NonNull;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
import android.view.CrossWindowBlurListeners;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ListAdapter;

import com.android.systemui.statusbar.BlurUtils;

import androidx.constraintlayout.helper.widget.Flow;
import androidx.constraintlayout.widget.ConstraintLayout;

/**
 * Creates a customized Dialog for displaying the Shut Down and Restart actions.
 */
public class GlobalActionsPowerDialog {

    /**
     * Create a dialog for displaying Shut Down and Restart actions.
     */
    public static Dialog create(@NonNull Context context, ListAdapter adapter, BlurUtils blurUtils,
            int powerMenuStyle) {
        boolean isFullscreen = powerMenuStyle == 1;

        ViewGroup listView = (ViewGroup) LayoutInflater.from(context).inflate(
                com.android.systemui.res.R.layout.global_actions_power_dialog_flow, null);

        Flow flow = listView.findViewById(com.android.systemui.res.R.id.power_flow);

        for (int i = 0; i < adapter.getCount(); i++) {
            View action = adapter.getView(i, null, listView);
            action.setId(View.generateViewId());
            listView.addView(action);
            flow.addView(action);
        }

        Resources res = context.getResources();

        int nElementsWrap = res.getInteger(
                com.android.systemui.res.R.integer.power_menu_lite_max_columns);
        int nChildren = listView.getChildCount() - 1; // don't count flow element

        // Avoid having just one action on the last row if there are more than 2 columns because
        // it looks unbalanced. Instead, bring the column size down to balance better.
        if (nChildren == nElementsWrap + 1 && nElementsWrap > 2) {
            nElementsWrap -= 1;
        }
        flow.setMaxElementsWrap(nElementsWrap);

        // Make the dialog wide enough to fit a full row, as the dialog theme only gives it a
        // fraction of the screen width
        int columns = Math.min(nElementsWrap, nChildren);
        if (columns > 0) {
            int itemWidth = 0;
            for (int i = 0; i < listView.getChildCount(); i++) {
                View child = listView.getChildAt(i);
                if (child == flow) {
                    continue;
                }
                child.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
                itemWidth = Math.max(itemWidth, child.getMeasuredWidth());
            }
            int gap = res.getDimensionPixelSize(
                    com.android.systemui.res.R.dimen.global_actions_lite_padding);
            ((ConstraintLayout) listView).setMinWidth(columns * itemWidth + (columns - 1) * gap
                    + listView.getPaddingLeft() + listView.getPaddingRight());
        }

        if (isFullscreen) {
            listView.setBackground(null);
            int fullscreenPadding = res.getDimensionPixelSize(
                    com.android.systemui.res.R.dimen.global_actions_fullscreen_padding);
            listView.setPadding(fullscreenPadding, fullscreenPadding,
                    fullscreenPadding, fullscreenPadding);
            int fullscreenGap = res.getDimensionPixelSize(
                    com.android.systemui.res.R.dimen.global_actions_fullscreen_gap);
            flow.setHorizontalGap(fullscreenGap);
            flow.setVerticalGap(fullscreenGap);
        }

        Dialog dialog;
        if (isFullscreen) {
            dialog = new Dialog(context,
                    com.android.systemui.res.R.style.Theme_SystemUI_Dialog_GlobalActionsLite) {
                @Override
                public boolean dispatchTouchEvent(MotionEvent event) {
                    if (event.getAction() == MotionEvent.ACTION_DOWN) {
                        View content = findViewById(com.android.systemui.res.R.id.power_actions_container);
                        if (content != null) {
                            boolean hitChild = false;
                            for (int i = 0; i < ((ViewGroup) content).getChildCount(); i++) {
                                View child = ((ViewGroup) content).getChildAt(i);
                                if (child instanceof Flow) continue;
                                Rect rect = new Rect();
                                if (child.getGlobalVisibleRect(rect)
                                        && rect.contains((int) event.getRawX(), (int) event.getRawY())) {
                                    hitChild = true;
                                    break;
                                }
                            }
                            if (!hitChild) {
                                dismiss();
                                return true;
                            }
                        }
                    }
                    return super.dispatchTouchEvent(event);
                }
            };
        } else {
            dialog = new Dialog(context,
                    com.android.systemui.res.R.style.Theme_SystemUI_Dialog_GlobalActionsLite);
        }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(listView);

        Window window = dialog.getWindow();
        window.setType(WindowManager.LayoutParams.TYPE_VOLUME_OVERLAY);
        window.setTitle(""); // prevent Talkback from speaking first item name twice
        if (isFullscreen) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
            window.setGravity(Gravity.CENTER);
        } else {
            window.setBackgroundDrawable(res.getDrawable(
                    com.android.systemui.res.R.drawable.global_actions_lite_background,
                    context.getTheme()));
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        if (blurUtils.supportsBlursOnWindows()) {
            // Enable blur behind
            // Enable dim behind since we are setting some amount dim for the blur.
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            // Set blur behind radius
            int blurBehindRadius = context.getResources()
                    .getDimensionPixelSize(com.android.systemui.res.R.dimen.max_window_blur_radius);
            window.getAttributes().setBlurBehindRadius(blurBehindRadius);
            window.setDimAmount(0.54f);
        } else {
            window.setDimAmount(0.88f);
        }

        return dialog;
    }
}
