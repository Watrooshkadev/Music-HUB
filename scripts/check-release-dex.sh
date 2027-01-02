#!/usr/bin/env bash
# Catch oversized Compose methods in the packaged app, after D8 compilation.
set -euo pipefail

apk=${1:-app/build/outputs/apk/release/app-release-unsigned.apk}
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME or ANDROID_SDK_ROOT}}
dexdump=$(find "$sdk/build-tools" -type f -name dexdump | sort -V | tail -1)

# ART's IsLargeMethod heuristic is a regression guard, not a full verifier.
"$dexdump" "$apk" | awk '
    $1 == "Class" && $2 == "descriptor" {
        app = ($4 ~ /Lcom\/watrooshkadev\/musichub\//)
        class = $4
    }
    app && $1 == "name" { method = $3 }
    app && $1 == "registers" { registers = $3 }
    app && $1 == "insns" && $2 == "size" {
        if (class ~ /\/MainActivityKt;/) found = 1
        if (registers * $4 > 4 * 1024 * 1024) {
            print "Oversized DEX method:", class, method, registers, "registers,", $4, "code units"
            failed = 1
        }
    }
    END {
        if (!found) print "MainActivityKt missing from DEX inspection"
        exit (failed || !found)
    }
'
