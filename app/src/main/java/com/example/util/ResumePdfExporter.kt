package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.CareerState
import java.io.File
import java.io.FileOutputStream

object ResumePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 42f

    fun exportAndShare(context: Context, state: CareerState): Result<File> {
        return try {
            val file = generatePdfFile(context, state)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${state.identity.fullName} — Resume (${state.targetRole})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share VeloCareer Resume PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun buildOutputFileName(fullName: String): String {
        val safeName = fullName
            .ifBlank { "VeloCareer_Student" }
            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            .take(40)
            .ifBlank { "VeloCareer_Student" }
        return "${safeName}_Resume.pdf"
    }

    fun generatePdfFile(context: Context, state: CareerState): File {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.rgb(18, 13, 10) }
        val accentPaint = Paint().apply { color = Color.rgb(248, 95, 27); strokeWidth = 2.5f }
        val dividerPaint = Paint().apply { color = Color.rgb(220, 226, 236); strokeWidth = 1f }

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rolePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(52, 211, 153)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val identity = state.identity
        val maxContentWidth = PAGE_WIDTH - MARGIN_X * 2f

        // Header block
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, headerBgPaint)
        canvas.drawRect(0f, 118f, PAGE_WIDTH.toFloat(), 121f, accentPaint)
        canvas.drawText(identity.fullName.ifBlank { state.studentName }, MARGIN_X, 46f, namePaint)
        canvas.drawText(identity.collegeLine.ifBlank { state.collegeContext }, MARGIN_X, 68f, subtitlePaint)
        canvas.drawText(
            "${state.targetRole}  •  VeloCareer Verified (${state.readinessPercent}% Readiness)",
            MARGIN_X,
            92f,
            rolePillPaint
        )

        var y = 148f

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 44f) {
                document.finishPage(page)
                val nextInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, document.pages.size + 1).create()
                page = document.startPage(nextInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(34f)
            canvas.drawText(title.uppercase(), MARGIN_X, y, sectionTitlePaint)
            y += 6f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 16f
        }

        fun drawWrappedLines(text: String, paint: Paint, x: Float = MARGIN_X, width: Float = maxContentWidth, lineHeight: Float = 15f) {
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > width && line.isNotEmpty()) {
                    ensureSpace(lineHeight + 4f)
                    canvas.drawText(line.toString(), x, y, paint)
                    y += lineHeight
                    line = StringBuilder(word)
                } else {
                    line = StringBuilder(candidate)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight + 4f)
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
            }
        }

        // Summary
        drawSectionHeader("Profile Summary")
        drawWrappedLines(identity.summary.ifBlank { state.claritySummary }, bodyPaint)
        y += 10f

        // Core Skills
        drawSectionHeader("Verified Technical Skills")
        val skillText = if (identity.resumeSkills.isNotEmpty()) {
            identity.resumeSkills.joinToString("  •  ")
        } else {
            "In Progress — Complete modules in Learn to list verified skills."
        }
        drawWrappedLines(skillText, bodyPaint)
        y += 12f

        // Experience & Impact Bullets
        drawSectionHeader("Engineering Impact & Proof of Work")
        if (identity.resumeBullets.isEmpty()) {
            drawWrappedLines("No verified impact bullets yet. Complete micro-skills or ship projects inside VeloCareer.", mutedPaint)
        } else {
            identity.resumeBullets.forEach { bullet ->
                ensureSpace(24f)
                canvas.drawText("•", MARGIN_X, y, boldBodyPaint)
                drawWrappedLines(bullet, bodyPaint, x = MARGIN_X + 12f, width = maxContentWidth - 12f)
                y += 4f
            }
        }
        y += 10f

        // Projects
        if (state.projects.isNotEmpty()) {
            drawSectionHeader("Portfolio Projects")
            state.projects.forEach { proj ->
                ensureSpace(46f)
                val statusLabel = if (proj.completed) "Shipped" else "In Progress"
                canvas.drawText("${proj.title}  [$statusLabel]", MARGIN_X, y, boldBodyPaint)
                y += 14f
                val meta = buildString {
                    append(proj.techStack.joinToString(", "))
                    if (proj.repoUrl.isNotBlank()) append("  |  ${proj.repoUrl}")
                }
                drawWrappedLines(meta, mutedPaint)
                drawWrappedLines(proj.resumeBullet.ifBlank { proj.description }, bodyPaint)
                y += 8f
            }
        }

        // Public Profiles
        drawSectionHeader("Public Profiles")
        drawWrappedLines("LinkedIn: ${identity.linkedInHeadline}", bodyPaint)
        y += 2f
        drawWrappedLines("GitHub: ${identity.gitHubBio}", bodyPaint)

            document.finishPage(page)

            val outDir = File(context.cacheDir, "resumes").apply { mkdirs() }
            val outFile = File(outDir, buildOutputFileName(identity.fullName))
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            return outFile
        } finally {
            document.close()
        }
    }
}
