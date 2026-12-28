package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.networking.model.ActivatedAbilityView;
import com.github.laxika.magicalvibes.networking.model.AlternativeCostView;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.ModalOptionView;
import java.util.EnumSet;
import java.util.UUID;
import org.springframework.stereotype.Service;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Service
public class CardViewFactory {

    /** Test JVMs set {@code -DverifyCardViewCache=true}: every reuse of a frozen card's view is checked against a
     *  fresh one (see {@link #create(Card)}). */
    private static final boolean CARD_VIEW_CACHE_VERIFIED = Boolean.getBoolean("verifyCardViewCache");

    /**
     * The views of frozen cards. A frozen card never changes (every mutator throws once it is live) and its view
     * reads nothing but the card, so each one is built once however many state messages show it. Weakly keyed, so a
     * card no game holds any more is let go; {@code Card} keeps {@code Object}'s identity equality.
     */
    private final Map<Card, CardView> frozenCardViews = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Creates a CardView with additional granted subtypes merged in.
     * Only merges granted subtypes for creature cards.
     */
    public CardView create(Card card, List<CardSubtype> grantedSubtypes) {
        CardView base = create(card);
        if (grantedSubtypes.isEmpty() || !card.hasType(CardType.CREATURE)) return base;
        List<CardSubtype> merged = new ArrayList<>(base.subtypes());
        for (CardSubtype st : grantedSubtypes) {
            if (!merged.contains(st)) merged.add(st);
        }
        return base.toBuilder().subtypes(merged).build();
    }

    /**
     * Creates a CardView with granted subtypes merged in and additional graveyard-activated abilities
     * appended (e.g. unearth granted by Sedris, the Traitor King or Mishra, Tamer of Mak Fawa).
     * They are appended after the card's own so indices stay aligned with the server-side graveyard
     * ability list.
     */
    public CardView create(Card card, List<CardSubtype> grantedSubtypes, List<ActivatedAbility> grantedGraveyardAbilities) {
        return create(card, grantedSubtypes, grantedGraveyardAbilities, List.of());
    }

    /**
     * Creates a CardView with granted subtypes and additional zone-specific activated abilities.
     * Granted hand abilities are appended after the card's own abilities so their indices match
     * the effective server-side hand ability list.
     */
    public CardView create(Card card, List<CardSubtype> grantedSubtypes,
                           List<ActivatedAbility> grantedGraveyardAbilities,
                           List<ActivatedAbility> grantedHandAbilities) {
        CardView base = create(card, grantedSubtypes);
        CardView result = base;
        if (!grantedGraveyardAbilities.isEmpty()) {
            List<ActivatedAbilityView> mergedGraveyard = new ArrayList<>(base.graveyardActivatedAbilities());
            for (ActivatedAbility ability : grantedGraveyardAbilities) {
                mergedGraveyard.add(createAbilityView(ability));
            }
            result = result.toBuilder().graveyardActivatedAbilities(mergedGraveyard).build();
        }
        if (!grantedHandAbilities.isEmpty()) {
            List<ActivatedAbilityView> mergedHand = new ArrayList<>(result.handActivatedAbilities());
            for (ActivatedAbility ability : grantedHandAbilities) {
                mergedHand.add(createAbilityView(ability));
            }
            result = result.toBuilder().handActivatedAbilities(mergedHand).build();
        }
        return result;
    }

    /**
     * The view of {@code card}'s own characteristics and abilities. A frozen card's view is built once and handed out
     * again after; a card that can still change (a runtime copy before it freezes) is built every time. When the check
     * is on, a reuse is compared against a fresh view and throws if they differ.
     */
    public CardView create(Card card) {
        if (!card.isFrozen()) {
            return build(card);
        }
        CardView cached = frozenCardViews.get(card);
        if (cached != null) {
            if (CARD_VIEW_CACHE_VERIFIED && !cached.equals(build(card))) {
                throw new IllegalStateException("The view of frozen card " + card.getName() + " changed");
            }
            return cached;
        }
        CardView built = build(card);
        frozenCardViews.put(card, built);
        return built;
    }

