package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;

import java.util.List;

/**
 * The handler of an effect that asks a player to choose cards with a {@link CardChoiceContext.ForEffect} and goes on
 * with those chosen.
 */
public interface ChosenCardsEffectHandlerBean extends NormalEffectHandlerBean {

    /**
     * Refuses chosen {@code cards} {@code effect} doesn't allow beyond their number, by throwing, as
     * {@link com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuation#validate}.
     */
    default void validate(GameData gameData, StackEntry entry, CardEffect effect, List<Card> cards) {
    }

    /**
     * Goes on with {@code effect} once {@code player} has chosen {@code cards}, in the order chosen; none when the
     * choice was declined.
     *
     * @param entry the resolving spell or ability whose step asked
     */
    Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect, List<Card> cards);

    /** As {@link com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuation#killsBeforeChangingAnything}. */
    default boolean killsBeforeChangingAnything() {
        return false;
    }
}
