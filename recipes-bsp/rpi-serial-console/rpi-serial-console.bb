SUMMARY = "Serial console alias for SysVinit on Raspberry Pi 4"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://rpi-serial-console"

S = "${UNPACKDIR}"

COMPATIBLE_MACHINE = "raspberrypi4|raspberrypi4-64"

inherit allarch update-rc.d

INITSCRIPT_NAME = "rpi-serial-console"
INITSCRIPT_PARAMS = "start 99 S ."

RDEPENDS:${PN} = "${VIRTUAL-RUNTIME_base-utils}"

do_install() {
    install -d ${D}${sysconfdir}/init.d
    install -m 0755 ${UNPACKDIR}/rpi-serial-console ${D}${sysconfdir}/init.d/
}
