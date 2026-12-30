// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

import android.os.Environment;
import android.util.SparseIntArray;
import android.util.Xml;

import com.android.internal.util.XmlUtils;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Device rates in Hz mapped to SUPER_REPORT values while GAME is enabled. */
final class ReportRates {
    final boolean manualSampling;
    private final SparseIntArray modes = new SparseIntArray();

    ReportRates() throws IOException, XmlPullParserException {
        File file = new File(Environment.getSystemExtDirectory(), "etc/touch-controls.xml");
        try (var input = new FileInputStream(file)) {
            var parser = Xml.resolvePullParser(input);
            XmlUtils.beginDocument(parser, "touch-controls");
            manualSampling = parser.getAttributeBoolean(null, "manualSampling");
            int depth = parser.getDepth();
            while (XmlUtils.nextElementWithin(parser, depth)) {
                parser.require(XmlPullParser.START_TAG, null, "rate");
                int hz = parser.getAttributeInt(null, "hz");
                int mode = parser.getAttributeInt(null, "superReport");
                if (hz <= 0 || mode < 0 || modes.indexOfKey(hz) >= 0 || modes.indexOfValue(mode) >= 0) {
                    throw new XmlPullParserException("Invalid or duplicate rate: " + hz + " Hz, mode " + mode);
                }
                modes.put(hz, mode);
            }
            if (modes.size() == 0) throw new XmlPullParserException("No touch report rates");
        }
    }

    int[] frequencies() { return modes.copyKeys(); }

    int modeFor(int hz) { return modes.get(hz, -1); }
}
