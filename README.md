# TruX AAOS

A custom Android Automotive OS (AAOS) product on AOSP **Android 17** (`android17-qpr2-release`, `CP4A.261205.010`). It runs on **Cuttlefish**.

What it adds:

- `trux_car`: a product based on the Cuttlefish x86_64 auto target
- **TruxLauncher**: a home app with a live speed card
- **SystemUI changes** through runtime resource overlays (RRO)
- **TruxVehicleMonitor**: a system app that starts at boot
- **TRUX_DRIVE_MODE**: a vendor VHAL property, read together with the standard `PERF_VEHICLE_SPEED`
- host unit tests

All code is in `vendor/trux`. No AOSP file is changed.

## Screenshots

| Live speed and drive mode | Invalid drive mode value |
|---|---|
| ![TruxLauncher showing 50 km/h and SPORT](docs/images/launcher-speed-sport.png) | ![TruxLauncher falls back to the waiting text](docs/images/launcher-invalid-mode.png) |

Display 0 on Cuttlefish. Left: speed set to 13.9 m/s and drive mode set to SPORT through the VHAL. Right: drive mode set to an invalid value (7). The card keeps the speed and shows the waiting text again.

## Why Android 17

In Android 17, AAOS uses **Scalable UI** for its home screen by default. Scalable UI is an XML-based window system for multi-panel car screens. It is CTS-compliant and needs less OEM-specific SystemUI code. I chose the latest release so that the project runs on the current AAOS architecture. For the launcher I used the classic HOME layout to keep it simple (see [Product and HOME](#product-and-home)).

---

## Architecture

```
 Host (Linux)                                 Cuttlefish guest (Android 17, AAOS)
 ─────────────────────────────────            ───────────────────────────────────────────
 vhal_proxy_server                            vehicle@V4-cf-service  (VHAL client)
  └─ FakeVehicleHardware       ◄── gRPC/vsock ──►   │ AIDL IVehicle
      └─ vhalconfig/*.json                          CarService
          ├─ DefaultProperties.json                  │ CarPropertyManager
          └─ TruxVendorProperties.json               ├─ TruxVehicleMonitor  (user 0, persistent)
             (this repo)                             └─ TruxLauncher        (user 10, HOME)

                                              CarSystemUI ◄── TruxSystemUIOverlay   (RRO)
                                              CarService  ◄── TruxCarServiceOverlay (RRO)
```

On Cuttlefish the VHAL runs **on the host**. The service in the guest only forwards calls over gRPC/vsock. So the vendor property is added as a host JSON config.

On a real car, the property would be defined in the vendor VHAL and its values would come from CAN or SOME/IP. The Android side (`CarPropertyManager`) stays the same.

---

## Repository layout

```
vendor/trux/
├── products/
│   ├── AndroidProducts.mk            # lunch target: trux_car
│   └── trux_car.mk                   # based on .../vsoc_x86_64_only/auto/aosp_cf.mk
├── common/                           # code shared by both apps
│   ├── VehicleSignals.kt             # TRUX_DRIVE_MODE, DriveMode, SpeedFormat (plain Kotlin)
│   └── VehiclePropertyListener.kt    # CarService connection and VHAL subscriptions
├── apps/
│   ├── TruxLauncher/                 # HOME app, replaces CarLauncher
│   └── TruxVehicleMonitor/           # persistent system app, listens to the VHAL
├── overlays/
│   ├── TruxCarServiceOverlay/        # turns off the first-boot user notice
│   └── TruxSystemUIOverlay/          # system bar colors
├── permissions/
│   ├── privapp-permissions-trux.xml  # CAR_VENDOR_EXTENSION
│   └── default-permissions-trux.xml  # CAR_SPEED
├── vhal/
│   └── TruxVendorProperties.json     # TRUX_DRIVE_MODE
├── tests/                            # TruxUnitTests
├── manifests/trux.xml                # local manifest for repo
├── LICENSE                           # Apache 2.0
└── README.md
```

All modules use `Android.bp`. Only the product files use `.mk`, because AOSP has no `.bp` form for products.

---

## Build

You need a Linux x86_64 machine with KVM, at least 64 GB RAM and about 400 GB of disk. My laptop (4-core i7, 18 GB RAM) was not enough. I used a Google Cloud VM instead: 12 vCPU, 96 GB RAM, Ubuntu 24.04, nested virtualization for Cuttlefish.

```bash
mkdir aosp && cd aosp
repo init -u https://android.googlesource.com/platform/manifest -b android-latest-release --partial-clone
mkdir -p .repo/local_manifests
curl -o .repo/local_manifests/trux.xml \
  https://raw.githubusercontent.com/yusufhancar/trux-aaos/main/manifests/trux.xml
repo sync -c -j8

source build/envsetup.sh
export SOONG_ONLY=false            # the product is defined in .mk, so Kati must run
lunch trux_car-aosp_current-userdebug
m
```

Build times on that VM:

| Build | Time |
|---|---|
| First full build | 6 h 23 min |
| Image rebuild after a change in `vendor/trux` | 6–10 min |
| Image rebuild after a product config change | ~30 min |
| First single-module build (`m TruxLauncher`) | ~9 min |

Build notes:

- **Keep `OUT_DIR` inside the source tree.** An `OUT_DIR` outside the tree failed for me. To use another disk, mount it on `aosp/out`.
- **Check for missing files after a partial-clone sync.** Rate limits can leave some files out. Run `repo forall -c 'git status --porcelain'`, then `git reset --hard HEAD` in each project that shows missing files.
- **Use Ubuntu 24.04 for Cuttlefish.** The host packages need glibc 2.36 or newer. On 24.04, also set `kernel.apparmor_restrict_unprivileged_userns=0`.

---

## Run

First install the Cuttlefish host packages (`cuttlefish-base`, `cuttlefish-user`). Then:

```bash
launch_cvd --daemon --resume=false   # fresh data, so the default permission grants apply
cvd stop                             # stop the device
```

If the device runs on another machine, open a tunnel from your own machine:

```bash
ssh -L 8443:localhost:8443 -L 6520:localhost:6520 -N <build-host>
# browser: https://localhost:8443    adb: adb connect localhost:6520
```

Display 0 (1080×600) is the IVI screen. Display 1 (400×600) is the cluster.

---

## Verify

```bash
adb shell getprop ro.product.name                      # trux_car
adb shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN -c android.intent.category.HOME   # com.trux.launcher/.HomeActivity
adb shell cmd overlay list --user 0 | grep trux        # [x] for both overlays
adb shell dumpsys activity processes | grep -i "PER.*vehiclemonitor"   # persistent
```

Change the vehicle signals (run `adb root` first):

```bash
# set the speed in the VHAL: 13.9 m/s shows 50 km/h on the launcher
adb shell dumpsys android.hardware.automotive.vehicle.IVehicle/default --set 0x11600207 -f 13.9
# set the drive mode: 0 = ECO, 1 = NORMAL, 2 = SPORT
adb shell cmd car_service set-property-value 0x21400101 0 2
adb shell cmd car_service get-property-value 0x21400101
# invalid value: the launcher goes back to "Waiting for vehicle data"
adb shell cmd car_service set-property-value 0x21400101 0 7
adb logcat -s TruxVehicleMonitor TruxLauncher
```

---

## Components

### Product and HOME

In Android 17, the AAOS home screen is drawn by CarSystemUI panels (Scalable UI, "dewd"). The real home app is only a placeholder (`StubCarLauncher`). Because of this, changing the launcher alone shows nothing new.

`trux_car.mk` therefore sets `FORCE_SKIP_DEWD_LANDSCAPE_CONFIG := true` before it inherits the base product. Google's `auto_dd` and `auto_portrait` targets use the same switch. With it, the image uses the classic `CarLauncher`, and `TruxLauncher` replaces it through `overrides`.

### Overlays

- **TruxSystemUIOverlay** changes `status_bar_background` and `nav_bar_background`. The classic layout takes these from the `standard` system bar pod. Scalable UI uses the `split` pod instead.
- **TruxCarServiceOverlay** sets `config_userNoticeUiService` to an empty value, which turns off the demo notice on first boot. It targets the updatable part of CarService (`com.android.car.updatable`, inside an APEX), not the builtin `com.android.car`. CarService allows this value to be overlaid under `<overlayable name="CarServiceCustomization">`. The overlay must name that group with `android:targetName`, otherwise it stays in `STATE_NO_IDMAP`.

### Vehicle data in the apps

Both apps use the same `VehiclePropertyListener` from `common/`. It reports speed and drive mode on the main thread. `null` means "not available", and the UI shows `--` or the waiting text.

It handles these cases:

- **CarService not ready or restarting.** It connects with `CAR_WAIT_TIMEOUT_DO_NOT_WAIT`, so the main thread never blocks. When the connection is lost, the values go back to "not available", and it subscribes again when CarService is back.
- **Property not supported on this vehicle.** `getCarPropertyConfig()` returns null, so it skips the subscription and logs a warning.
- **Subscription refused or permission missing.** It checks the return value and catches `SecurityException` and `IllegalArgumentException`.
- **Sample rate out of range.** For continuous properties, the 1 Hz request is clamped to the min/max rate in the property config.
- **Bad values.** It only uses values whose status is `STATUS_AVAILABLE` and whose type is as expected. Unknown drive mode values and non-finite speeds become "not available".
- **Late events after `stop()`.** These are ignored. `start()` and `stop()` can be called more than once.

It uses `subscribePropertyEvents`, because `registerCallback` is deprecated.

### TruxVehicleMonitor

A privileged, platform-signed app with `android:persistent="true"`. The system starts it at boot in user 0 and restarts it if it dies.

I did not use a `BOOT_COMPLETED` receiver. That broadcast is sent per user, only after the user is unlocked, and nothing restarts the process if it crashes.

The service logs speed (only when it changes) and drive mode.

### VHAL vendor property

| | |
|---|---|
| Name | `TRUX_DRIVE_MODE` |
| ID | `0x21400101` = VENDOR `0x20000000` \| GLOBAL `0x01000000` \| INT32 `0x00400000` \| `0x101` |
| Access / change mode | READ_WRITE / ON_CHANGE |
| Values | 0 ECO, 1 NORMAL, 2 SPORT (default 1) |

`FakeVehicleHardware` reads every `*.json` file in its config folder. A `prebuilt_etc_host` module copies `TruxVendorProperties.json` into that folder.

### Permissions

| Permission | Level | How it is granted |
|---|---|---|
| `android.car.permission.CAR_SPEED` | dangerous | granted on first boot by the `default-permissions` XML |
| `android.car.permission.CAR_VENDOR_EXTENSION` | signature\|privileged | `privapp-permissions` allowlist in `system_ext` |

Both apps get both permissions.

---

## Design decisions

| Decision | Alternative | Reason |
|---|---|---|
| All code in `vendor/trux`, added with a local manifest | Patch AOSP projects | Easy upgrades, small diff, nothing to rebase |
| RRO overlays for SystemUI and CarService | Fork CarSystemUI | The standard OEM way; survives platform updates |
| `persistent` app for boot-time work | `BOOT_COMPLETED` receiver | Starts early in user 0, restarted by the system |
| Vendor property as a VHAL JSON config | Change `FakeVehicleHardware` | Config only, no AOSP change |
| Classic HOME layout | Launcher as a Scalable UI panel | Keeps the task focused; listed under next steps |
| Plain Kotlin logic with host tests | Only on-device tests | Fast, no device needed, easy to run in CI |
| Shared code as `filegroup`s in `common/` | Copy the code into each app | One place for the property ID and the error handling |

Where things are installed: the apps and the privapp allowlist are in `system_ext`, and the overlays are in `product`. The VHAL config is a host file read by the Cuttlefish VHAL.

No custom SELinux policy is needed because there is no new native service. A real vendor VHAL would need its own SELinux domain.

The launcher is marked `distractionOptimized`, so it stays usable while driving.

---

## Tests

```bash
atest TruxUnitTests --host
```

These tests run on the host JVM, so no device is needed. They compile the same plain Kotlin file as the apps (`common/.../VehicleSignals.kt`).

The tests cover:

- m/s → km/h conversion and rounding
- reverse speed
- NaN and infinite speed
- drive mode values, including unknown ones
- the vendor property ID

Result: 9 passed.

The parts that need a device (Car connection, HOME, overlays, persistence, invalid drive mode values) were checked on Cuttlefish with the commands in [Verify](#verify).

---

## Known limitations

- The speed is set by hand through the VHAL debug command. There is no driving simulation.
- `TRUX_DRIVE_MODE` exists only in the Cuttlefish host VHAL.
- The SystemUI change is only visual (bar colors).

## Next steps

- Run TruxLauncher as a Scalable UI panel instead of turning that layout off.
- Show speed and drive mode on the cluster display (Display 1).
- Add on-device tests for `VehiclePropertyListener` with a fake `CarPropertyManager`.
- Move the vendor property to a real vendor VHAL fed from CAN, for example on a Qualcomm reference board.

## License

Apache 2.0, see [LICENSE](LICENSE).

## Development notes

I work on embedded and automotive software (Linux IVI, AAOS, QNX, C/C++). This project was my first full AOSP 17 build and bring-up on Cuttlefish. My laptop could not handle the build, so I set up a Google Cloud VM and ran everything there.

Most of the time went into understanding how Android 17 behaves, not into writing code:

- My launcher did not appear at first. I followed the HOME resolution into `car_product` and found that Scalable UI (dewd) owns the home screen.
- On Cuttlefish the VHAL runs on the host. Adding a vendor property became a config change instead of a HAL change.
- The CarService overlay stayed inactive until it named the target's overlayable group with `android:targetName`.

I worked with an AI assistant throughout. It helped me search the AOSP sources, suggested commands, and drafted code and documentation. I ran every step myself, checked each result on the device or in the logs, and decided what to keep. Before submitting, I reviewed the whole repository again and fixed what I found: error handling in the VHAL listener, duplicated code, and a wrong Turkish unit string.

The commit history shows the real order of the work.
