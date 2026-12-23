#!/usr/bin/env bash
# Writes the lists of tests and the changed copies of read-only sources to artifacts/.
set -euo pipefail
cd "$(dirname "$0")/.."
python3 eng/adapt-sources.py
python3 eng/adapt-fixtures.py external/quackjs artifacts/generated/QuackJsTests-clr/PlayerFixtures.kt
python3 eng/gen-runner.py artifacts/generated/QuackJsTests/Runner.kt quackJsTests external/quackjs/src/commonTest/kotlin external/quackjs/src/jvmTest/kotlin/meow/nyx/quackjs/verification/PlayerParityTest.kt
python3 eng/gen-runner.py artifacts/generated/InnerTubeXTests/Runner.kt innerTubeXTests external/innertubex/src/commonTest/kotlin external/innertubex/src/jvmCommonTest/kotlin
