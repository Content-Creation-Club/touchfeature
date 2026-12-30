# touchfeature

Java libraries for Xiaomi's [TouchFeature AIDL V1 HAL](aidl/vendor/xiaomi/hw/touchfeature/ITouchFeature.aidl) on AOSP-based ROMs.

## Compatibility

Check for the HAL (supported modes vary by device):

```sh
adb shell service check vendor.xiaomi.hw.touchfeature.ITouchFeature/default
```

Currently used on my devices:

- Xiaomi 15 (`dada`)
- Redmi Turbo 5 Max / POCO X8 Pro Max (`dash`)

## Integration

In your module's `Android.bp`, add one of these to `static_libs`:

- [`touchfeature-hal`](src/me/sandai/touchfeature/TouchClient.java) for direct panel access.
- [`touchfeature-client`](client/me/sandai/touchfeature) for temporary overrides and global report rates.

For `touchfeature-client`, enable `touchfeature-service` in your device tree:

```makefile
# device.mk
$(call inherit-product, path/to/touchfeature/touchfeature.mk)

# BoardConfig.mk
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += \
    path/to/touchfeature/sepolicy/private
```

**Framework overlay:** Add this to `config_deviceSpecificSystemServices`:

```xml
<item>me.sandai.touchfeature.TouchFeatureService</item>
```

**Report rates:** Install the [mapping](service/me/sandai/touchfeature/ReportRates.java) at `/system_ext/etc/touch-controls.xml`.

**Client app:** Request `android.permission.WRITE_SECURE_SETTINGS`
and allow [service lookup](sepolicy/private/touchfeature.te) in SELinux.

## License

[Apache-2.0](LICENSE)
