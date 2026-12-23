package pages

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.font.FontFamily
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.onboarding.OnboardingContent
import com.metrolist.shared.ui.onboarding.OnboardingPage
import com.metrolist.shared.ui.onboarding.OnboardingPageContent
import org.jetbrains.compose.resources.stringResource

const val WIDTH = 420
const val HEIGHT = 760

/** Supply only the two page models. No app startup, accounts, images or platform permission requests. */
@Composable
fun Pages(font: FontFamily, finish: Boolean, nextPage: () -> Unit) {
    val dispatcher = rememberNavigationEventDispatcherOwner(parent = null)
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides dispatcher) {
        MaterialTheme(typography = Typography(fontFamily = font)) {
            Surface {
                val model = OnboardingPageContent(
                    page = if (finish) OnboardingPage.FINISH else OnboardingPage.NOTIFICATIONS,
                    title = stringResource(if (finish) Res.string.onboarding_finish_title else Res.string.onboarding_notifications_title),
                    description = stringResource(if (finish) Res.string.onboarding_finish_description else Res.string.onboarding_notifications_description),
                    icon = if (finish) MetrolistIcons.Filled.Check else MetrolistIcons.Outlined.NotificationsNone,
                    step = if (finish) 2 else 1,
                    stepCount = 2,
                    primaryLabel = stringResource(if (finish) Res.string.done else Res.string.yes),
                    secondaryLabel = if (finish) null else stringResource(Res.string.no),
                    isWorking = false,
                    error = null,
                    backLabel = stringResource(Res.string.back),
                    onPrimary = nextPage,
                    onSecondary = nextPage,
                    onBack = null,
                )
                OnboardingContent(model, welcomeContent = { _: Modifier -> }, featureContent = {})
            }
        }
    }
}

/** The first page at rest, every frame of the short fade and scale after the click, and the second page at rest. */
fun pageName(frame: Int): String? = when (frame) {
    30 -> "notifications"
    in 35..46 -> "transition-$frame"
    90 -> "finish"
    else -> null
}

/** Fails when the recorded frames miss the transition: then the comparison would only cover two still pages. */
fun checkTransition(pictures: Map<String, ByteArray>) {
    val ends = listOf(pictures.getValue("notifications"), pictures.getValue("finish"))
    val between = pictures.filterKeys { it.startsWith("transition") }.filterValues { png -> ends.none(png::contentEquals) }
    check(between.size >= 3) { "Only ${between.size} frames show the transition: ${between.keys}" }
    println("frames within the transition: ${between.keys.joinToString()}")
}

/** Click inside the first page's primary button, then move out of the way. */
fun sendInput(frame: Int, send: (PointerEventType, Float, Float, Long) -> Unit) {
    val time = frame * 16_666_667L / 1_000_000L
    when (frame) {
        31 -> {
            send(PointerEventType.Move, 275f, 716f, time)
            send(PointerEventType.Press, 275f, 716f, time + 1)
        }
        34 -> send(PointerEventType.Release, 275f, 716f, time)
        35 -> send(PointerEventType.Move, 10f, 10f, time)
    }
}
