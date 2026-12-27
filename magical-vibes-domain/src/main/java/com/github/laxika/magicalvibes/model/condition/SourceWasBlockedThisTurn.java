package com.github.laxika.magicalvibes.model.condition;

/**
 * True if the source permanent attacked and became blocked by a creature at any point this turn (read
 * from the turn's blocks, {@code BlockHistory.wasBlocked}). Blocking does not count — only the "was
 * blocked" direction. Because blocks are kept by permanent ID, the condition stays answerable after the
 * source has left the battlefield, which is what a dies
 * trigger's intervening-"if" needs. Used by Fyndhorn Druid.
 */
public record SourceWasBlockedThisTurn() implements SourceCondition {

    @Override
    public String conditionName() {
        return "source was blocked this turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "this creature was not blocked this turn";
    }
}
