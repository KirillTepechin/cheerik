package com.example.cheerik.util;

import java.net.URI;

public final class RedirectUtils {
    private RedirectUtils() {
    }

    /**
     * Возвращает безопасный redirect только на путь (и query-параметры) из Referer.
     * Хост и схема отбрасываются, чтобы исключить open redirect.
     */
    public static String back(String referer, String fallback) {
        if (referer == null || referer.isBlank()) {
            return "redirect:" + fallback;
        }
        try {
            URI uri = URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || path.isBlank() || !path.startsWith("/") || path.startsWith("//")) {
                return "redirect:" + fallback;
            }
            String query = uri.getRawQuery();
            return "redirect:" + path + (query != null && !query.isBlank() ? "?" + query : "");
        } catch (IllegalArgumentException e) {
            return "redirect:" + fallback;
        }
    }
}
