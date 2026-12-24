package com.bestieconnect.preachingnuggets;

import java.util.List;

/** Desktop-runnable logic test: javac Nuggets.java NuggetsTest.java && java ...NuggetsTest */
public class NuggetsTest {
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        System.out.println("ok - " + name);
    }

    public static void main(String[] args) {
        String sermon = "Grace lifts the humble in due season. Faith trusts God even in the waiting. "
            + "The weather was fine on Tuesday morning outside. "
            + "Remember, prayer changes the one who prays. Jesus never leaves His own. "
            + "As Philippians 4 verse 13 says, we can do all things through Christ who strengthens us.";
        List<Nuggets.Nugget> ranked = Nuggets.rankNuggets(sermon, 8);
        check(ranked.size() >= 4, "ranks nuggets");
        check(ranked.get(0).score >= ranked.get(ranked.size() - 1).score, "sorted by score");
        check(Nuggets.isLiveNugget("Grace lifts the humble in due season, trust God and remember His mercy always."),
              "strong line releases live");
        check(!Nuggets.isLiveNugget("The weather was fine on Tuesday morning outside the building."),
              "weak line does not release live");
        check(Nuggets.versesIn(sermon).toString().contains("Philippians 4"), "verse detected");
        String caption = Nuggets.captionFor("Grace lifts the humble.", "Pastor A", "Grace Church", "Facebook");
        check(caption.contains("Pastor A") && caption.contains("#PreachingNuggets"), "caption built");
        String x = Nuggets.captionFor(
            "Grace lifts the humble in due season and faith trusts God in the waiting season of prayer and mercy and hope and love and peace for every believer who remembers Jesus and His blessing always and never forgets the Holy Spirit.",
            "Pastor A", "Grace Church", "X");
        check(x.length() <= 280, "X caption capped at 280 (" + x.length() + ")");
        check("01:05".equals(Nuggets.fmtTime(65)), "timer format");
        System.out.println("All Android nugget logic tests passed.");
    }
}
