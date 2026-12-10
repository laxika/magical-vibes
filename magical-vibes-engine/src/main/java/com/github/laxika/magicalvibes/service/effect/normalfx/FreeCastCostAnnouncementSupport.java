package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayKickerForFreeCastEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * What a spell cast without paying its mana cost announces before its targets are chosen (CR 601.2b, 601.2c): whether
 * it pays its kicker, and which way it pays its sole "[A] or [B]" additional cost. Each is asked as its own question
 * when its caster has a choice; the answer is kept by the id of the card cast ({@link GameData#freeCastKickedIds},
 * {@link GameData#freeCastAnnouncedCostWays}) and the cast flow is entered again as its {@code PausedCast} says. The
 * flow then reads {@link #announcedEffects}, whose costs are paid after the targets
 * ({@link ExileFreeCastQueueSupport#beginSacrificeCostIfNeeded}, CR 601.2h).
 */
@Component
public class FreeCastCostAnnouncementSupport {

    /** The forage way that sacrifices a Food (CR 701.61a). */
    public static final String FORAGE_FOOD = "Forage: sacrifice a Food";

    private final AdditionalSpellCostService additionalSpellCostService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Autowired
    @Lazy
    private PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired
    @Lazy
    private ExileFreeCastSupport exileFreeCastSupport;
    @Autowired
    @Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @Autowired
    @Lazy
    private MayCastHandlerService mayCastHandlerService;
    @Autowired
    @Lazy
    private CastCardWithoutPayingManaCostIfAbleEffectHandler castCardWithoutPayingManaCostIfAbleEffectHandler;
    @Autowired
    @Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.mayfx.CopyImprintedCardAndMayCastCopyHandler
            copyImprintedCardAndMayCastCopyHandler;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.paradigm.ParadigmCastSupport paradigmCastSupport;

    public FreeCastCostAnnouncementSupport(AdditionalSpellCostService additionalSpellCostService,
                                           GameQueryService gameQueryService,
                                           PredicateEvaluationService predicateEvaluationService,
                                           FreeCastCostIncreaseSupport freeCastCostIncreaseSupport,
                                           InteractionHandlerRegistry interactionHandlerRegistry,
                                           GameLogService gameLogService) {
        this.additionalSpellCostService = additionalSpellCostService;
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.freeCastCostIncreaseSupport = freeCastCostIncreaseSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.gameLogService = gameLogService;
    }

    /**
     * One way to pay an "[A] or [B]" additional cost: {@code alternative}, offered as {@code label}. A forage is two
     * ways, sacrificing a Food or exiling cards from the graveyard, both with the {@link ForageCost} as alternative.
     */
    public record CostWay(CostEffect alternative, String label) {
    }

    /**
     * The ways a caster could pay {@code anyOf}, {@code card}'s "[A] or [B]" additional cost, now without the spell's
     * mana cost (CR 118.3), in the cost's order.
     */
    public List<CostWay> payableWays(GameData gameData, UUID playerId, Card card, AnyOfCost anyOf) {
        List<CostWay> ways = new ArrayList<>();
        for (CostEffect alternative : anyOf.alternatives()) {
            if (alternative instanceof ForageCost forage) {
                ways.addAll(payableForageWays(gameData, playerId, card, forage));
            } else if (additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, alternative, true)) {
                ways.add(new CostWay(alternative, AdditionalSpellCostService.alternativeLabel(alternative)));
            }
        }
        return ways;
    }

    /** The ways of paying {@code forage} for {@code card}'s cast its caster could take now (CR 701.61a). */
    public List<CostWay> payableForageWays(GameData gameData, UUID playerId, Card card, ForageCost forage) {
        List<CostWay> ways = new ArrayList<>();
        if (!foodCandidates(gameData, playerId, forage).isEmpty()) {
            ways.add(new CostWay(forage, FORAGE_FOOD));
        }
        if (graveyardCandidates(gameData, playerId, card).size() >= forage.consumedGraveyardCardCount()) {
            ways.add(new CostWay(forage, forageGraveyardLabel(forage)));
        }
        return ways;
    }

    /** The label of the forage way that exiles graveyard cards. */
    public static String forageGraveyardLabel(ForageCost forage) {
        return "Forage: exile " + forage.consumedGraveyardCardCount() + " cards from your graveyard";
    }

    /** The Foods {@code playerId} could sacrifice to forage. */
    public List<UUID> foodCandidates(GameData gameData, UUID playerId, ForageCost forage) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, forage.consumedPermanentFilter())
                        && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .map(Permanent::getId).toList();
    }

    /** The cards of {@code playerId}'s graveyard a cost of {@code card}'s cast could exile: every one but the card. */
    public List<Card> graveyardCandidates(GameData gameData, UUID playerId, Card card) {
        return gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(candidate -> !candidate.getId().equals(card.getId())).toList();
    }

    /**
     * Asks the next question {@code card}'s free cast announces before its targets (CR 601.2b): the kicker offer when
     * it could be paid, then the way of paying an "[A] or [B]" cost when more than one way could. Each is asked once
     * per cast; its answer enters the cast flow again as {@code resume} says.
     *
     * @param cardId the id the cast keeps its announcements by: the card's, whichever face is cast
     * @return whether a question was asked
     */
    public boolean asksBeforeTargets(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                     PayFreeCastCostIncreaseEffect.PausedCast resume) {
        return asksBeforeTargets(gameData, playerId, card, cardId, zone, resume, false);
    }

    /**
     * As {@link #asksBeforeTargets(GameData, UUID, Card, UUID, Zone, PayFreeCastCostIncreaseEffect.PausedCast)}, for
     * a cast flow whose target choice asks for only one target: it doesn't offer a kicker that changes the spell's
     * targets ({@link #kickerChangesTargets}), since a kicked spell must get the targets its kicker adds (CR 601.2c).
     *
     * @param oneTargetOnly whether the flow asks for only one target
     */
    public boolean asksBeforeTargets(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                     PayFreeCastCostIncreaseEffect.PausedCast resume, boolean oneTargetOnly) {
        KickerEffect kicker = kicker(card);
        boolean paysManaCost = paysKickerManaWithManaCost(resume);
        if (kicker != null && !gameData.freeCastKickerDecidedIds.contains(cardId)
                && !(oneTargetOnly && kickerChangesTargets(card))
                && !kickerChangesModeCount(card)
                && (paysManaCost ? kickerPayableWithManaCost(gameData, playerId, card, kicker)
                : kickerPayable(gameData, playerId, card, kicker))) {
            offerKicker(gameData, playerId, card, cardId, zone, resume, kicker, paysManaCost);
            return true;
        }
        AnyOfCost anyOf = soleAnyOfCost(card);
        if (anyOf != null && !gameData.freeCastAnnouncedCostWays.containsKey(cardId)) {
            List<CostWay> ways = payableWays(gameData, playerId, card, anyOf);
            if (ways.size() > 1) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.FreeCastCostWayChoice(playerId, cardId, card, zone, resume),
                        ways.stream().map(CostWay::label).toList(),
                        "Choose how to pay the additional cost."));
                return true;
            }
        }
        return false;
    }

    /**
     * Before a free modal spell's modes are chosen: offers its kicker when the number of modes it may choose depends on
     * it ("If this spell was kicked, choose any number instead", {@link #kickerChangesModeCount}), so the modes can
     * follow the answer. The caster announces both as the spell is cast (CR 601.2b); the mode choice then reads the
     * answer ({@link GameData#freeCastKickedIds}). Another modal spell's kicker is asked after its modes.
     *
     * @return whether the offer was made; its answer enters the cast flow again as {@code resume} says
     */
    public boolean asksKickerBeforeModes(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                         PayFreeCastCostIncreaseEffect.PausedCast resume) {
        KickerEffect kicker = kicker(card);
        if (kicker == null || !kickerChangesModeCount(card) || gameData.freeCastKickerDecidedIds.contains(cardId)
                || !kickerPayable(gameData, playerId, card, kicker)) {
            return false;
        }
        offerKicker(gameData, playerId, card, cardId, zone, resume, kicker, false);
        return true;
    }

    private void offerKicker(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                             PayFreeCastCostIncreaseEffect.PausedCast resume, KickerEffect kicker,
                             boolean paysManaCost) {
        PendingMayAbility offer = new PendingMayAbility(card, playerId,
                List.of(new MayPayKickerForFreeCastEffect(zone, resume)),
                GameText.builder()
                        .text("Pay the kicker cost (" + kickerWords(kicker) + ") for ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text("?")
                        .build(), cardId, kicker.hasManaCost() && !paysManaCost ? kicker.cost() : null);
        gameData.pendingMayAbilities.addFirst(offer);
        if (!gameData.interaction.isAwaitingInput()) {
            playerInputService.processNextMayAbility(gameData);
        }
    }

    /**
     * Answers the kicker offer {@link #asksBeforeTargets} made: accepted, its mana is paid from the pool now and the
     * spell is kicked, its other costs paid after its targets; either way the cast goes on.
     */
    public void completeKickerOffer(GameData gameData, Player player, PendingMayAbility ability,
                                    MayPayKickerForFreeCastEffect offer, boolean accepted) {
        UUID cardId = ability.targetCardId();
        gameData.freeCastKickerDecidedIds.add(cardId);
        KickerEffect kicker = kicker(ability.sourceCard());
        if (accepted && kicker != null
                && (paysKickerManaWithManaCost(offer.resume()) || payKickerMana(gameData, player, kicker))) {
            gameData.freeCastKickedIds.add(cardId);
        }
        resume(gameData, player, cardId, ability.sourceCard(), offer.zone(), offer.resume());
    }

    /**
     * Pays {@code kicker}'s mana from {@code player}'s pool, when it has any: whether the kicker may be paid, so the
     * spell is kicked.
     */
    public boolean payKickerMana(GameData gameData, Player player, KickerEffect kicker) {
        if (!kicker.hasManaCost()) {
            return true;
        }
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        ManaCost cost = new ManaCost(kicker.cost());
        if (pool == null || !cost.canPay(pool, 0)) {
            return false;
        }
        cost.pay(pool, 0);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " pays the kicker cost " + kicker.cost()
                + "."));
        return true;
    }

    /** Answers the way question {@link #asksBeforeTargets} asked, and the cast goes on. */
    public void completeCostWayChoice(GameData gameData, Player player, String label,
                                      ChoiceContext.FreeCastCostWayChoice context) {
        AnyOfCost anyOf = soleAnyOfCost(context.card());
        if (anyOf == null || payableWays(gameData, player.getId(), context.card(), anyOf).stream()
                .noneMatch(way -> way.label().equals(label))) {
            throw new IllegalStateException("Not a way to pay the additional cost: " + label);
        }
        gameData.interaction.clearAwaitingInput();
        gameData.freeCastAnnouncedCostWays.put(context.cardId(), label);
        resume(gameData, player, context.cardId(), context.card(), context.zone(), context.resume());
    }

    /**
     * {@code effects}, the casting costs and spell effects of {@code card}'s free cast, with what the cast announced:
     * its "[A] or [B]" cost replaced by the way chosen, or the only way it could be paid; and, when kicked, the
     * kicker's costs other than its mana, which was paid as the kicker was accepted. Those are paid after the targets.
     */
    public List<CardEffect> announcedEffects(GameData gameData, UUID playerId, Card card, UUID cardId,
                                             List<CardEffect> effects) {
        List<CardEffect> announced = new ArrayList<>(effects);
        AnyOfCost anyOf = announced.stream().filter(AnyOfCost.class::isInstance).map(AnyOfCost.class::cast)
                .filter(cost -> !cost.isLifeOrMana()).findFirst().orElse(null);
        if (anyOf != null) {
            String chosenLabel = gameData.freeCastAnnouncedCostWays.get(cardId);
            List<CostWay> ways = payableWays(gameData, playerId, card, anyOf);
            CostWay chosen = chosenLabel != null
                    ? ways.stream().filter(way -> way.label().equals(chosenLabel)).findFirst().orElse(null)
                    : ways.size() == 1 ? ways.getFirst() : null;
            if (chosen != null) {
                announced.set(announced.indexOf(anyOf), chosen.alternative());
            }
        }
        KickerEffect kicker = kicker(card);
        if (kicker != null && gameData.freeCastKickedIds.contains(cardId)) {
            announced.addAll(nonManaKickerCosts(kicker));
        }
        return announced;
    }

    /** {@code kicker}'s costs other than its mana, as the additional costs a kicked spell pays (CR 702.33a). */
    public static List<CostEffect> nonManaKickerCosts(KickerEffect kicker) {
        List<CostEffect> costs = new ArrayList<>();
        if (kicker.hasSacrificeCost()) {
            costs.add(kicker.sacrificeCount() > 1
                    ? SacrificePermanentCost.of(kicker.sacrificeCount(), kicker.sacrificePredicate(),
                    kicker.sacrificeDescription())
                    : new SacrificePermanentCost(kicker.sacrificePredicate(), kicker.sacrificeDescription()));
        }
        if (kicker.hasTapCost()) {
            costs.add(new TapMultiplePermanentsCost(1, kicker.tapPredicate()));
        }
        if (kicker.hasReturnCost()) {
            costs.add(ReturnPermanentToHandCost.youControl(kicker.returnPredicate(), kicker.returnDescription()));
        }
        if (kicker.hasDiscardCost()) {
            costs.add(new DiscardCardTypeCost(kicker.discardPredicate(), kicker.discardDescription()));
        }
        if (kicker.hasLifeCost()) {
            costs.add(kicker.lifeCost());
        }
        if (kicker.hasForageCost()) {
            costs.add(kicker.forageCost());
        }
        return costs;
    }

    /**
     * Whether {@code card}'s caster could pay {@code kicker} during its free cast: its mana from the pool or with mana
     * abilities while the offer is asked (CR 601.2g), and each other cost with what they have now (CR 118.3). A kicker
     * with an {X} isn't offered.
     */
    public boolean kickerPayable(GameData gameData, UUID playerId, Card card, KickerEffect kicker) {
        if (kicker.hasManaCost()) {
            ManaCost cost = new ManaCost(kicker.cost());
            if (cost.hasX() || !freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId, cost)) {
                return false;
            }
        }
        return nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true));
    }

    /**
     * Whether the paused cast pays its mana cost, so an accepted kicker's mana is paid with it, as one total cost
     * (CR 601.2f), rather than as the offer is accepted: a graveyard cast that pays its mana cost.
     */
    public static boolean paysKickerManaWithManaCost(PayFreeCastCostIncreaseEffect.PausedCast resume) {
        return resume instanceof PayFreeCastCostIncreaseEffect.GraveyardCardCast graveyard
                && !graveyard.castEffect().withoutPayingManaCost();
    }

    /**
     * Whether {@code card}'s caster could pay {@code kicker} during a cast that pays its mana cost: the spell's mana
     * cost (X as 0) and the kicker's mana together, with mana abilities (CR 601.2g), and each other cost now
     * (CR 118.3). A kicker with an {X} isn't offered.
     */
    public boolean kickerPayableWithManaCost(GameData gameData, UUID playerId, Card card, KickerEffect kicker) {
        if (kicker.hasManaCost()) {
            ManaCost kickerCost = new ManaCost(kicker.cost());
            String spellCost = gameData.baseManaCostOf(card);
            ManaCost total = new ManaCost((spellCost == null ? "" : spellCost) + kicker.cost());
            if (kickerCost.hasX() || !freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId,
                    total)) {
                return false;
            }
        }
        return nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true));
    }

    /**
     * Whether kicking {@code card} changes the targets it is cast with (CR 601.2c): a target group with other bounds
     * or another filter when kicked, or spell effects that need a target only kicked or only unkicked.
     */
    public static boolean kickerChangesTargets(Card card) {
        return kickerChangesTargetGroups(card) || kickerChangesEffectTargets(card);
    }

    /**
     * Whether {@code card} is a modal spell whose number of modes depends on a condition such as being kicked
     * ("If this spell was kicked, choose any number instead"). The free-cast queue offers that kicker before the modes
     * ({@link #asksKickerBeforeModes}); a flow that announces its kicker after its modes doesn't offer it, since the
     * modes it chose couldn't follow it (CR 601.2b).
     */
    public static boolean kickerChangesModeCount(Card card) {
        return card.getSpellEffects().stream().filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .anyMatch(modal -> modal.choicesMaxCondition() != null || modal.anyNumberWhenConditionMet());
    }

    /**
     * Whether one of {@code card}'s target groups has other bounds or another filter when it is kicked. A permanent
     * spell whose target groups are its enters abilities' has none as it is cast: those abilities choose their
     * targets as they trigger (CR 603.3d), so its kicker changes no target the cast chooses.
     */
    public static boolean kickerChangesTargetGroups(Card card) {
        if (EffectResolution.targetsOnlyWithEtbAbilities(card)) {
            return false;
        }
        return card.getTargetGroups().stream().anyMatch(group -> group.getMinTargets() != group.getKickedMinTargets()
                || group.getMaxTargets() != group.getKickedMaxTargets()
                || !Objects.equals(group.getFilter(), group.getKickedFilter()));
    }

    /** Whether {@code card}'s spell effects need a target only when kicked, or only when not kicked. */
    public static boolean kickerChangesEffectTargets(Card card) {
        List<CardEffect> effects = card.getCastingCostsAndSpellEffects();
        return EffectResolution.needsTarget(EffectResolution.resolveEffects(effects, true, null), List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                != EffectResolution.needsTarget(EffectResolution.resolveEffects(effects, false, null), List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
    }

    /**
     * Forgets what the free cast of the card with id {@code cardId} announced, its kicker answer included, once the
     * card isn't cast after all (CR 601.2b).
     */
    public static void forgetAnnouncement(GameData gameData, UUID cardId) {
        gameData.freeCastAnnouncedCostWays.remove(cardId);
        gameData.freeCastKickedIds.remove(cardId);
        gameData.freeCastKickerDecidedIds.remove(cardId);
        gameData.freeCastCostsLeftToPay.remove(cardId);
    }

    /** {@code card}'s kicker, or null. */
    public static KickerEffect kicker(Card card) {
        return card.getStaticEffects().stream().filter(KickerEffect.class::isInstance).map(KickerEffect.class::cast)
                .findFirst().orElse(null);
    }

    /** {@code card}'s "[A] or [B]" additional cost when it is the only casting cost, else null. */
    private static AnyOfCost soleAnyOfCost(Card card) {
        List<CostEffect> costs = card.getCastingCosts();
        return costs.size() == 1 && costs.getFirst() instanceof AnyOfCost anyOf && !anyOf.isLifeOrMana()
                ? anyOf : null;
    }

    private static String kickerWords(KickerEffect kicker) {
        List<String> parts = new ArrayList<>();
        if (kicker.hasManaCost()) {
            parts.add(kicker.cost());
        }
        for (CostEffect cost : nonManaKickerCosts(kicker)) {
            parts.add(switch (cost) {
                case SacrificePermanentCost sacrifice -> "sacrifice " + sacrifice.description();
                case TapMultiplePermanentsCost ignored -> "tap " + kicker.tapDescription();
                case ReturnPermanentToHandCost toHand -> "return " + toHand.description() + " to its owner's hand";
                case DiscardCardTypeCost ignored -> "discard a " + kicker.discardDescription() + " card";
                default -> AdditionalSpellCostService.alternativeWords(cost);
            });
        }
        return String.join(", ", parts);
    }

    private void resume(GameData gameData, Player player, UUID cardId, Card card, Zone zone,
                        PayFreeCastCostIncreaseEffect.PausedCast resume) {
        switch (resume) {
            case PayFreeCastCostIncreaseEffect.QueueCast ignored ->
                    exileFreeCastQueueSupport.castNextFromQueue(gameData, player.getId());
            case PayFreeCastCostIncreaseEffect.ExileCast exile ->
                    exileFreeCastSupport.resumeAfterKickerDecision(gameData, player, cardId, exile.offer());
            case PayFreeCastCostIncreaseEffect.LibraryCast library ->
                    libraryChoiceHandlerService.resumeAfterAnnouncement(gameData, player, card, zone, library);
            case PayFreeCastCostIncreaseEffect.HandCast ignored ->
                    castCardWithoutPayingManaCostIfAbleEffectHandler.resumeAfterAnnouncement(gameData, player, card);
            case PayFreeCastCostIncreaseEffect.LibraryTopCast top ->
                    mayCastHandlerService.resumeLibraryTopCastAfterAnnouncement(gameData, player, top);
            case PayFreeCastCostIncreaseEffect.RevealedCast revealed ->
                    mayCastHandlerService.resumeRevealedCastAfterAnnouncement(gameData, player, card, revealed);
            case PayFreeCastCostIncreaseEffect.GraveyardCardCast graveyard ->
                    mayCastHandlerService.resumeGraveyardCastAfterAnnouncement(gameData, player, graveyard);
            case PayFreeCastCostIncreaseEffect.GraveyardPlay graveyard ->
                    mayCastHandlerService.resumeGraveyardCastAfterAnnouncement(gameData, player, graveyard);
            case PayFreeCastCostIncreaseEffect.AfterModes afterModes -> resumeAfterModes(gameData, player, afterModes);
            case PayFreeCastCostIncreaseEffect.CopyCast copy ->
                    copyImprintedCardAndMayCastCopyHandler.resumeAfterAnnouncement(gameData, player, copy);
            case PayFreeCastCostIncreaseEffect.ParadigmCast paradigm ->
                    paradigmCastSupport.castFromExileWithoutPaying(gameData, player, paradigm.exileCardId());
            default -> throw new IllegalStateException("A free cast that announces nothing: " + resume);
        }
    }

    /** Completes again the mode or half choice of a modal free cast that paused after it to announce its costs. */
    private void resumeAfterModes(GameData gameData, Player player, PayFreeCastCostIncreaseEffect.AfterModes paused) {
        switch (paused.modeChoice()) {
            case ChoiceContext.ExileFreeCastModeChoice choice ->
                    exileFreeCastQueueSupport.handleModeChoice(gameData, player, paused.chosenLabel(), choice);
            case ChoiceContext.SplitFreeCastHalfChoice choice ->
                    splitCardCastSupport.handleHalfChoice(gameData, player, paused.chosenLabel(), choice);
            case ChoiceContext.LibraryFreeCastModeChoice choice ->
                    mayCastHandlerService.completeLibraryFreeCastModeChoice(gameData, player, paused.chosenLabel(),
                            choice);
            default -> throw new IllegalStateException("A mode choice that announces nothing: " + paused.modeChoice());
        }
    }
}
