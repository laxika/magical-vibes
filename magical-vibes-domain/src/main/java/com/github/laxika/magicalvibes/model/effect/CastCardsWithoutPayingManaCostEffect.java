package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "You may cast any number of spells from among [those cards] without paying their mana costs", "you may cast up to
 * three spells from among …", "… with total mana value X or less …": the cast-now step. As the effect resolves, the
 * controller picks at once which of the offered spells to cast and in which order (CR 608.2g), each is cast during the
 * resolution with no player getting priority after it, and each cast begins only if it may
 * ({@code CastingPermissionService.canCastDuringResolution}, CR 601.3). Casting a spell without paying its mana cost is
 * its alternative cost (CR 118.9), so no other alternative cost applies (CR 118.9a); its additional costs are still
 * paid (CR 118.8). A card not cast stays where it is. One spell from among one offered card ("you may cast that card",
 * rebound's "you may cast this card from exile", CR 702.88a) is asked as a may rather than as a choice among the cards.
 *
 * <p>The offered cards are those {@link #cards} names that are in exile, face up and spell cards (a land card can't be
 * cast; a face-down card has no characteristics, CR 406.3a). Narrow them with the subject's own filter
 * ({@code Subjects.exiledCards(eachOpponent(), filter)}, {@code cardsThisWay(EXILE, filter)}).
 *
 * <p>Spell cards it names in a graveyard ("cast any number of red instant and/or sorcery cards from your graveyard",
 * {@code Subjects.cardsInGraveyards(you(), filter)}) or in a hand ("from your graveyard and/or hand",
 * {@code allOf(cardsInYourGraveyard(filter), cardsInYourHand(filter))}) are offered one round at a time instead: each
 * with a "may", the chosen one cast, then the rest offered again, so the caster picks each spell as they cast it, in
 * the order of their choice (CR 608.2g). Cards it names in exile beside them are offered in the same rounds ("you may
 * cast an instant or sorcery spell from among them" after a mill a replacement partly exiled, CR 701.17c: Jace's
 * Mindseeker). A total mana-value limit is then checked as each spell is cast: a round offers only the spells that fit
 * what the spells cast in earlier rounds left (Invoke Calamity).
 *
 * <p>"You may cast instant and sorcery spells with mana value X or less from among them" limits each spell rather
 * than the cards: {@link #ofSpellsMatching} and {@link #eachWithManaValueAtMost}, judged by the face or half cast, as
 * only that one is evaluated to see whether it can be cast (CR 716.3a, 712.8c, 709.3a). An adventurer card whose
 * Adventure alone fits is cast as it, and a split card only as a half within the limit. A graveyard or hand card
 * offered one round at a time is judged as the whole card, its modal double-faced back face or its Adventure.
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
 * @param castFromCardIds         engine-built: the cards earlier rounds offered; the spells cast from them that are on
 *                                the stack have spent that much of {@link #totalManaValue}
 */
public record CastCardsWithoutPayingManaCostEffect(CardSubject cards, int maxCount, DynamicAmount totalManaValue,
                                                   CardPredicate spellFilter, DynamicAmount eachManaValue,
                                                   boolean exileInsteadOfGraveyard, List<UUID> castFromCardIds)
        implements CardEffect {

    public CastCardsWithoutPayingManaCostEffect {
        Objects.requireNonNull(cards, "cards");
        if (maxCount <= 0) {
            throw new IllegalArgumentException("maxCount must be positive");
        }
        castFromCardIds = castFromCardIds == null ? List.of() : List.copyOf(castFromCardIds);
    }

    public CastCardsWithoutPayingManaCostEffect(CardSubject cards, int maxCount, DynamicAmount totalManaValue,
                                                CardPredicate spellFilter, DynamicAmount eachManaValue) {
        this(cards, maxCount, totalManaValue, spellFilter, eachManaValue, false, List.of());
    }

    public CastCardsWithoutPayingManaCostEffect(CardSubject cards, int maxCount, DynamicAmount totalManaValue) {
        this(cards, maxCount, totalManaValue, null, null);
    }

    /** "You may cast any number of spells from among {@code cards} without paying their mana costs." */
    public static CastCardsWithoutPayingManaCostEffect anyNumber(CardSubject cards) {
        return new CastCardsWithoutPayingManaCostEffect(cards, Integer.MAX_VALUE, null);
    }

    /** "You may cast up to {@code count} spells from among {@code cards} without paying their mana costs." */
    public static CastCardsWithoutPayingManaCostEffect upTo(int count, CardSubject cards) {
        return new CastCardsWithoutPayingManaCostEffect(cards, count, null);
    }

    /** "… with total mana value {@code total} or less …". */
    public CastCardsWithoutPayingManaCostEffect withTotalManaValueAtMost(DynamicAmount total) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, Objects.requireNonNull(total, "total"),
                spellFilter, eachManaValue, exileInsteadOfGraveyard, castFromCardIds);
    }

    /** "You may cast instant and sorcery spells from among them": each spell, as the face cast, matches the filter. */
    public CastCardsWithoutPayingManaCostEffect ofSpellsMatching(CardPredicate filter) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue,
                Objects.requireNonNull(filter, "filter"), eachManaValue, exileInsteadOfGraveyard, castFromCardIds);
    }

    /** "… spells with mana value {@code limit} or less …": each spell, as the face or half cast. */
    public CastCardsWithoutPayingManaCostEffect eachWithManaValueAtMost(DynamicAmount limit) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter,
                Objects.requireNonNull(limit, "limit"), exileInsteadOfGraveyard, castFromCardIds);
    }

    /** "If those spells would be put into your graveyard, exile them instead" (CR 614.1a). */
    public CastCardsWithoutPayingManaCostEffect exilingInsteadOfGraveyard() {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter, eachManaValue,
                true, castFromCardIds);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
