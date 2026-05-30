SUMMARY = "Installation scripts and binaries for the Raspberry Pi 4 EEPROM"
DESCRIPTION = "This repository contains the rpi4/rpi5 bootloader and scripts \
for updating it in the spi eeprom"
LICENSE = "BSD-3-Clause AND LicenseRef-Broadcom-RPi"
# conf/layervars.conf only applies to recipes in meta-raspberrypi. Keep the
# custom license directory visible when devtool copies the recipe into the
# workspace layer.
LICENSE_PATH += "${LAYERDIR_meta-raspberrypi}/files/custom-licenses"
LIC_FILES_CHKSUM = "file://LICENSE;md5=a6c5149578a16272119f3f9c13d6549b"

SRC_URI = " \
    git://github.com/raspberrypi/rpi-eeprom.git;protocol=https;branch=master \
    file://0001-rpi-eeprom-config-fall-back-to-Crypto-namespace-for-.patch \
"

SRCREV = "47a606a66c49b27ab0b2e0eeb94b83af7c2dfb0b"
PV = "v2026.12.02.1-2712"

# Upstream tags look like:
#   v2026.12.02.1-2712
#   v2026.10.30-2711-0138c0
#   v2025.12.08-2711-138c0
#
# Keep "v" in the capture: PV carries it.
UPSTREAM_CHECK_GITTAGREGEX = "^(?P<pver>v\d{4}\.\d{2}\.\d{2}(?:\.\d+)?-(?:2711|2712)(?:-[0-9a-f]+)?)$"

RDEPENDS:${PN} += " \
    coreutils \
    python3 \
    python3-pycryptodome \
    openssl \
    xxd \
"

RDEPENDS:${PN}:append:class-target = " \
    pciutils \
    util-linux-findmnt \
"

inherit python3native

do_install() {
    install -d ${D}${bindir}

    # install executables
    install -m 0755 ${S}/tools/vl805 ${D}${bindir}
    install -m 0755 ${S}/rpi-eeprom-update ${D}${bindir}
    install -m 0755 ${S}/rpi-eeprom-config ${D}${bindir}
    install -m 0755 ${S}/rpi-eeprom-digest ${D}${bindir}

    # copy firmware files
    install -d ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/default
    install -d ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/latest
    install -d ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/default
    install -d ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/latest

    install -m 644 ${S}/firmware-2711/default/* ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/default
    install -m 644 ${S}/firmware-2711/latest/* ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/latest
    install -m 644 ${S}/firmware-2712/default/* ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/default
    install -m 644 ${S}/firmware-2712/latest/* ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/latest

    ln -s default ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/critical
    ln -s latest ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/stable
    ln -s latest ${D}${base_libdir}/firmware/raspberrypi/bootloader-2711/beta
    ln -s default ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/critical
    ln -s latest ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/stable
    ln -s latest ${D}${base_libdir}/firmware/raspberrypi/bootloader-2712/beta

    # copy default config
    install -d ${D}${sysconfdir}/default
    install -D ${S}/rpi-eeprom-update-default ${D}${sysconfdir}/default/rpi-eeprom-update
}

do_install:class-native() {
    install -d ${D}${bindir}
    # rpi-eeprom-config is a Python script with "#!/usr/bin/env python3".
    # Consumers invoking it must inherit python3native (or use ${PYTHON}) to
    # run it with the native Python and modules from the native sysroot.
    install -m 0755 ${S}/rpi-eeprom-config ${D}${bindir}
    install -m 0755 ${S}/rpi-eeprom-digest ${D}${bindir}
}

FILES:${PN} += "${base_libdir}/firmware/raspberrypi/bootloader-*"

INHIBIT_PACKAGE_STRIP = True
INHIBIT_PACKAGE_DEBUG_SPLIT = True

# vl805 tool sources are not available (yet), as it comes as a precompiled
# binary only. It has ARM architecture whereas target machine is Aarch64. We
# need to disable arch check for it otherwise it cannot packed.
QAPATHTEST[arch] = ""

COMPATIBLE_MACHINE:class-target = "raspberrypi4|raspberrypi4-64|raspberrypi5"

BBCLASSEXTEND = "native"
