package org.lectio.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/**
 * Store screenshots with a caption (ADR-042): the same size as the screen,
 * the caption in white on Lectio's indigo at the top, and the screen below it,
 * scaled down with rounded corners. Plain android.graphics, so it needs no
 * image tool on the computer that runs the test.
 */
object StoreFrame {
    private const val INDIGO = 0xFF4F46E5.toInt()
    private const val CAPTION_SHARE = 0.17f
    private const val MARGIN_SHARE = 0.04f
    private const val CORNER_SHARE = 0.035f

    /** What each screenshot shows, in a few words. */
    fun caption(name: String): String = when (name.substringAfter('-')) {
        "home" -> "Every lecture, sorted by course"
        "notes", "lecture" -> "Tap a note to hear that moment again"
        "slides" -> "Write and highlight on your PDF slides"
        "transcript" -> "Transcripts made on your phone"
        "quiz" -> "Quiz yourself from your own notes"
        "share" -> "Share notes as PDF, Word or Markdown"
        else -> "Lectio: lecture notes"
    }

    fun withCaption(screen: Bitmap, caption: String): Bitmap {
        val width = screen.width
        val height = screen.height
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(INDIGO)

        val captionHeight = (height * CAPTION_SHARE).toInt()
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = width * 0.062f
        }
        val textWidth = (width * 0.86f).toInt()
        val text = StaticLayout.Builder.obtain(caption, 0, caption.length, paint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.05f)
            .build()
        canvas.save()
        canvas.translate((width - textWidth) / 2f, (captionHeight - text.height) / 2f + height * 0.01f)
        text.draw(canvas)
        canvas.restore()

        val margin = height * MARGIN_SHARE
        val room = RectF(margin, captionHeight.toFloat(), width - margin, height - margin)
        val scale = minOf(room.width() / screen.width, room.height() / screen.height)
        val shownWidth = screen.width * scale
        val shownHeight = screen.height * scale
        val left = (width - shownWidth) / 2f
        val target = RectF(left, room.top, left + shownWidth, room.top + shownHeight)
        val corner = width * CORNER_SHARE
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(target, corner, corner, Path.Direction.CW) })
        canvas.drawBitmap(screen, Rect(0, 0, screen.width, screen.height), target, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        return out
    }
}
