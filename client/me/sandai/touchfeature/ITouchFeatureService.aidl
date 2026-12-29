// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.os.Bundle;
import android.os.RemoteCallback;
import me.sandai.touchfeature.TouchRequest;

interface ITouchFeatureService {
    const String SERVICE_NAME = "touchfeature";
    const String SUPER_HZ = "superReportHz";
    const String MANUAL_SAMPLING = "manualSampling";
    const String EDGE_KEY = "edge";
    const String RATE_KEY = "touch_sampling_rate";

    Bundle getSettings();
    // Returns the accepted base settings through result, or null on rejection.
    oneway void select(String key, int value, in RemoteCallback result);

    // Null releases only the caller's current token.
    oneway void update(IBinder token, in @nullable TouchRequest request);
}
