package com.hemon.taskbrain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * 已解析的文档附件（在选入或外部 App 分享抵达时立即离线抽取，防止微信/企微/飞书临时 URI 权限过期）
 */
data class AttachedDocument(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val extension: String,
    val extractedText: String = "",
    val renderedPageUris: List<Uri> = emptyList(),
    val pageCount: Int = 0,
    val warning: String? = null
) {
    val hasUsableContent: Boolean
        get() = extractedText.isNotBlank() || renderedPageUris.isNotEmpty()

    val summaryBadge: String
        get() = when {
            pageCount > 0 && renderedPageUris.isNotEmpty() -> {
                if (pageCount > renderedPageUris.size) "PDF · 前${renderedPageUris.size}/${pageCount}页"
                else "PDF · ${pageCount}页"
            }
            extractedText.isNotBlank() -> {
                val len = extractedText.length
                if (len >= 1000) String.format(Locale.US, "%.1fk 字", len / 1000f) else "${len} 字"
            }
            warning != null -> "需注意"
            else -> "已附加"
        }
}

/**
 * 端侧离线轻量文档解析器（零重型三方依赖）：
 * - .docx (Word)：ZipInputStream + XmlPullParser 提取正文段落与表格
 * - .xlsx (Excel)：解析 sharedStrings + 前 4 个工作表单元格
 * - .pptx (PPT)：按页提取幻灯片文本
 * - .pdf：原生 PdfRenderer 渲染前 4 页高清图（同时兼容文字版与扫描/盖章 PDF）
 * - .txt/.md/.csv/.json/.xml/.html/.log：自动识别 UTF-8 / UTF-16 / GBK
 * - .doc：轻量扫描可读文本片段，无法提取时给出友好降级提示
 */
object DocumentExtractor {

    private const val MAX_SINGLE_DOC_CHARS = 12_000
    private const val MAX_PDF_RENDER_PAGES = 4
    private const val PDF_RENDER_MAX_EDGE = 1600
    private const val PDF_RENDER_MAX_PIXELS = 4_000_000L

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private val TEXT_EXTENSIONS = setOf("txt", "md", "markdown", "csv", "tsv", "json", "xml", "log", "html", "htm", "yaml", "yml", "ini", "conf")

