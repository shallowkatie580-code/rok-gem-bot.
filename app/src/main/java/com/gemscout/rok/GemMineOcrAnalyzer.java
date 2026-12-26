package com.gemscout.rok;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative parser for the game's gem-deposit information popup. */
public final class GemMineOcrAnalyzer {
    private static final Pattern LEVEL = Pattern.compile("level\\s*([1-4])\\s*gem\\s*deposit", Pattern.CASE_INSENSITIVE);
    private static final Pattern RESERVES = Pattern.compile("reserves\\s*[:：]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GATHERER = Pattern.compile("gatherer\\s*[:：]?\\s*([a-z0-9_ -]+)", Pattern.CASE_INSENSITIVE);

    private GemMineOcrAnalyzer() {}

    public static Observation parse(String text) {
        String source = text == null ? "" : text;
        Matcher levelMatch = LEVEL.matcher(source);
        Matcher reservesMatch = RESERVES.matcher(source);
        Matcher gathererMatch = GATHERER.matcher(source);
        int level = levelMatch.find() ? Integer.parseInt(levelMatch.group(1)) : 0;
        int reserves = reservesMatch.find() ? Integer.parseInt(reservesMatch.group(1)) : -1;
        boolean gathererKnown = gathererMatch.find();
        String gatherer = gathererKnown ? gathererMatch.group(1).trim() : "";
        boolean free = gathererKnown && gatherer.equalsIgnoreCase("none");
        boolean occupied = gathererKnown && !free;
        boolean isGemDeposit = level >= 1 && level <= 4 && reserves >= 0;
        float confidence = isGemDeposit ? (gathererKnown ? 0.95f : 0.78f) : 0f;
        return new Observation(level, reserves, gatherer, gathererKnown, free, occupied,
                isGemDeposit, confidence);
    }

    public static final class Observation {
        public final int level;
        public final int reserves;
        public final String gatherer;
        public final boolean gathererKnown;
        public final boolean free;
        public final boolean occupied;
        public final boolean isGemDeposit;
        public final float confidence;

        Observation(int level, int reserves, String gatherer, boolean gathererKnown,
                    boolean free, boolean occupied, boolean isGemDeposit, float confidence) {
            this.level = level;
            this.reserves = reserves;
            this.gatherer = gatherer;
            this.gathererKnown = gathererKnown;
            this.free = free;
            this.occupied = occupied;
            this.isGemDeposit = isGemDeposit;
            this.confidence = confidence;
        }

        public String toDisplayText(String rawText) {
            if (!isGemDeposit) {
                return "ما قدرتش نأكد أن الصورة فيها نافذة منجم جواهر. قرب النافذة وخلي Level وReserves باينين.\\n\\nالنص المقروء:\\n"
                        + (rawText == null || rawText.isEmpty() ? "(لا يوجد نص)" : rawText);
            }
            String state = !gathererKnown ? "حالة الجامع غير واضحة — ما نعتابروش المنجم فارغ"
                    : free ? "فارغ (Gatherer: None)" : "مشغول (" + gatherer + ")";
            return String.format(Locale.ROOT,
                    "تم التعرف على منجم جواهر\\nالمستوى: %d\\nالجواهر المتبقية: %d\\nالحالة: %s\\nثقة القراءة: %.0f%%\\n\\nملاحظة: هاد المرحلة كتقرأ نافذة المنجم فقط؛ ما كتقلبش تلقائياً فالخريطة وما كترسلش المسيرات.",
                    level, reserves, state, confidence * 100f);
        }
    }
}
