package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Internal marker effect used in a {@code PendingMayAbility} to route a "you may play the exiled
 * card without paying its mana cost" choice. Not placed on cards directly — queued by
 * {@code CounterSupport} for {@link ReplaceControlledCounterWithExileAndPlayEffect} (Guile) and by
 * {@link MayCastCardsExiledWithSourceEffect} (Spell Queller), then handled by the may-ability
 * dispatch. If declined, the card stays exiled.
 *
 * <p>{@code exclusive} marks an offer that belongs to a "cast <em>a</em> spell from among those
 * cards" effect ({@link MayCastCardExiledWithSourceEffect}, Shell of the Last Kappa): one offer is
 * queued per eligible exiled card, and accepting any of them withdraws the remaining exclusive
 * offers so only a single spell is cast.</p>
 *
 * <p>{@code returnSourceToHand} makes the permanent that offered the cast return to its owner's hand
 * as part of the same resolution once the spell is cast ("If you do, return this Vehicle to its
 * owner's hand", Smuggler's Buggy).</p>
 *
 * <p>{@code choiceGroupId} and {@code nextOffers} are engine-built by {@code CastCardsWithoutPayingManaCostEffect}
 * when the cards it casts from are split between exile and a graveyard: the exiled offers share one choice group with
 * the graveyard ones ({@code CastCardEffect.choiceGroupId}), so casting the spell of any offer withdraws the rest,
 * and {@code nextOffers} is the next round, made once this spell is cast (CR 608.2g).</p>
 *
 * <p>{@code baseGenericCost} is the generic mana the card is cast for rather than its mana cost ("by paying {2}",
 * CR 118.9; {@code CastCardEffect.byPayingRatherThanManaCost}), its cost increases and reductions applied to it
 * (CR 118.9d); 0 for a cast without paying its mana cost.</p>
 *
 * <p>{@code spellFilter}, when set, is what the spell cast must be ("an artifact, instant, or sorcery spell", Skyway
 * Robber): only a face it admits is cast, each face judged by its own characteristics (CR 601.3e, 712.8c, 716.3a).</p>
 *
 * <p>{@code soleOffer} is engine-built by {@code CastCardsWithoutPayingManaCostEffect} when it may cast one spell and
 * offers one card ("you may cast that card without paying its mana cost", rebound's "you may cast this card from exile
 * without paying its mana cost", CR 702.88a): the spell is cast as choosing that card from among the offered ones
 * would cast it, each face judged within {@code maxManaValue} (CR 608.2g, 601.3), and declining casts no spell.</p>
 */
public record MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                           boolean returnSourceToHand,
                                                           Integer maxManaValue, java.util.UUID choiceGroupId,
                                                           CardEffect nextOffers, int baseGenericCost,
                                                           CardPredicate spellFilter, boolean soleOffer)
        implements CardEffect {

    public MayPlayExiledCardWithoutPayingManaCostEffect {
        if (baseGenericCost < 0) {
            throw new IllegalArgumentException("Negative base cost: " + baseGenericCost);
        }
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand, Integer maxManaValue,
                                                        java.util.UUID choiceGroupId, CardEffect nextOffers,
                                                        int baseGenericCost, CardPredicate spellFilter) {
        this(exclusive, grantHaste, returnSourceToHand, maxManaValue, choiceGroupId, nextOffers, baseGenericCost,
                spellFilter, false);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand, Integer maxManaValue,
                                                        java.util.UUID choiceGroupId, CardEffect nextOffers,
                                                        int baseGenericCost) {
        this(exclusive, grantHaste, returnSourceToHand, maxManaValue, choiceGroupId, nextOffers, baseGenericCost,
                null);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand, Integer maxManaValue,
                                                        java.util.UUID choiceGroupId, CardEffect nextOffers) {
        this(exclusive, grantHaste, returnSourceToHand, maxManaValue, choiceGroupId, nextOffers, 0);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand, Integer maxManaValue) {
        this(exclusive, grantHaste, returnSourceToHand, maxManaValue, null, null);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand) {
        this(exclusive, grantHaste, returnSourceToHand, null);
    }

    /** Engine-built: one offer of {@code groupId}'s, followed once its spell is cast by {@code offers}. */
    public static MayPlayExiledCardWithoutPayingManaCostEffect inChoiceGroup(java.util.UUID groupId,
                                                                             Integer maxManaValue,
                                                                             CardEffect offers) {
        return new MayPlayExiledCardWithoutPayingManaCostEffect(false, false, false, maxManaValue,
                java.util.Objects.requireNonNull(groupId, "groupId"), offers);
    }

    /**
     * Engine-built: the one card a cast-from-among effect allowing one spell offers, each of its faces within
     * {@code maxManaValue} ({@code null} for no limit).
     */
    public static MayPlayExiledCardWithoutPayingManaCostEffect soleOffer(Integer maxManaValue) {
        return new MayPlayExiledCardWithoutPayingManaCostEffect(false, false, false, maxManaValue, null, null, 0,
                null, true);
    }

    /** This offer cast for {@code genericMana} rather than the card's mana cost (CR 118.9). */
    public MayPlayExiledCardWithoutPayingManaCostEffect payingRatherThanManaCost(int genericMana) {
        return new MayPlayExiledCardWithoutPayingManaCostEffect(exclusive, grantHaste, returnSourceToHand,
                maxManaValue, choiceGroupId, nextOffers, genericMana, spellFilter, soleOffer);
    }

    /** This offer cast only as a spell {@code filter} admits ("an artifact spell", CR 601.3e). */
    public MayPlayExiledCardWithoutPayingManaCostEffect castingOnly(CardPredicate filter) {
        return new MayPlayExiledCardWithoutPayingManaCostEffect(exclusive, grantHaste, returnSourceToHand,
                maxManaValue, choiceGroupId, nextOffers, baseGenericCost, filter, soleOffer);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste) {
        this(exclusive, grantHaste, false);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive) {
        this(exclusive, false, false);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect() {
        this(false, false, false);
    }
}
