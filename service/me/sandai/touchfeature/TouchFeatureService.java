// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.util.Log;

import com.android.server.SystemService;

import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

public final class TouchFeatureService extends SystemService {
    public TouchFeatureService(Context context) {
        super(context);
    }

    @Override public void onStart() {
        ReportRates rates;
        try {
            rates = new ReportRates();
        } catch (IOException | XmlPullParserException e) {
            Log.e("TouchFeature", "Cannot load touch-controls.xml", e);
            return;
        }
        HandlerThread thread = new HandlerThread("TouchFeature", Process.THREAD_PRIORITY_BACKGROUND);
        thread.start();
        Handler worker = thread.getThreadHandler();
        TouchControls controls = new TouchControls(getContext(), worker, rates);
        worker.post(controls::start);
        publishBinderService(ITouchFeatureService.SERVICE_NAME, controls);
    }
}
