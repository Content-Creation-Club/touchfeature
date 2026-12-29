// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteCallback;
import android.os.RemoteException;
import android.widget.Toast;

import androidx.preference.PreferenceCategory;
import androidx.preference.SeekBarPreference;

import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;
import com.android.settingslib.widget.SelectorWithWidgetPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TouchSettings extends CollapsingToolbarBaseActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.touch_title);
        if (state == null) getSupportFragmentManager().beginTransaction()
                .replace(com.android.settingslib.collapsingtoolbar.R.id.content_frame, new Controls())
                .commit();
    }

    public static final class Controls extends SettingsBasePreferenceFragment {
        private final Map<Integer, SelectorWithWidgetPreference> rates = new LinkedHashMap<>();
        private ITouchFeatureService service;
        private SeekBarPreference edge;

        @Override public void onCreatePreferences(Bundle state, String root) {
            Context context = requireContext();
            service = TouchSession.getService();
            if (service == null) {
                Toast.makeText(context, R.string.touch_error, Toast.LENGTH_SHORT).show();
                requireActivity().finish();
                return;
            }
            Bundle base = TouchSession.settings(service);
            var screen = getPreferenceManager().createPreferenceScreen(context);
            setPreferenceScreen(screen);

            edge = new SeekBarPreference(context);
            edge.setPersistent(false);
            edge.setTitle(R.string.touch_edge);
            edge.setMax(3);
            edge.setShowSeekBarValue(true);
            edge.setOnPreferenceChangeListener((p, value) -> {
                select(ITouchFeatureService.EDGE_KEY, (int) value);
                return false;
            });
            screen.addPreference(edge);

            if (base.getBoolean(ITouchFeatureService.MANUAL_SAMPLING)) {
                var group = new PreferenceCategory(context);
                group.setTitle(R.string.touch_sampling_rate);
                screen.addPreference(group);
                addRate(group, 0, R.string.touch_auto, R.string.touch_auto_summary);
                addRate(group, 240, R.string.touch_high, R.string.touch_high_summary);
                addRate(group, base.getInt(ITouchFeatureService.SUPER_HZ),
                        R.string.touch_ultra, R.string.touch_ultra_summary);
            }
            refresh(base);
        }

        private void addRate(PreferenceCategory group, int hz, int title, int summary) {
            var option = new SelectorWithWidgetPreference(requireContext());
            option.setPersistent(false);
            option.setTitle(getString(title, hz));
            option.setSummary(getString(summary, hz));
            option.setOnClickListener(item -> {
                if (!item.isChecked()) select(ITouchFeatureService.RATE_KEY, hz);
            });
            rates.put(hz, option);
            group.addPreference(option);
        }

        private void select(String key, int value) {
            getPreferenceScreen().setEnabled(false);
            var resolver = requireContext().getContentResolver();
            try {
                service.select(key, value, new RemoteCallback(base -> {
                    if (base != null) resolver.notifyChange(TouchSettingsProvider.URI, null, 0);
                    if (!isAdded()) return;
                    if (base != null) {
                        refresh(base);
                    } else {
                        getPreferenceScreen().setEnabled(true);
                        Toast.makeText(requireContext(), R.string.touch_error, Toast.LENGTH_SHORT).show();
                    }
                }, Handler.getMain()));
            } catch (RemoteException e) {
                throw e.rethrowFromSystemServer();
            }
        }

        private void refresh(Bundle base) {
            edge.setValue(base.getInt(ITouchFeatureService.EDGE_KEY));
            int selected = base.getInt(ITouchFeatureService.RATE_KEY);
            rates.forEach((hz, option) -> option.setChecked(hz == selected));
            getPreferenceScreen().setEnabled(true);
        }
    }
}
