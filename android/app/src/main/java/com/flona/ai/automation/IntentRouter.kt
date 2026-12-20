package com.flona.ai.automation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Turns a Hindi / English / Hinglish sentence into a device action, or returns Command.None for chat. */
object IntentRouter {
    private val fillers = Regex(
        "\\b(youtube|par|pe|on|search|karo|kar|do|dhundo|dhoondo|chalao|play|video|videos|open|kholo|khol|please)\\b"
    )
    private const val NEW_TASK = Intent.FLAG_ACTIVITY_NEW_TASK

    fun route(ctx: Context, raw: String): Command {
        val t = raw.lowercase().trim()
        if (t.isEmpty()) return Command.None

        when {
            t == "back" || t == "peeche jao" -> return Command.Screen(ScreenAction.Back)
            t == "home" || t == "home screen" -> return Command.Screen(ScreenAction.Home)
            t.contains("scroll down") || t.contains("neeche scroll") -> return Command.Screen(ScreenAction.ScrollDown)
            t.contains("scroll up") || t.contains("upar scroll") -> return Command.Screen(ScreenAction.ScrollUp)
        }

        // WhatsApp message: opens the chat prefilled; the user still taps Send in WhatsApp.
        Regex("whatsapp.*?(?:message|msg|bhejo|send)\\s+(?:to\\s+)?(\\+?\\d[\\d\\s]{6,})\\s*(?:ko)?\\s*[:\\-]?\\s*(.+)")
            .find(t)?.let { m ->
                val number = m.groupValues[1].filter { it.isDigit() }
                val text = m.groupValues[2].trim()
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number?text=${Uri.encode(text)}"))
                    .addFlags(NEW_TASK)
                return Command.Confirm("WhatsApp par $number ko yeh message bhejna hai: \"$text\"?") {
                    ctx.startActivity(intent)
                }
            }

        // Phone call: requires confirmation, then ACTION_CALL (falls back to dialer without permission).
        Regex("(?:call|phone|fon)\\s*(?:karo|kar do)?\\s*(?:to\\s+)?(\\+?\\d[\\d\\s]{5,})")
            .find(t)?.let { m ->
                val number = m.groupValues[1].filter { it.isDigit() || it == '+' }
                return Command.Confirm("$number par call karun?") {
                    val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) ==
                        PackageManager.PERMISSION_GRANTED
                    val action = if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL
                    ctx.startActivity(Intent(action, Uri.parse("tel:$number")).addFlags(NEW_TASK))
                }
            }

        if (t.contains("youtube")) {
            val query = t.replace(fillers, " ").replace(Regex("\\s+"), " ").trim()
            val uri = if (query.isBlank()) Uri.parse("https://www.youtube.com")
            else Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
            val label = if (query.isBlank()) "YouTube" else "YouTube par \"$query\""
            return Command.Open(Intent(Intent.ACTION_VIEW, uri).addFlags(NEW_TASK), label)
        }

        Regex("alarm.*?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|baje)?").find(t)?.let { m ->
            var hour = m.groupValues[1].toInt()
            val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
            if (m.groupValues[3] == "pm" && hour < 12) hour += 12
            val intent = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "FLONA alarm")
                .addFlags(NEW_TASK)
            return Command.Open(intent, "alarm $hour:${minute.toString().padStart(2, '0')}")
        }

        Regex("timer.*?(\\d+)\\s*(second|sec|minute|min)").find(t)?.let { m ->
            val n = m.groupValues[1].toInt()
            val seconds = if (m.groupValues[2].startsWith("sec")) n else n * 60
            val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                .addFlags(NEW_TASK)
            return Command.Open(intent, "$n ${m.groupValues[2]} ka timer")
        }

        Regex("^(?:open|kholo|khol do|start|chalu karo)\\s+(.+)$").find(t)?.let { m ->
            val name = m.groupValues[1].trim()
            when {
                name.contains("camera") -> return Command.Open(Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(NEW_TASK), "Camera")
                name.contains("gallery") || name.contains("photos") -> return Command.Open(
                    Intent(Intent.ACTION_VIEW).setType("image/*").addFlags(NEW_TASK), "Gallery")
                name.contains("setting") -> return Command.Open(Intent(Settings.ACTION_SETTINGS).addFlags(NEW_TASK), "Settings")
                name.contains("browser") || name.contains("chrome") -> return Command.Open(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).addFlags(NEW_TASK), "Browser")
            }
            findInstalledApp(ctx, name)?.let { (pkg, label) ->
                ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { launch ->
                    return Command.Open(launch.addFlags(NEW_TASK), label)
                }
            }
        }

        return Command.None
    }

    private fun findInstalledApp(ctx: Context, name: String): Pair<String, String>? {
        val pm = ctx.packageManager
        val launchable = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        return launchable
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .firstOrNull { (_, label) ->
                val l = label.lowercase()
                l.contains(name) || (name.length > 2 && name.contains(l))
            }
    }
}
