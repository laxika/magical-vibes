package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.UUID;

/**
 * A cost paid by choosing card(s) from the payer's hand and moving them to another zone.
 *
 * <p>The activation path treats every implementation identically — it collects the legal hand
 * indices, suspends activation on a hand-card choice when the payer has not picked yet, and pays
 * once a card is chosen — so a new "choose N cards from hand" cost only has to describe which
 * cards are legal and where they go.
 */
public interface HandCardCost extends CostEffect {

    /**
     * Optional predicate the chosen cards must match, or {@code null} when any card is legal.
     */
    CardPredicate predicate();

    /**
     * Human-readable label for the card quality (e.g. "land", "nonland"), used in UI prompts and
     * error messages. May be {@code null}.
     */
    String label();

    /** The cards the cost takes as a player reads them: "a card", "an Island card", "two blue cards". */
    default String cardPhrase() {
        return cardPhrase(count());
    }

    /** {@code number} of the cards the cost takes, as {@link #cardPhrase()} names them. */
    default String cardPhrase(int number) {
        String kind = label() == null ? "card" : label() + " card";
        return number == 1 ? CountWords.withArticle(kind) : CountWords.of(number) + " " + kind + "s";
    }

    /**
     * Number of cards that must be paid.
     */
    int count();

    /**
     * True when the payer pays exactly {@link #count()} cards. False for a form whose number the payer picks as a
     * spell is cast ({@link ExileCardFromHandCost#anyNumber}); the activation, planar and echo paths pay only an exact
     * count, so an ability or echo carrying such a form is refused when it is built.
     */
    default boolean exactCount() {
        return true;
    }

    /**
     * Number of cards required when this cost is used as an activation cost.
     * Fixed-count costs use {@link #count()}; dynamic costs may derive the count from X.
     */
    default int requiredCount(int xValue) {
        return count();
    }

    /**
     * Additional game-state-aware restriction for cards that can pay this cost.
     *
     * <p>The ordinary predicate remains card-local; this hook covers costs whose legal cards also
     * depend on the current game state, such as the most recently drawn card.
     */
    default boolean isEligible(GameData gameData, UUID playerId, Card card) {
        return true;
    }

    /**
     * When true, a chosen card's mana value must equal the ability's chosen X
     * (Knollspine Invocation "Discard a card with mana value X").
     */
    default boolean manaValueEqualsX() {
        return false;
    }

    /**
     * When true, snapshot the paid card's mana value into the stack entry's {@code xValue}
     * (Mercurial Chemister "damage equal to the discarded card's mana value").
     */
    default boolean trackManaValue() {
        return false;
    }

    /**
     * When true, every card paid for this cost must share the same name (Sphinx of the Chimes).
     * Only meaningful with {@link #count()} &gt; 1.
     */
    default boolean sameName() {
        return false;
    }

    /**
     * True when paid cards are exiled rather than put into their owner's graveyard. Exiling is not
     * a discard, so it fires no discard triggers.
     */
    default boolean exilesPaidCards() {
        return false;
    }

    /** True when paid cards are put on top of their controller's library instead of discarded. */
    default boolean putsPaidCardsOnTopOfLibrary() {
        return false;
    }

    /**
     * The verb used in prompts and the game log ("discard" / "exile" / "put on top of your library").
     * When true, the card paid for this cost is remembered on the source card for the ability's
     * resolution (for example, to compare its card types with a target card).
     */
    default boolean imprintOnSource() {
        return false;
    }

    /**
     * The verb used in prompts and the game log ("discard" / "exile").
     */
    default String payVerb() {
        if (exilesPaidCards()) {
            return "exile";
        }
        if (putsPaidCardsOnTopOfLibrary()) {
            return "put on top of your library";
        }
        return "discard";
    }
}
