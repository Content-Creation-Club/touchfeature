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
    public static final int TOLERANCE = 3;
    public static final int AIM_SENSITIVITY = 4;
    public static final int TAP_STABILITY = 5;
    public static final int EDGE = 7;
    public static final int FOD_ENABLE = 10;
    public static final int AOD_ENABLE = 11;
    public static final int DOUBLE_TAP = 14;
    public static final int NON_UI = 17;
    public static final int SUPER_REPORT = 202;
    public static final int MOVE_JITTER = 206;

    private final ITouchFeature remote;

    TouchPanel(IBinder binder) { remote = ITouchFeature.Stub.asInterface(binder); }

    /** Return the raw HAL status for commands with mode-specific conventions. */
    public int command(int mode, int value) throws RemoteException {
        return remote.setModeValue(PRIMARY, mode, value);
    }

    /** For table-backed modes only. THP commands have explicit off values. */
    public int defaultValue(int mode) throws RemoteException {
        return remote.getModeDefaultValue(PRIMARY, mode);
    }

    /** A nonnegative status indicates acceptance, not completion of the queued write. */
    public boolean set(int mode, int value) throws RemoteException {
        return command(mode, value) >= 0;
    }
}
