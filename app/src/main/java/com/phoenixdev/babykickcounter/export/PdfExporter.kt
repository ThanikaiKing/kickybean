package com.phoenixdev.babykickcounter.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.data.SessionRepository
import com.phoenixdev.babykickcounter.data.prefs.Settings
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Gestation
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.ui.gestationLabel
import com.phoenixdev.babykickcounter.ui.longDateLabel
import com.phoenixdev.babykickcounter.ui.minutesShort
import com.phoenixdev.babykickcounter.ui.roundedMinutes
import com.phoenixdev.babykickcounter.ui.timeLabel
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "Share with my midwife": every finished count as an A4 PDF, written to the cache
 * and shared through a FileProvider. Nothing leaves the phone unless the user sends it.
 */
class PdfExporter(private val context: Context) {

    private val ink = 0xFF12161C.toInt()
    private val muted = 0xFF565B63.toInt()
    private val rule = 0xFFD7D4C9.toInt()

    private val medium: Typeface = font(R.font.chillax_medium) ?: Typeface.DEFAULT
    private val semibold: Typeface = font(R.font.chillax_semibold) ?: Typeface.DEFAULT_BOLD

    private fun font(id: Int): Typeface? = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull()

    /** Writes the PDF and returns a content URI for sharing. Throws [IOException] on failure. */
    @Throws(IOException::class)
    fun write(sessions: List<CountSession>, settings: Settings, today: LocalDate, zone: ZoneId, is24h: Boolean): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "baby-movement-counts-$today.pdf")

        val doc = PdfDocument()
        try {
            Writer(doc, sessions, settings, today, zone, is24h).draw()
            file.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    fun shareIntent(uri: Uri): Intent {
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Baby movement counts")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, "Share with my midwife")
    }

    private inner class Writer(
        private val doc: PdfDocument,
        private val sessions: List<CountSession>,
        private val settings: Settings,
        private val today: LocalDate,
        private val zone: ZoneId,
        private val is24h: Boolean,
    ) {
        private val pageW = 595
        private val pageH = 842
        private val margin = 48f
        private val columns = floatArrayOf(margin, 190f, 270f, 400f, 480f)

        private var pageNo = 0
        private var page: PdfDocument.Page? = null
        private var y = 0f

        private val title = paint(semibold, 22f, ink)
        private val head = paint(semibold, 10.5f, muted)
        private val body = paint(medium, 11f, ink)
        private val small = paint(medium, 9f, muted)
        private val line = Paint().apply { color = rule; strokeWidth = 0.75f }

        private fun paint(face: Typeface, size: Float, color: Int) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = size; this.color = color }

        fun draw() {
            newPage()
            text("Baby movement counts", margin, title)
            y += 22f
            text("Created ${longDateLabel(today)} with Baby Kick Counter (time to ten).", margin, small)
            y += 24f

            val facts = buildList {
                settings.dueDate?.let { due ->
                    add("Due date" to longDateLabel(due))
                    Gestation.from(due, today)?.let { add("Today" to gestationLabel(it)) }
                }
                SessionRepository.usual(sessions)?.let { add("Usual time to ten" to "About ${roundedMinutes(it).coerceAtLeast(1)} min (median of last 7)") }
                add("Counts" to "${sessions.count { it.outcome == Outcome.COMPLETED }} reached ten, " +
                    "${sessions.count { it.outcome == Outcome.TIMED_OUT }} stopped at two hours")
            }
            facts.forEach { (k, v) ->
                text(k, margin, head)
                text(v, columns[1], body)
                y += 18f
            }
            y += 16f
            tableHeader()

            val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())
            sessions.sortedByDescending { it.startedAt }.forEach { s ->
                if (y > pageH - 80) {
                    newPage()
                    tableHeader()
                }
                val start = s.startedAt!!.atZone(zone)
                text(start.toLocalDate().format(dateFmt), columns[0], body)
                text(timeLabel(start.toLocalTime(), is24h), columns[1], body)
                text(
                    when (s.outcome) {
                        Outcome.COMPLETED -> "10 movements"
                        else -> "${s.count} in 2 hours"
                    },
                    columns[2], body,
                )
                text(if (s.outcome == Outcome.COMPLETED) minutesShort(s.durationMs ?: 0) else "Over 2 h", columns[3], body)
                text(feelText(s.feel), columns[4], body)
                y += 8f
                page!!.canvas.drawLine(margin, y, pageW - margin, y, line)
                y += 14f
            }
            if (sessions.isEmpty()) {
                text("No counts yet.", margin, body)
            }
            finishPage()
        }

        private fun feelText(feel: Feel?) = when (feel) {
            Feel.STRONG -> "Strong"
            Feel.GENTLE -> "Gentle"
            Feel.USUAL -> "Like usual"
            null -> "–"
        }

        private fun tableHeader() {
            listOf("Date", "Started", "Result", "Time to ten", "Felt").forEachIndexed { i, label ->
                text(label, columns[i], head)
            }
            y += 8f
            page!!.canvas.drawLine(margin, y, pageW - margin, y, line.apply { color = muted })
            line.color = rule
            y += 16f
        }

        private fun text(value: String, x: Float, paint: Paint) {
            page!!.canvas.drawText(value, x, y, paint)
        }

        private fun newPage() {
            finishPage()
            pageNo += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            y = margin + 16f
        }

        private fun finishPage() {
            val p = page ?: return
            val footY = pageH - 32f
            p.canvas.drawText(
                "A counting aid, not a diagnosis. If movements change, call the maternity unit straight away.",
                margin, footY, small,
            )
            p.canvas.drawText("Page $pageNo", pageW - margin - small.measureText("Page $pageNo"), footY, small)
            doc.finishPage(p)
            page = null
        }
    }
}
