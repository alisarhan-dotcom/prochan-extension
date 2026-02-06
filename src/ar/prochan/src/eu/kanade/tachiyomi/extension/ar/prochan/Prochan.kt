package eu.kanade.tachiyomi.extension.ar.prochan

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class Prochan : HttpSource() {

    override val name = "Prochan"

    override val baseUrl = "https://prochan.net"

    override val lang = "ar"

    override val supportsLatest = true

    // Popular Manga
    override fun popularMangaRequest(page: Int): Request {
        return GET("$baseUrl/series/all?page=$page", headers)
    }

    override fun popularMangaParse(response: Response): MangasPage {
        val document = response.asJsoup()
        val mangas = document.select("div.grid div.relative.group").map { element ->
            SManga.create().apply {
                url = element.select("a").attr("href")
                title = element.select("h3").text()
                thumbnail_url = element.select("img").attr("abs:src")
            }
        }
        val hasNextPage = document.select("button:contains(Next)").isNotEmpty()
        return MangasPage(mangas, hasNextPage)
    }

    // Latest Updates
    override fun latestUpdatesRequest(page: Int): Request {
        return GET("$baseUrl/series/latest?page=$page", headers)
    }

    override fun latestUpdatesParse(response: Response): MangasPage = popularMangaParse(response)

    // Search
    override fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request {
        return GET("$baseUrl/series/all?search=$query&page=$page", headers)
    }

    override fun searchMangaParse(response: Response): MangasPage = popularMangaParse(response)

    // Manga Details
    override fun mangaDetailsParse(document: Document): SManga {
        return SManga.create().apply {
            title = document.select("h1").text()
            description = document.select("div.synopsis, p.text-sm").text()
            genre = document.select("div.flex.wrap span.badge").joinToString { it.text() }
            status = when (document.select("span:contains(Ongoing), span:contains(Completed)").text()) {
                "Ongoing" -> SManga.ONGOING
                "Completed" -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            thumbnail_url = document.select("img.rounded-lg").attr("abs:src")
        }
    }

    // Chapters
    override fun chapterListSelector() = "div.flex.flex-col a[href*=/chapter/]"

    override fun chapterFromElement(element: Element): SChapter {
        return SChapter.create().apply {
            url = element.attr("href")
            name = element.text()
            // Date parsing could be added here
        }
    }

    override fun chapterListParse(response: Response): List<SChapter> {
        val document = response.asJsoup()
        return document.select("a[href*='/series/']").filter { 
            it.attr("href").contains("/chapter/") || it.text().contains("Chapter") || it.text().contains("الفصل")
        }.map { element ->
            SChapter.create().apply {
                url = element.attr("href")
                name = element.text().trim()
            }
        }.distinctBy { it.url }
    }

    // Page List (Images)
    override fun pageListParse(document: Document): List<Page> {
        // Since Prochan uses dynamic loading, we might need to intercept the API or use a custom extractor
        // For a basic implementation, we look for image tags or scripts
        return document.select("img[src*='cdn'], img[src*='app.prochan.net']").mapIndexed { i, element ->
            Page(i, "", element.attr("abs:src"))
        }
    }

    override fun imageUrlParse(document: Document): String = throw UnsupportedOperationException("Not used")
}
