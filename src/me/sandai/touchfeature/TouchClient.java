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
public final class TouchClient implements AutoCloseable {
    private static final String SERVICE = ITouchFeature.DESCRIPTOR + "/default";

    private final Handler worker;
    private final Runnable onDisconnected;
    private Connection connection;
    private boolean closed;

    public TouchClient(Handler worker, Runnable onDisconnected) {
        this.worker = worker;
        this.onDisconnected = onDisconnected;
    }

    private static IBinder service() throws RemoteException {
        IBinder binder = ServiceManager.checkService(SERVICE);
        if (binder == null) throw new RemoteException("TouchFeature not registered");
        return binder;
    }

    /** A one-shot capability query needs no death recipient. */
    public static TouchPanel probe() throws RemoteException {
        return new TouchPanel(service());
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
        if (closed) throw new IllegalStateException("Touch client closed");
        if (connection == null) {
            Connection next = new Connection(service());
            next.binder.linkToDeath(next, 0);
            connection = next;
        }
        return connection.panel;
    }

    private final class Connection implements IBinder.DeathRecipient {
        final IBinder binder;
        final TouchPanel panel;

        Connection(IBinder binder) {
            this.binder = binder;
            panel = new TouchPanel(binder);
        }

        @Override public void binderDied() {
            worker.post(() -> {
                if (connection != this) return;
                connection = null;
                onDisconnected.run();
            });
        }
    }

    @Override public void close() {
        closed = true;
        Connection old = connection;
        connection = null;
        if (old == null) return;
        old.binder.unlinkToDeath(old, 0);
    }
}
