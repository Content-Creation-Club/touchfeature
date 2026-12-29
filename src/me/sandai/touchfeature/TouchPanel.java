// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.os.IBinder;
import android.os.RemoteException;

import vendor.xiaomi.hw.touchfeature.ITouchFeature;

/** Built-in display bound to one HAL session. */
public final class TouchPanel {
    private static final int PRIMARY = 0;
    public static final int GAME = 0;
    public static final int EDGE = 7;
    public static final int FOD_ENABLE = 10;
    public static final int AOD_ENABLE = 11;
    public static final int DOUBLE_TAP = 14;
    public static final int FOD_AUTH_STATE = 41;
    public static final int SUPER_REPORT = 202;

    final ITouchFeature remote;

    TouchPanel(IBinder binder) { remote = ITouchFeature.Stub.asInterface(binder); }

    /** Return the raw HAL status for commands with mode-specific conventions. */
    public int command(int mode, int value) throws RemoteException {
        return remote.setModeValue(PRIMARY, mode, value);
    }

    public int read(int mode) throws RemoteException {
        if (mode != SUPER_REPORT) return remote.getModeCurValue(PRIMARY, mode);
        // The integer getter for super report returns zero even while enabled.
        String status = remote.getModeCurValueString(PRIMARY, mode);
        return Integer.parseInt(status.substring(status.lastIndexOf(':') + 1).trim());
    }

    /** For readable controls, a nonnegative status means the HAL accepted the request. */
    public boolean set(int mode, int value) throws RemoteException {
        return command(mode, value) >= 0;
    }
}
