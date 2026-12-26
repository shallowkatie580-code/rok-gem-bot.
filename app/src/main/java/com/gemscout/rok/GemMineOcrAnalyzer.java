package com.gemscout.rok;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tolerant OCR parser for English and Arabic Rise of Kingdoms gem-deposit popups. */
public final class GemMineOcrAnalyzer {
    private static final Pattern LEVEL_FIRST = Pattern.compile("(?:level|lvl)\\s*[:：#-]?\\s*([1-4])", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEVEL_AFTER = Pattern.compile("([1-4])\\s*(?:level|lvl)", Pattern.CASE_INSENSITIVE);
    private static final Pattern AR_LEVEL = Pattern.compile("(?:المستوى|مستوى)\\s*[:：#-]?\\s*([1-4])");
    private static final Pattern RESERVES = Pattern.compile("(?:reserves?|remaining|available|gems?\\s*(?:left|remaining))\\s*[:：=-]?\\s*([0-9oIl, .]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern AR_RESERVES = Pattern.compile("(?:الاحتياطي|المخزون|المتبقي|الجواهر المتبقية)\\s*[:：=-]?\\s*([0-9٠-٩,،٬ .]+)");
    private static final Pattern NUMBER = Pattern.compile("[0-9]+");
    private static final Pattern GATHERER = Pattern.compile("(?:gatherer|gathering|collector|الجامع|المجمع)\\s*[:：=-]?\\s*([^\\r\\n]+)", Pattern.CASE_INSENSITIVE);

    private GemMineOcrAnalyzer() {}

    private static String normalize(String input) {
        if (input == null) return "";
        return input.toLowerCase(Locale.ROOT)
                .replace('０','0').replace('１','1').replace('２','2').replace('３','3')
                .replace('４','4').replace('５','5').replace('６','6').replace('７','7')
                .replace('８','8').replace('９','9')
                .replace('٠','0').replace('١','1').replace('٢','2').replace('٣','3')
                .replace('٤','4').replace('٥','5').replace('٦','6').replace('٧','7')
                .replace('٨','8').replace('٩','9');
    }

    private static int readNumber(String value) {
        if (value == null) return -1;
        String cleaned = value.replace(",", "").replace("،", "").replace("٬", "").replace(" ", "").replace(".", "");
        cleaned = cleaned.replace('I','1').replace('l','1');
        Matcher m = NUMBER.matcher(cleaned);
        return m.find() ? Integer.parseInt(m.group()) : -1;
    }

    public static Observation parse(String text) {
        String source = text == null ? "" : text;
        String normalized = normalize(source);
        boolean gemWords = normalized.contains("gem") || normalized.contains("جواهر") || normalized.contains("جوهر");
        boolean depositWords = normalized.contains("deposit") || normalized.contains("mine") || normalized.contains("منجم");

        int level = 0;
        Matcher lm = LEVEL_FIRST.matcher(normalized);
        if (lm.find()) level = Integer.parseInt(lm.group(1));
        if (level == 0) {
            Matcher arabicLevel = AR_LEVEL.matcher(normalized);
            if (arabicLevel.find()) level = Integer.parseInt(arabicLevel.group(1));
        }
        if (level == 0) {
            Matcher reversed = LEVEL_AFTER.matcher(normalized);
            if (reversed.find()) level = Integer.parseInt(reversed.group(1));
        }

        int reserves = -1;
        Matcher rm = RESERVES.matcher(normalized);
        if (rm.find()) reserves = readNumber(rm.group(1));
        if (reserves < 0) {
            Matcher arabicReserves = AR_RESERVES.matcher(normalized);
            if (arabicReserves.find()) reserves = readNumber(arabicReserves.group(1));
        }
        if (reserves < 0) {
            String[] lines = normalized.split("\\r?\\n");
            for (int i = 0; i < lines.length - 1; i++) {
                if (lines[i].contains("reserve") || lines[i].contains("remaining")
                        || lines[i].contains("المتبقي") || lines[i].contains("المخزون")
                        || lines[i].contains("الاحتياطي")) {
                    reserves = readNumber(lines[i + 1]);
                    if (reserves >= 0) break;
                }
            }
        }

        Matcher gm = GATHERER.matcher(normalized);
        boolean gathererKnown = gm.find();
        String gatherer = gathererKnown ? gm.group(1).trim() : "";
        boolean none = gathererKnown && (gatherer.matches("none\\W*")
                || gatherer.matches("no one\\W*") || gatherer.matches("لا أحد\\W*")
                || gatherer.matches("لا يوجد\\W*") || gatherer.matches("لايوجد\\W*")
                || gatherer.matches("فارغ\\W*"));
        boolean free = none;
        boolean occupied = gathererKnown && !none && !gatherer.isEmpty();
        boolean isGemDeposit = level >= 1 && level <= 4 && reserves >= 0 && gemWords && depositWords;
        float confidence = isGemDeposit ? (gathererKnown ? 0.96f : 0.80f) : 0f;
        return new Observation(level, reserves, gatherer, gathererKnown, free, occupied, isGemDeposit, confidence);
    }

    public static final class Observation {
        public final int level, reserves;
        public final String gatherer;
        public final boolean gathererKnown, free, occupied, isGemDeposit;
        public final float confidence;
        Observation(int level, int reserves, String gatherer, boolean gathererKnown, boolean free,
                    boolean occupied, boolean isGemDeposit, float confidence) {
            this.level=level; this.reserves=reserves; this.gatherer=gatherer;
            this.gathererKnown=gathererKnown; this.free=free; this.occupied=occupied;
            this.isGemDeposit=isGemDeposit; this.confidence=confidence;
        }
        public String toDisplayText(String rawText) {
            if (!isGemDeposit) return "ما تأكدش ليا أنه منجم جواهر. خلي نافذة المنجم كاملة باينة، خصوصاً المستوى والاحتياطي.\n\nالنص اللي قراه GemScout:\n"
                    + ((rawText == null || rawText.trim().isEmpty()) ? "(ما تقرا حتى نص)" : rawText);
            String state = !gathererKnown ? "حالة الجامع غير معروفة — ما نعتابروش المنجم فارغ"
                    : free ? "فارغ" : "مشغول (" + gatherer + ")";
            return String.format(Locale.ROOT, "تم التعرف على منجم جواهر\nالمستوى: %d\nالجواهر المتبقية: %d\nالحالة: %s\nثقة القراءة: %.0f%%\n\nالنص المقروء:\n%s",
                    level, reserves, state, confidence * 100f, rawText == null ? "" : rawText);
        }
    }
}
