package io.github.yashdahat.foundation.support;

import org.springframework.web.util.HtmlUtils;

/** The shared look of support emails. */
final class SupportEmail {

    private SupportEmail() {
    }

    /** Everything a person typed must pass through here before it goes into an email. */
    static String safe(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }

    /** {@code body} is HTML that is already safe. */
    static String page(String title, String body, String footer) {
        return "<div style='font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#212121'>"
                + "<h2 style='color:#1A3A6D'>" + title + "</h2>"
                + body
                + "<hr style='border:none;border-top:1px solid #eee'>"
                + "<p style='color:#888;font-size:12px'>" + footer + "</p>"
                + "</div>";
    }
}
