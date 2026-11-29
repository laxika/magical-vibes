package com.github.laxika.magicalvibes.model.effect;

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
 * the graveyard ones ({@code CastCardFromGraveyardEffect.choiceGroupId}), so accepting any offer withdraws the rest,
 * and {@code nextOffers} is the next round, made once this cast begins (CR 608.2g).</p>
 */
public record MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                           boolean returnSourceToHand,
                                                           Integer maxManaValue, java.util.UUID choiceGroupId,
                                                           CardEffect nextOffers) implements CardEffect {

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand, Integer maxManaValue) {
        this(exclusive, grantHaste, returnSourceToHand, maxManaValue, null, null);
    }

    public MayPlayExiledCardWithoutPayingManaCostEffect(boolean exclusive, boolean grantHaste,
                                                        boolean returnSourceToHand) {
        this(exclusive, grantHaste, returnSourceToHand, null);
    }

    /** Engine-built: one offer of {@code groupId}'s, followed once its cast begins by {@code offers}. */
    public static MayPlayExiledCardWithoutPayingManaCostEffect inChoiceGroup(java.util.UUID groupId,
                                                                             Integer maxManaValue,
                                                                             CardEffect offers) {
        return new MayPlayExiledCardWithoutPayingManaCostEffect(false, false, false, maxManaValue,
                java.util.Objects.requireNonNull(groupId, "groupId"), offers);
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
