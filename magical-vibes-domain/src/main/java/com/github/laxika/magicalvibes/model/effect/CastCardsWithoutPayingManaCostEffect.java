package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * "You may cast any number of spells from among [those cards] without paying their mana costs", "you may cast up to
 * three spells from among …", "… with total mana value X or less …": the cast-now step. The caster casts the spells one
 * at a time in the order of their choice, each during the resolution with no player getting priority after it
 * (CR 608.2g), so a spell cast earlier is already on the stack for a later one to target. Each round offers the cards
 * that can be cast now, a spell that may be cast (CR 601.3) with a legal mode or target and additional costs that can be
 * paid; choosing one casts it and the next round offers the others, choosing none ends the casts. A cast that isn't
 * completed is taken back and its card may be chosen again. Casting a spell without paying its mana cost is its
 * alternative cost (CR 118.9), so no other alternative cost applies (CR 118.9a); its additional costs are still paid
 * (CR 118.8). A card not cast stays where it is: "put the rest …" is the next step. One spell from among one offered
 * card ("you may cast that card", rebound's "you may cast this card from exile", CR 702.88a) is asked as a may rather
 * than as a choice among the cards.
 *
 * <p>The offered cards are those {@link #cards} names that are in exile, face up or known to the caster, who may look at
 * them, and spell cards (a land card can't be cast). Narrow them with the subject's own filter
 * ({@code Subjects.exiledCards(eachOpponent(), filter)}, {@code cardsThisWay(EXILE, filter)}).
 *
 * <p>Spell cards it names in a graveyard ("cast any number of red instant and/or sorcery cards from your graveyard",
 * {@code Subjects.cardsInGraveyards(you(), filter)}) or in a hand ("from your graveyard and/or hand",
 * {@code allOf(cardsInYourGraveyard(filter), cardsInYourHand(filter))}) are each offered with a "may" in a round. Cards
 * it names in exile beside them are offered in the same rounds ("you may cast an instant or sorcery spell from among
 * them" after a mill a replacement partly exiled, CR 701.17c: Jace's Mindseeker).
 *
 * <p>One spell from among cards looked at or revealed in a library ("look at the top four cards of your library. You may
 * cast a spell from among them", {@code upTo(1, cardsThisWay(LOOK))}) is chosen in the search window and cast from the
 * library, the cards staying where they are until then (CR 701.20b): "put the rest on the bottom" is the next step.
 *
 * <p>"You may cast instant and sorcery spells with mana value X or less from among them" limits each spell rather
 * than the cards: {@link #ofSpellsMatching} and {@link #eachWithManaValueAtMost}, judged by the face or half cast, as
 * only that one is evaluated to see whether it can be cast (CR 716.3a, 712.8c, 709.3a). An adventurer card whose
 * Adventure alone fits is cast as it, and a split card only as a half within the limit. A graveyard or hand card
 * is judged as the whole card, its modal double-faced back face or its Adventure. A total limit leaves each round what
 * the spells already cast haven't spent.
 *
 * <p>"If those spells would be put into your graveyard, exile them instead" ({@link #exilingInsteadOfGraveyard},
 * CR 614.1a) is read for spells cast from a graveyard or a hand.
 *
 * @param cards                   the cards the spells are cast from among
 * @param maxCount                how many spells may be cast at most ({@link Integer#MAX_VALUE} for any number)
 * @param totalManaValue          the most their total mana value may be, evaluated once as the effect resolves, each
 *                                split card counting only the half cast (CR 709.3a); {@code null} for no limit
 * @param spellFilter             what each spell must be ("instant and sorcery spells"), judged by the face cast;
 *                                {@code null} for any spell
 * @param eachManaValue           the most each spell's mana value may be ("spells with mana value X or less"),
 *                                evaluated once as the effect resolves and judged by the face or half cast;
 *                                {@code null} for no limit. Either limit below zero ("less than the number of
 *                                artifacts you control" with none) offers nothing
 * @param exileInsteadOfGraveyard whether a spell cast this way is exiled instead of being put into a graveyard
 * @param landsPlayable           whether lands may be played from among the cards too ({@link #playingLandsToo})
 * @param copies                  engine-built: the cards are copies ({@link #castingCopies}); {@code null} for real cards
 * @param chosenCardIds           engine-built: the cards earlier rounds chose, or offered from a graveyard or a hand.
 *                                Those of them on the stack are the spells cast so far; one chosen and offered again is
 *                                one whose cast wasn't completed
 * @param windowPrompt            what the search window asks when the spell is chosen there
 *                                ({@link #askedInSearchWindow}); {@code null} for the other forms, and for cards in a
 *                                library, whose prompt says what is looked for
 */
public record CastCardsWithoutPayingManaCostEffect(CardSubject cards, int maxCount, DynamicAmount totalManaValue,
                                                   CardPredicate spellFilter, DynamicAmount eachManaValue,
                                                   boolean exileInsteadOfGraveyard, boolean landsPlayable,
                                                   Copies copies, List<UUID> chosenCardIds,
                                                   String windowPrompt)
        implements CardEffect {

    /**
     * The cards are copies in exile made for this step: {@code casterId} casts them as copies (CR 707.12), and one that
     * isn't cast by the last round ceases to exist (CR 707.10a).
     *
     * @param ifAble "cast the copies if able": every copy that can be cast is, the caster choosing only the order. One
     *               whose cast isn't completed isn't offered again
     */
    public record Copies(UUID casterId, boolean ifAble) {
    }

    public CastCardsWithoutPayingManaCostEffect {
        Objects.requireNonNull(cards, "cards");
        if (maxCount <= 0) {
            throw new IllegalArgumentException("maxCount must be positive");
        }
        if (windowPrompt != null && (maxCount != 1 || copies != null || landsPlayable)) {
            throw new IllegalArgumentException("The search window asks for the one spell to cast");
        }
        chosenCardIds = List.copyOf(chosenCardIds);
    }

    /** "You may cast any number of spells from among {@code cards} without paying their mana costs." */
    public static CastCardsWithoutPayingManaCostEffect anyNumber(CardSubject cards) {
        return upTo(Integer.MAX_VALUE, cards);
    }

    /** "You may cast up to {@code count} spells from among {@code cards} without paying their mana costs." */
    public static CastCardsWithoutPayingManaCostEffect upTo(int count, CardSubject cards) {
        return new CastCardsWithoutPayingManaCostEffect(cards, count, null, null, null, false, false, null,
                List.of(), null);
    }

    /** "… with total mana value {@code total} or less …". */
    public CastCardsWithoutPayingManaCostEffect withTotalManaValueAtMost(DynamicAmount total) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, Objects.requireNonNull(total, "total"),
                spellFilter, eachManaValue, exileInsteadOfGraveyard, landsPlayable, copies, chosenCardIds, windowPrompt);
    }

    /** "You may cast instant and sorcery spells from among them": each spell, as the face cast, matches the filter. */
    public CastCardsWithoutPayingManaCostEffect ofSpellsMatching(CardPredicate filter) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue,
                Objects.requireNonNull(filter, "filter"), eachManaValue, exileInsteadOfGraveyard, landsPlayable, copies,
                chosenCardIds, windowPrompt);
    }

    /** "… spells with mana value {@code limit} or less …": each spell, as the face or half cast. */
    public CastCardsWithoutPayingManaCostEffect eachWithManaValueAtMost(DynamicAmount limit) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter,
                Objects.requireNonNull(limit, "limit"), exileInsteadOfGraveyard, landsPlayable, copies,
                chosenCardIds, windowPrompt);
    }

    /** "If those spells would be put into your graveyard, exile them instead" (CR 614.1a). */
    public CastCardsWithoutPayingManaCostEffect exilingInsteadOfGraveyard() {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                true, landsPlayable, copies, chosenCardIds, windowPrompt);
    }

    /**
     * "You may play lands and cast spells from among them without paying their mana costs" ({@link #anyNumber}), "you may
     * play one of those cards" ({@link #upTo}, a land played counted as a spell cast): a card in exile with a land face
     * may be played with that face up (CR 712.9) while its player may play a land (CR 305.2, 305.3).
     */
    public CastCardsWithoutPayingManaCostEffect playingLandsToo() {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                exileInsteadOfGraveyard, true, copies, chosenCardIds, windowPrompt);
    }

    /**
     * The one spell is chosen in the search window, which shows every card of the step the cards come from, and asks
     * {@code prompt} ({@code {card}} for the name of the one card offered): cascade, discover. Cards the subject names
     * in a library are asked about there without this.
     */
    public CastCardsWithoutPayingManaCostEffect askedInSearchWindow(String prompt) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                exileInsteadOfGraveyard, landsPlayable, copies, chosenCardIds,
                Objects.requireNonNull(prompt, "prompt"));
    }

    /** Engine-built: the cards are copies made for this step, cast by {@code casterId} ({@link Copies}). */
    public CastCardsWithoutPayingManaCostEffect castingCopies(UUID casterId, boolean ifAble) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                exileInsteadOfGraveyard, landsPlayable, new Copies(casterId, ifAble), chosenCardIds, windowPrompt);
    }

    /** Engine-built: the round after the land {@code cardId} was played, or {@code null} when no other card may be. */
    public CastCardsWithoutPayingManaCostEffect afterPlayingLand(UUID cardId) {
        return maxCount == 1 ? null : new CastCardsWithoutPayingManaCostEffect(cards,
                maxCount == Integer.MAX_VALUE ? maxCount : maxCount - 1, totalManaValue, spellFilter, eachManaValue,
                exileInsteadOfGraveyard, landsPlayable, copies, chosenCardIds, windowPrompt)
                .afterChoosing(List.of(cardId));
    }

    /**
     * Engine-built: this effect with its limits as they were evaluated, {@code null} for none (CR 608.2h), so every
     * round reads the same ones.
     */
    public CastCardsWithoutPayingManaCostEffect withLimits(Integer total, Integer each) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, total == null ? null : new Fixed(total),
                spellFilter, each == null ? null : new Fixed(each), exileInsteadOfGraveyard, landsPlayable,
                copies, chosenCardIds, windowPrompt);
    }

    /** Engine-built: the round after one in which {@code cardIds} were chosen, or offered from a graveyard or a hand. */
    public CastCardsWithoutPayingManaCostEffect afterChoosing(List<UUID> cardIds) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                exileInsteadOfGraveyard, landsPlayable, copies,
                Stream.concat(chosenCardIds.stream(), cardIds.stream()).distinct().toList(), windowPrompt);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
