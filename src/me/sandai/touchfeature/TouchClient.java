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

/** One connection per owner. Acquire, replay policy after disconnect, and close on its worker. */
public final class TouchClient implements AutoCloseable, IBinder.DeathRecipient {
    private static final String SERVICE = ITouchFeature.DESCRIPTOR + "/default";

    private final Handler worker;
    private final Runnable onDisconnected;
    private TouchPanel panel;

    public TouchClient(Handler worker, Runnable onDisconnected) {
        this.worker = worker;
        this.onDisconnected = onDisconnected;
    }

    /** Process-lifetime owners only. ServiceManager reports both current and future sessions. */
    public static void watch(Handler worker, Consumer<TouchPanel> connected) throws RemoteException {
        ServiceManager.registerForNotifications(SERVICE, new IServiceCallback.Stub() {
            @Override public void onRegistration(String name, IBinder binder) {
                worker.post(() -> connected.accept(new TouchPanel(binder)));
            }
        });
    }

    public TouchPanel panel() throws RemoteException {
        if (panel == null) {
            IBinder binder = ServiceManager.checkService(SERVICE);
            if (binder == null) throw new RemoteException("TouchFeature not registered");
            binder.linkToDeath(this, 0);
            panel = new TouchPanel(binder);
        }
        return panel;
    }

    @Override public void binderDied() {
        worker.post(() -> {
            if (panel == null) return; // Already closed on the worker.
            panel = null;
            onDisconnected.run();
        });
    }

    @Override public void close() {
        if (panel == null) return;
        panel.remote.asBinder().unlinkToDeath(this, 0);
        panel = null;
    }
}
