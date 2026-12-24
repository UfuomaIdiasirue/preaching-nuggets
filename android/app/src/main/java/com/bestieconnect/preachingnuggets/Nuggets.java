package com.bestieconnect.preachingnuggets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure nugget logic — same scoring family as the website. No Android imports, unit-testable on desktop. */
public final class Nuggets {
    private Nuggets() {}

    public static final int LIVE_THRESHOLD = 26;

    private static final Object[][] STRONG = {
        {Pattern.compile("\\bgrace\\b", Pattern.CASE_INSENSITIVE), 18},
        {Pattern.compile("\\bfaith\\b", Pattern.CASE_INSENSITIVE), 16},
        {Pattern.compile("\\bprayer|pray\\b", Pattern.CASE_INSENSITIVE), 14},
        {Pattern.compile("\\bjesus|christ\\b", Pattern.CASE_INSENSITIVE), 16},
        {Pattern.compile("\\bholy spirit\\b", Pattern.CASE_INSENSITIVE), 16},
        {Pattern.compile("\\bgod\\b", Pattern.CASE_INSENSITIVE), 10},
        {Pattern.compile("\\bmercy|forgiv\\w*\\b", Pattern.CASE_INSENSITIVE), 12},
        {Pattern.compile("\\bhope|love|peace|joy\\b", Pattern.CASE_INSENSITIVE), 10},
        {Pattern.compile("\\bhumble|lift\\w*|season|waiting\\b", Pattern.CASE_INSENSITIVE), 12},
        {Pattern.compile("\\btrust|believe|remember|listen\\b", Pattern.CASE_INSENSITIVE), 10},
        {Pattern.compile("\\bnever|always|must|do not|don't\\b", Pattern.CASE_INSENSITIVE), 10},
        {Pattern.compile("\\bblessing|favour|favor|breakthrough|healing|deliver\\w*\\b", Pattern.CASE_INSENSITIVE), 12},
    };

    private static final Pattern VERSE = Pattern.compile(
        "\\b(Genesis|Exodus|Leviticus|Deuteronomy|Joshua|Judges|Ruth|Samuel|Kings|Chronicles|Ezra|Nehemiah|Esther|Job|Psalms?|Proverbs|Ecclesiastes|Isaiah|Jeremiah|Ezekiel|Daniel|Hosea|Joel|Amos|Jonah|Micah|Habakkuk|Zechariah|Malachi|Matthew|Mark|Luke|John|Acts|Romans|Corinthians|Galatians|Ephesians|Philippians|Colossians|Thessalonians|Timothy|Titus|Hebrews|James|Peter|Jude|Revelation)\\s+\\d+(?:\\s*(?:verse|:)\\s*\\d+)?",
        Pattern.CASE_INSENSITIVE);

    public static final class Nugget {
        public final String text;
        public final int score;
        public final int index;
        public Nugget(String text, int score, int index) {
            this.text = text; this.score = score; this.index = index;
        }
    }

    public static List<String> splitSentences(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String clean = text.replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return out;
        for (String part : clean.split("(?<=[.!?])\\s+")) {
            String s = part.trim();
            if (s.length() > 18) out.add(s);
        }
        // Speech recognition often returns no punctuation: fall back to long chunks.
        if (out.isEmpty() && clean.length() > 18) out.add(clean);
        return out;
    }

    public static int scoreSentence(String s) {
        int sc = 0;
        for (Object[] row : STRONG) {
            if (((Pattern) row[0]).matcher(s).find()) sc += (Integer) row[1];
        }
        int words = s.trim().split("\\s+").length;
        if (words >= 8 && words <= 28) sc += 8;          // quotable length
        if (s.length() > 220) sc -= 10;                  // too long to post
        if (!versesIn(s).isEmpty()) sc += 10;
        return sc;
    }

    public static boolean isLiveNugget(String s) {
        return scoreSentence(s) >= LIVE_THRESHOLD;
    }

    public static List<Nugget> rankNuggets(String text, int limit) {
        List<String> sentences = splitSentences(text);
        List<Nugget> scored = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < sentences.size(); i++) {
            String s = sentences.get(i);
            String key = s.toLowerCase();
            if (!seen.add(key)) continue;
            scored.add(new Nugget(s, scoreSentence(s), i));
        }
        Collections.sort(scored, new Comparator<Nugget>() {
            @Override public int compare(Nugget a, Nugget b) {
                if (b.score != a.score) return b.score - a.score;
                return a.index - b.index;
            }
        });
        if (scored.size() > limit) return new ArrayList<>(scored.subList(0, limit));
        return scored;
    }

    public static List<String> versesIn(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        Matcher m = VERSE.matcher(text);
        Set<String> seen = new HashSet<>();
        while (m.find()) {
            String v = m.group().trim();
            if (seen.add(v.toLowerCase())) out.add(v);
        }
        return out;
    }

    public static String captionFor(String nugget, String preacher, String church, String platform) {
        StringBuilder c = new StringBuilder();
        c.append(nugget == null ? "" : nugget.trim());
        if (preacher != null && !preacher.trim().isEmpty()) c.append("\n\n").append(preacher.trim());
        if (church != null && !church.trim().isEmpty()) {
            if (preacher == null || preacher.trim().isEmpty()) c.append("\n");
            c.append("\n").append(church.trim());
        }
        String tags = "\n\n#PreachingNuggets #ChurchMedia #Faith";
        if ("X".equals(platform)) {
            String base = c.toString();
            if (base.length() + tags.length() > 280) {
                int room = Math.max(0, 280 - tags.length() - 1);
                base = base.substring(0, Math.min(room, base.length())).trim() + "…";
            }
            return base + tags;
        }
        return c.toString() + tags;
    }

    public static String fmtTime(long seconds) {
        long s = Math.max(0, seconds);
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
