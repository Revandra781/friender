package friender.service;

import friender.exception.MessageRejectedException;

public class EmptyRule extends MessageRule {
    @Override
    public void check(String text, int sentBefore) throws MessageRejectedException {
        if (text.isEmpty()) throw new MessageRejectedException("empty");
    }
}
