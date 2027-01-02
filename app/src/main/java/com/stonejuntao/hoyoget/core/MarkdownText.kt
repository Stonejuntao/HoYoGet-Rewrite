package com.stonejuntao.hoyoget.core

/**
 * 把 GitHub Release 返回的 Markdown 说明转成纯文本。
 * 更新弹窗只展示可读文案，不显示 `#`、`**`、反引号等标记符号。
 */
object MarkdownText {

    private val heading = Regex("^#{1,6}\\s*")
    private val bullet = Regex("^[-*+]\\s+")
    private val divider = Regex("^([-*_]\\s*){3,}$")
    private val checkbox = Regex("^\\[([ xX])]\\s*")
    private val codeFence = Regex("^```.*$")
    private val image = Regex("!\\[([^]]*)]\\([^)]*\\)")
    private val link = Regex("\\[([^]]+)]\\(([^)\\s]+)\\)")
    private val bold = Regex("(\\*\\*|__)(.+?)\\1")
    private val italic = Regex("(?<![*_])([*_])(?![*_])(.+?)(?<![*_])\\1(?![*_])")
    private val strike = Regex("~~(.+?)~~")

    /** 单行行内标记清理：去掉反引号、加粗、斜体、图片、链接等。 */
    fun cleanInline(text: String): String {
        var s = text
        s = image.replace(s) { it.groupValues[1].ifBlank { "" } }
        s = link.replace(s) { m ->
            val label = m.groupValues[1].trim()
            val url = m.groupValues[2].trim()
            if (url.isBlank() || url.contains(label)) label else "$label（$url）"
        }
        s = bold.replace(s) { it.groupValues[2] }
        s = strike.replace(s) { it.groupValues[1] }
        s = italic.replace(s) { it.groupValues[2] }
        s = s.replace("`", "")
        s = s.replace("\\", "")
        return s.trim()
    }

    /** Markdown → 纯文本（保留段落与列表缩进，去掉所有标记符号）。 */
    fun toPlain(markdown: String): String {
        if (markdown.isBlank()) return ""
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = StringBuilder()
        var inCode = false
        for (raw in lines) {
            val line = raw.trimEnd()
            val t = line.trim()
            when {
                codeFence.matches(t) -> inCode = !inCode
                inCode -> out.append("    ").append(t).append('\n')
                t.isEmpty() -> if (out.isNotEmpty() && !out.endsWith("\n\n")) out.append('\n')
                t.startsWith("<!--") -> Unit
                divider.matches(t) -> Unit
                t.startsWith("#") -> {
                    val title = cleanInline(heading.replace(t, ""))
                    if (title.isNotEmpty()) {
                        if (out.isNotEmpty() && !out.endsWith("\n\n")) out.append('\n')
                        out.append(title).append('\n')
                    }
                }
                bullet.containsMatchIn(t) -> out.append("· ")
                    .append(cleanInline(checkbox.replace(bullet.replace(t, ""), "")))
                    .append('\n')
                t.startsWith(">") -> out.append(cleanInline(t.trimStart('>', ' '))).append('\n')
                else -> out.append(cleanInline(t)).append('\n')
            }
        }
        return out.toString().trim().replace(Regex("\n{3,}"), "\n\n")
    }

    /** 分块类型：标题、要点、正文。 */
    enum class Kind { HEADING, BULLET, TEXT }

    data class Segment(val text: String, val kind: Kind)

    /**
     * Markdown → 结构化片段，供更新弹窗排版：标题加粗、要点带 · 前缀、正文普通字号。
     * 空行不产生片段，片段之间的间距由界面控制。
     */
    fun toSegments(markdown: String): List<Segment> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = ArrayList<Segment>()
        var inCode = false
        for (raw in lines) {
            val t = raw.trim()
            when {
                codeFence.matches(t) -> inCode = !inCode
                inCode -> if (t.isNotEmpty()) out.add(Segment(t, Kind.TEXT))
                t.isEmpty() -> Unit
                t.startsWith("<!--") -> Unit
                divider.matches(t) -> Unit
                t.startsWith("#") -> {
                    val title = cleanInline(heading.replace(t, ""))
                    if (title.isNotEmpty()) {
                        if (out.isNotEmpty() && out.last().kind == Kind.HEADING) {
                            out[out.lastIndex] = Segment(out.last().text + " " + title, Kind.HEADING)
                        } else {
                            out.add(Segment(title, Kind.HEADING))
                        }
                    }
                }
                bullet.containsMatchIn(t) -> {
                    val body = cleanInline(checkbox.replace(bullet.replace(t, ""), ""))
                    if (body.isNotEmpty()) out.add(Segment(body, Kind.BULLET))
                }
                t.startsWith(">") -> {
                    val body = cleanInline(t.trimStart('>', ' '))
                    if (body.isNotEmpty()) out.add(Segment(body, Kind.TEXT))
                }
                else -> {
                    val body = cleanInline(t)
                    if (body.isNotEmpty()) out.add(Segment(body, Kind.TEXT))
                }
            }
        }
        return out
    }

    /**
     * 从更新说明里取一段用于摘要的纯文本：优先第一段非标题文案，最多 [maxLength] 字。
     */
    fun summary(markdown: String, maxLength: Int = 48): String {
        val plain = toPlain(markdown)
        val firstLine = plain.split('\n').firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return if (firstLine.length > maxLength) firstLine.take(maxLength - 1) + "…" else firstLine
    }
}
