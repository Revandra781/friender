package friender.service;

import friender.exception.MessageRejectedException;

import java.util.regex.Pattern;

/** Blocks slurs and abuse in English and Bahasa Melayu, as whole words only. */
public class HarassmentRule extends MessageRule {
    private static final String[] WORDS = {
            "kill yourself", "kys", "bitch", "slut", "whore", "retard", "fuck you",
            "bodoh", "babi", "sial", "pukimak", "puki", "lancau", "celaka", "anjing",
    };
    private final Pattern[] patterns = new Pattern[WORDS.length];

    public HarassmentRule() {
        for (int i = 0; i < WORDS.length; i++) {
            patterns[i] = Pattern.compile("\\b" + Pattern.quote(WORDS[i]) + "\\b", Pattern.CASE_INSENSITIVE);
        }
    }

    @Override
    public void check(String text, int sentBefore) throws MessageRejectedException {
        for (Pattern p : patterns) {
            if (p.matcher(text).find()) throw new MessageRejectedException("harassment");
        }
    }
}