    /** 判断分享或选入的 URI 是否为图片（兼容微信/企微传 */* 或 application/octet-stream） */
    fun isImageUri(context: Context, uri: Uri, explicitMime: String? = null): Boolean {
        val rawExplicit = explicitMime?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val isGeneric = rawExplicit.isBlank() || rawExplicit == "*/*" || rawExplicit == "application/octet-stream"
        val mime = if (isGeneric) {
            runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.ROOT)
        } else {
            rawExplicit
        }
        if (mime.startsWith("image/")) return true
        if (mime.isNotBlank() && mime != "application/octet-stream" && mime != "*/*") {
            return false
        }
        val ext = guessExtension(queryDisplayName(context, uri), mime)
        return ext in IMAGE_EXTENSIONS
    }

    /** 查询 URI 显示文件名 */
    fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        val seg = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        return if (!seg.isNullOrBlank()) seg else "未命名文档"
    }

    /** 离线提取文档内容，返回可持久供 AI 使用的 AttachedDocument */
    suspend fun extract(context: Context, uri: Uri): Result<AttachedDocument> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.ROOT)
            val displayName = queryDisplayName(context, uri)
            val ext = guessExtension(displayName, mime)

            when (ext) {
                "docx" -> {
                    val text = openStreamOrThrow(context, uri).use { parseDocx(it) }
                    val trimmed = smartTruncate(text, MAX_SINGLE_DOC_CHARS)
                    if (trimmed.isBlank()) {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            warning = "该 Word 文档未检测到可提取文字（可能仅含图片）"
                        )
                    } else {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            extractedText = trimmed
                        )
                    }
                }

                "xlsx" -> {
                    val text = openStreamOrThrow(context, uri).use { parseXlsx(it) }
                    val trimmed = smartTruncate(text, MAX_SINGLE_DOC_CHARS)
                    AttachedDocument(
                        uri = uri,
                        displayName = displayName,
                        extension = ext,
                        extractedText = trimmed,
                        warning = if (trimmed.isBlank()) "该 Excel 表格为空或暂不支持加密表格" else null
                    )
                }

                "pptx" -> {
                    val text = openStreamOrThrow(context, uri).use { parsePptx(it) }
                    val trimmed = smartTruncate(text, MAX_SINGLE_DOC_CHARS)
                    AttachedDocument(
                        uri = uri,
                        displayName = displayName,
                        extension = ext,
                        extractedText = trimmed,
                        warning = if (trimmed.isBlank()) "该 PPT 未检测到可提取文字" else null
                    )
                }

                "pdf" -> {
                    val (pageUris, totalPages) = renderPdfPages(context, uri)
                    if (pageUris.isEmpty()) {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            warning = "无法渲染该 PDF（可能已加密或文件损坏）"
                        )
                    } else {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            renderedPageUris = pageUris,
                            pageCount = totalPages
                        )
                    }
                }

                "doc" -> {
                    val bytes = openStreamOrThrow(context, uri).use { readLimitedBytes(it, 2 * 1024 * 1024) }
                    // 部分微信/企微把 docx 误标为 .doc，先检查 ZIP 魔数 PK\x03\x04
                    val text = if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                        parseDocx(bytes.inputStream())
                    } else {
                        extractLegacyDocText(bytes)
                    }
                    val trimmed = smartTruncate(text, MAX_SINGLE_DOC_CHARS)
                    if (trimmed.length < 15) {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            warning = "旧版 .doc 格式解析受限，建议另存为 .docx 或截图投入"
                        )
                    } else {
                        AttachedDocument(
                            uri = uri,
                            displayName = displayName,
                            extension = ext,
                            extractedText = trimmed
                        )
                    }
                }

                in TEXT_EXTENSIONS -> {
                    val bytes = openStreamOrThrow(context, uri).use { readLimitedBytes(it, 512 * 1024) }
                    val raw = decodeTextAuto(bytes)
                    val cleaned = if (ext == "html" || ext == "htm") stripHtmlTags(raw) else raw
                    val trimmed = smartTruncate(cleaned, MAX_SINGLE_DOC_CHARS)
                    AttachedDocument(
                        uri = uri,
                        displayName = displayName,
                        extension = ext,
                        extractedText = trimmed,
                        warning = if (trimmed.isBlank()) "该文本文件为空" else null
                    )
                }

                else -> {
                    // 兜底：若文件头是 ZIP，尝试按 Office OpenXML 自动识别；若为 PDF 魔数按 PDF 渲染；否则尝试按纯文本读
                    val bytes = openStreamOrThrow(context, uri).use { readLimitedBytes(it, 2 * 1024 * 1024) }
                    when {
                        bytes.size >= 4 && bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() &&
                            bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte() -> {
                            val (pageUris, totalPages) = renderPdfPages(context, uri)
                            if (pageUris.isEmpty()) {
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = "pdf",
                                    warning = "无法渲染该 PDF（可能已加密或文件损坏）"
                                )
                            } else {
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = "pdf",
                                    renderedPageUris = pageUris,
                                    pageCount = totalPages
                                )
                            }
                        }
                        bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() -> {
                            val detected = detectAndParseOpenXml(bytes)
                            if (detected != null) {
                                val trimmed = smartTruncate(detected.second, MAX_SINGLE_DOC_CHARS)
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = detected.first,
                                    extractedText = trimmed,
                                    warning = if (trimmed.isBlank()) "该文档未检测到可提取文字" else null
                                )
                            } else {
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = ext.ifBlank { "file" },
                                    warning = "暂不支持解析此压缩包格式，请投入 Word / Excel / PPT / PDF / 文本"
                                )
                            }
                        }
                        else -> {
                            val text = smartTruncate(decodeTextAuto(bytes), MAX_SINGLE_DOC_CHARS)
                            if (text.isNotBlank() && isMostlyReadable(text)) {
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = ext.ifBlank { "txt" },
                                    extractedText = text
                                )
                            } else {
                                val extHint = if (ext.isNotBlank()) "（.$ext）" else ""
                                AttachedDocument(
                                    uri = uri,
                                    displayName = displayName,
                                    extension = ext.ifBlank { "file" },
                                    warning = "暂不支持直接读取该文件格式$extHint，建议转为 Word / PDF 或截图投入"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openStreamOrThrow(context: Context, uri: Uri): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("无法读取文件流，可能缺少访问权限")
    }

    private fun guessExtension(displayName: String, mime: String): String {
        val byName = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (byName.isNotBlank() && byName.length <= 8 && byName != displayName.lowercase(Locale.ROOT)) {
            return byName
        }
        return when {
            mime.contains("wordprocessingml") -> "docx"
            mime == "application/msword" -> "doc"
            mime.contains("spreadsheetml") -> "xlsx"
            mime == "application/vnd.ms-excel" -> "xls"
            mime.contains("presentationml") -> "pptx"
            mime == "application/vnd.ms-powerpoint" -> "ppt"
            mime == "application/pdf" -> "pdf"
            mime == "text/markdown" -> "md"
            mime == "text/csv" -> "csv"
            mime == "application/json" -> "json"
            mime == "text/html" -> "html"
            mime.startsWith("text/") -> "txt"
            else -> ""
        }
    }

    /** 解析 .docx（提取 word/document.xml 与页眉中的段落和表格） */
    private fun parseDocx(inputStream: InputStream): String {
        val xmlEntries = linkedMapOf<String, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.ROOT)
                if (!entry.isDirectory && (name == "word/document.xml" || (name.startsWith("word/header") && name.endsWith(".xml")))) {
                    xmlEntries[name] = readCurrentZipEntry(zis, 4 * 1024 * 1024)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val sb = StringBuilder()
        // 先放主体文档，再补充页眉（避免干扰首行标题）
        xmlEntries["word/document.xml"]?.let { sb.append(extractWordXmlText(it)) }
        xmlEntries.filterKeys { it.startsWith("word/header") }.values.forEach { bytes ->
            val header = extractWordXmlText(bytes).trim()
            if (header.isNotBlank()) {
                sb.append("\n[页眉] ").append(header)
            }
        }
        return normalizeWhitespace(sb.toString())
    }

    private fun extractWordXmlText(xmlBytes: ByteArray): String {
        val sb = StringBuilder()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var event = parser.eventType
        var inTextTag = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "t" -> inTextTag = true
                        "tab" -> sb.append('\t')
                        "br", "cr" -> sb.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextTag) {
                        sb.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "t" -> inTextTag = false
                        "tc" -> sb.append(" | ")
                        "p", "tr" -> sb.append('\n')
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    /** 解析 .xlsx（sharedStrings + 按编号严格取前 4 个工作表，防 ZIP 乱序丢表） */
    private fun parseXlsx(inputStream: InputStream): String {
        var sharedStringsBytes: ByteArray? = null
        val sheets = linkedMapOf<Int, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.ROOT)
                if (!entry.isDirectory) {
                    when {
                        name == "xl/sharedstrings.xml" -> {
                            sharedStringsBytes = readCurrentZipEntry(zis, 4 * 1024 * 1024)
                        }
                        name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                            val num = name.removePrefix("xl/worksheets/sheet").removeSuffix(".xml").toIntOrNull()
                            if (num != null && num in 1..4) {
                                sheets[num] = readCurrentZipEntry(zis, 3 * 1024 * 1024)
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = sharedStringsBytes?.let { parseXlsxSharedStrings(it) }.orEmpty()
        val sb = StringBuilder()
        sheets.toSortedMap().forEach { (sheetNum, sheetBytes) ->
            val sheetText = parseXlsxSheet(sheetBytes, sharedStrings)
            if (sheetText.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append("\n\n")
                sb.append("【工作表 $sheetNum】\n").append(sheetText)
            }
        }
        return normalizeWhitespace(sb.toString())
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var event = parser.eventType
        var inSi = false
        var inPhonetic = false
        var inT = false
        val current = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "si" -> {
                            inSi = true
                            current.clear()
                        }
                        "rPh" -> if (inSi) inPhonetic = true
                        "t" -> if (inSi && !inPhonetic) inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT && !inPhonetic) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "t" -> inT = false
                        "rPh" -> inPhonetic = false
                        "si" -> {
                            inSi = false
                            inPhonetic = false
                            result.add(current.toString())
                        }
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseXlsxSheet(xmlBytes: ByteArray, sharedStrings: List<String>): String {
        val sb = StringBuilder()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var event = parser.eventType
        var cellType: String? = null
        var inValue = false
        var inInlineText = false
        val rowCells = mutableListOf<String>()
        val cellBuf = StringBuilder()
        var rowCount = 0

        while (event != XmlPullParser.END_DOCUMENT && rowCount < 150) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "row" -> rowCells.clear()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t")
                            cellBuf.clear()
                        }
                        "v" -> inValue = true
                        "t" -> inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) cellBuf.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            val raw = cellBuf.toString().trim()
                            val resolved = if (cellType == "s") {
                                raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            } else {
                                raw
                            }
                            if (resolved.isNotBlank()) rowCells.add(resolved)
                        }
                        "row" -> {
                            if (rowCells.isNotEmpty()) {
                                sb.append(rowCells.joinToString(" | ")).append('\n')
                                rowCount++
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    /** 解析 .pptx（按页提取幻灯片文字） */
    private fun parsePptx(inputStream: InputStream): String {
        val slides = linkedMapOf<Int, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.ROOT)
                if (!entry.isDirectory && name.startsWith("ppt/slides/slide") && name.endsWith(".xml")) {
                    val num = name.removePrefix("ppt/slides/slide").removeSuffix(".xml").toIntOrNull()
                    if (num != null && num in 1..30) {
                        slides[num] = readCurrentZipEntry(zis, 1024 * 1024)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sb = StringBuilder()
        slides.toSortedMap().forEach { (page, bytes) ->
            val slideText = extractPptSlideXmlText(bytes).trim()
            if (slideText.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append("\n\n")
                sb.append("【第 $page 页】\n").append(slideText)
            }
        }
        return normalizeWhitespace(sb.toString())
    }

    private fun extractPptSlideXmlText(xmlBytes: ByteArray): String {
        val sb = StringBuilder()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var event = parser.eventType
        var inText = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (localName(parser.name) == "t") inText = true
                }
                XmlPullParser.TEXT -> {
                    if (inText) sb.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "t" -> inText = false
                        "p" -> sb.append('\n')
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    /** 自动探测未知后缀的 OpenXML ZIP 包（docx / xlsx / pptx） */
    private fun detectAndParseOpenXml(bytes: ByteArray): Pair<String, String>? {
        var isDocx = false
        var isXlsx = false
        var isPptx = false
        ZipInputStream(bytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val n = entry.name.lowercase(Locale.ROOT)
                when {
                    n == "word/document.xml" -> isDocx = true
                    n.startsWith("xl/worksheets/") -> isXlsx = true
                    n.startsWith("ppt/slides/") -> isPptx = true
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return when {
            isDocx -> "docx" to parseDocx(bytes.inputStream())
            isXlsx -> "xlsx" to parseXlsx(bytes.inputStream())
            isPptx -> "pptx" to parsePptx(bytes.inputStream())
            else -> null
        }
    }

    /** 使用 Android 原生 PdfRenderer 渲染前 N 页为轻量 JPEG（文字版/扫描版/盖章合同通吃） */
    private fun renderPdfPages(context: Context, uri: Uri): Pair<List<Uri>, Int> {
        val cacheDir = File(context.cacheDir, "pdf_pages").apply { mkdirs() }
        // 清理 2 小时前的临时缓存
        val cutoff = System.currentTimeMillis() - 2 * 60 * 60_000L
        cacheDir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }

        val tempPdf = File(cacheDir, "src_${UUID.randomUUID()}.pdf")
        return try {
            openStreamOrThrow(context, uri).use { input ->
                FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
            }
            val pfd = android.os.ParcelFileDescriptor.open(tempPdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            val resultUris = mutableListOf<Uri>()
            var totalPages = 0
            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    totalPages = renderer.pageCount
                    val renderCount = totalPages.coerceAtMost(MAX_PDF_RENDER_PAGES)
                    for (i in 0 until renderCount) {
                        renderer.openPage(i).use { page ->
                            val rawW = page.width.coerceAtLeast(1).toFloat()
                            val rawH = page.height.coerceAtLeast(1).toFloat()
                            val edgeScale = PDF_RENDER_MAX_EDGE.toFloat() / maxOf(rawW, rawH)
                            val pixelScale = kotlin.math.sqrt(PDF_RENDER_MAX_PIXELS.toDouble() / (rawW * rawH).toDouble()).toFloat()
                            val scale = minOf(edgeScale, pixelScale).coerceIn(0.1f, 2.2f)
                            val w = (rawW * scale).toInt().coerceAtLeast(1)
                            val h = (rawH * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            try {
                                Canvas(bmp).drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val outFile = File(cacheDir, "page_${UUID.randomUUID()}_$i.jpg")
                                FileOutputStream(outFile).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                                }
                                resultUris.add(Uri.fromFile(outFile))
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            resultUris to totalPages
        } catch (_: Throwable) {
            emptyList<Uri>() to 0
        } finally {
            tempPdf.delete()
        }
    }

    /** 轻量扫描旧版 .doc 二进制中的可读 UTF-16LE 中英文段落 */
    private fun extractLegacyDocText(bytes: ByteArray): String {
        val sb = StringBuilder()
        val run = StringBuilder()
        var i = 0
        while (i + 1 < bytes.size) {
            val code = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8)
            val ch = code.toChar()
            val readable = (ch in '\u4E00'..'\u9FFF') ||
                (ch in ' '..'~') ||
                ch == '\n' || ch == '\r' || ch == '\t' ||
                ch in "，。、；：！？（）【】《》“”‘’—…"
            if (readable) {
                run.append(if (ch == '\r') '\n' else ch)
            } else {
                if (run.length >= 6 && run.any { it in '\u4E00'..'\u9FFF' || it.isLetterOrDigit() }) {
                    sb.append(run).append('\n')
                }
                run.clear()
            }
            i += 2
        }
        if (run.length >= 6) sb.append(run)
        return normalizeWhitespace(sb.toString())
    }

    private fun decodeTextAuto(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return when {
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            else -> {
                val utf8 = String(bytes, Charsets.UTF_8)
                val replacementCount = utf8.count { it == '\uFFFD' }
                if (replacementCount > utf8.length / 20) {
                    runCatching { String(bytes, Charset.forName("GBK")) }.getOrDefault(utf8)
                } else {
                    utf8
                }
            }
        }
    }

    private fun stripHtmlTags(html: String): String {
        return html
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?i)<(br|p|div|li|tr|h[1-6])[^>]*>"), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }

    private fun isMostlyReadable(text: String): Boolean {
        if (text.isEmpty()) return false
        val sample = text.take(500)
        val bad = sample.count { it == '\uFFFD' || (it.code < 32 && it != '\n' && it != '\r' && it != '\t') }
        return bad <= sample.length / 10
    }

    private fun readCurrentZipEntry(zis: ZipInputStream, maxBytes: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = zis.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            baos.write(buf, 0, read)
            total += read
        }
        return baos.toByteArray()
    }

    private fun readLimitedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            baos.write(buf, 0, read)
            total += read
        }
        return baos.toByteArray()
    }

    private fun localName(raw: String?): String = raw?.substringAfterLast(':') ?: ""

    private fun normalizeWhitespace(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex(" *\n *"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    /** 头部保留 80% + 尾部保留 20%，确保合同末尾的截止日期与签字要求不被截断 */
    private fun smartTruncate(text: String, maxChars: Int): String {
        val trimmed = text.trim()
        if (trimmed.length <= maxChars) return trimmed
        val headLen = (maxChars * 0.8).toInt()
        val tailLen = maxChars - headLen - 24
        return trimmed.take(headLen) + "\n\n[...中间已省略 ${trimmed.length - headLen - tailLen} 字...]\n\n" + trimmed.takeLast(tailLen)
    }
}
