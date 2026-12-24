package com.example.automation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.core.AgentPreset
import com.example.core.SupportedAppInfo

class AndroidToolRegistry(private val context: Context) {

    private val baseApps = listOf(
        SupportedAppInfo(
            name = "Google Sheets",
            packageName = "com.google.android.apps.docs.editors.sheets",
            category = "Spreadsheets",
            aliases = listOf("google sheets", "sheets", "spreadsheet", "budget sheet", "sheet")
        ),
        SupportedAppInfo(
            name = "Google Docs",
            packageName = "com.google.android.apps.docs.editors.docs",
            category = "Documents",
            aliases = listOf("google docs", "docs", "document")
        ),
        SupportedAppInfo(
            name = "Chrome",
            packageName = "com.android.chrome",
            category = "Browser",
            aliases = listOf("chrome", "browser", "web", "google")
        ),
        SupportedAppInfo(
            name = "Gmail",
            packageName = "com.google.android.gm",
            category = "Email",
            aliases = listOf("gmail", "mail", "email", "inbox")
        ),
        SupportedAppInfo(
            name = "Calendar",
            packageName = "com.google.android.calendar",
            category = "Planning",
            aliases = listOf("calendar", "schedule", "event", "meeting")
        ),
        SupportedAppInfo(
            name = "Google Keep",
            packageName = "com.google.android.keep",
            category = "Notes",
            aliases = listOf("keep", "notes", "note", "checklist")
        ),
        SupportedAppInfo(
            name = "Clock",
            packageName = "com.google.android.deskclock",
            category = "Utilities",
            aliases = listOf("clock", "alarm", "timer")
        ),
        SupportedAppInfo(
            name = "Calculator",
            packageName = "com.google.android.calculator",
            category = "Utilities",
            aliases = listOf("calculator", "calc")
        ),
        SupportedAppInfo(
            name = "Messages",
            packageName = "com.google.android.apps.messaging",
            category = "Communication",
            aliases = listOf("messages", "sms", "text message")
        ),
        SupportedAppInfo(
            name = "Settings",
            packageName = "com.android.settings",
            category = "System",
            aliases = listOf("settings", "wifi", "bluetooth", "display")
        ),
        SupportedAppInfo(
            name = "YouTube",
            packageName = "com.google.android.youtube",
            category = "Media",
            aliases = listOf("youtube", "video")
        ),
        SupportedAppInfo(
            name = "Maps",
            packageName = "com.google.android.apps.maps",
            category = "Navigation",
            aliases = listOf("maps", "directions", "navigate")
        )
    )

    fun getSupportedApps(): List<SupportedAppInfo> {
        val pm = context.packageManager
        return baseApps.map { app ->
            val installed = try {
                pm.getLaunchIntentForPackage(app.packageName) != null ||
                    pm.getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES) != null
            } catch (_: Exception) {
                false
            }
            app.copy(isInstalled = installed)
        }
    }

    fun findAppByText(query: String): SupportedAppInfo? {
        val lower = query.lowercase()
        val apps = getSupportedApps()
        return apps.firstOrNull { app ->
            app.packageName.lowercase() == lower ||
                app.name.lowercase() in lower ||
                app.aliases.any { alias -> alias in lower }
        }
    }

    fun createLaunchIntent(packageName: String): Intent? {
        return context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }

    fun getAgentPresets(): List<AgentPreset> = listOf(
        AgentPreset(
            id = "sheets_operator",
            title = "Sheets Builder",
            subtitle = "Spreadsheets & budgets",
            description = "Opens Google Sheets, locates create controls, and prepares structured templates.",
            samplePrompt = "Open Google Sheets and create a monthly budget spreadsheet",
            targetApp = "Google Sheets"
        ),
        AgentPreset(
            id = "research_agent",
            title = "Research",
            subtitle = "Find & Explore",
            description = "Searches the web in Chrome and summarizes findings cleanly.",
            samplePrompt = "Compare the best lightweight Android AI tools and open Chrome search",
            targetApp = "Chrome"
        ),
        AgentPreset(
            id = "organize_agent",
            title = "Organize",
            subtitle = "Plan & Manage",
            description = "Opens Calendar or Keep notes to organize schedules and daily priorities.",
            samplePrompt = "Open Keep and create a daily checklist for tomorrow",
            targetApp = "Google Keep"
        ),
        AgentPreset(
            id = "create_agent",
            title = "Create",
            subtitle = "Build & Generate",
            description = "Drafts structured docs, outlines, tables, and notes ready for review.",
            samplePrompt = "Draft a crisp 5-day launch plan document",
            targetApp = "Google Docs"
        )
    )
}
