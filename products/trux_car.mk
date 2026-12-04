# AAOS product based on the Cuttlefish x86_64 auto target.
$(call inherit-product, device/google/cuttlefish/vsoc_x86_64_only/auto/aosp_cf.mk)

PRODUCT_NAME := trux_car
PRODUCT_BRAND := TruX
PRODUCT_MODEL := TruX Car (Cuttlefish)
PRODUCT_MANUFACTURER := TruX

PRODUCT_PACKAGES += \
    TruxLauncher
