package friender.service;

import friender.exception.MessageRejectedException;

/** Runs every MessageRule. Each subclass overrides check(), so adding a rule means adding one class here. */
public class ChatFilter {
    private final MessageRule[] rules = {new EmptyRule(), new HarassmentRule(), new ContactInfoRule()};

    public void check(String text, int sentBefore) throws MessageRejectedException {
        for (MessageRule rule : rules) rule.check(text, sentBefore);
    }
}
