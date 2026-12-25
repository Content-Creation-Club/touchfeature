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
    public static final int DOUBLE_TAP = 14;
    public static final int FOD_AUTH_STATE = 41;
    public static final int GLOVE = 101;
    public static final int SUPER_REPORT = 202;

    public record Limits(int min, int max, int standard) {
        public boolean accepts(int value) { return value >= min && value <= max; }
        public boolean toggle() { return min == 0 && max == 1; }
    }

    private final ITouchFeature remote;

    TouchPanel(IBinder binder) { remote = ITouchFeature.Stub.asInterface(binder); }

    /** Return the raw HAL status for commands with mode-specific conventions. */
    public int command(int mode, int value) throws RemoteException {
        return remote.setModeValue(PRIMARY, mode, value);
    }

    public int read(int mode) throws RemoteException {
        if (mode == FOD_AUTH_STATE) throw new IllegalArgumentException("Command-only mode");
        if (mode != SUPER_REPORT) return remote.getModeCurValue(PRIMARY, mode);
        // The integer getter for super report returns zero even while enabled.
        String status = remote.getModeCurValueString(PRIMARY, mode);
        if (status == null) return -1;
        try {
            return Integer.parseInt(status.substring(status.lastIndexOf(':') + 1).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Query capabilities when building the Settings controls. */
    public Limits limits(int mode) throws RemoteException {
        if (mode == FOD_AUTH_STATE) return null;
        int min = remote.getModeMinValue(PRIMARY, mode);
        int max = remote.getModeMaxValue(PRIMARY, mode);
        if (min < 0 || min >= max) return null;
        Limits limits = new Limits(min, max, remote.getModeDefaultValue(PRIMARY, mode));
        return limits.accepts(limits.standard()) ? limits : null;
    }

    /** For readable controls, a nonnegative status means the HAL accepted the request. */
    public boolean set(int mode, int value) throws RemoteException {
        return mode != FOD_AUTH_STATE && command(mode, value) >= 0;
    }
}
