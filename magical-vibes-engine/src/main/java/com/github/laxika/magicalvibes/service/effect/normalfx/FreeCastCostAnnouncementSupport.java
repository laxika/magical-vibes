package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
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
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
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
 * ({@link ExileFreeCastQueueSupport#beginSacrificeCostIfNeeded}, CR 601.2h). A spell an effect casts paying its mana
 * cost announces the same way whether it pays that cost or an alternative cost a permanent offers it
 * ({@link #asksAlternativeCost}, CR 118.9a).
 */
@Component
public class FreeCastCostAnnouncementSupport {

    /** The forage way that sacrifices a Food (CR 701.61a). */
    public static final String FORAGE_FOOD = "Forage: sacrifice a Food";

    /** The answer to a kicker's X question that doesn't pay the kicker. */
    public static final String DECLINE_KICKER = "Don't pay the kicker";

    /** The answer that doesn't pay an optional additional cost whose payment chooses every mode. */
    public static final String DECLINE_OPTIONAL_COST = "Don't pay the additional cost";

    private final AdditionalSpellCostService additionalSpellCostService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Autowired
    @Lazy
    private FreeCastTargetSupport freeCastTargetSupport;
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
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private CastingCostService castingCostService;
    @Autowired
    @Lazy
    private PotentialManaService potentialManaService;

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
        KickerEffect kicker = kicker(gameData, card);
        boolean paysManaCost = paysKickerManaWithManaCost(resume);
        // A kicker that adds targets is offered only when the kicked spell's targets can all be chosen (CR 601.2c).
        if (kicker != null && !gameData.freeCastKickerDecidedIds.contains(cardId)
                && !(kickerChangesTargets(card) && !freeCastTargetSupport.kickedTargetsExist(gameData, card, playerId))
                && !kickerChangesModeCount(card)
                && (paysManaCost ? kickerPayableWithManaCost(gameData, playerId, card, zone, kicker, spending(resume))
                : kickerPayable(gameData, playerId, card, zone, kicker))) {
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
     * Asks which cost {@code card}'s cast pays, when an effect casts it from {@code zone} while it resolves paying its
     * mana cost and its caster could pay an alternative cost a permanent or a "next spell" permission offers it through
     * its mana payment instead (Jodah, Kentaro, Demon of Fate's Design, Nissa;
     * {@link CastingCostService#payableManaPaymentAlternativeCosts}), or a {0} would apply by itself (As Foretold):
     * the caster names one or the mana cost, which declines the free cast (CR 601.2b, 118.9a), and the cast pays only the one named
     * ({@link com.github.laxika.magicalvibes.service.spell.SpellCastingService#payingAnnouncedAlternativeCost}). Asked
     * once per cast; the answer is kept by {@code cardId} ({@link GameData#resolutionCastAlternativeCostIds}) and the
     * cast flow is entered again as {@code resume} says. The mana cost is offered greyed out when the mana the caster
     * has and could make doesn't pay it.
     *
     * @return whether the question was asked
     */
    public boolean asksAlternativeCost(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                       PayFreeCastCostIncreaseEffect.PausedCast resume) {
        if (gameData.resolutionCastAlternativeCostIds.containsKey(cardId)) {
            return false;
        }
        PendingInteraction.ColorChoice question = alternativeCostQuestion(gameData, playerId, card, zone,
                new ChoiceContext.ResolutionCastAlternativeCostChoice(playerId, cardId, card, zone, resume));
        if (question == null) {
            return false;
        }
        interactionHandlerRegistry.begin(gameData, question);
        return true;
    }

    /**
     * Whether {@code playerId}'s cast of {@code card} from {@code zone} that pays its mana cost has another cost to
     * name instead ({@link #alternativeCostQuestion}): a {0} a permanent, an emblem or an effect would apply by itself
     * (As Foretold), or an alternative cost they could pay through its mana payment.
     */
    public boolean offersAlternativeCost(GameData gameData, UUID playerId, Card card, Zone zone) {
        return castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, zone)
                || !castingCostService.payableManaPaymentAlternativeCosts(gameData, playerId, card, zone,
                potentialManaService.buildManaWindowPool(gameData, playerId)).isEmpty();
    }

    /**
     * The question naming the cost {@code playerId}'s cast of {@code card} from {@code zone} pays, answered through
     * {@code context}: the {0} a permanent, an emblem or an effect would apply by itself
     * ({@link HandAlternativeCost#FREE_CAST_ID}), its mana cost ({@link HandAlternativeCost#MANA_COST_ID}, which declines
     * that free cast, greyed out when the mana the caster has and could make doesn't pay it) or each alternative cost
     * they could pay through its mana payment ({@link CastingCostService#payableManaPaymentAlternativeCosts});
     * null when there is neither a free cast nor such an alternative cost.
     */
    public PendingInteraction.ColorChoice alternativeCostQuestion(GameData gameData, UUID playerId, Card card,
                                                                  Zone zone, ChoiceContext context) {
        ManaPool manaWindow = potentialManaService.buildManaWindowPool(gameData, playerId);
        List<HandAlternativeCost> alternatives = castingCostService.payableManaPaymentAlternativeCosts(gameData,
                playerId, card, zone, manaWindow);
        boolean free = castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, zone);
        if (alternatives.isEmpty() && !free) {
            return null;
        }
        String manaCost = gameData.baseManaCostOf(card);
        List<ChoiceOption> options = new ArrayList<>();
        if (free) {
            options.add(new ChoiceOption(HandAlternativeCost.FREE_CAST_ID, freeCastLabel(gameData, playerId, card,
                    zone)));
        }
        options.add(new ChoiceOption(HandAlternativeCost.MANA_COST_ID,
                GameText.plain("Mana cost " + (manaCost == null || manaCost.isEmpty() ? "{0}" : manaCost))));
        for (HandAlternativeCost alternative : alternatives) {
            options.add(new ChoiceOption(alternative.id(), alternativeCostLabel(gameData, alternative)));
        }
        List<String> disabled = manaCostPayable(gameData, playerId, card, zone, manaCost)
                ? List.of() : List.of(HandAlternativeCost.MANA_COST_ID);
        return new PendingInteraction.ColorChoice(playerId, null, null, context, options,
                GameText.builder().text("Choose the cost to pay for ").ref(FaceDownVisibility.ref(gameData, card))
                        .text(".").build(), disabled);
    }

    /** Answers the question {@link #asksAlternativeCost} asked with the cost {@code costId} names, and the cast goes on. */
    public void completeAlternativeCostChoice(GameData gameData, Player player, String costId,
                                              ChoiceContext.ResolutionCastAlternativeCostChoice context) {
        if (!player.getId().equals(context.playerId())) {
            throw new IllegalStateException("Not your choice");
        }
        gameData.interaction.clearAwaitingInput();
        gameData.resolutionCastAlternativeCostIds.put(context.cardId(), costId);
        resume(gameData, player, context.cardId(), context.card(), context.zone(), context.resume());
    }

    /**
     * What a player reads for {@code alternative}: the permanent that offers it and what it pays (its mana, or the life
     * or energy it pays), or the life a "next spell" permission lets them pay.
     */
    public GameText alternativeCostLabel(GameData gameData, HandAlternativeCost alternative) {
        String payment = alternative.energyPayment() > 0 ? "pay " + alternative.energyPayment() + " energy"
                : alternative.cast().getCost(LifeCastingCost.class).map(life -> "pay " + life.amount() + " life")
                .orElseGet(() -> alternative.cast().getCost(ManaCastingCost.class)
                        .map(ManaCastingCost::manaCost).orElse(""));
        Permanent source = alternative.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, alternative.sourcePermanentId());
        if (source == null) {
            return GameText.plain(Character.toUpperCase(payment.charAt(0)) + payment.substring(1));
        }
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, source)).text(": " + payment).build();
    }

    /** What a player reads for the free cast {@code card} would get: the permanent that offers it, and {0}. */
    private GameText freeCastLabel(GameData gameData, UUID playerId, Card card, Zone zone) {
        Permanent source = castingCostService.freeCastSourcePermanent(gameData, playerId, card, zone);
        if (source == null) {
            return GameText.plain("Without paying its mana cost {0}");
        }
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, source)).text(": {0}").build();
    }

    /**
     * Whether the mana {@code playerId} has and could make pays {@code manaCost}, {@code card}'s mana cost, with its
     * cost changes for a cast from {@code zone} (CR 601.2f).
     */
    private boolean manaCostPayable(GameData gameData, UUID playerId, Card card, Zone zone, String manaCost) {
        ManaCost cost = new ManaCost(manaCost == null || manaCost.isEmpty() ? "{0}" : manaCost);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, card, 0, zone);
        cost = modifier >= 0 ? cost.increasedBy(new ManaCost("{" + modifier + "}"))
                : cost.reducedBy(new ManaCost("{" + -modifier + "}"));
        return freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId,
                new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(zone)), cost);
    }

    /**
     * The cost the cast of the card with id {@code cardId} an effect makes while it resolves announced it pays
     * ({@link #asksAlternativeCost}), {@link HandAlternativeCost#MANA_COST_ID} for its mana cost, or {@code null} when it
     * announced none.
     */
    public static String announcedAlternativeCostId(GameData gameData, UUID cardId) {
        return gameData.resolutionCastAlternativeCostIds.get(cardId);
    }

    /**
     * Whether the cast of the card with id {@code cardId} announced an alternative cost rather than its mana cost
     * ({@link #asksAlternativeCost}): its X is then 0, as that cost has no {X} (CR 107.3b).
     */
    public static boolean announcesAlternativeCost(GameData gameData, UUID cardId) {
        String announced = announcedAlternativeCostId(gameData, cardId);
        return announced != null && !HandAlternativeCost.MANA_COST_ID.equals(announced);
    }

    /**
     * Before a free modal spell's modes are chosen: offers its kicker when the number of modes it may choose depends on
     * it ("If this spell was kicked, choose any number instead", {@link #kickerChangesModeCount}), so the modes can
     * follow the answer. The caster announces both as the spell is cast (CR 601.2b); the mode choice then reads the
     * answer ({@link GameData#freeCastKickedIds}). Another modal spell's kicker is asked after its modes. A cast that
     * pays its mana cost pays the kicker's mana with it (CR 601.2f).
     *
     * @return whether the offer was made; its answer enters the cast flow again as {@code resume} says
     */
    public boolean asksKickerBeforeModes(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                         PayFreeCastCostIncreaseEffect.PausedCast resume) {
        KickerEffect kicker = kicker(gameData, card);
        boolean paysManaCost = paysKickerManaWithManaCost(resume);
        if (kicker == null || !kickerChangesModeCount(card) || gameData.freeCastKickerDecidedIds.contains(cardId)
                || !(paysManaCost ? kickerPayableWithManaCost(gameData, playerId, card, zone, kicker, spending(resume))
                : kickerPayable(gameData, playerId, card, zone, kicker))) {
            return false;
        }
        offerKicker(gameData, playerId, card, cardId, zone, resume, kicker, paysManaCost);
        return true;
    }

    /**
     * Offers {@code kicker}. A kicker with {X} first has its X announced (CR 601.2b): the caster chooses X, from the
     * card's minimum to the most they could pay, or not to pay the kicker ({@link #completeKickerXChoice}); the offer
     * is then for the kicker with that X.
     */
    private void offerKicker(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                             PayFreeCastCostIncreaseEffect.PausedCast resume, KickerEffect kicker,
                             boolean paysManaCost) {
        if (kickerHasX(kicker) && !gameData.freeCastKickerXValues.containsKey(cardId)) {
            int minimum = Math.max(0, card.getMinimumXValue());
            int maximum = maxKickerX(gameData, playerId, card, zone, kicker, paysManaCost);
            List<String> options = new ArrayList<>();
            options.add(DECLINE_KICKER);
            for (int x = minimum; x <= maximum; x++) {
                options.add(String.valueOf(x));
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                    new ChoiceContext.FreeCastKickerXChoice(playerId, cardId, card, zone, resume), options,
                    "Choose X for the kicker cost (" + kickerWords(kicker, kicker.cost()) + "), or don't pay it."));
            return;
        }
        String mana = announcedKickerMana(gameData, kicker, cardId);
        PendingMayAbility offer = new PendingMayAbility(card, playerId,
                List.of(new MayPayKickerForFreeCastEffect(zone, resume)),
                GameText.builder()
                        .text("Pay the kicker cost (" + kickerWords(kicker, mana) + ") for ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text("?")
                        .build(), cardId, kicker.hasManaCost() && !paysManaCost ? mana : null);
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
        KickerEffect kicker = kicker(gameData, ability.sourceCard());
        if (accepted && kicker != null && (paysKickerManaWithManaCost(offer.resume())
                || payKickerMana(gameData, player, ability.sourceCard(), offer.zone(), kicker,
                announcedKickerMana(gameData, kicker, cardId)))) {
            gameData.freeCastKickedIds.add(cardId);
        } else {
            gameData.freeCastKickerXValues.remove(cardId);
        }
        resume(gameData, player, cardId, ability.sourceCard(), offer.zone(), offer.resume());
    }

    /**
     * Answers the X question {@link #offerKicker} asked for a kicker with {X}: not paying it goes on with the cast
     * unkicked; an X is kept for the spell ({@link GameData#freeCastKickerXValues}) and its kicker paid now from the
     * pool when it can be, else offered for that X, during which mana abilities may be activated (CR 601.2g). A cast
     * that pays its mana cost pays the kicker with it (CR 601.2f).
     */
    public void completeKickerXChoice(GameData gameData, Player player, String choice,
                                      ChoiceContext.FreeCastKickerXChoice context) {
        if (!player.getId().equals(context.playerId())) {
            throw new IllegalStateException("Not your choice");
        }
        gameData.interaction.clearAwaitingInput();
        UUID cardId = context.cardId();
        KickerEffect kicker = kicker(gameData, context.card());
        if (DECLINE_KICKER.equals(choice) || kicker == null) {
            gameData.freeCastKickerDecidedIds.add(cardId);
            resume(gameData, player, cardId, context.card(), context.zone(), context.resume());
            return;
        }
        int xValue;
        try {
            xValue = Integer.parseInt(choice);
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException("Invalid value for X: " + choice);
        }
        gameData.freeCastKickerXValues.put(cardId, xValue);
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        boolean paysManaCost = paysKickerManaWithManaCost(context.resume());
        ManaCost kickerMana = new ManaCost(announcedKickerMana(gameData, kicker, cardId));
        if (paysManaCost || nonManaKickerCosts(kicker).isEmpty() && pool != null
                && kickerMana.canPay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData, player.getId(), pool,
                kickedSpell(gameData, player.getId(), context.card(), context.zone())), 0)) {
            gameData.freeCastKickerDecidedIds.add(cardId);
            if (paysManaCost || payKickerMana(gameData, player, context.card(), context.zone(), kicker,
                    announcedKickerMana(gameData, kicker, cardId))) {
                gameData.freeCastKickedIds.add(cardId);
            }
            resume(gameData, player, cardId, context.card(), context.zone(), context.resume());
            return;
        }
        offerKicker(gameData, player.getId(), context.card(), cardId, context.zone(), context.resume(), kicker,
                false);
    }

    /**
     * Pays {@code mana}, {@code kicker}'s announced mana, from {@code player}'s pool, when it has any, as part of the
     * cost of {@code card} (the face or half being cast) cast from {@code zone}: the kicked spell is what that mana
     * pays for (CR 601.2f). Returns whether the kicker may be paid, so the spell is kicked.
     */
    private boolean payKickerMana(GameData gameData, Player player, Card card, Zone zone, KickerEffect kicker,
                                  String mana) {
        if (!kicker.hasManaCost()) {
            return true;
        }
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        ManaCost cost = new ManaCost(mana);
        if (pool == null) {
            return false;
        }
        ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, player.getId(), pool,
                kickedSpell(gameData, player.getId(), card, zone));
        if (!cost.canPay(pool, context, 0)) {
            return false;
        }
        cost.pay(pool, context, 0);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " pays the kicker cost " + mana + "."));
        return true;
    }

    /**
     * {@code kicker}'s mana as the free cast of the card with id {@code cardId} announced it: its {X} the X announced
     * ({@link GameData#freeCastKickerXValues}), 0 before one is; empty for a kicker without mana ("Kicker—Sacrifice a
     * land").
     */
    public static String announcedKickerMana(GameData gameData, KickerEffect kicker, UUID cardId) {
        if (!kicker.hasManaCost()) {
            return "";
        }
        return kicker.cost().replace("{X}", "{" + gameData.freeCastKickerXValues.getOrDefault(cardId, 0) + "}");
    }

    private static boolean kickerHasX(KickerEffect kicker) {
        return kicker.hasManaCost() && new ManaCost(kicker.cost()).hasX();
    }

    /** The greatest X the caster could pay for {@code kicker}, with the spell's mana cost when it pays it. */
    private int maxKickerX(GameData gameData, UUID playerId, Card card, Zone zone, KickerEffect kicker,
                           boolean paysManaCost) {
        String spellCost = paysManaCost ? gameData.baseManaCostOf(card) : null;
        return freeCastCostIncreaseSupport.maxXPayableWithManaAbilities(gameData, playerId,
                kickedSpell(gameData, playerId, card, zone),
                new ManaCost((spellCost == null ? "" : spellCost) + kicker.cost()));
    }

    /**
     * Casting {@code card} (the face or half being cast) kicked from {@code zone}, as {@code playerId}'s free cast:
     * what its kicker's mana pays for. Its X isn't announced yet as its kicker is (CR 601.2b).
     */
    private static ManaPaidFor.Spell kickedSpell(GameData gameData, UUID playerId, Card card, Zone zone) {
        return FreeCastCostIncreaseSupport.freeCast(gameData, playerId, card, true, 0, zone);
    }

    /**
     * Before a free modal spell's modes are chosen: asks whether it pays its optional additional cost whose payment
     * chooses every mode ("you may blight 2 ... If this spell's additional cost was paid, choose both instead", Pyrrhic
     * Strike), when its caster could pay it, so the modes can follow the answer (CR 601.2b). The answer is kept as the
     * cast's announced way ({@link GameData#freeCastAnnouncedCostWays}) and read by {@link #optionalAllModesCostPaid}.
     *
     * @return whether the question was asked; its answer enters the cast flow again as {@code resume} says
     */
    public boolean asksOptionalCostBeforeModes(GameData gameData, UUID playerId, Card card, UUID cardId, Zone zone,
                                               PayFreeCastCostIncreaseEffect.PausedCast resume) {
        PutCounterOnControlledCreatureCost cost = optionalAllModesCost(card);
        if (cost == null || gameData.freeCastAnnouncedCostWays.containsKey(cardId)
                || !additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card,
                new PutCounterOnControlledCreatureCost(cost.counterType(), cost.amount(), false), true)) {
            return false;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                new ChoiceContext.FreeCastCostWayChoice(playerId, cardId, card, zone, resume),
                List.of(optionalCostLabel(cost), DECLINE_OPTIONAL_COST),
                "Pay the optional additional cost? If you do, choose every mode."));
        return true;
    }

    /**
     * {@code card}'s optional additional cost whose payment makes the spell choose every mode (Pyrrhic Strike's
     * blight), or null.
     */
    public static PutCounterOnControlledCreatureCost optionalAllModesCost(Card card) {
        boolean allModesWhenPaid = card.getSpellEffects().stream().filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast).anyMatch(ChooseOneEffect::allModesWhenOptionalCostPaid);
        if (!allModesWhenPaid) {
            return null;
        }
        return card.getCastingCosts().stream()
                .filter(cost -> cost instanceof PutCounterOnControlledCreatureCost put && put.optional())
                .map(PutCounterOnControlledCreatureCost.class::cast).findFirst().orElse(null);
    }

    /** Whether the free cast of the card with id {@code cardId} announced paying {@code card}'s optional cost. */
    public static boolean optionalAllModesCostPaid(GameData gameData, Card card, UUID cardId) {
        PutCounterOnControlledCreatureCost cost = optionalAllModesCost(card);
        return cost != null && optionalCostLabel(cost).equals(gameData.freeCastAnnouncedCostWays.get(cardId));
    }

    /** The answer that pays {@code cost}, an optional additional cost. */
    public static String optionalCostLabel(CostEffect cost) {
        return "Pay the additional cost: " + AdditionalSpellCostService.alternativeWords(cost);
    }

    /** Answers the way question {@link #asksBeforeTargets} asked, and the cast goes on. */
    public void completeCostWayChoice(GameData gameData, Player player, String label,
                                      ChoiceContext.FreeCastCostWayChoice context) {
        AnyOfCost anyOf = soleAnyOfCost(context.card());
        PutCounterOnControlledCreatureCost optional = optionalAllModesCost(context.card());
        boolean optionalAnswer = optional != null
                && (label.equals(optionalCostLabel(optional)) || label.equals(DECLINE_OPTIONAL_COST));
        if (!optionalAnswer && (anyOf == null || payableWays(gameData, player.getId(), context.card(), anyOf)
                .stream().noneMatch(way -> way.label().equals(label)))) {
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
        KickerEffect kicker = kicker(gameData, card);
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
     * Whether {@code card}'s caster could pay {@code kicker} during its free cast from {@code zone}: its mana, for
     * the kicked spell, from the pool or with mana abilities while the offer is asked (CR 601.2g), and each other cost
     * with what they have now (CR 118.3). A kicker with {X} is payable for the card's least X; one whose X must be
     * paid with mana of a color isn't offered.
     */
    public boolean kickerPayable(GameData gameData, UUID playerId, Card card, Zone zone, KickerEffect kicker) {
        if (kicker.hasManaCost()) {
            if (kickerHasX(kicker) && (kicker.hasXColorRestriction()
                    || maxKickerX(gameData, playerId, card, zone, kicker, false)
                    < Math.max(0, card.getMinimumXValue()))) {
                return false;
            }
            if (!kickerHasX(kicker) && !freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId,
                    kickedSpell(gameData, playerId, card, zone), new ManaCost(kicker.cost()))) {
                return false;
            }
        }
        return nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true));
    }

    /**
     * Whether the paused cast pays its mana cost, so an accepted kicker's mana is paid with it, as one total cost
     * (CR 601.2f), rather than as the offer is accepted: a graveyard cast that pays its mana cost (one for generic mana
     * rather than it is announced as a free cast is).
     */
    public static boolean paysKickerManaWithManaCost(PayFreeCastCostIncreaseEffect.PausedCast resume) {
        return resume instanceof PayFreeCastCostIncreaseEffect.GraveyardCardCast graveyard
                && !graveyard.castEffect().withoutPayingManaCost()
                && graveyard.castEffect().alternativeGenericCost() == null;
    }

    /**
     * Whether {@code card}'s caster could pay {@code kicker} during a cast from {@code zone} that pays its mana
     * cost: the spell's mana cost (X as 0) and the kicker's mana together, for the kicked spell, with mana abilities
     * (CR 601.2g), and each other cost now (CR 118.3). A kicker with {X} is payable for the card's least X, unless
     * the spell's mana cost has an X of its own or the kicker's X must be paid with mana of a color.
     */
    public boolean kickerPayableWithManaCost(GameData gameData, UUID playerId, Card card, Zone zone,
                                             KickerEffect kicker) {
        return kickerPayableWithManaCost(gameData, playerId, card, zone, kicker,
                com.github.laxika.magicalvibes.model.AnyManaSpending.NONE);
    }

    /**
     * How the mana of a cast that pays its mana cost may be spent: of any type for a graveyard cast that lets it
     * (Quistis Trepe, CR 118.14), else as it is.
     */
    private static com.github.laxika.magicalvibes.model.AnyManaSpending spending(
            PayFreeCastCostIncreaseEffect.PausedCast resume) {
        return resume instanceof PayFreeCastCostIncreaseEffect.GraveyardCardCast graveyard
                && graveyard.castEffect().anyManaType()
                ? com.github.laxika.magicalvibes.model.AnyManaSpending.ANY_TYPE
                : com.github.laxika.magicalvibes.model.AnyManaSpending.NONE;
    }

    /**
     * As {@link #kickerPayableWithManaCost(GameData, UUID, Card, Zone, KickerEffect)}, with the mana spent as
     * {@code spending} lets it.
     */
    public boolean kickerPayableWithManaCost(GameData gameData, UUID playerId, Card card, Zone zone,
                                             KickerEffect kicker,
                                             com.github.laxika.magicalvibes.model.AnyManaSpending spending) {
        if (kicker.hasManaCost()) {
            String spellCost = paidManaCost(gameData, playerId, card, zone);
            if (kickerHasX(kicker) && (kicker.hasXColorRestriction()
                    || spellCost != null && new ManaCost(spellCost).hasX()
                    || maxKickerX(gameData, playerId, card, zone, kicker, true)
                    < Math.max(0, card.getMinimumXValue()))) {
                return false;
            }
            ManaCost total = new ManaCost((spellCost == null ? "" : spellCost) + kicker.cost());
            if (!kickerHasX(kicker) && !freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId,
                    kickedSpell(gameData, playerId, card, zone), total, spending)) {
                return false;
            }
        }
        return nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true));
    }

    /**
     * The mana a cast of {@code card} from {@code zone} that pays its mana cost pays as that cost: the mana of the
     * alternative cost it announced ({@link #asksAlternativeCost}), "" for life, energy or a free cast, else its mana
     * cost.
     */
    private String paidManaCost(GameData gameData, UUID playerId, Card card, Zone zone) {
        if (announcesAlternativeCost(gameData, card.getId())) {
            String alternative = castingCostService.manaPaymentAlternativeManaCost(gameData, playerId, card, zone,
                    announcedAlternativeCostId(gameData, card.getId()));
            if (alternative != null) {
                return alternative;
            }
        }
        return gameData.baseManaCostOf(card);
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
        gameData.freeCastKickerXValues.remove(cardId);
        gameData.freeCastModeManaPaidIds.remove(cardId);
        gameData.freeCastKickerDecidedIds.remove(cardId);
        gameData.freeCastCostsLeftToPay.remove(cardId);
        gameData.resolutionCastAlternativeCostIds.remove(cardId);
    }

    /** {@code card}'s kicker, its own or perpetually granted ({@link GameData#kickerOf}), or null. */
    public static KickerEffect kicker(GameData gameData, Card card) {
        return gameData.kickerOf(card);
    }

    /**
     * Whether one of {@code card}'s casting costs is an "[A] or [B]" additional cost whose ways take objects (not a
     * life-or-mana choice): its caster chooses the way and names the objects it takes as the spell is cast
     * (CR 601.2b, 601.2h).
     */
    public static boolean hasObjectCostWays(Card card) {
        return card.getCastingCosts().stream()
                .anyMatch(cost -> cost instanceof AnyOfCost anyOf && !anyOf.isLifeOrMana());
    }

    /** {@code card}'s "[A] or [B]" additional cost when it is the only casting cost, else null. */
    private static AnyOfCost soleAnyOfCost(Card card) {
        List<CostEffect> costs = card.getCastingCosts();
        return costs.size() == 1 && costs.getFirst() instanceof AnyOfCost anyOf && !anyOf.isLifeOrMana()
                ? anyOf : null;
    }

    private static String kickerWords(KickerEffect kicker, String mana) {
        List<String> parts = new ArrayList<>();
        if (kicker.hasManaCost()) {
            parts.add(mana);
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
            case ChoiceContext.LibraryCastModeChoice choice ->
                    libraryChoiceHandlerService.handleLibraryCastModeChoice(gameData, player, paused.chosenLabel(),
                            choice, true);
            default -> throw new IllegalStateException("A mode choice that announces nothing: " + paused.modeChoice());
        }
    }
}
