package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExileTopCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Set;
import java.util.List;
import java.util.Objects;

/**
 * Static effect declaring that a card has splice, an optional additional cost paid while casting
 * a spell that meets the quality requirement (CR 702.47).
 *
 * <p>Costs are represented as the same composable casting-cost components used by alternate
 * casting options. The compatibility constructors and accessors keep existing tap, return, and
 * graveyard-exile splice cards on the same representation as newer splice cards with sacrifice
 * costs and splice-only effects.
 *
 * @param host the quality the host spell must have
 * @param mana the mana of the splice cost, or {@code null} for none
 * @param costs what the splice cost asks for besides its mana
 * @param splicedEffects additional effects to add only when this card is spliced; the card's
 *                      SPELL effects are included as well
 * @param splicedKeywords keywords the host spell gains while it is on the stack when this card
 *                        is spliced
 */
public record SpliceEffect(SpliceHost host, ManaCastingCost mana, List<CostEffect> costs,
                           List<CardEffect> splicedEffects, Set<Keyword> splicedKeywords) implements CardEffect {

    /** Splice functions while the card is in your hand (CR 702.47a). */
    @Override
    public AbilityZones staticAbilityZones() {
        return AbilityZones.HAND;
    }

    public SpliceEffect {
        Objects.requireNonNull(host);
        costs = List.copyOf(Objects.requireNonNull(costs));
        splicedEffects = List.copyOf(Objects.requireNonNull(splicedEffects));
        splicedKeywords = Set.copyOf(Objects.requireNonNull(splicedKeywords));
    }

    /** A splice cost without mana. */
    public SpliceEffect(SpliceHost host, List<CostEffect> costs, List<CardEffect> splicedEffects) {
        this(host, null, costs, splicedEffects, Set.of());
    }

    public SpliceEffect(CardSubtype ontoSubtype, List<CostEffect> costs) {
        this(SpliceHost.subtype(ontoSubtype), costs, List.of());
    }

    public SpliceEffect(CardSubtype ontoSubtype, String manaCost) {
        this(SpliceHost.subtype(ontoSubtype), manaOf(manaCost), List.of(), List.of(), Set.of());
    }

    /** Compatibility constructor for "tap an untapped permanent" splice costs. */
    public SpliceEffect(CardSubtype ontoSubtype, String manaCost, PermanentPredicate tapCost) {
        this(SpliceHost.subtype(ontoSubtype), manaOf(manaCost), List.of(new TapUntappedPermanentsCost(1, tapCost)),
                List.of(), Set.of());
    }

    /** Splice onto any instant or sorcery spell. */
    public static SpliceEffect ontoInstantOrSorcery(String manaCost) {
        return ontoInstantOrSorcery(manaCost, Set.of());
    }

    /** Splice onto any instant or sorcery spell and grant keywords while that spell is on the stack. */
    public static SpliceEffect ontoInstantOrSorcery(String manaCost, Set<Keyword> splicedKeywords) {
        return new SpliceEffect(SpliceHost.INSTANT_OR_SORCERY, manaOf(manaCost), List.of(), List.of(), splicedKeywords);
    }

    /** Splice cost whose only component is returning a matching permanent you control to hand. */
    public static SpliceEffect returning(CardSubtype ontoSubtype, PermanentPredicate returnCost) {
        return new SpliceEffect(SpliceHost.subtype(ontoSubtype), List.of(new ReturnPermanentsCost(1, returnCost)), List.of());
    }

    /** Splice cost whose only component is exiling {@code count} cards from your graveyard. */
    public static SpliceEffect exilingGraveyard(CardSubtype ontoSubtype, int count) {
        return new SpliceEffect(SpliceHost.subtype(ontoSubtype),
                List.of(new ExileTopCardsFromGraveyardCastingCost(null, "a card", count)), List.of());
    }

    /** Whether this splice ability can be used with the supplied host spell. */
    public boolean appliesTo(Card hostSpell) {
        return host.appliesTo(hostSpell);
    }

    /** The mana portion of this splice cost, or an empty string when it has no mana component. */
    public String cost() {
        return mana == null ? "" : mana.manaCost();
    }

    /** The number of cards exiled from the graveyard by this splice cost. */
    public int exileFromGraveyardCount() {
        return costs.stream()
                .filter(ExileTopCardsFromGraveyardCastingCost.class::isInstance)
                .mapToInt(cost -> ((ExileTopCardsFromGraveyardCastingCost) cost).count())
                .sum();
    }

    private static ManaCastingCost manaOf(String manaCost) {
        return manaCost == null || manaCost.isBlank() ? null : new ManaCastingCost(manaCost);
    }

    public record SpliceHost(CardSubtype ontoSubtype, boolean instantOrSorcery) {

        private static final SpliceHost INSTANT_OR_SORCERY = new SpliceHost(null, true);

        public SpliceHost {
            if ((ontoSubtype == null && !instantOrSorcery)
                    || (ontoSubtype != null && instantOrSorcery)) {
                throw new IllegalArgumentException("A splice host must be a subtype or instant/sorcery");
            }
        }

        private static SpliceHost subtype(CardSubtype ontoSubtype) {
            return new SpliceHost(Objects.requireNonNull(ontoSubtype), false);
        }

        private boolean appliesTo(Card hostSpell) {
            return instantOrSorcery
                    ? hostSpell.hasType(CardType.INSTANT) || hostSpell.hasType(CardType.SORCERY)
                    : hostSpell.getSubtypes().contains(ontoSubtype);
        }
    }
}
