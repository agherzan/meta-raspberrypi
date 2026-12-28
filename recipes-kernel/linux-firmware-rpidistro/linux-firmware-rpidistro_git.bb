SUMMARY = "Linux kernel firmware files from Raspbian distribution"
DESCRIPTION = "Updated firmware files for RaspberryPi hardware. \
RPi-Distro obtains these directly from Cypress; they are not submitted \
to linux-firmware for general use."
HOMEPAGE = "https://github.com/RPi-Distro/firmware-nonfree"
SECTION = "kernel"

LICENSE = "GPL-2.0-only AND LicenseRef-binary-redist-Cypress-rpidistro AND LicenseRef-Synaptics-rpidistro"
LIC_FILES_CHKSUM = "\
    file://debian/copyright;md5=454e44c688dc909e16223e4aee63568c \
"
# Where these are no common licenses, set NO_GENERIC_LICENSE so that the
# license files will be copied from the fetched source.
NO_GENERIC_LICENSE[binary-redist-Cypress-rpidistro] = "debian/copyright"
NO_GENERIC_LICENSE[Synaptics-rpidistro] = "debian/copyright"

SRC_URI = "git://github.com/RPi-Distro/firmware-nonfree;branch=bookworm;protocol=https"
SRCREV = "c91cd2804cf7463aab913e7247c176049f16bbd6"
PV = "20240709-2~bpo12+1+rpt4"

INHIBIT_DEFAULT_DEPS = True

do_configure[noexec] = True
do_compile[noexec] = True

# The CYFMAC43455_SDIO_FIRMWARE variable controls which 43455 firmware
# variant is selected through the cyfmac43455-sdio.bin symlink. Valid
# values are "minimal" and "standard". The default is "standard".
CYFMAC43455_SDIO_FIRMWARE ??= "standard"

