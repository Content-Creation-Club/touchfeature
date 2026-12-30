// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;

/** One token per temporary override. All changes and the final release use the same Binder queue. */
public final class TouchSession implements AutoCloseable {
    static final TouchRequest NONE = new TouchRequest.Builder().build();

    private final ITouchFeatureService service = getService();
    private final Bundle capabilities = settings(service);
    private IBinder token;

    static ITouchFeatureService getService() {
        return ITouchFeatureService.Stub.asInterface(
                ServiceManager.checkService(ITouchFeatureService.SERVICE_NAME));
    }

    static Bundle settings(ITouchFeatureService service) {
        if (service == null) return Bundle.EMPTY;
        try {
            return service.getSettings();
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }

    /** Selectable rates in Hz, or an empty array when the service is unavailable. */
    public int[] getReportRates() {
        int[] rates = capabilities.getIntArray(ITouchFeatureService.REPORT_RATES);
        return rates == null ? new int[0] : rates;
    }

    /** A nonempty request takes ownership, even if another session replaced the same request. */
    public void update(TouchRequest next) {
        if (service == null) return;
        boolean release = NONE.equals(next);
        if (token == null) {
            if (release) return;
            token = new Binder();
        }
        try {
            service.update(token, release ? null : next);
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
        if (release) token = null;
    }

    @Override public void close() {
        update(NONE);
    }
}
