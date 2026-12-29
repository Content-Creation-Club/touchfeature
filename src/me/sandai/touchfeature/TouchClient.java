// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.os.Handler;
import android.os.IBinder;
import android.os.IServiceCallback;
import android.os.RemoteException;
import android.os.ServiceManager;

import java.util.function.Consumer;

import vendor.xiaomi.hw.touchfeature.ITouchFeature;

public final class TouchClient {
    private static final String SERVICE = ITouchFeature.DESCRIPTOR + "/default";

    private TouchClient() {}

    /** Process-lifetime owners only. ServiceManager reports both current and future sessions. */
    public static void watch(Handler worker, Consumer<TouchPanel> connected) throws RemoteException {
        ServiceManager.registerForNotifications(SERVICE, new IServiceCallback.Stub() {
            @Override public void onRegistration(String name, IBinder binder) {
                worker.post(() -> connected.accept(new TouchPanel(binder)));
            }
        });
    }
}
