package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.data.model.*
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    fun generateReportCardPdf(
        context: Context,
        school: School,
        student: Student,
        className: String,
        results: List<ResultRecord>,
        subjects: List<Subject>,
        gradeBoundaries: List<GradeBoundary>,
        positionString: String,
        totalClassStudents: Int,
        totalScore: Float,
        averageScore: Float
    ): File? {
        val pdfDocument = PdfDocument()
        
        // Multi-page state variables
        var pageNumber = 1
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        // Paints for styling
        val primaryPaint = Paint().apply {
            color = Color.parseColor("#1E3A8A") // Deep solid professional blue
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val secondaryPaint = Paint().apply {
            color = Color.parseColor("#475569") // Slate gray
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }

        val textPaintSec = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            isAntiAlias = true
        }

        val borderPaint = Paint().apply {
            color = Color.parseColor("#334155") // Dark slate for outer borders
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isAntiAlias = true
        }

        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val cardTitlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#1E3A8A")
            style = Paint.Style.FILL
        }

        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 10f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val rowAltPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        val footerPaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            textSize = 8f
            isAntiAlias = true
        }

        // Draw initial page decoration
        canvas.drawRect(RectF(30f, 30f, 565f, 812f), borderPaint)
        canvas.drawRect(RectF(30f, 30f, 565f, 50f), primaryPaint)

        var currentY = 80f

        // Helper function to check overflow and transition to a new page
        fun checkPageOverflow(requiredHeight: Float) {
            if (currentY + requiredHeight > 770f) {
                // Draw footer on outgoing page
                canvas.drawText("Downloaded electronically from SmartResult portal - Page $pageNumber - Date: 2026-06-06", 145f, 800f, footerPaint)
                
                // Finish page
                pdfDocument.finishPage(page)
                
                // Start a new page
                pageNumber++
                val newPageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                page = pdfDocument.startPage(newPageInfo)
                canvas = page.canvas
                
                // Draw border on the new page
                canvas.drawRect(RectF(30f, 30f, 565f, 812f), borderPaint)
                
                // Reset page coordinate to top-level content height
                currentY = 60f
            }
        }

        // --- SECTION 1: HEADER & SCHOOL INFO ---
        canvas.drawText(school.name.uppercase(), 50f, currentY, titlePaint)
        currentY += 16f
        
        val contactInfo = "${school.address} | Tel: ${school.phone} | Email: ${school.email}"
        canvas.drawText(contactInfo, 50f, currentY, textPaintSec)
        currentY += 12f
        
        canvas.drawLine(50f, currentY, 545f, currentY, secondaryPaint)
        currentY += 25f

        // --- SECTION 2: CARD SUBTITLE & STUDENT PROFILE BOX ---
        canvas.drawText("OFFICIAL STUDENT EVALUATION REPORT CARD", 50f, currentY, cardTitlePaint)
        currentY += 15f

        val infoBox = RectF(50f, currentY, 545f, currentY + 110f)
        val infoFillPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC") // Off-white
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(infoBox, 6f, 6f, infoFillPaint)
        canvas.drawRoundRect(infoBox, 6f, 6f, secondaryPaint)

        val gridYStart = currentY + 20f
        canvas.drawText("Student Name:", 65f, gridYStart, textPaintSec)
        canvas.drawText(student.fullName, 160f, gridYStart, textBoldPaint)
        canvas.drawText("Admission No:", 340f, gridYStart, textPaintSec)
        canvas.drawText(student.admissionNumber, 440f, gridYStart, textBoldPaint)

        val gridYSecond = currentY + 45f
        canvas.drawText("Class:", 65f, gridYSecond, textPaintSec)
        canvas.drawText(className, 160f, gridYSecond, textBoldPaint)
        canvas.drawText("Gender:", 340f, gridYSecond, textPaintSec)
        canvas.drawText(student.gender, 440f, gridYSecond, textBoldPaint)

        val gridYThird = currentY + 70f
        canvas.drawText("Date of Birth:", 65f, gridYThird, textPaintSec)
        canvas.drawText(student.dateOfBirth, 160f, gridYThird, textPaint)
        canvas.drawText("Parent Mobile:", 340f, gridYThird, textPaintSec)
        canvas.drawText(student.parentPhone, 440f, gridYThird, textPaint)

        val gridYFourth = currentY + 95f
        canvas.drawText("Session:", 65f, gridYFourth, textPaintSec)
        canvas.drawText(school.currentSession, 160f, gridYFourth, textBoldPaint)
        canvas.drawText("Term:", 340f, gridYFourth, textPaintSec)
        canvas.drawText(school.currentTerm, 440f, gridYFourth, textBoldPaint)

        currentY += 125f

        // --- SECTION 3: SUBJECT PERFORMANCE TABLE ---
        canvas.drawText("SUBJECT PERFORMANCE BREAKDOWN", 50f, currentY, cardTitlePaint)
        currentY += 12f

        // Table Header
        val headerRect = RectF(50f, currentY, 545f, currentY + 24f)
        canvas.drawRect(headerRect, tableHeaderPaint)

        canvas.drawText("SUBJECT", 60f, currentY + 16f, headerTextPaint)
        canvas.drawText("TEST (40)", 220f, currentY + 16f, headerTextPaint)
        canvas.drawText("EXAM (60)", 290f, currentY + 16f, headerTextPaint)
        canvas.drawText("TOTAL (100)", 360f, currentY + 16f, headerTextPaint)
        canvas.drawText("GRADE", 430f, currentY + 16f, headerTextPaint)
        canvas.drawText("REMARK", 480f, currentY + 16f, headerTextPaint)

        var tableStartYOnPage = currentY
        currentY += 24f

        results.forEachIndexed { index, record ->
            // Before drawing a row, verify page height constraints
            val beforeCheckPage = pageNumber
            checkPageOverflow(22f)
            
            // If we transitioned to a new page, draw continuation table header
            if (pageNumber > beforeCheckPage) {
                val subHeaderRect = RectF(50f, currentY, 545f, currentY + 24f)
                canvas.drawRect(subHeaderRect, tableHeaderPaint)
                canvas.drawText("SUBJECT (CONTINUED)", 60f, currentY + 16f, headerTextPaint)
                canvas.drawText("TEST (40)", 220f, currentY + 16f, headerTextPaint)
                canvas.drawText("EXAM (60)", 290f, currentY + 16f, headerTextPaint)
                canvas.drawText("TOTAL (100)", 360f, currentY + 16f, headerTextPaint)
                canvas.drawText("GRADE", 430f, currentY + 16f, headerTextPaint)
                canvas.drawText("REMARK", 480f, currentY + 16f, headerTextPaint)
                
                tableStartYOnPage = currentY
                currentY += 24f
            }

            val isEven = index % 2 == 0
            if (isEven) {
                val rowBg = RectF(50f, currentY, 545f, currentY + 22f)
                canvas.drawRect(rowBg, rowAltPaint)
            }
            
            val rowBorderY = currentY + 22f
            canvas.drawLine(50f, rowBorderY, 545f, rowBorderY, secondaryPaint)

            val subjName = subjects.find { it.id == record.subjectId }?.name ?: "Unknown Subject"
            val testStr = String.format("%.1f", record.testScore)
            val examStr = String.format("%.1f", record.examScore)
            val totalScoreVal = record.testScore + record.examScore
            val totalStr = String.format("%.1f", totalScoreVal)

            var autoGrade = "F"
            for (boundary in gradeBoundaries) {
                if (totalScoreVal >= boundary.minScore && totalScoreVal <= boundary.maxScore) {
                    autoGrade = boundary.grade
                    break
                }
            }

            val autoRemark = when (autoGrade) {
                "A" -> "Excellent"
                "B" -> "Very Good"
                "C" -> "Good"
                "D" -> "Fair"
                "E" -> "Passable"
                else -> "Fail"
            }

            canvas.drawText(subjName, 60f, currentY + 15f, textPaint)
            canvas.drawText(testStr, 222f, currentY + 15f, textPaint)
            canvas.drawText(examStr, 292f, currentY + 15f, textPaint)
            canvas.drawText(totalStr, 362f, currentY + 15f, textBoldPaint)
            canvas.drawText(autoGrade, 432f, currentY + 15f, textBoldPaint)
            canvas.drawText(autoRemark, 482f, currentY + 15f, textPaint)

            currentY += 22f
        }

        // Draw side columns to frame the table
        canvas.drawLine(50f, tableStartYOnPage, 50f, currentY, secondaryPaint)
        canvas.drawLine(545f, tableStartYOnPage, 545f, currentY, secondaryPaint)

        currentY += 20f

        // --- SECTION 4: PERFORMANCE SUMMARY BOX ---
        // Auto overall totals for test and exam and overall percentage
        val overallTestSum = results.sumOf { it.testScore.toDouble() }.toFloat()
        val overallExamSum = results.sumOf { it.examScore.toDouble() }.toFloat()
        val overallPercentageVal = if (results.isNotEmpty()) {
            ((overallTestSum + overallExamSum) / (results.size * 100f)) * 100f
        } else {
            0f
        }

        checkPageOverflow(105f)

        val summaryBox = RectF(50f, currentY, 545f, currentY + 95f)
        val summaryBgPaint = Paint().apply {
            color = Color.parseColor("#EFF6FF") // Soft blue
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(summaryBox, 4f, 4f, summaryBgPaint)
        canvas.drawRoundRect(summaryBox, 4f, 4f, secondaryPaint)

        val summaryY1 = currentY + 22f
        canvas.drawText("TEST SUM TOTAL:", 65f, summaryY1, textPaintSec)
        canvas.drawText(String.format("%.1f", overallTestSum), 190f, summaryY1, textBoldPaint)
        canvas.drawText("EXAM SUM TOTAL:", 300f, summaryY1, textPaintSec)
        canvas.drawText(String.format("%.1f", overallExamSum), 410f, summaryY1, textBoldPaint)

        val summaryY2 = currentY + 47f
        canvas.drawText("CUMULATIVE TOTAL:", 65f, summaryY2, textPaintSec)
        canvas.drawText(String.format("%.1f", totalScore), 190f, summaryY2, textBoldPaint)
        canvas.drawText("OVERALL PERCENT:", 300f, summaryY2, textPaintSec)
        canvas.drawText(String.format("%.2f %%", overallPercentageVal), 410f, summaryY2, textBoldPaint)

        val summaryY3 = currentY + 72f
        canvas.drawText("CLASS POSITION:", 65f, summaryY3, textPaintSec)
        canvas.drawText("$positionString out of $totalClassStudents", 190f, summaryY3, textBoldPaint)
        canvas.drawText("TERM AVERAGE:", 300f, summaryY3, textPaintSec)
        canvas.drawText(String.format("%.2f %%", averageScore), 410f, summaryY3, textBoldPaint)

        currentY += 115f

        // --- SECTION 5: CUSTOM COMMENTS & REMARKS ---
        val firstRecord = results.firstOrNull()
        val teacherRem = firstRecord?.teacherRemark ?: "Excellent academic concentration this term."
        val principalRem = firstRecord?.principalRemark ?: "Approved. Highly commendable result."

        // Text wrapper helper function
        fun wrapTextIntoLines(text: String, maxWidth: Float, paint: Paint): List<String> {
            val words = text.split(" ")
            val lines = mutableListOf<String>()
            var currentLine = ""
            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                val testWidth = paint.measureText(testLine)
                if (testWidth > maxWidth) {
                    lines.add(currentLine)
                    currentLine = word
                } else {
                    currentLine = testLine
                }
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine)
            }
            return lines
        }

        val teacherLines = wrapTextIntoLines(teacherRem, 460f, textPaint)
        val principalLines = wrapTextIntoLines(principalRem, 460f, textPaint)

        val spacing = 14f
        val teacherTextHeight = teacherLines.size * spacing
        val principalTextHeight = principalLines.size * spacing
        val remarksBoxLen = 22f + teacherTextHeight + 25f + principalTextHeight + 15f

        checkPageOverflow(remarksBoxLen + 15f)

        val remarksBox = RectF(50f, currentY, 545f, currentY + remarksBoxLen)
        canvas.drawRoundRect(remarksBox, 4f, 4f, infoFillPaint)
        canvas.drawRoundRect(remarksBox, 4f, 4f, secondaryPaint)

        var remarksY = currentY + 18f
        canvas.drawText("TEACHER REMARK: ", 65f, remarksY, textPaintSec)
        remarksY += 15f
        teacherLines.forEach { line ->
            canvas.drawText(line, 65f, remarksY, textPaint)
            remarksY += spacing
        }

        remarksY += 12f
        canvas.drawText("HEAD TEACHER / ADMIN REMARK: ", 65f, remarksY, textPaintSec)
        remarksY += 15f
        principalLines.forEach { line ->
            canvas.drawText(line, 65f, remarksY, textPaint)
            remarksY += spacing
        }

        currentY += remarksBoxLen + 25f

        // --- SECTION 6: ENDORSEMENTS & STAMPS ---
        checkPageOverflow(60f)

        canvas.drawLine(65f, currentY + 20f, 215f, currentY + 20f, secondaryPaint)
        canvas.drawText("Class Teacher Signature", 80f, currentY + 34f, textPaintSec)

        canvas.drawLine(375f, currentY + 20f, 525f, currentY + 20f, secondaryPaint)
        canvas.drawText("Principal Stamp & Signature", 380f, currentY + 34f, textPaintSec)
        
        currentY += 55f

        // Clean up last page footer
        canvas.drawText("Downloaded electronically from SmartResult portal - Page $pageNumber - Date: 2026-06-06", 145f, 800f, footerPaint)

        // Save PDF documentation file to cache
        pdfDocument.finishPage(page)
        
        val pdfDir = File(context.cacheDir, "reports")
        if (!pdfDir.exists()) {
            pdfDir.mkdirs()
        }
        val pdfFile = File(pdfDir, "SmartResult_${student.admissionNumber}.pdf")
        
        return try {
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()
            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }
}
