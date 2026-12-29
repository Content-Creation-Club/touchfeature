// Copyright (C) 2026 YorokobiMaster
// SPDX-License-Identifier: Apache-2.0
package me.sandai.touchfeature;

/** Complete temporary request. Each unset (-1) parameter follows the base configuration. */
@JavaOnlyImmutable
@JavaDerive(equals=true)
parcelable TouchRequest {
    int reportHz = -1;
    int edge = -1;
    int tolerance = -1;
    int aimSensitivity = -1;
    int tapStability = -1;
    int response = -1;
}
