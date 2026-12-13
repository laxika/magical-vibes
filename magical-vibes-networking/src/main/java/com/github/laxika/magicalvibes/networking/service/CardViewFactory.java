package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.networking.model.ActivatedAbilityView;
import com.github.laxika.magicalvibes.networking.model.KickerObjectsView;
import com.github.laxika.magicalvibes.networking.model.AlternativeCostView;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.RepeatableCostOptionView;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.networking.model.ModalOptionView;
import java.util.EnumSet;
import java.util.UUID;
import org.springframework.stereotype.Service;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.IntStream;

@Service
public class CardViewFactory {

    private static final Set<CardSubtype> NON_CREATURE_SUBTYPES = Set.of(
            CardSubtype.FOREST, CardSubtype.MOUNTAIN, CardSubtype.ISLAND, CardSubtype.PLAINS,
            CardSubtype.SWAMP, CardSubtype.AURA, CardSubtype.EQUIPMENT, CardSubtype.AJANI,
            CardSubtype.KOTH, CardSubtype.BOLAS);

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
                .additionalCreatureTypeChoices(List.of())
                .build();
    }

    private CardView build(Card card) {
        List<ActivatedAbilityView> abilityViews = card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .map(this::createAbilityView)
                .toList();

        List<ActivatedAbilityView> exileAbilityViews = card.getActivatedAbilities(Zone.EXILE).stream()
                .map(this::createAbilityView)
                .toList();

        boolean hasPhyrexianMana = false;
        int phyrexianManaCount = 0;
        if (card.getManaCost() != null) {
            ManaCost cost = new ManaCost(card.getManaCost());
            hasPhyrexianMana = cost.hasPhyrexianMana();
            phyrexianManaCount = cost.getPhyrexianManaCount();
        }

        List<ActivatedAbilityView> graveyardAbilityViews = card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                .map(this::createAbilityView)
                .toList();

        List<ActivatedAbilityView> handAbilityViews = card.getActivatedAbilities(Zone.HAND).stream()
                .map(this::createAbilityView)
                .toList();

        ChooseOneEffect modalEffect = findModalEffect(card);
        // A modal ETB's mode is announced with the cast, but its targets are chosen as the trigger is
        // put on the stack (CR 603.3d), so its options never ask for targets while casting.
        boolean modalEtb = modalEffect != null && !card.getCastingCostsAndSpellEffects().contains(modalEffect);
        List<ModalOptionView> modalOptions = modalEffect == null ? null
                : IntStream.range(0, modalEffect.options().size())
                .mapToObj(index -> modalEtb
                        ? createUntargetedModalOptionView(modalEffect.options().get(index))
                        : createModalOptionView(modalEffect.options().get(index),
                                isHandOnlyMode(card, modalEffect.options().get(index), index)))
                .toList();

        ChooseXValueCost xValueCost = card.getCastingCosts().stream()
                .filter(ChooseXValueCost.class::isInstance)
                .map(ChooseXValueCost.class::cast)
                .findFirst()
                .orElse(null);
        boolean chooseCreatureTypeCost = card.getCastingCosts().stream()
                .anyMatch(ChooseCreatureTypeCost.class::isInstance);
        List<String> creatureTypeChoices = chooseCreatureTypeCost
                ? java.util.Arrays.stream(CardSubtype.values())
                .filter(subtype -> !NON_CREATURE_SUBTYPES.contains(subtype))
                .map(CardSubtype::getDisplayName)
                .toList()
                : List.of();
        AnyOfCost additionalCost = card.getCastingCosts().stream()
                .filter(cost -> cost instanceof AnyOfCost anyOf && anyOf.isLifeOrMana())
                .map(AnyOfCost.class::cast)
                .findFirst()
                .orElse(null);
        Card additionalCostCard = card.getCastingOption(AdventureCast.class).isPresent()
                && card.getBackFaceCard() != null ? card.getBackFaceCard() : card;
        boolean additionalSacrificeCreature = additionalCostCard.getCastingCosts().stream()
                .anyMatch(cost -> cost instanceof SacrificePermanentCost sacrifice && sacrifice.sacrificesChosenCreature());

        // Prepare cards keep their front face on the battlefield and print the prepare spell inset,
        // so the spell is projected as a nested view rather than as a face the client flips to.
        // The prepare spell itself has no back face, so this recurses exactly one level.
        CardView prepareSpellView = card.getKeywords().contains(Keyword.PREPARED) && card.getBackFaceCard() != null
                ? create(card.getBackFaceCard())
                : null;

        // A modal double-faced card's back face is a face of its own, judged alone when cast (CR 712.8c). Its back
        // face is no modal double-faced card of its own, so this recurses exactly one level.
        CardView backFaceView = card.isModalDoubleFaced() && card.getBackFaceCard() != null
                ? create(card.getBackFaceCard())
                : null;

        var altCastOpt = card.getCastingOption(AlternateHandCast.class).map(a -> (CastingOption) a)
                .or(() -> card.getCastingOption(AdventureCast.class).map(a -> (CastingOption) a))
                .or(() -> card.getCastingOption(BestowCast.class).map(b -> (CastingOption) b));
        boolean hasAlternateCastingCost = altCastOpt.isPresent();
        CollectEvidenceCost collectEvidenceAlternativeCost = card.getStaticEffects().stream()
                .filter(AlternativeCostForSpellsEffect.class::isInstance)
                .map(AlternativeCostForSpellsEffect.class::cast)
                .map(AlternativeCostForSpellsEffect::nonManaCost)
                .filter(CollectEvidenceCost.class::isInstance)
                .map(CollectEvidenceCost.class::cast)
                .findFirst()
                .orElse(null);
        hasAlternateCastingCost = hasAlternateCastingCost || collectEvidenceAlternativeCost != null;
        AlternativeCostView printedAlternative = altCastOpt
                .map(option -> createAlternativeCostView(null, null, option))
                .orElse(AlternativeCostView.NONE);
        int graveyardCastDiscardCount = card.getCastingOption(GraveyardCast.class)
                .map(castingOption -> castingOption.getCosts(DiscardCardCastingCost.class).stream()
                        .mapToInt(DiscardCardCastingCost::count)
                        .sum())
                .orElse(0)
                + card.effectiveFlashbackCast()
                .map(castingOption -> castingOption.getCosts(DiscardCardCastingCost.class).stream()
                        .mapToInt(DiscardCardCastingCost::count)
                        .sum())
                .orElse(0);
        boolean graveyardCastRequiresDiscard = graveyardCastDiscardCount > 0;
        var graveyardCastExileCost = card.getCastingOption(GraveyardCast.class)
                .flatMap(castingOption -> castingOption.getCost(ExileNCardsFromGraveyardCastingCost.class));
        int graveyardCastExileCount = graveyardCastExileCost.map(ExileNCardsFromGraveyardCastingCost::count).orElse(0);
        String graveyardCastExileLabel = graveyardCastExileCost.map(ExileNCardsFromGraveyardCastingCost::label).orElse(null);
        var graveyardCastExilePermanentCost = card.getCastingOption(GraveyardCast.class)
                .flatMap(castingOption -> castingOption.getCost(ExilePermanentCastingCost.class));
        FlashforwardCast flashforwardCast = card.getCastingOption(FlashforwardCast.class).orElse(null);
        boolean hasFlashforward = flashforwardCast != null;
        String flashforwardCost = flashforwardCast == null ? null
                : flashforwardCast.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);

        BuybackEffect buybackEffect = card.getStaticEffects().stream()
                .filter(e -> e instanceof BuybackEffect)
                .map(e -> (BuybackEffect) e)
                .findFirst().orElse(null);
        String buybackCost = buybackEffect == null ? null
                : buybackEffect.hasManaCost() ? buybackEffect.cost()
                : buybackEffect.hasSacrificeCost() ? "Sacrifice " + buybackEffect.sacrificeDescription()
                : buybackEffect.hasDiscardCost() ? "Discard " + buybackEffect.discardCount() + " cards"
                : null;

        KickerEffect kickerEffect = card.getStaticEffects().stream()
                .filter(e -> e instanceof KickerEffect)
                .map(e -> (KickerEffect) e)
                .findFirst().orElse(null);
        String kickerCost = kickerEffect == null ? null
                : kickerEffect.hasManaCost() ? kickerEffect.cost()
                : kickerEffect.hasSacrificeCost() ? "Sacrifice " + kickerEffect.sacrificeDescription()
                : kickerEffect.hasTapCost() ? "Tap " + kickerEffect.tapDescription()
                : kickerEffect.hasReturnCost() ? "Return " + kickerEffect.returnDescription()
                : null;
        boolean kickerRequiresTap = kickerEffect != null && kickerEffect.hasTapCost();
        boolean kickerRequiresReturn = kickerEffect != null && kickerEffect.hasReturnCost();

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
                EffectResolution.needsTarget(card),
                EffectResolution.needsSpellTarget(card),
                xValueCost != null,
                xValueCost != null ? xValueCost.minValue() : 0,
                xValueCost != null ? xValueCost.maxValue() : 0,
                abilityViews,
                card.getLoyalty(),
                card.getKeywords().contains(Keyword.CONVOKE)
                        || card.getKeywords().contains(Keyword.IMPROVISE),
                card.getKeywords().contains(Keyword.HARMONIZE),
                hasPhyrexianMana,
                phyrexianManaCount,
                card.isToken(),
                card.getWatermark(),
                hasAlternateCastingCost,
                card.getCastingOption(BestowCast.class).isPresent(),
                printedAlternative.lifePayment(),
                printedAlternative.sacrificeCount(),
                printedAlternative.tapCount(),
                printedAlternative.returnCount(),
                printedAlternative.manaCost(),
                printedAlternative.exileHandCount(),
                printedAlternative.exileHandLabel(),
                printedAlternative.discardsHandCard(),
                printedAlternative.revealsHandCard(),
                graveyardCastRequiresDiscard,
                graveyardCastDiscardCount,
                graveyardCastExileCount,
                graveyardCastExileLabel,
                graveyardCastExilePermanentCost.isPresent(),
                graveyardCastExilePermanentCost.map(ExilePermanentCastingCost::label).orElse(null),
                graveyardAbilityViews,
                handAbilityViews,
                exileAbilityViews,
                card.getBackFaceCard() != null,
                kickerCost,
                kickerRequiresTap,
                kickerRequiresReturn,
                buybackCost,
                buybackEffect != null && buybackEffect.hasSacrificeCost(),
                buybackEffect != null ? buybackEffect.sacrificeCount() : 0,
                buybackEffect != null ? buybackEffect.discardCount() : 0,
                modalEffect != null ? modalEffect.choicesRequired() : 0,
                modalEffect != null ? modalEffect.choicesMax() : 0,
                modalEffect != null && modalEffect.optional(),
                modalEffect != null && modalEffect.modesMayRepeat(),
                modalEffect != null && modalEffect.choicesEqualModalXValue(),
                modalOptions,
                0,
                hasFlashforward,
                flashforwardCost,
                chooseCreatureTypeCost,
                creatureTypeChoices,
                additionalCost != null ? additionalCost.lifeAlternative() : 0,
                additionalCost != null ? additionalCost.manaAlternative() : null,
                additionalSacrificeCreature,
                collectEvidenceAlternativeCost != null,
                collectEvidenceAlternativeCost != null ? collectEvidenceAlternativeCost.minimumManaValue() : 0,
                prepareSpellView, false, null, List.of(), List.of(), List.of(),
                repeatableCostOptions(card, card.getCastingCosts().stream()
                        .filter(RepeatableAdditionalManaCost.class::isInstance)
                        .map(RepeatableAdditionalManaCost.class::cast)
                        .toList()),
                kickerObjects(kickerEffect), false, card.isModalDoubleFaced(), List.of(), backFaceView, null, null, false);
    }

    /**
     * What {@code kicker} names besides its mana, as the client asks for it on a kicked cast outside the hand; none
     * when there is no kicker or it names nothing (a mana or life kicker).
     */
    public static KickerObjectsView kickerObjects(KickerEffect kicker) {
        if (kicker == null) {
            return null;
        }
        if (kicker.hasSacrificeCost()) {
            return new KickerObjectsView("Sacrifice " + kicker.sacrificeDescription(),
                    Math.max(1, kicker.sacrificeCount()), false, 0, 0, false);
        }
        if (kicker.hasTapCost()) {
            return new KickerObjectsView("Tap " + kicker.tapDescription(), 1, true, 0, 0, false);
        }
        if (kicker.hasReturnCost()) {
            return new KickerObjectsView("Return " + kicker.returnDescription(), 1, false, 0, 0, false);
        }
        if (kicker.hasDiscardCost()) {
            return new KickerObjectsView("Discard " + kicker.discardDescription(), 0, false, 1, 0, false);
        }
        if (kicker.hasForageCost()) {
            return new KickerObjectsView("Forage", 1, false, 0, ForageCost.GRAVEYARD_CARD_COUNT, true);
        }
        return null;
    }

    /**
     * The mana payments of {@code costs}, {@code card}'s costs it may pay any number of times, that a client offers as
     * the card is cast: one per mana cost and the cards each payment exiles and discards, its payment limits
     * summed. None when each multikicker payment is bought by another target (Strength of the Tajuru) or the payments
     * set an X that counts its targets, which the cast's targets decide.
     */
    public static List<RepeatableCostOptionView> repeatableCostOptions(Card card,
                                                                       List<RepeatableAdditionalManaCost> costs) {
        if (costs.isEmpty()
                || card.getAdditionalCostPerExtraTarget() > 0
                || card.getTargetGroups().stream().anyMatch(group -> group.isXScaled()
                && group.getMinTargets() == group.getMaxTargets())) {
            return List.of();
        }
        Map<List<Object>, RepeatableCostOptionView> options = new LinkedHashMap<>();
        costs.forEach(cost -> cost.paymentOptions().forEach(option -> options.merge(
                List.of(option.manaCost(), cost.repeatedGraveyardCardCount(), cost.repeatedHandCardCount()),
                new RepeatableCostOptionView(option.manaCost(), option.maxPayments(), option.multikicker(),
                        cost.repeatedGraveyardCardCount(), cost.repeatedHandCardCount()),
                (merged, added) -> new RepeatableCostOptionView(merged.manaCost(),
                        (int) Math.min(Integer.MAX_VALUE, (long) merged.maxPayments() + added.maxPayments()),
                        merged.multikicker() || added.multikicker(), merged.graveyardCardsPerPayment(),
                        merged.handCardsPerPayment()))));
        return List.copyOf(options.values());
    }

    /**
     * What the client collects to pay {@code option}, a way to cast a card from hand rather than for its mana cost,
     * offered under {@code id} and {@code label} (both {@code null} for the one on the card's own view).
     */
    public AlternativeCostView createAlternativeCostView(String id, String label, CastingOption option) {
        var exileHandCost = option.getCost(ExileCardsFromHandCastingCost.class);
        List<DiscardCardCastingCost> discardHandCosts = option.getCosts(DiscardCardCastingCost.class);
        var revealHandCost = option.getCost(RevealCardsFromHandCastingCost.class);
        int exileHandCount = exileHandCost.map(ExileCardsFromHandCastingCost::count)
                .orElse(!discardHandCosts.isEmpty() ? discardHandCosts.size()
                        : revealHandCost.isPresent() ? 1 : 0);
        String exileHandLabel = exileHandCost.map(ExileCardsFromHandCastingCost::label)
                .orElseGet(() -> !discardHandCosts.isEmpty()
                        ? String.join(" and ", discardHandCosts.stream()
                                .map(cost -> cost.label() != null ? cost.label() : "a card").toList())
                        : revealHandCost.map(RevealCardsFromHandCastingCost::label).orElse(null));
        return new AlternativeCostView(id, label,
                option.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null),
                option.getCost(LifeCastingCost.class).map(LifeCastingCost::amount).orElse(0),
                option.getCost(SacrificePermanentsCost.class).map(SacrificePermanentsCost::count).orElse(0),
                option.getCost(TapUntappedPermanentsCost.class).map(TapUntappedPermanentsCost::count).orElse(0),
                option.getCost(ReturnPermanentsCost.class).map(ReturnPermanentsCost::count).orElse(0),
                exileHandCount, exileHandLabel, !discardHandCosts.isEmpty(), revealHandCost.isPresent(), List.of());
    }

    /**
     * Graveyard CardView: if this card can be cast via Disturb and the back face needs a target
     * (e.g. Aura), report needsTarget so the flashback UI prompts before cast.
     */
    public CardView createForGraveyard(Card card, List<CardSubtype> grantedSubtypes,
                                       List<ActivatedAbility> grantedGraveyardAbilities) {
        return createForGraveyard(card, grantedSubtypes, grantedGraveyardAbilities, false);
    }

    public CardView createForGraveyard(Card card, List<CardSubtype> grantedSubtypes,
                                       List<ActivatedAbility> grantedGraveyardAbilities,
                                       boolean graveyardAbilitiesSuppressed) {
        CardView base = create(card, grantedSubtypes, grantedGraveyardAbilities);
        if (graveyardAbilitiesSuppressed) {
            return base.toBuilder()
                    .keywords(Set.of())
                    .hasConvoke(false)
                    .hasHarmonize(false)
                    .activatedAbilities(List.of())
                    .graveyardActivatedAbilities(List.of())
                    .handActivatedAbilities(List.of())
                    .exileActivatedAbilities(List.of())
                    .graveyardCastRequiresDiscard(false)
                    .graveyardCastDiscardCount(0)
                    .build();
        }
        if (base.needsTarget() || !disturbBackFaceNeedsTarget(card)) {
            return base;
        }
        return base.toBuilder().needsTarget(true).build();
    }

    public CardView createForGraveyard(Card card, List<CardSubtype> grantedSubtypes,
                                       List<ActivatedAbility> grantedGraveyardAbilities,
                                       int additionalGraveyardExileCount,
                                       String additionalGraveyardExileLabel) {
        return createForGraveyard(card, grantedSubtypes, grantedGraveyardAbilities, false,
                additionalGraveyardExileCount, additionalGraveyardExileLabel);
    }

    public CardView createForGraveyard(Card card, List<CardSubtype> grantedSubtypes,
                                       List<ActivatedAbility> grantedGraveyardAbilities,
                                       boolean graveyardAbilitiesSuppressed,
                                       int additionalGraveyardExileCount,
                                       String additionalGraveyardExileLabel) {
        CardView base = createForGraveyard(
                card, grantedSubtypes, grantedGraveyardAbilities, graveyardAbilitiesSuppressed);
        if (additionalGraveyardExileCount <= 0) {
            return base;
        }
        String label = base.graveyardCastExileCount() == 0
                ? additionalGraveyardExileLabel
                : base.graveyardCastExileLabel() == null
                ? additionalGraveyardExileLabel
                : base.graveyardCastExileLabel() + " and " + additionalGraveyardExileLabel;
        return base.toBuilder()
                .graveyardCastExileCount(base.graveyardCastExileCount() + additionalGraveyardExileCount)
                .graveyardCastExileLabel(label)
                .build();
    }

    private static boolean disturbBackFaceNeedsTarget(Card card) {
        if (card.getCastingOption(DisturbCast.class).isEmpty()) {
            return false;
        }
        Card back = card.getBackFaceCard();
        return back != null && EffectResolution.needsTarget(back);
    }

    /**
     * Finds the card's modal ("choose one/two") spell effect. A "when this enters" ability's mode is chosen as the
     * ability is put on the stack, never as the permanent is cast (CR 603.3c).
     */
    private ChooseOneEffect findModalEffect(Card card) {
        for (CardEffect e : card.getCastingCostsAndSpellEffects()) {
            if (e instanceof ChooseOneEffect coe && coe.chosenByCaster()) return coe;
        }
        return null;
    }

    private static ModalOptionView createUntargetedModalOptionView(ChooseOneEffect.ChooseOneOption option) {
        return new ModalOptionView(option.label(), false, false, 0, option.manaCost(), false);
    }

    /**
     * Whether the mode may be chosen only when the card is cast from its owner's hand: a split card's
     * fused mode, which follows its halves (CR 702.102a), or a mode marked hand-only.
     */
    private static boolean isHandOnlyMode(Card card, ChooseOneEffect.ChooseOneOption option, int index) {
        return option.handOnly() || (card.getSplitHalves().size() >= 2 && index >= card.getSplitHalves().size());
    }

    private ModalOptionView createModalOptionView(ChooseOneEffect.ChooseOneOption option, boolean handOnly) {
        boolean needsSpellTarget = EffectResolution.needsSpellTarget(option.effects());
        boolean needsTarget = !needsSpellTarget
                && (option.targetFilter() != null || option.targetFilters() != null
                        || EffectResolution.needsTarget(option.effects(), List.of(), false, false));
        int targetCount = option.targetFilters() != null ? option.targetFilters().size()
                : (needsTarget || needsSpellTarget ? 1 : 0);
        return new ModalOptionView(option.label(), needsTarget, needsSpellTarget, targetCount, option.manaCost(),
                handOnly);
    }

    public ActivatedAbilityView createAbilityView(ActivatedAbility ability) {
        boolean isManaAbility = !ability.isNeedsTarget() && !ability.isNeedsSpellTarget()
                && ability.getLoyaltyCost() == null
                && ability.getEffects().stream()
                        .filter(e -> !(e instanceof CostEffect))
                        .anyMatch(e -> e instanceof ManaProducingEffect);
        ChooseOneEffect modalEffect = ability.modalEffectAtActivation();
        List<ModalOptionView> modalOptions = modalEffect == null ? null
                : modalEffect.options().stream().map(option -> createModalOptionView(option, false)).toList();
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
