package com.example.data.network

import android.util.Xml
import com.example.model.NewsSourceConfig
import com.example.model.RawNewsItem
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.xmlpull.v1.XmlPullParser

object RssAtomParser {

  private val datePatterns =
    listOf(
      "EEE, dd MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "EEE, d MMM yyyy HH:mm:ss Z",
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ssZ",
      "yyyy-MM-dd HH:mm:ss",
    )

  fun parse(xmlContent: String, source: NewsSourceConfig): List<RawNewsItem> {
    if (xmlContent.isBlank()) return emptyList()
    val results = mutableListOf<RawNewsItem>()
    try {
      val parser = Xml.newPullParser()
      parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
      parser.setInput(StringReader(xmlContent))

      var eventType = parser.eventType
      var inItem = false
      var isAtomEntry = false
      var currentTag = ""
      var title = ""
      var link = ""
      var description = ""
      var pubDate = ""
      var guid = ""
      var imageUrl: String? = null

      while (eventType != XmlPullParser.END_DOCUMENT) {
        when (eventType) {
          XmlPullParser.START_TAG -> {
            val tagName = parser.name?.lowercase(Locale.US) ?: ""
            currentTag = tagName
            if (tagName == "item" || tagName == "entry") {
              inItem = true
              isAtomEntry = tagName == "entry"
              title = ""
              link = ""
              description = ""
              pubDate = ""
              guid = ""
              imageUrl = null
            } else if (inItem) {
              when (tagName) {
                "link" -> {
                  if (isAtomEntry) {
                    val rel = parser.getAttributeValue(null, "rel")
                    val href = parser.getAttributeValue(null, "href")
                    if (!href.isNullOrBlank() && (rel == null || rel == "alternate")) {
                      link = href
                    }
                  }
                }
                "media:content", "media:thumbnail", "enclosure" -> {
                  val mediaUrl = parser.getAttributeValue(null, "url")
                  val type = parser.getAttributeValue(null, "type")
                  if (!mediaUrl.isNullOrBlank() && (type == null || type.startsWith("image"))) {
                    if (imageUrl == null) imageUrl = mediaUrl
                  }
                }
              }
            }
          }
          XmlPullParser.TEXT -> {
            if (inItem) {
              val text = parser.text ?: ""
              when (currentTag) {
                "title" -> title += text
                "link" -> if (!isAtomEntry) link += text
                "description", "summary", "content", "content:encoded" -> {
                  if (description.length < 1500) description += text
                }
                "pubdate", "published", "updated", "dc:date" -> pubDate += text
                "guid", "id" -> guid += text
              }
            }
          }
          XmlPullParser.END_TAG -> {
            val tagName = parser.name?.lowercase(Locale.US) ?: ""
            if ((tagName == "item" || tagName == "entry") && inItem) {
              val cleanTitle = cleanHtml(title).trim()
              val cleanLink = link.trim()
              val cleanSummary = cleanHtml(description).trim().take(360)
              if (cleanTitle.isNotBlank() && cleanLink.isNotBlank()) {
                val parsedDate = parseDateMillis(pubDate.trim())
                val img = imageUrl ?: extractFirstImageUrl(description)
                val stableId = (guid.ifBlank { cleanLink }).trim()
                results.add(
                  RawNewsItem(
                    externalId = "${source.id}_${stableId.hashCode()}",
                    sourceId = source.id,
                    sourceName = source.name,
                    sourceNameFa = source.nameFa,
                    tier = source.tier,
                    title = cleanTitle,
                    summary = cleanSummary,
                    url = cleanLink,
                    imageUrl = img,
                    publishedAtMillis = parsedDate,
                  )
                )
              }
              inItem = false
            }
            currentTag = ""
          }
        }
        eventType = parser.next()
      }
    } catch (_: Exception) {
      // Return whatever items were successfully parsed before malformed XML tail
    }
    return results
  }

  fun parseDateMillis(raw: String): Long {
    if (raw.isBlank()) return System.currentTimeMillis()
    val trimmed = raw.trim()
    for (pattern in datePatterns) {
      try {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val parsed = sdf.parse(trimmed)
        if (parsed != null) return parsed.time
      } catch (_: Exception) {
        // Try next format
      }
    }
    return System.currentTimeMillis()
  }

  fun cleanHtml(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
      .replace(Regex("<!\\[CDATA\\[|\\]\\]>"), " ")
      .replace(Regex("<[^>]*>"), " ")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&nbsp;", " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun extractFirstImageUrl(html: String): String? {
    val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
    return match?.groupValues?.getOrNull(1)
  }
}
