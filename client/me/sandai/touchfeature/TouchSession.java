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
    private final int superReportHz = settings(service).getInt(ITouchFeatureService.SUPER_HZ);
    private IBinder token;
    private TouchRequest current = NONE;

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

    public int getSuperReportHz() { return superReportHz; }

    public void update(TouchRequest next) {
        if (service == null || current.equals(next)) return;
        boolean release = NONE.equals(next);
        if (token == null) token = new Binder();
        try {
            service.update(token, release ? null : next);
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
        current = next;
        if (release) token = null;
    }

    @Override public void close() {
        update(NONE);
    }
}