do_install() {
    case "${CYFMAC43455_SDIO_FIRMWARE}" in
        minimal|standard)
            ;;
        *)
            bbfatal "Invalid CYFMAC43455_SDIO_FIRMWARE value '${CYFMAC43455_SDIO_FIRMWARE}'. Use 'minimal' or 'standard'."
            ;;
    esac

    install -d ${D}${nonarch_base_libdir}/firmware/brcm ${D}${nonarch_base_libdir}/firmware/cypress

    cp debian/copyright ${D}${nonarch_base_libdir}/firmware/copyright.firmware-nonfree-rpidistro

    for fw in \
            brcmfmac43430-sdio \
            brcmfmac43430b0-sdio \
            brcmfmac43436-sdio \
            brcmfmac43436s-sdio \
            brcmfmac43439-sdio \
            brcmfmac43455-sdio \
            brcmfmac43456-sdio; do
        cp -R --no-dereference --preserve=mode,links -v debian/config/brcm80211/brcm/${fw}.* ${D}${nonarch_base_libdir}/firmware/brcm/
    done

    cp -R --no-dereference --preserve=mode,links -v debian/config/brcm80211/cypress/* ${D}${nonarch_base_libdir}/firmware/cypress/
    ln -sfn cyfmac43455-sdio-${CYFMAC43455_SDIO_FIRMWARE}.bin ${D}${nonarch_base_libdir}/firmware/cypress/cyfmac43455-sdio.bin

    # All board-specific links must resolve through the generic symlink so that
    # CYFMAC43455_SDIO_FIRMWARE controls the firmware loaded on every board.
    for link in ${D}${nonarch_base_libdir}/firmware/brcm/brcmfmac43455-sdio.*.bin; do
        target=$(readlink "$link")
        if [ "$target" != "../cypress/cyfmac43455-sdio.bin" ]; then
            bbfatal "Unexpected 43455 firmware link '$link -> $target'; CYFMAC43455_SDIO_FIRMWARE would not apply to it"
        fi
    done
    if [ "$(readlink ${D}${nonarch_base_libdir}/firmware/cypress/cyfmac43455-sdio.bin)" != "cyfmac43455-sdio-${CYFMAC43455_SDIO_FIRMWARE}.bin" ]; then
        bbfatal "cyfmac43455-sdio.bin does not point to the selected CYFMAC43455_SDIO_FIRMWARE variant"
    fi

    rm ${D}${nonarch_base_libdir}/firmware/cypress/README.txt

    install -d ${D}${sysconfdir}/modprobe.d
    install -m 0644 debian/rpi-brcmfmac.conf ${D}${sysconfdir}/modprobe.d/
}

PACKAGE_ARCH = "${MACHINE_ARCH}"

PACKAGES = "\
    ${PN}-bcm43430 \
    ${PN}-bcm43436 \
    ${PN}-bcm43436s \
    ${PN}-bcm43439 \
    ${PN}-bcm43455 \
    ${PN}-bcm43456 \
    ${PN}-license \
    ${PN}-module-conf \
"

LICENSE:${PN}-bcm43430 = "LicenseRef-binary-redist-Cypress-rpidistro"
LICENSE:${PN}-bcm43436 = "LicenseRef-Synaptics-rpidistro"
LICENSE:${PN}-bcm43436s = "LicenseRef-Synaptics-rpidistro"
LICENSE:${PN}-bcm43439 = "LicenseRef-Synaptics-rpidistro"
LICENSE:${PN}-bcm43455 = "LicenseRef-binary-redist-Cypress-rpidistro"
LICENSE:${PN}-bcm43456 = "LicenseRef-Synaptics-rpidistro"
LICENSE:${PN}-license = "GPL-2.0-only"

FILES:${PN}-bcm43430 = " \
    ${nonarch_base_libdir}/firmware/brcm/brcmfmac43430* \
    ${nonarch_base_libdir}/firmware/cypress/cyfmac43430-sdio.bin \
    ${nonarch_base_libdir}/firmware/cypress/cyfmac43430-sdio.clm_blob \
"
FILES:${PN}-bcm43436 = " \
    ${nonarch_base_libdir}/firmware/brcm/brcmfmac43436-* \
    ${nonarch_base_libdir}/firmware/brcm/brcmfmac43430b0-* \
"
FILES:${PN}-bcm43436s = "${nonarch_base_libdir}/firmware/brcm/brcmfmac43436s*"
FILES:${PN}-bcm43439 = " \
    ${nonarch_base_libdir}/firmware/brcm/brcmfmac43439* \
    ${nonarch_base_libdir}/firmware/cypress/43439A0-7.95.49.00.combined \
    ${nonarch_base_libdir}/firmware/cypress/cyfmac43439-sdio* \
"
FILES:${PN}-bcm43455 = " \
    ${nonarch_base_libdir}/firmware/brcm/brcmfmac43455* \
    ${nonarch_base_libdir}/firmware/cypress/cyfmac43455-sdio* \
"
FILES:${PN}-bcm43456 = "${nonarch_base_libdir}/firmware/brcm/brcmfmac43456*"
FILES:${PN}-license = "${nonarch_base_libdir}/firmware/copyright.firmware-nonfree-rpidistro"
FILES:${PN}-module-conf = "${sysconfdir}/modprobe.d"

RDEPENDS:${PN}-bcm43430 += "${PN}-license ${PN}-module-conf"
RDEPENDS:${PN}-bcm43436 += "${PN}-license ${PN}-module-conf"
RDEPENDS:${PN}-bcm43436s += "${PN}-license ${PN}-module-conf"
RDEPENDS:${PN}-bcm43439 += "${PN}-license ${PN}-module-conf"
RDEPENDS:${PN}-bcm43455 += "${PN}-license ${PN}-module-conf"
RDEPENDS:${PN}-bcm43456 += "${PN}-license ${PN}-module-conf"

RCONFLICTS:${PN}-bcm43430 = "linux-firmware-raspbian-bcm43430"
RCONFLICTS:${PN}-bcm43436 = "linux-firmware-bcm43436"
RCONFLICTS:${PN}-bcm43436s = "linux-firmware-bcm43436s"
RCONFLICTS:${PN}-bcm43439 = "linux-firmware-bcm43439"
RCONFLICTS:${PN}-bcm43455 = "linux-firmware-bcm43455"
RCONFLICTS:${PN}-bcm43456 = "linux-firmware-bcm43456"

RREPLACES:${PN}-bcm43430 = "linux-firmware-bcm43430"
RREPLACES:${PN}-bcm43436 = "linux-firmware-bcm43436"
RREPLACES:${PN}-bcm43436s = "linux-firmware-bcm43436s"
RREPLACES:${PN}-bcm43439 = "linux-firmware-bcm43439"
RREPLACES:${PN}-bcm43455 = "linux-firmware-bcm43455"
RREPLACES:${PN}-bcm43456 = "linux-firmware-bcm43456"

# Firmware files are not run on the CPU
INSANE_SKIP = "arch"
