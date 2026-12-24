package com.example.automation

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.core.CrustSessionManager
import com.example.core.PlannedStep
import com.example.core.StepStatus
import com.example.service.CrustAccessibilityService
import kotlinx.coroutines.delay

data class StepExecutionResult(
    val step: PlannedStep,
    val succeeded: Boolean,
    val message: String
)

class CrustActionExecutor(
    private val context: Context,
    private val toolRegistry: AndroidToolRegistry,
    private val verifier: CrustActionVerifier
) {
    private fun screenSize(): Pair<Float, Float> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        return if (wm != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().toFloat().coerceAtLeast(1f) to bounds.height().toFloat().coerceAtLeast(1f)
        } else {
            val dm: DisplayMetrics = context.resources.displayMetrics
            dm.widthPixels.toFloat().coerceAtLeast(1f) to dm.heightPixels.toFloat().coerceAtLeast(1f)
        }
    }

    fun sendToDesktopHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(home) }
    }

    private suspend fun swoopAndTapNode(
        bounds: Rect,
        label: String,
        cursorFeedbackEnabled: Boolean
    ) {
        if (!cursorFeedbackEnabled) return
        val (screenW, screenH) = screenSize()
        val nx = bounds.centerX() / screenW
        val ny = bounds.centerY() / screenH
        val nw = (bounds.width() / screenW).coerceIn(0.10f, 0.85f)
        val nh = (bounds.height() / screenH).coerceIn(0.045f, 0.22f)

        // Phase 1: Curved swoop to target bounds (lock brackets flare then snap tight)
        CrustSessionManager.moveCursor(
            normalizedX = nx,
            normalizedY = ny,
            active = true,
            label = label,
            tap = false,
            lockedOn = true,
            targetWidthNorm = nw,
            targetHeightNorm = nh
        )
        delay(390L)

        // Phase 2: Impact pulse + haptic
        CrustSessionManager.moveCursor(
            normalizedX = nx,
            normalizedY = ny,
            active = true,
            label = label,
            tap = true,
            lockedOn = true,
            targetWidthNorm = nw,
            targetHeightNorm = nh
        )
        delay(160L)
    }

    suspend fun executeStep(step: PlannedStep, cursorFeedbackEnabled: Boolean): StepExecutionResult {
        if (CrustSessionManager.isStopRequested) {
            return StepExecutionResult(
                step.copy(status = StepStatus.SKIPPED, verificationNote = "Stopped by user"),
                false,
                "Stopped by user"
            )
        }
        while (CrustSessionManager.isPaused && !CrustSessionManager.isStopRequested) {
            delay(200L)
        }

        val call = step.toolCall

        return when (call.tool) {
            "open_app", "open_sheets_budget" -> {
                val pkg = call.packageName.ifBlank {
                    if (call.tool == "open_sheets_budget") {
                        "com.google.android.apps.docs.editors.sheets"
                    } else {
                        toolRegistry.findAppByText(call.targetApp)?.packageName.orEmpty()
                    }
                }
                val label = "Launching ${call.targetApp.ifBlank { "app" }}"
                if (cursorFeedbackEnabled) {
                    CrustSessionManager.moveCursor(
                        normalizedX = 0.50f,
                        normalizedY = 0.44f,
                        active = true,
                        label = label,
                        tap = false,
                        lockedOn = false,
                        targetWidthNorm = 0.24f,
                        targetHeightNorm = 0.08f
                    )
                    delay(260L)
                    CrustSessionManager.moveCursor(
                        normalizedX = 0.50f,
                        normalizedY = 0.44f,
                        active = true,
                        label = label,
                        tap = true,
                        lockedOn = true,
                        targetWidthNorm = 0.22f,
                        targetHeightNorm = 0.07f
                    )
                }

                val launched = if (pkg.isNotBlank()) {
                    val intent = toolRegistry.createLaunchIntent(pkg)
                    if (intent != null) {
                        runCatching { context.startActivity(intent); true }.getOrDefault(false)
                    } else false
                } else false

                if (!launched) {
                    return StepExecutionResult(
                        step.copy(
                            status = StepStatus.FAILED,
                            verificationNote = "${call.targetApp.ifBlank { "Target app" }} is not installed."
                        ),
                        false,
                        "${call.targetApp.ifBlank { "Target app" }} is not installed on this device."
                    )
                }

                // Wait dynamically for target app to render on desktop
                var verified = verifier.verifyForegroundPackage(pkg)
                var attempts = 0
                while (!verified.first && attempts < 6 && !CrustSessionManager.isStopRequested) {
                    delay(420L)
                    verified = verifier.verifyForegroundPackage(pkg)
                    attempts++
                }
                StepExecutionResult(
                    step.copy(
                        status = if (verified.first) StepStatus.VERIFIED else StepStatus.RUNNING,
                        verificationNote = verified.second
                    ),
                    true,
                    verified.second
                )
            }

            "web_search" -> {
                val query = call.queryOrText.ifBlank { step.title }
                if (cursorFeedbackEnabled) {
                    CrustSessionManager.moveCursor(
                        normalizedX = 0.50f,
                        normalizedY = 0.26f,
                        active = true,
                        label = "Searching: ${query.take(18)}",
                        tap = true,
                        lockedOn = true,
                        targetWidthNorm = 0.72f,
                        targetHeightNorm = 0.065f
                    )
                    delay(320L)
                }
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val ok = runCatching { context.startActivity(intent); true }.getOrDefault(false)
                delay(700L)
                StepExecutionResult(
                    step.copy(
                        status = if (ok) StepStatus.VERIFIED else StepStatus.FAILED,
                        verificationNote = if (ok) "Opened web search for \"$query\"" else "No browser available"
                    ),
                    ok,
                    if (ok) "Search launched" else "No browser available"
                )
            }

            "find_and_tap" -> {
                val service = CrustAccessibilityService.instance
                    ?: return StepExecutionResult(
                        step.copy(
                            status = StepStatus.FAILED,
                            verificationNote = "Enable CRUST Accessibility service to tap controls."
                        ),
                        false,
                        "Accessibility service is not enabled."
                    )
                val hint = call.elementHint.ifBlank { call.queryOrText }
                var result = false to (null as Rect?)
                var attempts = 0
                while (attempts < 5 && !CrustSessionManager.isStopRequested) {
                    // First inspect without clicking if possible; perform click on match
                    result = service.findAndClick(hint)
                    if (result.second != null) {
                        swoopAndTapNode(result.second!!, "Tap: ${hint.take(16)}", cursorFeedbackEnabled)
                        break
                    }
                    delay(480L)
                    attempts++
                }
                val (ok, _) = result
                StepExecutionResult(
                    step.copy(
                        status = if (ok) StepStatus.VERIFIED else StepStatus.FAILED,
                        verificationNote = if (ok) "Tapped \"$hint\"" else "Control \"$hint\" not visible"
                    ),
                    ok,
                    if (ok) "Tapped control" else "Control not visible; try manual tap fallback"
                )
            }

            "enter_text", "create_note" -> {
                val service = CrustAccessibilityService.instance
                val text = call.queryOrText
                if (service != null) {
                    var ok = false
                    var bounds: Rect? = null
                    var attempts = 0
                    while (attempts < 4 && !CrustSessionManager.isStopRequested) {
                        val attempt = service.enterText(call.elementHint, text)
                        ok = attempt.first
                        bounds = attempt.second
                        if (bounds != null) {
                            swoopAndTapNode(bounds, "Typing text...", cursorFeedbackEnabled)
                        }
                        if (ok) break
                        delay(450L)
                        attempts++
                    }
                    if (ok) {
                        return StepExecutionResult(
                            step.copy(status = StepStatus.VERIFIED, verificationNote = "Entered text via Accessibility"),
                            true,
                            "Text entered"
                        )
                    }
                }
                if (call.tool == "create_note" && text.isNotBlank()) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                        if (call.packageName.isNotBlank()) {
                            setPackage(call.packageName)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val launched = runCatching {
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Send draft to app")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        true
                    }.getOrDefault(false)
                    return StepExecutionResult(
                        step.copy(
                            status = if (launched) StepStatus.VERIFIED else StepStatus.FAILED,
                            verificationNote = if (launched) "Opened share sheet fallback" else "Could not enter text"
                        ),
                        launched,
                        if (launched) "Draft shared safely" else "Text field not accessible"
                    )
                }
                StepExecutionResult(
                    step.copy(
                        status = StepStatus.FAILED,
                        verificationNote = "No editable accessible field exposed on current screen."
                    ),
                    false,
                    "Enable Accessibility or focus the input field first."
                )
            }

            "scroll" -> {
                val service = CrustAccessibilityService.instance
                    ?: return StepExecutionResult(
                        step.copy(status = StepStatus.FAILED, verificationNote = "Accessibility service required to scroll."),
                        false,
                        "Accessibility service required to scroll."
                    )
                if (cursorFeedbackEnabled) {
                    val startY = if (call.scrollDirection == "up") 0.32f else 0.74f
                    val endY = if (call.scrollDirection == "up") 0.72f else 0.32f
                    CrustSessionManager.moveCursor(0.50f, startY, active = true, label = "Scrolling ${call.scrollDirection}", tap = false, lockedOn = false)
                    delay(260L)
                    CrustSessionManager.moveCursor(0.50f, endY, active = true, label = "Scrolling ${call.scrollDirection}", tap = true, lockedOn = false)
                }
                val ok = service.performScroll(call.scrollDirection)
                delay(320L)
                StepExecutionResult(
                    step.copy(
                        status = if (ok) StepStatus.VERIFIED else StepStatus.FAILED,
                        verificationNote = if (ok) "Scrolled ${call.scrollDirection}" else "No scrollable view found"
                    ),
                    ok,
                    if (ok) "Scrolled" else "Scroll failed"
                )
            }

            "verify_screen" -> {
                if (cursorFeedbackEnabled) {
                    CrustSessionManager.moveCursor(
                        normalizedX = 0.50f,
                        normalizedY = 0.50f,
                        active = true,
                        label = "Verifying screen...",
                        tap = false,
                        lockedOn = true,
                        targetWidthNorm = 0.68f,
                        targetHeightNorm = 0.16f
                    )
                    delay(380L)
                }
                val check = verifier.verifyActiveScreen(call.packageName, call.elementHint)
                StepExecutionResult(
                    step.copy(
                        status = if (check.first) StepStatus.VERIFIED else StepStatus.RUNNING,
                        verificationNote = check.second
                    ),
                    true,
                    check.second
                )
            }

            else -> {
                StepExecutionResult(
                    step.copy(status = StepStatus.VERIFIED, verificationNote = "Completed inline"),
                    true,
                    "Completed"
                )
            }
        }
    }
}
