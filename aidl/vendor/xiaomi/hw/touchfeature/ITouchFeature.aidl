// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package vendor.xiaomi.hw.touchfeature;

// Client-only subset. V1 transaction numbers are zero-based in AIDL.
interface ITouchFeature {
    int getModeCurValue(int panel, int mode) = 0;
    int setModeValue(int panel, int mode, int value) = 8;
    String getModeCurValueString(int panel, int mode) = 9;
}
