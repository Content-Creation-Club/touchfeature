// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.net.Uri;
import android.os.Bundle;

import com.android.settingslib.drawer.DynamicSummary;
import com.android.settingslib.drawer.EntriesProvider;
import com.android.settingslib.drawer.EntryController;

import java.util.List;

/** Show the chosen base values, even when a temporary request is active. */
public final class TouchSettingsProvider extends EntriesProvider {
    static final Uri URI = Uri.parse("content://me.sandai.touchfeature.settings");

    @Override protected List<? extends EntryController> createEntryControllers() {
        return List.of(new Entry());
    }

    private final class Entry extends EntryController implements DynamicSummary {
        @Override public String getKey() { return "touch_controls"; }

        @Override protected MetaData getMetaData() {
            return new MetaData("com.android.settings.category.ia.display").setTitle(R.string.touch_title);
        }

        @Override public String getDynamicSummary() {
            Bundle base = TouchSession.settings(TouchSession.getService());
            if (base.isEmpty()) return null;
            int edge = base.getInt(ITouchFeatureService.EDGE_KEY);
            int hz = base.getInt(ITouchFeatureService.RATE_KEY);
            return hz == 0 ? getContext().getString(R.string.touch_summary, edge)
                    : getContext().getString(R.string.touch_rate_summary, edge, hz);
        }
    }
}
