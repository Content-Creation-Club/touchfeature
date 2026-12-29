# touchfeature

Edge rejection and touch report rate controls for AOSP-based ROMs
using Xiaomi's TouchFeature AIDL V1 HAL.

The service runs in `system_server` and reapplies settings when the HAL
restarts. Temporary overrides end when the client closes its session or
dies. A manually selected report rate takes priority over session requests.

## Compatibility

Requires the Xiaomi TouchFeature AIDL service:

```sh
adb shell service check vendor.xiaomi.hw.touchfeature.ITouchFeature/default
```

The HAL must match the [AIDL interface](aidl/vendor/xiaomi/hw/touchfeature/ITouchFeature.aidl).
Available touch modes vary by device.

Currently used on my devices:

- Xiaomi 15 (`dada`)
- Redmi Turbo 5 Max / POCO X8 Pro Max (`dash`)

## Integration

Place this repository at `hardware/touchfeature`. In your product makefile:

```makefile
$(call inherit-product, hardware/touchfeature/touchfeature.mk)

# dash
PRODUCT_SYSTEM_EXT_PROPERTIES += \
    ro.touchfeature.super_report_hz=480 \
    ro.touchfeature.manual_sampling=true
```

For `dada`, set `ro.touchfeature.super_report_hz=300` and omit
`ro.touchfeature.manual_sampling` to hide the global rate selector.

Add `hardware/touchfeature/sepolicy/private` to `SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS`
in `BoardConfig.mk` and append `me.sandai.touchfeature.TouchFeatureService`
to the framework overlay's `config_deviceSpecificSystemServices` array.

## Clients

- For temporary overrides, add `touchfeature-client` to `static_libs` and use
  [TouchSession](client/me/sandai/touchfeature/TouchSession.java).
  Callers need `android.permission.WRITE_SECURE_SETTINGS`.
- Direct HAL clients such as wake gestures now use `touchfeature-hal`.
  [TouchClient.watch()](src/me/sandai/touchfeature/TouchClient.java)
  delivers the current and future HAL connections for the life of the process.

## License

[Apache-2.0](LICENSE)
