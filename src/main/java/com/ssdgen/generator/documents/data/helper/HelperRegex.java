package com.ssdgen.generator.documents.data.helper;

import com.github.curiousoddman.rgxgen.RgxGen;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes random text that matches a regular expression (RgxGen). The patterns use java.util.regex syntax. To get the
 * characters {@code + . ( ) [ ] { } | ? *} as text, escape them or put them in brackets, for example {@code [+]}.
 */
public final class HelperRegex {

    // Each RgxGen.generate call uses a new visitor. The call does not change the parsed pattern, but it can set a
    // lazy index that has only final fields and is the same for all threads. Thus the job threads can share one
    // parsed pattern. The patterns come from fixed lists, thus the cache stays small.
    private static final Map<String, RgxGen> PATTERNS = new ConcurrentHashMap<>();

    private HelperRegex() {
    }

    public static String generate(String pattern, Random random) {
        return PATTERNS.computeIfAbsent(pattern, RgxGen::parse).generate(random);
    }
}
