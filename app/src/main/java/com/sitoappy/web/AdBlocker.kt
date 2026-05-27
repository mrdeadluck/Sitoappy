package com.sitoappy.web

object AdBlocker {

    private val blockedDomains = setOf(
        // Google Ads
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "adservice.google.com.br", "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com", "securepubads.g.doubleclick.net",
        // Analytics (keeps sites working, just blocks tracking)
        "google-analytics.com", "analytics.google.com", "googletagmanager.com",
        "googletagservices.com", "ssl.google-analytics.com",
        // Facebook/Meta tracking
        "connect.facebook.net", "staticxx.facebook.com",
        // Advertising networks
        "adnxs.com", "adsrvr.org", "rubiconproject.com", "openx.net",
        "pubmatic.com", "smartadserver.com", "casalemedia.com",
        "criteo.com", "criteo.net", "taboola.com", "outbrain.com",
        "spotxchange.com", "spotx.tv", "sonobi.com", "sharethrough.com",
        "triplelift.com", "media.net", "amazon-adsystem.com",
        "advertising.com", "yieldmanager.com", "yieldmanager.net",
        "ads.yahoo.com", "ads.yimg.com",
        "adtech.de", "atwola.com",
        // Tracking / analytics
        "scorecardresearch.com", "quantserve.com", "quantcast.com",
        "adsafeprotected.com", "doubleverify.com", "integral-marketing.com",
        "moatads.com", "moat.com",
        "chartbeat.com", "chartbeat.net",
        "hotjar.com",
        "mouseflow.com",
        "fullstory.com",
        "loggly.com",
        // More ad networks
        "ib.adnxs.com", "cdn.adnxs.com",
        "ads.linkedin.com", "snap.licdn.com",
        "bat.bing.com", "bing.com/bat",
        "static.ads-twitter.com", "t.co", "ads-twitter.com",
        "ads.twitter.com",
        "pixel.pinterest.com", "ct.pinterest.com",
        // CDN-based ad servers
        "securepubads.g.doubleclick.net",
        "partner.googleadservices.com",
        "stats.g.doubleclick.net",
        // Misc ad/tracking
        "demdex.net", "omtrdc.net", "2mdn.net",
        "atdmt.com", "tradedoubler.com", "bidswitch.net",
        "contextweb.com", "lijit.com",
        "tynt.com", "addthis.com", "addthisedge.com",
        "disqusads.com",
    )

    fun isBlocked(host: String?): Boolean {
        host ?: return false
        val h = host.lowercase()
        return blockedDomains.any { blocked -> h == blocked || h.endsWith(".$blocked") }
    }
}
