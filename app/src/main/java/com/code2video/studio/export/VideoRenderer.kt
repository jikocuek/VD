package com.code2video.studio.export

import android.content.Context
import android.graphics.*
import android.media.*
import android.os.Environment
import android.util.Log
import com.code2video.studio.data.*
import com.code2video.studio.engine.AnimationGenerator
import com.code2video.studio.engine.CodeAnalyzer
import com.code2video.studio.engine.TokenType
import com.code2video.studio.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

class VideoRenderer(private val context: Context) {

    private val analyzer = CodeAnalyzer()
    private val generator = AnimationGenerator(analyzer)

    companion object {
        private const val TAG = "VideoRenderer"
        private const val MIME_TYPE = "video/avc"
        private const val BIT_RATE = 8_000_000
        private const val I_FRAME_INTERVAL = 1
        private const val TIMEOUT_US = 10_000L
    }

    fun renderVideo(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        settings: ExportSettings
    ): Flow<RenderProgress> = flow {
        emit(RenderProgress.Analyzing(0.1f))

        try {
            val frames = generator.generateFrames(code, language, config) { current, total ->
                // Progress is emitted outside, but we can track
            }
            emit(RenderProgress.Analyzing(0.3f))
            emit(RenderProgress.GeneratingFrames(0, frames.size))

            val width = when (settings.aspectRatio) {
                AspectRatio.RATIO_16_9 -> if (settings.resolution == VideoResolution.P1080) 1920 else 1280
                AspectRatio.RATIO_9_16 -> if (settings.resolution == VideoResolution.P1080) 1080 else 720
                AspectRatio.RATIO_1_1 -> if (settings.resolution == VideoResolution.P1080) 1080 else 720
            }
            val height = when (settings.aspectRatio) {
                AspectRatio.RATIO_16_9 -> if (settings.resolution == VideoResolution.P1080) 1080 else 720
                AspectRatio.RATIO_9_16 -> if (settings.resolution == VideoResolution.P1080) 1920 else 1280
                AspectRatio.RATIO_1_1 -> if (settings.resolution == VideoResolution.P1080) 1080 else 720
            }

            val outputDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                "Code2Video"
            ).apply { mkdirs() }

            val outputFile = File(outputDir, settings.outputFileName)
            if (outputFile.exists()) outputFile.delete()

            emit(RenderProgress.Encoding(0f))

            encodeFramesToMp4(
                frames = frames,
                code = code,
                language = language,
                width = width,
                height = height,
                fps = settings.fps,
                outputPath = outputFile.absolutePath,
                onProgress = { p ->
                    // Note: flow emit from callback needs care; simplified progress
                }
            )

            emit(RenderProgress.Encoding(1f))
            emit(RenderProgress.Completed(outputFile.absolutePath))
        } catch (e: Exception) {
            Log.e(TAG, "Render failed", e)
            emit(RenderProgress.Error(e.message ?: "Unknown rendering error"))
        }
    }

    private suspend fun encodeFramesToMp4(
        frames: List<RenderFrame>,
        code: String,
        language: CodeLanguage,
        width: Int,
        height: Int,
        fps: Int,
        outputPath: String,
        onProgress: (Float) -> Unit
    ) = withContext(Dispatchers.Default) {
        val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
        }

        // Use BYTE_BUFFER mode for simplicity and reliability across devices
        val encoderFormat = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
        }

        val encoder = MediaCodec.createEncoderByType(MIME_TYPE)
        encoder.configure(encoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val muxer = MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        val bufferInfo = MediaCodec.BufferInfo()
        val frameDurationUs = 1_000_000L / fps

        val paint = createPaint()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        try {
            frames.forEachIndexed { index, frame ->
                // Draw frame to bitmap
                drawCodeFrame(canvas, paint, frame, language, width, height)

                // Convert bitmap to YUV and feed to encoder
                val yuv = bitmapToYuv420(bitmap, width, height)

                val inputBufferIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
                if (inputBufferIndex >= 0) {
                    val inputBuffer = encoder.getInputBuffer(inputBufferIndex)
                    inputBuffer?.clear()
                    inputBuffer?.put(yuv)
                    val presentationTimeUs = index * frameDurationUs
                    encoder.queueInputBuffer(
                        inputBufferIndex,
                        0,
                        yuv.size,
                        presentationTimeUs,
                        if (index == frames.lastIndex) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                    )
                }

                // Drain encoder
                var outputAvailable = true
                while (outputAvailable) {
                    val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            outputAvailable = false
                        }
                        outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw RuntimeException("Format changed twice")
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outputBufferIndex >= 0 -> {
                            val outputBuffer = encoder.getOutputBuffer(outputBufferIndex)
                                ?: throw RuntimeException("Encoder output buffer null")
                            if (bufferInfo.size > 0 && muxerStarted) {
                                outputBuffer.position(bufferInfo.offset)
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outputBuffer, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outputBufferIndex, false)
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputAvailable = false
                            }
                        }
                    }
                }

                if (index % 5 == 0) {
                    onProgress(index.toFloat() / frames.size)
                }
            }

            // Final drain
            drainEncoder(encoder, muxer, trackIndex, muxerStarted, bufferInfo)
        } finally {
            encoder.stop()
            encoder.release()
            if (muxerStarted) {
                muxer.stop()
            }
            muxer.release()
            bitmap.recycle()
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        trackIndex: Int,
        muxerStarted: Boolean,
        bufferInfo: MediaCodec.BufferInfo
    ) {
        while (true) {
            val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
            if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outputBufferIndex >= 0) {
                val outputBuffer = encoder.getOutputBuffer(outputBufferIndex) ?: continue
                if (bufferInfo.size > 0 && muxerStarted) {
                    outputBuffer.position(bufferInfo.offset)
                    outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                    muxer.writeSampleData(trackIndex, outputBuffer, bufferInfo)
                }
                encoder.releaseOutputBuffer(outputBufferIndex, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
    }

    private fun createPaint(): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 28f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
    }

    private fun drawCodeFrame(
        canvas: Canvas,
        paint: Paint,
        frame: RenderFrame,
        language: CodeLanguage,
        width: Int,
        height: Int
    ) {
        // Background
        canvas.drawColor(Color.parseColor("#0D0D0F"))

        // Subtle gradient overlay
        val gradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            Color.parseColor("#16161A"),
            Color.parseColor("#0D0D0F"),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        val padding = 48f
        val lineHeight = 36f
        val codeStartX = padding + 60f // space for line numbers
        var y = padding + 40f

        // Title bar
        paint.color = Color.parseColor("#1E1E24")
        canvas.drawRoundRect(
            RectF(padding - 16f, padding - 24f, width - padding + 16f, padding + 20f),
            12f, 12f, paint
        )
        paint.color = Color.parseColor("#8B5CF6")
        paint.textSize = 18f
        canvas.drawText("CODE2VIDEO STUDIO", padding, padding + 4f, paint)

        paint.textSize = 26f
        val tokens = analyzer.tokenize(frame.codeSnapshot, language)
        val lines = frame.codeSnapshot.lines()

        // Apply zoom/pan
        canvas.save()
        canvas.scale(frame.zoomLevel, frame.zoomLevel, width / 2f, height / 2f)
        canvas.translate(-frame.panX * 20f, -frame.panY * lineHeight)

        lines.forEachIndexed { lineIdx, line ->
            if (y > height - 80) return@forEachIndexed

            // Line number
            paint.color = Color.parseColor("#4B5563")
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${lineIdx + 1}", codeStartX - 20f, y, paint)
            paint.textAlign = Paint.Align.LEFT

            // Highlight background
            if (lineIdx in frame.highlightedLines) {
                paint.color = Color.parseColor("#2D1B4E")
                canvas.drawRoundRect(
                    RectF(codeStartX - 8f, y - lineHeight + 8f, width - padding, y + 8f),
                    6f, 6f, paint
                )
            }

            // Draw syntax colored text (simplified: per line tokenization approximation)
            drawSyntaxLine(canvas, paint, line, codeStartX, y, language)
            y += lineHeight
        }

        // Cursor
        if (frame.cursorPosition >= 0) {
            // Approximate cursor position
            paint.color = Color.parseColor("#8B5CF6")
            val cursorX = codeStartX + (frame.cursorPosition % 60) * 15f
            val cursorY = padding + 40f + (frame.cursorPosition / 60) * lineHeight
            canvas.drawRect(cursorX, cursorY - 24f, cursorX + 2f, cursorY + 4f, paint)
        }

        canvas.restore()

        // Caption
        if (frame.caption.isNotBlank()) {
            paint.color = Color.parseColor("#25252D")
            val captionY = height - 60f
            canvas.drawRoundRect(
                RectF(padding, captionY - 30f, width - padding, captionY + 20f),
                10f, 10f, paint
            )
            paint.color = Color.parseColor("#E8E8ED")
            paint.textSize = 22f
            canvas.drawText(frame.caption.take(80), padding + 16f, captionY, paint)
        }

        // Progress indicator
        paint.color = Color.parseColor("#8B5CF6")
        val progressWidth = (width * (frame.index + 1).toFloat() / (frame.index + 10).coerceAtLeast(1))
        canvas.drawRect(0f, height - 4f, progressWidth, height.toFloat(), paint)
    }

    private fun drawSyntaxLine(
        canvas: Canvas,
        paint: Paint,
        line: String,
        startX: Float,
        y: Float,
        language: CodeLanguage
    ) {
        val tokens = analyzer.tokenize(line, language)
        var x = startX
        for (token in tokens) {
            paint.color = when (token.type) {
                TokenType.KEYWORD -> Color.parseColor("#C084FC")
                TokenType.STRING -> Color.parseColor("#34D399")
                TokenType.COMMENT -> Color.parseColor("#6B7280")
                TokenType.FUNCTION -> Color.parseColor("#60A5FA")
                TokenType.NUMBER -> Color.parseColor("#FBBF24")
                TokenType.OPERATOR, TokenType.PUNCTUATION -> Color.parseColor("#E5E7EB")
                else -> Color.parseColor("#D1D1D6")
            }
            canvas.drawText(token.text, x, y, paint)
            x += paint.measureText(token.text)
        }
    }

    private fun bitmapToYuv420(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val pixel = argb[j * width + i]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }
}