    /**
     * The view of a face-down spell or permanent with only the characteristics listed for it (CR 708.2) and nothing
     * of the card. It is built from nothing, so that a component added to {@link CardView} stays hidden.
     */
    public CardView createFaceDown(UUID id, Set<CardType> cardTypes, List<CardSubtype> subtypes,
                                   int power, int toughness, Set<Keyword> keywords) {
        Set<CardType> additionalTypes = EnumSet.copyOf(cardTypes.isEmpty() ? Set.of(CardType.CREATURE) : cardTypes);
        CardType primaryType = additionalTypes.contains(CardType.CREATURE)
                ? CardType.CREATURE : additionalTypes.iterator().next();
        additionalTypes.remove(primaryType);
        return CardView.builder()
                .id(id)
                .type(primaryType)
                .additionalTypes(additionalTypes)
                .supertypes(Set.of())
                .subtypes(subtypes)
                .power(power)
                .toughness(toughness)
                .keywords(keywords)
                .colors(List.of())
                .colorIdentity(List.of())
                .activatedAbilities(List.of())
                .graveyardActivatedAbilities(List.of())
                .handActivatedAbilities(List.of())
                .exileActivatedAbilities(List.of())
                .alternativeCosts(List.of())
                .castPermissions(List.of())
                .build();
    }

    private CardView build(Card card) {
        List<ActivatedAbilityView> abilityViews = card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .map(this::createAbilityView)
                .toList();

        List<ActivatedAbilityView> exileAbilityViews = card.getActivatedAbilities(Zone.EXILE).stream()
                .map(this::createAbilityView)
                .toList();

        List<ActivatedAbilityView> graveyardAbilityViews = card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                .map(this::createAbilityView)
                .toList();

        List<ActivatedAbilityView> handAbilityViews = card.getActivatedAbilities(Zone.HAND).stream()
                .map(this::createAbilityView)
                .toList();

        // Prepare cards keep their front face on the battlefield and print the prepare spell inset,
        // so the spell is projected as a nested view rather than as a face the client flips to.
        // The prepare spell itself has no back face, so this recurses exactly one level.
        CardView prepareSpellView = card.getKeywords().contains(Keyword.PREPARED) && card.getBackFaceCard() != null
                ? create(card.getBackFaceCard())
                : null;

        var altCastOpt = card.getCastingOption(AlternateHandCast.class).map(a -> (CastingOption) a)
                .or(() -> card.getCastingOption(AdventureCast.class).map(a -> (CastingOption) a))
                .or(() -> card.getCastingOption(BestowCast.class).map(b -> (CastingOption) b));
        return new CardView(
                card.getId(),
                card.getName(),
                card.getType(),
                card.getAdditionalTypes(),
                card.getSupertypes(),
                card.getSubtypes(),
                card.getCardText(),
                card.getManaCost(),
                card.getPower(),
                card.getToughness(),
                card.getKeywords(),
                card.getSetCode(),
                card.getCollectorNumber(),
                card.getColor(),
                card.getColors(),
                card.getColorIdentity(),
                abilityViews,
                card.getLoyalty(),
                card.isToken(),
                card.getWatermark(),
                altCastOpt.isPresent(),
                altCastOpt.flatMap(option -> option.getCost(ManaCastingCost.class))
                        .map(ManaCastingCost::manaCost).orElse(null),
                graveyardAbilityViews,
                handAbilityViews,
                exileAbilityViews,
                card.getCastingOption(FlashforwardCast.class).isPresent(),
                prepareSpellView, false, null, List.of(), List.of(), false, List.of(), List.of(),
                null, null, null, false, false, false);
    }

