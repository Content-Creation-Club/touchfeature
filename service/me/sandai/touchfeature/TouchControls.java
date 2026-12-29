// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import static me.sandai.touchfeature.TouchPanel.AIM_SENSITIVITY;
import static me.sandai.touchfeature.TouchPanel.EDGE;
import static me.sandai.touchfeature.TouchPanel.GAME;
import static me.sandai.touchfeature.TouchPanel.MOVE_JITTER;
import static me.sandai.touchfeature.TouchPanel.SUPER_REPORT;
import static me.sandai.touchfeature.TouchPanel.TAP_STABILITY;
import static me.sandai.touchfeature.TouchPanel.TOLERANCE;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.RemoteCallback;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.util.Log;
import android.util.SparseIntArray;

import java.io.File;
import java.util.Objects;

/** All changes to the built-in panel, including owner death, run on the HAL worker. */
final class TouchControls extends ITouchFeatureService.Stub {
    private static final String TAG = "TouchControls";
    private static final int DEFAULT_EDGE = 2; // mi_tp,edge-filter-array
    private static final int UNSET = -1;

    private final Context context;
    private final Handler worker;
    private final SharedPreferences prefs;
    private final PowerManager power;
    private final int superReportHz = SystemProperties.getInt("ro.touchfeature.super_report_hz", 0);
    private final boolean manualSampling =
            SystemProperties.getBoolean("ro.touchfeature.manual_sampling", false);
    private final SparseIntArray applied = new SparseIntArray();
    private TouchPanel panel;
    private IBinder owner;
    private IBinder.DeathRecipient death;
    private TouchRequest request = TouchSession.NONE;

    TouchControls(Context context, Handler worker) {
        this.context = context;
        this.worker = worker;
        power = context.getSystemService(PowerManager.class);
        File file = new File(Environment.getDataSystemDirectory(), "touchfeature.xml");
        prefs = context.createDeviceProtectedStorageContext()
                .getSharedPreferences(file, Context.MODE_PRIVATE);
    }

    void start() {
        IntentFilter screen = new IntentFilter(Intent.ACTION_SCREEN_ON);
        screen.addAction(Intent.ACTION_SCREEN_OFF);
        context.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                sync(false);
            }
        }, screen, null, worker);
        try {
            TouchClient.watch(worker, connected -> {
                panel = connected;
                // The kernel retains its mode table, but the in-process THP algorithm was reset.
                sync(true);
            });
        } catch (RemoteException e) {
            Log.e(TAG, "Cannot subscribe to TouchFeature", e);
        }
    }

    private void enforceAccess() {
        context.enforceCallingOrSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS, TAG);
    }

    @Override public Bundle getSettings() {
        enforceAccess();
        return settings();
    }

    private Bundle settings() {
        Bundle state = new Bundle();
        state.putInt(SUPER_HZ, superReportHz);
        state.putBoolean(MANUAL_SAMPLING, manualSampling);
        state.putInt(RATE_KEY, prefs.getInt(RATE_KEY, 0));
        state.putInt(EDGE_KEY, prefs.getInt(EDGE_KEY, DEFAULT_EDGE));
        return state;
    }

    @Override public void select(String key, int value, RemoteCallback result) {
        enforceAccess();
        Objects.requireNonNull(result);
        worker.post(() -> {
            boolean valid = EDGE_KEY.equals(key) && value >= 0 && value <= 3
                    || RATE_KEY.equals(key) && manualSampling
                    && (value == 0 || value == 240 || value == superReportHz);
            if (!valid) {
                result.sendResult(null);
                return;
            }
            int rate = RATE_KEY.equals(key) ? value : prefs.getInt(RATE_KEY, 0);
            int edge = EDGE_KEY.equals(key) ? value : prefs.getInt(EDGE_KEY, UNSET);
            if (apply(rate, edge, false)) {
                prefs.edit().putInt(key, value).apply();
                result.sendResult(settings());
            } else {
                // A two-command rate change can fail after enabling GAME.
                sync(false);
                result.sendResult(null);
            }
        });
    }

    @Override public void update(IBinder token, TouchRequest next) {
        enforceAccess();
        Objects.requireNonNull(token);
        worker.post(() -> {
            if (next == null) {
                release(token, false);
                return;
            }
            if (owner != token) {
                IBinder.DeathRecipient recipient = () -> worker.post(() -> release(token, true));
                try {
                    token.linkToDeath(recipient, 0);
                } catch (RemoteException alreadyDead) {
                    return;
                }
                if (owner != null) owner.unlinkToDeath(death, 0);
                owner = token;
                death = recipient;
            }
            request = next;
            sync(false);
        });
    }

    private void release(IBinder token, boolean died) {
        if (token != owner) return;
        if (!died) owner.unlinkToDeath(death, 0);
        owner = null;
        death = null;
        request = TouchSession.NONE;
        sync(false);
    }

    private void sync(boolean replay) {
        apply(prefs.getInt(RATE_KEY, 0), prefs.getInt(EDGE_KEY, UNSET), replay);
    }

    private boolean apply(int manualHz, int baseEdge, boolean replay) {
        if (panel == null) return false;
        boolean awake = power.isInteractive();
        TouchRequest active = awake ? request : TouchSession.NONE;
        int rate = awake && manualSampling && manualHz != 0 ? manualHz : active.reportHz;
        int boost = rate == superReportHz ? 1 : rate == 240 ? 0 : UNSET;
        int response = active.response;
        boolean tuned = boost != UNSET || response != UNSET || active.tolerance != UNSET
                || active.aimSensitivity != UNSET || active.tapStability != UNSET;
        int edge = active.edge == UNSET ? baseEdge : active.edge;
        try {
            boolean ok = write(EDGE, edge, replay);
            if (tuned && !write(GAME, 1, replay)) return false;
            ok &= write(SUPER_REPORT, boost, replay);

            // Presets and modes 3/4 overwrite the same two THP thresholds. Release first.
            if (response == UNSET) {
                if (write(MOVE_JITTER, UNSET, replay)) {
                    ok &= write(TOLERANCE, active.tolerance, replay);
                    ok &= write(AIM_SENSITIVITY, active.aimSensitivity, replay);
                } else {
                    ok = false;
                }
            } else {
                boolean ready = write(TOLERANCE, UNSET, replay) & write(AIM_SENSITIVITY, UNSET, replay);
                ok &= ready && write(MOVE_JITTER, response, replay);
            }
            ok &= write(TAP_STABILITY, active.tapStability, replay);
            if (!tuned) ok &= write(GAME, UNSET, replay);
            return ok;
        } catch (RemoteException e) {
            Log.w(TAG, "TouchFeature disconnected", e);
            return false;
        }
    }

    private boolean write(int mode, int value, boolean replay) throws RemoteException {
        // SET is queued; a following GET_CUR can still return the previous value.
        int last = applied.get(mode, UNSET);
        if (last == value && (!replay || value == UNSET)) return true;
        int target = value;
        if (value == UNSET) {
            target = mode == SUPER_REPORT || mode == MOVE_JITTER ? 0 : panel.defaultValue(mode);
        }
        if (target < 0 || !panel.set(mode, target)) {
            Log.w(TAG, "Rejected touch mode " + mode + "=" + target);
            return false;
        }
        if (value == UNSET) applied.delete(mode);
        else applied.put(mode, value);
        return true;
    }
}
