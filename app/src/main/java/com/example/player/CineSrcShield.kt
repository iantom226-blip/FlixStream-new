package com.example.player

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.data.model.MediaType
import java.io.ByteArrayInputStream

object CineSrcShield {

    fun buildEmbedUrl(
        tmdbId: Int,
        mediaType: MediaType,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1
    ): String {
        return when (mediaType) {
            MediaType.MOVIE -> "https://cinesrc.st/embed/movie/$tmdbId"
            MediaType.TV -> {
                val s = seasonNumber.coerceAtLeast(1)
                val e = episodeNumber.coerceAtLeast(1)
                "https://cinesrc.st/embed/tv/$tmdbId?s=$s&e=$e"
            }
        }
    }

    private val allowedMainHosts = setOf(
        "cinesrc.st",
        "www.cinesrc.st",
        "embed.cinesrc.st"
    )

    private val blockedAdHosts = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "propellerclick.com",
        "adsterra.com",
        "highperformanceformat.com",
        "profitabledisplaynetwork.com",
        "exoclick.com",
        "exosrv.com",
        "juicyads.com",
        "onclickads.net",
        "onclkds.com",
        "hilltopads.net",
        "admaven.com",
        "monetag.com",
        "richads.com",
        "tsyndicate.com",
        "trafficjunky.net",
        "acscdn.com",
        "histats.com",
        "yandex.ru",
        "mc.yandex.ru",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "criteo.com",
        "smartadserver.com",
        "bet365",
        "1xbet",
        "22bet",
        "chaturbate",
        "stripchat",
        "bongacams"
    )

    private val blockedPathKeywords = listOf(
        "/popunder",
        "/pop.js",
        "/ads.js",
        "/adserver",
        "clickadu",
        "redirect.php",
        "adblock",
        "push-notification"
    )

    fun isAllowedMainFrame(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        return host in allowedMainHosts || host.endsWith(".cinesrc.st")
    }

    fun isBlockedRequest(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase() ?: return true
        if (scheme != "https" && scheme != "http" && scheme != "blob" && scheme != "data") {
            return true
        }
        val host = uri.host?.lowercase().orEmpty()
        if (blockedAdHosts.any { host.contains(it) }) return true

        val full = uri.toString().lowercase()
        return blockedPathKeywords.any { full.contains(it) }
    }

    fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    val INJECTED_SHIELD_JS = """
        (function() {
            if (window.__flixShieldActive) return;
            window.__flixShieldActive = true;

            // 1. Neutralize popup windows & blocking dialogs
            try {
                window.open = function() { return null; };
                window.alert = function() {};
                window.confirm = function() { return false; };
                window.prompt = function() { return null; };
            } catch (e) {}

            // 2. Intercept external redirect link clicks in capture phase
            document.addEventListener('click', function(ev) {
                var el = ev.target;
                while (el && el !== document) {
                    if (el.tagName === 'A') {
                        var href = el.getAttribute('href') || '';
                        var target = (el.getAttribute('target') || '').toLowerCase();
                        var isExternal = href.indexOf('http') === 0 && href.indexOf('cinesrc.st') === -1;
                        if (target === '_blank' || isExternal || href.indexOf('javascript:') === 0) {
                            ev.preventDefault();
                            ev.stopPropagation();
                            ev.stopImmediatePropagation();
                            return false;
                        }
                    }
                    el = el.parentElement;
                }
            }, true);

            // 3. Sweep invisible full-screen clickjacking overlay traps
            function sweepOverlays() {
                try {
                    var vw = window.innerWidth || 0;
                    var vh = window.innerHeight || 0;
                    if (!vw || !vh) return;
                    var nodes = document.querySelectorAll('div, a, ins, section');
                    for (var i = 0; i < nodes.length; i++) {
                        var n = nodes[i];
                        if (n.querySelector('video, iframe')) continue;
                        var style = window.getComputedStyle(n);
                        var pos = style.position;
                        var z = parseInt(style.zIndex || '0', 10);
                        if ((pos === 'fixed' || pos === 'absolute') && z >= 999) {
                            var r = n.getBoundingClientRect();
                            if (r.width >= vw * 0.65 && r.height >= vh * 0.65) {
                                var bg = style.backgroundColor || '';
                                var op = parseFloat(style.opacity || '1');
                                if (op === 0 || bg === 'transparent' || bg === 'rgba(0, 0, 0, 0)' || n.tagName === 'A') {
                                    n.style.pointerEvents = 'none';
                                    n.style.display = 'none';
                                }
                            }
                        }
                    }
                } catch (e) {}
            }
            sweepOverlays();
            setInterval(sweepOverlays, 1200);
        })();
    """.trimIndent()

    fun buildCaptionsToggleJs(enable: Boolean): String = """
        (function() {
            try {
                var videos = document.querySelectorAll('video');
                for (var i = 0; i < videos.length; i++) {
                    var tracks = videos[i].textTracks;
                    for (var j = 0; j < tracks.length; j++) {
                        tracks[j].mode = ${if (enable) "'showing'" else "'disabled'"};
                    }
                }
                var ccBtn = document.querySelector('[aria-label*="Caption" i], [aria-label*="Subtitle" i], [class*="caption" i], [class*="subtitle" i]');
                if (ccBtn) ccBtn.click();
            } catch (e) {}
        })();
    """.trimIndent()
}