    /**
     * The view of {@code cost}, one of a hand card's alternative costs, as the client offers it: what its cast collects
     * (its mana, life, objects and cards, and the energy, evidence or bestow target it pays with).
     */
    public AlternativeCostView createAlternativeCostView(HandAlternativeCost cost) {
        CastingOption option = cost.cast();
        var exileHandCost = option.getCost(ExileCardsFromHandCastingCost.class);
        List<DiscardCardCastingCost> discardHandCosts = option.getCosts(DiscardCardCastingCost.class);
        var revealHandCost = option.getCost(RevealCardsFromHandCastingCost.class);
        int exileHandCount = exileHandCost.map(ExileCardsFromHandCastingCost::count)
                .orElse(!discardHandCosts.isEmpty() ? discardHandCosts.size()
                        : revealHandCost.isPresent() ? 1 : 0);
        String exileHandLabel = exileHandCost.map(ExileCardsFromHandCastingCost::label)
                .orElseGet(() -> !discardHandCosts.isEmpty()
                        ? String.join(" and ", discardHandCosts.stream()
                                .map(discard -> discard.label() != null ? discard.label() : "a card").toList())
                        : revealHandCost.map(RevealCardsFromHandCastingCost::label).orElse(null));
        return new AlternativeCostView(cost.id(), cost.label(),
                option.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null),
                option.getCost(LifeCastingCost.class).map(LifeCastingCost::amount).orElse(0),
                option.getCost(SacrificePermanentsCost.class).map(SacrificePermanentsCost::count).orElse(0),
                option.getCost(TapUntappedPermanentsCost.class).map(TapUntappedPermanentsCost::count).orElse(0),
                option.getCost(ReturnPermanentsCost.class).map(ReturnPermanentsCost::count).orElse(0),
                exileHandCount, exileHandLabel, !discardHandCosts.isEmpty(), revealHandCost.isPresent(),
                cost.energyPayment(), cost.collectEvidenceAmount(),
                cost.source() == HandAlternativeCost.Source.BESTOW);
    }

    /**
     * The view of {@code card} in a graveyard, without its abilities when an effect has the cards there lose them
     * ({@code graveyardAbilitiesSuppressed}).
     */
    public CardView createForGraveyard(Card card, List<CardSubtype> grantedSubtypes,
                                       List<ActivatedAbility> grantedGraveyardAbilities,
                                       boolean graveyardAbilitiesSuppressed) {
        CardView view = create(card, grantedSubtypes, grantedGraveyardAbilities);
        if (!graveyardAbilitiesSuppressed) {
            return view;
        }
        return view.toBuilder()
                .keywords(Set.of())
                .activatedAbilities(List.of())
                .graveyardActivatedAbilities(List.of())
                .handActivatedAbilities(List.of())
                .exileActivatedAbilities(List.of())
                .build();
    }

    private ModalOptionView createModalOptionView(ChooseOneEffect.ChooseOneOption option) {
        boolean needsSpellTarget = EffectResolution.needsSpellTarget(option.effects());
        boolean needsTarget = !needsSpellTarget
                && (option.targetFilter() != null || option.targetFilters() != null
                        || EffectResolution.needsTarget(option.effects(), List.of(), false, false));
        return new ModalOptionView(option.label(), needsTarget, needsSpellTarget, option.manaCost());
    }

    public ActivatedAbilityView createAbilityView(ActivatedAbility ability) {
        boolean isManaAbility = !ability.isNeedsTarget() && !ability.isNeedsSpellTarget()
                && ability.getLoyaltyCost() == null
                && ability.getEffects().stream()
                        .filter(e -> !(e instanceof CostEffect))
                        .anyMatch(e -> e instanceof ManaProducingEffect);
        ChooseOneEffect modalEffect = ability.modalEffectAtActivation();
        List<ModalOptionView> modalOptions = modalEffect == null ? null
                : modalEffect.options().stream().map(this::createModalOptionView).toList();
        // A target "chosen at random" is no player's choice: the client asks for none and the server picks it among
        // the legal targets as the ability is activated (Goblin Test Pilot).
        boolean playerChoosesTarget = ability.isNeedsTarget()
                && ability.getEffects().stream().noneMatch(CardEffect::targetChosenAtRandom);
        return new ActivatedAbilityView(
                ability.getDescription(),
                ability.isRequiresTap(),
                playerChoosesTarget,
                ability.isNeedsSpellTarget(),
                ability.getManaCost(),
                ability.getLoyaltyCost(),
                ability.getMinTargets(),
                ability.getMaxTargets(),
                isManaAbility,
                ability.isVariableLoyaltyCost(),
                ability.getEffects().stream()
                        .filter(RemoveXCountersFromSourceCost.class::isInstance)
                        .map(RemoveXCountersFromSourceCost.class::cast)
                        .filter(cost -> !cost.all())
                        .map(cost -> cost.counterType().name())
                        .findFirst()
                        .orElse(null),
                ability.isRequiresXValue(),
                ability.isXValueFromControlledCreatureCounters(),
                ability.getEffects().stream().anyMatch(effect -> effect instanceof PayEnergyCost energy
                        && energy.amount() instanceof XValue),
                ability.getXValueFromCardsInHandColor(),
                ability.getEffects().stream()
                        .filter(WaterbendCost.class::isInstance)
                        .map(WaterbendCost.class::cast)
                        .anyMatch(WaterbendCost::scalesWithX),
                ability.getMinimumXValue(),
                modalEffect != null ? modalEffect.choicesRequired() : 0,
                modalEffect != null ? modalEffect.choicesMax() : 0,
                modalOptions,
                ability.isActivatableByAnyPlayer());
    }
}
