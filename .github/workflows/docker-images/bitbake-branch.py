#!/usr/bin/env python3

# SPDX-FileCopyrightText: Andrei Gherzan <andrei@gherzan.com>
#
# SPDX-License-Identifier: MIT

"""Resolve the BitBake branch for a meta-raspberrypi target branch.

BitBake uses version-numbered branches (for example 2.18), while Yocto
releases use codenames (for example wrynose). This maps a release codename
to the corresponding BitBake branch using the Yocto Project release
dashboard.

``master`` is special-cased because it is not a release codename.
"""

import json
import sys
import urllib.request

DASHBOARD_URL = "https://dashboard.yoctoproject.org/releases.json"


def main():
    """Print the BitBake branch for the release codename in argv[1]."""
    if len(sys.argv) != 2:
        sys.exit("Usage: bitbake-branch.py <release>")

    base = sys.argv[1]
    if base == "master":
        print("master")
        return

    try:
        with urllib.request.urlopen(DASHBOARD_URL, timeout=30) as response:
            releases = json.load(response)
    except OSError as ex:
        sys.exit(f"Failed to fetch {DASHBOARD_URL}: {ex}")
    except json.JSONDecodeError as ex:
        sys.exit(f"Invalid JSON from {DASHBOARD_URL}: {ex}")

    for release in releases:
        if release.get("release_codename", "").lower() == base.lower():
            version = release.get("bitbake_version")
            if version:
                print(version)
                return

    sys.exit(f"No BitBake branch mapping in {DASHBOARD_URL} for {base}")


if __name__ == "__main__":
    main()
