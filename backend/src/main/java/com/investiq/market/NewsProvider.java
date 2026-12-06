package com.investiq.market;

import java.time.LocalDateTime;
import java.util.List;

public interface NewsProvider {
    record Article(String title, String description, String source, String url, LocalDateTime publishedAt) {}

    boolean isConfigured();

    /** Throws NewsException on provider failure. */
    List<Article> search(String query, int max) throws NewsException;

    class NewsException extends Exception {
        public NewsException(String m, Throwable c) { super(m, c); }
        public NewsException(String m) { super(m); }
    }
}
