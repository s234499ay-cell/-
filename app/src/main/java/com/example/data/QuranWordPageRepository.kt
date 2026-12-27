package com.example.data

import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.util.zip.ZipInputStream

data class QuranWordPage(
    val pageNumber: Int,
    val text: String
) {
    val lines: List<String>
        get() = text.lines().filter { it.isNotBlank() }
}

object QuranWordPageRepository {

    private const val FILE_NAME =
        "source/KFGQPC Hafs V30.docx"

    private const val DOCUMENT_XML =
        "word/document.xml"

    private const val WORD_NAMESPACE =
        "http://schemas.openxmlformats.org/wordprocessingml/2006/main"

    private const val EXPECTED_PAGE_COUNT = 604

    @Volatile
    private var cachedPages: List<QuranWordPage>? = null

    fun load(context: Context): List<QuranWordPage> {

        cachedPages?.let { return it }

        synchronized(this) {
            cachedPages?.let { return it }

            val pages = readDocument(context)

            if (pages.size != EXPECTED_PAGE_COUNT) {
                throw IllegalStateException(
                    "عدد صفحات المصحف غير صحيح: ${pages.size}، المتوقع $EXPECTED_PAGE_COUNT"
                )
            }

            val emptyPages = pages
                .filter { it.text.isBlank() }
                .map { it.pageNumber }

            if (emptyPages.isNotEmpty()) {
                throw IllegalStateException(
                    "توجد صفحات فارغة في المستند: ${emptyPages.joinToString()}"
                )
            }

            cachedPages = pages
            return pages
        }
    }

    fun getPage(
        context: Context,
        pageNumber: Int
    ): QuranWordPage? {

        if (pageNumber !in 1..EXPECTED_PAGE_COUNT) {
            return null
        }

        return load(context).getOrNull(pageNumber - 1)
    }

    fun clearCache() {
        synchronized(this) {
            cachedPages = null
        }
    }

    private fun readDocument(
        context: Context
    ): List<QuranWordPage> {

        val pages = mutableListOf<QuranWordPage>()
        val currentPage = StringBuilder()

        var insideText = false
        var pendingPageBreak = false

        context.assets.open(FILE_NAME).use { input ->

            ZipInputStream(input).use { zip ->

                var documentFound = false
                var entry = zip.nextEntry

                while (entry != null) {
                    if (entry.name == DOCUMENT_XML) {
                        documentFound = true
                        break
                    }

                    zip.closeEntry()
                    entry = zip.nextEntry
                }

                if (!documentFound) {
                    throw IllegalStateException(
                        "لم يتم العثور على ملف Word الداخلي document.xml"
                    )
                }

                val parser = Xml.newPullParser().apply {
                    setFeature(
                        XmlPullParser.FEATURE_PROCESS_NAMESPACES,
                        true
                    )
                    setInput(zip, "UTF-8")
                }

                var eventType = parser.eventType

                while (eventType != XmlPullParser.END_DOCUMENT) {

                    when (eventType) {

                        XmlPullParser.START_TAG -> {

                            when (parser.name) {

                                "t" -> {
                                    insideText = true
                                }

                                "tab" -> {
                                    if (currentPage.isNotEmpty()) {
                                        currentPage.append(' ')
                                    }
                                }

                                "br" -> {
                                    val breakType = parser.getAttributeValue(
                                        WORD_NAMESPACE,
                                        "type"
                                    )

                                    if (breakType == "page") {
                                        pendingPageBreak = true
                                    } else {
                                        currentPage.append('\n')
                                    }
                                }

                                "cr" -> {
                                    currentPage.append('\n')
                                }
                            }
                        }

                        XmlPullParser.TEXT,
                        XmlPullParser.CDSECT,
                        XmlPullParser.ENTITY_REF -> {

                            if (insideText && parser.text != null) {
                                if (pendingPageBreak) {
                                    addPage(
                                        pages = pages,
                                        content = currentPage
                                    )
                                    pendingPageBreak = false
                                }

                                currentPage.append(parser.text)
                            }
                        }

                        XmlPullParser.END_TAG -> {

                            when (parser.name) {

                                "t" -> {
                                    insideText = false
                                }

                                "p" -> {
                                    if (
                                        currentPage.isNotEmpty() &&
                                        currentPage.last() != '\n'
                                    ) {
                                        currentPage.append('\n')
                                    }
                                }
                            }
                        }
                    }

                    eventType = parser.next()
                }
            }
        }

        if (currentPage.isNotEmpty()) {
            addPage(
                pages = pages,
                content = currentPage
            )
        }

        return pages
    }

    private fun addPage(
        pages: MutableList<QuranWordPage>,
        content: StringBuilder
    ) {

        val pageText = content
            .toString()
            .trim('\n', '\r', ' ', '\t')

        pages.add(
            QuranWordPage(
                pageNumber = pages.size + 1,
                text = pageText
            )
        )

        content.clear()
    }
}
