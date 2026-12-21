package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;

import java.util.List;

/**
 * The Handbook's contents. Each page unlocks when its rule is met: always, at a rank, or once its guide hint has been
 * shown (the moment that system opened up for you). Text lives in the lang file under guide.shinobipath.&lt;id&gt;.
 */
public final class GuideBook {
    private GuideBook() {}

    public record Entry(String id, Rank rank, boolean byHint) {
        public boolean open(ShinobiData d) {
            if (d.testMode) return true;
            if (byHint) return d.hints.contains(id);
            return rank == null || d.rank.tier() >= rank.tier();
        }
    }

    public record Chapter(String id, List<Entry> entries) {}

    static Entry always(String id) { return new Entry(id, null, false); }
    static Entry at(String id, Rank r) { return new Entry(id, r, false); }
    static Entry hint(String id) { return new Entry(id, null, true); }

    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter("basics", List.of(always("welcome"), always("ninja_mode"), always("casting"), always("signs"), always("chakra"),
                    always("moves"), always("loadout"), always("card"))),
            new Chapter("rising", List.of(always("academy"), always("exams"), always("missions"), always("sensei"), always("xp"), always("skill_tree"), at("genin", Rank.GENIN),
                    at("elements", Rank.GENIN), at("rare", Rank.GENIN), at("stats", Rank.GENIN), at("walls", Rank.GENIN), always("mastery"),
                    at("chunin_exam", Rank.GENIN), at("chunin", Rank.CHUNIN), at("jonin", Rank.JONIN))),
            new Chapter("world", List.of(always("gear"), always("workbench"), always("squads"), always("villages"), always("bounties"),
                    always("factions"), hint("anbu"), hint("rogue"), hint("akatsuki"), hint("hard_mode"))),
            new Chapter("powers", List.of(always("puppets"), always("beasts"), hint("jinchuriki"), always("contracts"), hint("summon"), hint("sage"),
                    hint("mangekyo"), always("eyes"), hint("curse"), hint("six_paths"))));

    public static int openCount(ShinobiData d) {
        int n = 0;
        for (Chapter c : CHAPTERS) for (Entry e : c.entries()) if (e.open(d)) n++;
        return n;
    }
}
