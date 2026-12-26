FILESEXTRAPATHS:prepend:rpi := "${THISDIR}/${PN}:"

PACKAGECONFIG:append:rpi = " gallium vc4 v3d ${@bb.utils.contains('DISTRO_FEATURES', 'vulkan', 'vulkan broadcom', '', d)}"

# Fixed in 26.2.8 and on the 26.3 branch after 26.3.1.
SRC_URI:append:rpi = " \
    file://0001-broadcom-compiler-scalarize-every-phi.patch \
    file://0002-vc4-scalarize-every-phi.patch \
"
