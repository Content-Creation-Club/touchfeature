# touchfeature

A shared Java client for Xiaomi's TouchFeature AIDL V1 HAL
on AOSP-based ROMs.

Provides touch mode access on the primary panel, Binder death
notifications and service registration callbacks.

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

Place this repository at `hardware/touchfeature` and add the
library to your platform module's `Android.bp`:

```bp
static_libs: ["touchfeature-client"],
```

The caller is responsible for touch policy and restoring
settings after a HAL restart.

## License

[Apache-2.0](LICENSE)
