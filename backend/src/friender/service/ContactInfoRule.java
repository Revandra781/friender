package friender.service;

import friender.exception.MessageRejectedException;

import java.util.regex.Pattern;

/** No links or phone numbers in your first few messages, so strangers cannot move you off the app straight away. */
public class ContactInfoRule extends MessageRule {
    public static final int EARLY_MESSAGES = 5;

    private static final Pattern LINK = Pattern.compile(
            "(https?://|www\\.|\\b[a-z0-9-]+\\.(com|my|net|org|io|me|ly|gg)\\b|t\\.me/|wa\\.me/)", Pattern.CASE_INSENSITIVE);
    // Malaysian mobile numbers with or without +60 and separators, plus any run of 9+ digits.
    private static final Pattern PHONE = Pattern.compile(
            "(\\+?6?0\\s?1[0-9][\\s-]?\\d{3,4}[\\s-]?\\d{3,4})|(\\d[\\s-]?){9,}");

    @Override
    public void check(String text, int sentBefore) throws MessageRejectedException {
        if (sentBefore >= EARLY_MESSAGES) return;
        if (LINK.matcher(text).find() || PHONE.matcher(text).find()) throw new MessageRejectedException("contact");
    }
}
