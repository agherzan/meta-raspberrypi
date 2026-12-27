#!/bin/sh

# SPDX-FileCopyrightText: Andrei Gherzan <andrei.gherzan@huawei.com>
#
# SPDX-License-Identifier: MIT

set -ex

# shellcheck disable=SC1091
. /utils.sh

GIT_REPO_PATH="/work"
CHECK_LAYER_VARIANT="${CHECK_LAYER_VARIANT:-core}"
REPOS=" \
    https://git.openembedded.org/openembedded-core \
    https://git.openembedded.org/bitbake \
"
OPTIONAL_REPOS=" \
    https://git.openembedded.org/meta-openembedded \
"
# meta-qt5 still uses the old layer format without LAYERNAME.
SKIPPED_DYNAMIC_RECIPES="meta-qt5"

# find_layer_by_name <layers> <layername>
find_layer_by_name() {
    layers="$1"
    search_name="$2"
    # shellcheck disable=SC2086
    for layer in $layers; do
        [ -f "$layer/conf/layer.conf" ] || continue
        if grep -qxF "LAYERNAME = \"$search_name\"" "$layer/conf/layer.conf"; then
            printf '%s\n' "$layer"
            return
        fi
    done
}

case "$CHECK_LAYER_VARIANT" in
    core|dynamic)
        ;;
    *)
        error "Unknown CHECK_LAYER_VARIANT: $CHECK_LAYER_VARIANT"
        ;;
esac

[ -n "$BASE_REF" ] ||
    error "Target branch is needed. Make sure that is set in BASE_REF."
[ -d "$GIT_REPO_PATH/.git" ] ||
    error "Can't find a git checkout under $GIT_REPO_PATH ."

# The GitHub runner user and the container user might differ making git error
# out with:
# 	error: fatal: detected dubious ownership in repository at '/work'
# Avoid this as the security risk is minimum here while guarding the git hooks
# via PRs.
git config --global --add safe.directory /work

if [ "$CHECK_LAYER_VARIANT" = "dynamic" ]; then
    has_dynamic_recipes=false
    for dynamic_dir in "$GIT_REPO_PATH"/dynamic-recipes/*; do
        if [ -d "$dynamic_dir" ]; then
            has_dynamic_recipes=true
            break
        fi
    done
    if [ "$has_dynamic_recipes" = false ]; then
        log "No dynamic-recipes directories found; skipping dynamic check."
        exit 0
    fi
fi

TEMP_DIR="$(mktemp -d)"
OPTIONAL_LAYERS_DIR="$TEMP_DIR/optional-layers"
cd "$TEMP_DIR"

for repo in $REPOS; do
    branch="$BASE_REF"
    if [ "$repo" = "https://git.openembedded.org/bitbake" ]; then
        branch="$(python3 "${GIT_REPO_PATH}/.github/workflows/docker-images/bitbake-branch.py" "$BASE_REF")" || exit 1
    fi
    log "Cloning $repo on branch $branch..."
    git clone --depth 1 --branch "$branch" "$repo"
done

if [ "$CHECK_LAYER_VARIANT" = "dynamic" ]; then
    mkdir "$OPTIONAL_LAYERS_DIR"
    for repo in $OPTIONAL_REPOS; do
        log "Cloning $repo on branch $BASE_REF..."
        git clone --depth 1 --branch "$BASE_REF" "$repo" \
            "$OPTIONAL_LAYERS_DIR/$(basename "$repo" .git)"
    done
fi

# shellcheck disable=SC1091,SC2240
. ./openembedded-core/oe-init-build-env build

# Build configuration
printf "\n# ------ ci ------\n" >> conf/local.conf

MACHINES="$(find "$GIT_REPO_PATH/conf/machine" -maxdepth 1 -name '*.conf' \
    -exec basename {} .conf \; | sort)"
[ -n "$MACHINES" ] ||
    error "No machines found under $GIT_REPO_PATH/conf/machine ."

if [ "$CHECK_LAYER_VARIANT" = "core" ]; then
    # shellcheck disable=SC2086
    yocto-check-layer --debug "$GIT_REPO_PATH" --machines $MACHINES
    exit 0
fi

layers="$(find "$OPTIONAL_LAYERS_DIR" -path '*/conf/layer.conf' \
    -type f | sed 's#/conf/layer.conf$##' | sort)"

activated_layers=""
for dynamic_dir in "$GIT_REPO_PATH"/dynamic-recipes/*; do
    [ -d "$dynamic_dir" ] || continue
    dynamic_name="$(basename "$dynamic_dir")"
    case " $SKIPPED_DYNAMIC_RECIPES " in
        *" $dynamic_name "*)
            log "Skipping dynamic layer $dynamic_name"
            continue
            ;;
    esac
    layer_dir="$(find_layer_by_name "$layers" "$dynamic_name")"
    [ -n "$layer_dir" ] ||
        error "dynamic-recipes/$dynamic_name has no loadable layer with LAYERNAME"
    log "Activating dynamic layer $dynamic_name ($layer_dir)"
    activated_layers="$activated_layers $layer_dir"
done

# Cross-machine signature comparison cannot pass with meta-openembedded
# enabled, as some of its recipes have machine/tune-dependent signatures.
# Run the common layer compliance and signature-integrity checks, then check
# that world parses and its dependencies resolve for every machine without
# calculating task hashes.
# shellcheck disable=SC2086
yocto-check-layer --debug "$GIT_REPO_PATH" --run-tests common \
    --dependency $layers --additional-layers $activated_layers

# checklayer restores the original bblayers.conf on exit. Re-add the layers
# under test for the per-machine world checks.
# shellcheck disable=SC2086
bitbake-layers add-layer $activated_layers "$GIT_REPO_PATH"

# Use the noop signature handler so bitbake still parses recipes and resolves
# the world task graph, but skips signature generation.
printf '\nBB_SIGNATURE_HANDLER = "noop"\n' >> conf/local.conf

for machine in $MACHINES; do
    log "Checking world parse/dependencies for $machine..."
    MACHINE="$machine" bitbake -k -S lockedsigs world
done
