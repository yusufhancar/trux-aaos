# AAOS product based on the Cuttlefish x86_64 auto target.

# Skip the scalable UI (dewd) layout so TruxLauncher owns HOME.
# Must be set before inheriting the base product.
FORCE_SKIP_DEWD_LANDSCAPE_CONFIG := true

$(call inherit-product, device/google/cuttlefish/vsoc_x86_64_only/auto/aosp_cf.mk)

PRODUCT_NAME := trux_car
PRODUCT_BRAND := TruX
PRODUCT_MODEL := TruX Car (Cuttlefish)
PRODUCT_MANUFACTURER := TruX

PRODUCT_PACKAGES += \
    TruxLauncher \
    TruxVehicleMonitor \
    privapp-permissions-trux.xml \
    default-permissions-trux.xml \
    TruxCarServiceOverlay \
    TruxSystemUIOverlay

# Vendor VHAL property config for the Cuttlefish host VHAL server.
PRODUCT_HOST_PACKAGES += \
    TruxVendorProperties_JSON
