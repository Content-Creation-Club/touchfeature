// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;

import com.android.server.SystemService;

public final class TouchFeatureService extends SystemService {
    public TouchFeatureService(Context context) {
        super(context);
    }

    @Override public void onStart() {
        HandlerThread thread = new HandlerThread("TouchFeature", Process.THREAD_PRIORITY_BACKGROUND);
        thread.start();
        Handler worker = thread.getThreadHandler();
        TouchControls controls = new TouchControls(getContext(), worker);
        worker.post(controls::start);
        publishBinderService(ITouchFeatureService.SERVICE_NAME, controls);
    }
}
