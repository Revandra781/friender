package friender.service;

import friender.exception.MessageRejectedException;

/** One check every chat message must pass. ChatFilter runs all rules in order through this parent type. */
public abstract class MessageRule {
    /**
     * @param text       the trimmed message
     * @param sentBefore how many messages the sender already sent in this match
     */
    public abstract void check(String text, int sentBefore) throws MessageRejectedException;
}
