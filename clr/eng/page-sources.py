#!/usr/bin/env python3
"""Build a small Compose test without waiting for all of shared. Reuse the app's generated resources, layout breakpoints and navigation motion."""
from pathlib import Path
import os, re
os.chdir(Path(__file__).resolve().parent.parent)
ui = Path("../shared/src/commonMain/kotlin/com/metrolist/shared/ui")
gen = Path("../shared/build/generated/compose/resourceGenerator/kotlin")
out = Path("artifacts/generated/Pages")
out.mkdir(parents=True, exist_ok=True)

def write(name, text):
    path = out / (name + ".kt")
    if not path.exists() or path.read_text() != text:
        path.write_text(text)

nav = ui / "navigation"
width = (nav / "AdaptiveNavigationScaffold.kt").read_text()
write("Width", """package com.metrolist.shared.ui.navigation
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass

""" + width[width.index("enum class AdaptiveWidthBreakpoint"):width.index("enum class AdaptiveHeightBreakpoint")] +
      next(line for line in width.splitlines() if line.startswith("val Dp.widthBreakpoint")) + "\n")
write("NavigationTransition", (nav / "NavigationTransition.kt").read_text().split("@OptIn(ExperimentalSharedTransitionApi::class)\n@Composable\nfun NavSharedTransitionLayout(")[0])
write("NavigationPattern", (nav / "NavigationPattern.kt").read_text().split("fun navigationPattern(")[0])
write("Desktop", "package com.metrolist.shared.utils\nval isDesktop: Boolean = true\n")
# Keep the string catalog and just the generated properties used by the pages. Their byte offsets are into the app's original resources.
sources = [ui / "onboarding/OnboardingContent.kt", ui / "components/CurrentSongRow.kt", Path("tests/Pages/common/Pages.kt")]
keys = set(re.findall(r"Res\.string\.(\w+)", "\n".join(f.read_text() for f in sources)))
plural = next(gen.rglob("Plurals0.commonMain.kt")).read_text()
catalog = plural[plural.index("private val stringCatalogs"):]
strings = {}
for path in gen.rglob("String*.commonMain.kt"):
    for block in path.read_text().split("@delegate:ResourceContentHash")[1:]:
        prop = re.search(r"public val Res\.string\.(\w+):", block)
        if prop and prop[1] in keys:
            strings[prop[1]] = "@delegate:ResourceContentHash" + block[:block.index("\n    }") + 6]
assert strings.keys() == keys, keys - strings.keys()
write("Strings", plural[:plural.index("@delegate:ResourceContentHash")].replace("PluralStringResource", "StringResource") +
      catalog + "\n\n" + "\n\n".join(strings[k] for k in sorted(keys)) + "\n")
write("Res", next((gen / "commonResClass").rglob("Res.kt")).read_text())
print(len(keys), "generated string properties")
