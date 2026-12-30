// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.annotation.Nullable;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteCallback;
import android.os.RemoteException;

import java.util.function.Consumer;

/** Snapshot of the device-wide rate selection, independent of temporary sessions. */
public final class TouchRateSettings {
    private final ITouchFeatureService service;
    private final Bundle state;

    private TouchRateSettings(ITouchFeatureService service, Bundle state) {
        this.service = service;
        this.state = state;
    }

    /** Returns null if the service is absent or the device disables manual selection. */
    @Nullable public static TouchRateSettings read() {
        ITouchFeatureService service = TouchSession.getService();
        Bundle state = TouchSession.settings(service);
        return state.getBoolean(ITouchFeatureService.MANUAL_SAMPLING)
                ? new TouchRateSettings(service, state) : null;
    }

    public int[] getReportRates() { return state.getIntArray(ITouchFeatureService.REPORT_RATES); }

    /** Zero lets the system or a temporary session choose the rate. */
    public int getSelectedRate() { return state.getInt(ITouchFeatureService.RATE_KEY); }

    /** Select a listed rate in Hz or zero. The callback receives the new snapshot or null on failure. */
    public void select(int hz, Handler handler, Consumer<TouchRateSettings> result) {
        try {
            service.select(ITouchFeatureService.RATE_KEY, hz, new RemoteCallback(next ->
                    result.accept(next == null ? null : new TouchRateSettings(service, next)), handler));
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }
}
