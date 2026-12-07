package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * "You may cast any number of spells from among [those cards] without paying their mana costs", "you may cast up to
 * three spells from among …", "… with total mana value X or less …": the cast-now step. As the effect resolves, the
 * controller picks at once which of the offered spells to cast and in which order (CR 608.2g), each is cast during the
 * resolution with no player getting priority after it, and each cast begins only if it may
 * ({@code CastingPermissionService.canCastDuringResolution}, CR 601.3). Casting a spell without paying its mana cost is
 * its alternative cost (CR 118.9), so no other alternative cost applies (CR 118.9a); its additional costs are still
 * paid (CR 118.8). A card not cast stays where it is.
 *
 * <p>The offered cards are those {@link #cards} names that are in exile, face up and spell cards (a land card can't be
 * cast; a face-down card has no characteristics, CR 406.3a). Narrow them with the subject's own filter
 * ({@code Subjects.exiledCards(eachOpponent(), filter)}, {@code cardsThisWay(EXILE, filter)}).
 *
 * <p>Spell cards it names in a graveyard ("cast any number of red instant and/or sorcery cards from your graveyard",
 * {@code Subjects.cardsInGraveyards(you(), filter)}) are offered one round at a time instead: each with a "may", the
 * chosen one cast, then the rest offered again, so the caster still picks the order (CR 608.2g). Cards it names in
 * exile beside them are offered in the same rounds ("you may cast an instant or sorcery spell from among them" after
 * a mill a replacement partly exiled, CR 701.17c: Jace's Mindseeker). With graveyard cards a total mana-value limit
 * is allowed only on one spell, "a spell with mana value X or less" ({@code upTo(1, ...)}, Summons of Saruman).
 *
 * <p>"You may cast instant and sorcery spells with mana value X or less from among them" limits each spell rather
 * than the cards: {@link #ofSpellsMatching} and {@link #eachWithManaValueAtMost}, judged by the face or half cast, as
 * only that one is evaluated to see whether it can be cast (CR 716.3a, 712.8c, 709.3a). An adventurer card whose
 * Adventure alone fits is cast as it, and a split card only as a half within the limit. Cards offered one round at a
 * time (with graveyard cards) are judged by {@code spellFilter} as whole cards.
 *
 * @param cards          the cards the spells are cast from among
 * @param maxCount       how many spells may be cast at most ({@link Integer#MAX_VALUE} for any number)
 * @param totalManaValue the most their total mana value may be, evaluated once as the effect resolves, each split
 *                       card counting only the half cast (CR 709.3a); {@code null} for no limit
 * @param spellFilter    what each spell must be ("instant and sorcery spells"), judged by the face cast; {@code null}
 *                       for any spell
 * @param eachManaValue  the most each spell's mana value may be ("spells with mana value X or less"), evaluated once as
 *                       the effect resolves and judged by the face or half cast; {@code null} for no limit. Either
 *                       limit below zero ("less than the number of artifacts you control" with none) offers nothing
 */
public record CastCardsWithoutPayingManaCostEffect(CardSubject cards, int maxCount, DynamicAmount totalManaValue,
                                                   CardPredicate spellFilter, DynamicAmount eachManaValue)
        implements CardEffect {

    public CastCardsWithoutPayingManaCostEffect {
        Objects.requireNonNull(cards, "cards");
        if (maxCount <= 0) {
            throw new IllegalArgumentException("maxCount must be positive");
        }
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
                spellFilter, eachManaValue);
    }

    /** "You may cast instant and sorcery spells from among them": each spell, as the face cast, matches the filter. */
    public CastCardsWithoutPayingManaCostEffect ofSpellsMatching(CardPredicate filter) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue,
                Objects.requireNonNull(filter, "filter"), eachManaValue);
    }

    /** "… spells with mana value {@code limit} or less …": each spell, as the face or half cast. */
    public CastCardsWithoutPayingManaCostEffect eachWithManaValueAtMost(DynamicAmount limit) {
        return new CastCardsWithoutPayingManaCostEffect(cards, maxCount, totalManaValue, spellFilter,
                Objects.requireNonNull(limit, "limit"));
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
