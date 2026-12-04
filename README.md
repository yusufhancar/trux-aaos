# TruX AAOS

Custom Android Automotive OS 17 product built on AOSP (`android17-qpr2-release`, build `CP4A.261205.010`)
and run on Cuttlefish (`aosp_cf_x86_64_auto`).

## Contents
| Path | What |
|---|---|
| `products/` | `trux_car` product, inherits the Cuttlefish auto target |
| `apps/TruxLauncher` | Custom home screen, replaces `CarLauncher` |
| `manifests/trux.xml` | Local manifest that adds this repo to an AOSP checkout |

_Work in progress: SystemUI overlay, boot-time system app, VHAL and speed app will follow._

## Build
```bash
repo init --partial-clone -b android-latest-release -u https://android.googlesource.com/platform/manifest
mkdir -p .repo/local_manifests && curl -o .repo/local_manifests/trux.xml \
  https://raw.githubusercontent.com/yusufhancar/trux-aaos/main/manifests/trux.xml
repo sync -c -j8
source build/envsetup.sh
lunch trux_car-aosp_current-userdebug
m
```

## Run
```bash
launch_cvd --daemon          # then open https://localhost:8443
adb shell getprop ro.product.name   # trux_car
```
