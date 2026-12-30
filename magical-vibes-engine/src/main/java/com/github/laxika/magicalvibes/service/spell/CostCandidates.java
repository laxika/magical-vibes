package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardCostReduction;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.CostQuestion;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * What one cost of a cast may take or choose, as the cast session asks it ({@link CastCostQuestions}): the objects that
 * could pay it and how many of them it takes (CR 601.2b, 601.2h). The same numbers the prompt for the cost carries, so
 * a player answering the prompt and a player naming the objects up front pick from the same candidates.
 *
 * <p>A cost takes permanents its caster controls, cards of one zone ({@code cardZone}: their hand or graveyard), or
 * both (a behold, a forage); a cost that chooses an object without taking it may offer cards in exile; a cost that
 * chooses a creature type offers the types instead, and takes no object.
 *
 * @param key                   the key a payment names the cost by
 * @param action                what the cost does with the objects
 * @param permanents            the ids of the permanents that could pay it, in battlefield order
 * @param cards                 the cards of {@code cardZone} that could pay it, in that zone's order, without the card
 *                              cast
 * @param cardZone              the zone {@code cards} are in, {@code null} when there are none to offer
 * @param exiledCards           the ids of the cards in exile the cost may choose
 * @param creatureTypes         the creature types a creature type choice offers, those of the most creatures first
 * @param minimum               the fewest objects the cost takes
 * @param maximum               the most objects the cost takes, {@link Integer#MAX_VALUE} for no bound
 * @param minimumTotalPower     the least total power the creatures chosen must have when any are (teamwork), 0 for no
 *                              bound
 * @param minimumTotalManaValue the least total mana value the cards chosen must have (collect evidence, CR 701.59a),
 *                              {@code null} for no bound
 * @param minimumCardTypes      the fewest card types the cards chosen must have among them (Nethergoyf's escape), 0 for no
 *                              bound
 * @param prompt                the question its caster is asked
 * @param reduction             how the cards or permanents chosen make the cast's mana less, {@code null} when they don't
 */
public record CostCandidates(CostKey key, CostAction action, List<UUID> permanents, List<Card> cards, Zone cardZone,
                             List<UUID> exiledCards, List<CardSubtype> creatureTypes, int minimum, int maximum,
                             int minimumTotalPower, Integer minimumTotalManaValue, int minimumCardTypes, String prompt,
                             CardCostReduction reduction) {

    public CostCandidates {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(action, "action");
        permanents = List.copyOf(permanents);
        cards = List.copyOf(cards);
        exiledCards = List.copyOf(exiledCards);
        creatureTypes = List.copyOf(creatureTypes);
    }

    /**
     * What the cost {@code part} takes, as {@code question} says it, asked with {@code prompt}, its objects making the
     * cast's mana less as {@code reduction} says ({@code null}: they don't).
     */
    static CostCandidates of(CastCosts.PayableCost part, CostQuestion question, String prompt,
                             CardCostReduction reduction) {
        CostObjects offered = question.candidates();
        boolean hand = part.handCards() != Takes.NONE;
        List<Card> cards = hand ? offered.handCards() : offered.graveyardCards();
        // A cost paid with permanents or cards names no zone when only the permanents are offered.
        Zone zone = part.permanents() != Takes.NONE && cards.isEmpty() ? null : hand ? Zone.HAND : Zone.GRAVEYARD;
        return new CostCandidates(part.key(), part.action(), offered.permanentIds(), cards, zone, List.of(), List.of(),
                question.minimum(), question.maximum(), question.minimumTotalPower(),
                question.minimumTotalManaValue(), question.minimumCardTypes(), prompt, reduction);
    }

    /** A cost whose objects don't make the cast's mana less. */
    public CostCandidates(CostKey key, CostAction action, List<UUID> permanents, List<Card> cards, Zone cardZone,
                          List<UUID> exiledCards, List<CardSubtype> creatureTypes, int minimum, int maximum,
                          int minimumTotalPower, Integer minimumTotalManaValue, int minimumCardTypes, String prompt) {
        this(key, action, permanents, cards, cardZone, exiledCards, creatureTypes, minimum, maximum, minimumTotalPower,
                minimumTotalManaValue, minimumCardTypes, prompt, null);
    }

    /** A cost that asks for no number of card types among the cards it takes. */
    public CostCandidates(CostKey key, CostAction action, List<UUID> permanents, List<Card> cards, Zone cardZone,
                          List<UUID> exiledCards, List<CardSubtype> creatureTypes, int minimum, int maximum,
                          int minimumTotalPower, Integer minimumTotalManaValue, String prompt) {
        this(key, action, permanents, cards, cardZone, exiledCards, creatureTypes, minimum, maximum, minimumTotalPower,
                minimumTotalManaValue, 0, prompt);
    }

    /** A cost that takes between {@code minimum} and {@code maximum} of the permanents {@code permanents}. */
    public static CostCandidates ofPermanents(CostKey key, CostAction action, List<UUID> permanents, int minimum,
                                              int maximum, String prompt) {
        return new CostCandidates(key, action, permanents, List.of(), null, List.of(), List.of(), minimum, maximum, 0,
                null, prompt);
    }

    /** A cost that takes between {@code minimum} and {@code maximum} of {@code cards}, cards of {@code zone}. */
    public static CostCandidates ofCards(CostKey key, CostAction action, Zone zone, List<Card> cards, int minimum,
                                         int maximum, String prompt) {
        return new CostCandidates(key, action, List.of(), cards, zone, List.of(), List.of(), minimum, maximum, 0, null,
                prompt);
    }

    /** This cost taking at least {@code newMinimum} objects. */
    public CostCandidates withMinimum(int newMinimum) {
        return new CostCandidates(key, action, permanents, cards, cardZone, exiledCards, creatureTypes, newMinimum,
                maximum, minimumTotalPower, minimumTotalManaValue, minimumCardTypes, prompt, reduction);
    }

    /** This cost, whose cards or permanents make the cast's mana less as {@code newReduction} says. */
    public CostCandidates withReduction(CardCostReduction newReduction) {
        return new CostCandidates(key, action, permanents, cards, cardZone, exiledCards, creatureTypes, minimum,
                maximum, minimumTotalPower, minimumTotalManaValue, minimumCardTypes, prompt, newReduction);
    }

    /** The number of objects offered: permanents, cards and cards in exile. */
    public int available() {
        return permanents.size() + cards.size() + exiledCards.size();
    }

    /** The ids of {@link #cards}, in order. */
    public List<UUID> cardIds() {
        return cards.stream().map(Card::getId).toList();
    }

    /** The ids of every object offered: the permanents, then the cards, then the cards in exile. */
    public List<UUID> objectIds() {
        List<UUID> ids = new ArrayList<>(permanents);
        ids.addAll(cardIds());
        ids.addAll(exiledCards);
        return List.copyOf(ids);
    }
}
