package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Asks the caster of a cast whose {@link CastRequest} leaves steps open ({@link CastRequest#openSteps}) for each of
 * them, in the order a cast announces them (CR 601.2b, 601.2c): its face before the card moves (CR 712.8b), then its
 * modes, whether it pays its kicker and its buyback, how many times it pays its repeatable additional costs, its X,
 * how many Phyrexian mana symbols it pays with life, its targets, the card it reveals for an additional cost, and the
 * cards it exiles for delve once its total cost is known
 * (CR 702.66b). A step that doesn't apply to the face cast closes without
 * a question, and so does one with a single legal answer, other than a target. Each question offers only the legal
 * answers; the answer closes the step and the cast is made again with it ({@link CastSessionService}).
 */
@Component
public class CastAnnouncer {

    /** The payment step's answer that pays the total cost with the mana its caster now has. */
    public static final String PAY = "Pay";
    /** The payment step's answer that doesn't cast the spell. */
    public static final String DONT_PAY = "Don't cast it";
    /**
     * The modes step's answer that pays the optional additional cost whose payment makes the spell choose every mode,
     * and chooses them all ({@link #allModesCost}).
     */
    public static final String PAY_FOR_ALL_MODES = "Pay the additional cost and choose every mode";
    /** The modes step's answer that pays the spell's entwine cost and chooses every mode (CR 702.42a). */
    public static final String ENTWINE = "Pay entwine and choose every mode";
    /** The costs step's answer that pays an optional waterbend cost. */
    public static final String WATERBEND = "Waterbend";
    /** The costs step's answer that doesn't pay an optional waterbend cost. */
    public static final String DONT_WATERBEND = "Don't waterbend";
    /** The costs step's answer that declines an optional cost that chooses a creature type. */
    public static final String DONT_CHOOSE_TYPE = "Don't choose a creature type";

    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired @Lazy private CastPayability castPayability;
    @Autowired @Lazy private CastTargetSupport castTargetSupport;
    @Autowired @Lazy private AdditionalSpellCostService additionalSpellCostService;
    @Autowired @Lazy private CastingCostService castingCostService;
    @Autowired @Lazy private CastCosts castCosts;
    @Autowired @Lazy private PotentialManaService potentialManaService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.GameActionAvailabilityService
            gameActionAvailabilityService;
    @Autowired(required = false) @Lazy private ManaSpendRules manaSpendRules;
    @Autowired @Lazy private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired @Lazy private PredicateEvaluationService predicateEvaluationService;
    @Autowired @Lazy private AmountEvaluationService amountEvaluationService;
    @Autowired @Lazy private ConditionEvaluationService conditionEvaluationService;
    @Autowired @Lazy private ValidTargetService validTargetService;
    @Autowired @Lazy private PlayerInputService playerInputService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    @Autowired @Lazy private CastingPermissionService castingPermissionService;

    /**
     * Announces the face {@code card} is cast as, before it moves (CR 712.8b): of the faces the effect lets it be cast
     * as ({@link CastSource.ResolutionCast#faces}), those that are nonland spells that may be cast from where it is,
     * each judged by its own characteristics (CR 601.3, 712.8c, 716.3a). With one, the request casts it; with two,
     * its caster is asked and nothing is returned. A split card's half is a mode of its spell, so it is asked with
     * the modes ({@link #announceModes}), each half judged there by its own characteristics (CR 709.3a).
     *
     * @return the request with its face announced, or {@code null} when its caster is asked
     * @throws IllegalStateException when no face can be cast
     */
    public CastRequest announceFace(GameData gameData, Player player, Card card, CastRequest request,
                                    CastSource source) {
        if (!request.isOpen(CastStep.FACE)) {
            return request;
        }
        if (SplitCards.isSplitCard(card)) {
            return withFace(request, SpellFace.CARD);
        }
        CastSource.ResolutionCast resolution = source.resolution();
        Map<String, Integer> faces = new LinkedHashMap<>();
        for (SpellFace face : SpellFace.values()) {
            Card characteristics = characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && (resolution == null ? SpellFace.CASTABLE.contains(face) : resolution.allows(face))
                    && faceMayBeCast(gameData, player.getId(), characteristics, source.zone())) {
                faces.put("Cast " + characteristics.getName(), face.ordinal());
            }
        }
        if (faces.isEmpty()) {
            throw new IllegalStateException("No face of the card can be cast");
        }
        if (faces.size() == 1) {
            return withFace(request, SpellFace.values()[faces.values().iterator().next()]);
        }
        GameData.SpellCastReplay cast = new GameData.SpellCastReplay(player, request, card.getId(), null, null, null,
                source, null, false, null);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                new ChoiceContext.CastStepChoice(cast, CastStep.FACE, card, faces, List.of()),
                new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
        return null;
    }

    /**
     * Announces the face {@code card} is cast as by a cast its player begins (CR 601.2a, 712.8b, 716.3): of the faces
     * it may be cast as, those that are nonland spells nothing prohibits casting from {@code zone} and that
     * {@code timing} lets be cast now, each judged by its own characteristics (CR 601.3, 712.8c, 716.3a). With one, the
     * request casts it; with several, the cast stops and its caster is asked ({@link CastStepStop}). A split card's
     * half is a mode of its spell, asked with the modes (CR 709.3).
     *
     * @throws IllegalStateException when no face can be cast now
     */
    CastRequest announcePlayerFace(GameData gameData, UUID playerId, Card card, CastRequest request, Zone zone,
                                   Predicate<Card> timing) {
        if (!request.isOpen(CastStep.FACE)) {
            return request;
        }
        if (SplitCards.isSplitCard(card)) {
            return withFace(request, SpellFace.CARD);
        }
        Map<String, Integer> faces = new LinkedHashMap<>();
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && playerFaceMayBeCast(gameData, playerId, characteristics, zone)
                    && timing.test(characteristics)) {
                faces.put("Cast " + characteristics.getName(), face.ordinal());
            }
        }
        if (faces.isEmpty()) {
            throw new IllegalStateException("No face of the card can be cast now");
        }
        if (faces.size() == 1) {
            return withFace(request, SpellFace.values()[faces.values().iterator().next()]);
        }
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.FACE, card, faces, List.of()),
                        new ArrayList<>(faces.keySet()), "Choose which spell to cast.")));
    }

    /**
     * Whether {@code face}, the characteristics a spell is cast with, may be cast from {@code zone} by a cast its player
     * begins: no rule or effect prohibits it (CR 601.3: {@link CastingPermissionService#isSpellCastingAllowed}, a zone
     * restriction, its own "cast this spell only ..." restriction) and its additional costs that take objects or life
     * could be paid. Its timing is judged apart.
     */
    private boolean playerFaceMayBeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        return (zone == Zone.GRAVEYARD || !face.isCastOnlyFromGraveyard())
                && gameQueryService.canCastSpellFromZone(gameData, face, zone, playerId)
                && castingPermissionService.isSpellCastingAllowed(gameData, playerId, face)
                && castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, face)
                && additionalCostsPayable(gameData, playerId, face);
    }

    /**
     * Whether {@code face}, the characteristics a spell is cast with, may be cast from {@code zone} while an effect
     * resolves: nothing prohibits it ({@link CastingPermissionService#canCastDuringResolution(GameData, UUID, Card,
     * Zone)}, CR 601.3) and its additional costs that take objects or life could be paid.
     */
    private boolean faceMayBeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        return castingPermissionService.canCastDuringResolution(gameData, playerId, face, zone)
                && additionalCostsPayable(gameData, playerId, face);
    }

    /**
     * Whether {@code playerId} could pay each of {@code face}'s additional costs that takes objects or life, as a face
     * whose cost can't be paid can't be cast (CR 118.3, 601.2h): an "[A] or [B]" cost when a side could be paid, a
     * side of mana judged with the rest of the cast's mana as it is paid. Other costs are judged as the cast pays them.
     */
    private boolean additionalCostsPayable(GameData gameData, UUID playerId, Card face) {
        for (CostEffect cost : face.getCastingCosts()) {
            boolean payable = cost instanceof AnyOfCost anyOf
                    ? anyOf.alternatives().stream().anyMatch(side -> side instanceof PayManaCost
                    || costPayable(gameData, playerId, face, side))
                    : costPayable(gameData, playerId, face, cost);
            if (!payable) {
                return false;
            }
        }
        return true;
    }

    private boolean costPayable(GameData gameData, UUID playerId, Card face, CostEffect cost) {
        boolean judged = cost instanceof SacrificePermanentCost sacrifice ? !sacrifice.xForm()
                : asksPermanents(face, cost) || cost instanceof PayLifeCost || cost instanceof LandDropCost
                || cost instanceof DiscardRandomCardCost || cost instanceof DiscardCardTypeCost
                || cost instanceof BeholdAndExileCost || cost instanceof RevealCardFromHandCost
                || cost instanceof ExileCardsFromGraveyardCost exile && exile.exactCount()
                || cost instanceof CollectEvidenceCost || cost instanceof ForageCost
                || cost instanceof ChooseCreatureOrRevealCreatureCardCost
                || cost instanceof ChooseCreatureOrWarpedCardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost;
        return !judged || additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true);
    }

    /** {@code request} casting {@code face} of its card, the face step closed. */
    static CastRequest withFace(CastRequest request, SpellFace face) {
        CastRequest.Builder builder = request.answering(CastStep.FACE).toBuilder();
        switch (face) {
            case ADVENTURE -> builder.adventure(true);
            case BACK_FACE -> builder.xValue(1);
            case CARD, TRANSFORMED -> { }
            case FIRST_HALF, SECOND_HALF -> throw new IllegalArgumentException("A split card's half is a mode");
        }
        return builder.build();
    }

    /**
     * The characteristics {@code card} is cast with as {@code face}, or {@code null} when it has no such face: a split
     * card's half has that half's characteristics alone (CR 709.3b), and the card cast as itself both halves'
     * (CR 702.102b); a transforming double-faced card cast transformed its back face's (CR 712.8a).
     */
    public static Card characteristics(Card card, SpellFace face) {
        return switch (face) {
            case CARD -> card;
            case ADVENTURE -> CastingPermissionService.adventureSpellCharacteristics(card);
            case BACK_FACE -> CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            case FIRST_HALF -> splitHalf(card, 0);
            case SECOND_HALF -> splitHalf(card, 1);
            case TRANSFORMED -> transformedCharacteristics(card);
        };
    }

    /**
     * The characteristics {@code card} is cast with transformed, its back face up (CR 712.8a): the card's identity with
     * its back face's characteristics alone; {@code null} for a card that isn't a transforming double-faced card (a
     * modal double-faced card, an adventurer card, a single-faced card).
     */
    public static Card transformedCharacteristics(Card card) {
        Card backFace = card.getBackFaceCard();
        return backFace != null && !card.isModalDoubleFaced() && card.getCastingOption(AdventureCast.class).isEmpty()
                ? card.createRuntimeCopyWithFace(backFace) : null;
    }

    /**
     * The faces {@code card} may be cast as whose own characteristics {@code admits} (CR 709.3a, 712.8c, 716.3a): what
     * an effect that lets "a [kind of] spell" be cast offers.
     */
    public static Set<SpellFace> facesWhere(Card card, Predicate<Card> admits) {
        Set<SpellFace> faces = EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = characteristics(card, face);
            if (characteristics != null && admits.test(characteristics)) {
                faces.add(face);
            }
        }
        return faces;
    }

    private static Card splitHalf(Card card, int index) {
        if (!SplitCards.isSplitCard(card)) {
            return null;
        }
        Card half = card.createRuntimeCopy();
        half.applySplitHalf(card.getSplitHalves().get(index));
        return half;
    }

    /** The face the mode {@code modeIndex} of the split card {@code card} casts: a half, or both (fuse). */
    public static SpellFace splitFace(Card card, int modeIndex) {
        return modeIndex == 0 ? SpellFace.FIRST_HALF
                : modeIndex < card.getSplitHalves().size() ? SpellFace.SECOND_HALF : SpellFace.CARD;
    }

    /**
     * Announces the modes of the modal spell {@code face} (CR 601.2b, 700.2), the cast still in its first step: with
     * a single legal selection the request names it, else the cast stops to ask the first mode. A face that isn't
     * modal, or a modal double-faced card's back face (its X selects the face), closes the step. A kicker that changes
     * how many modes may be chosen ("if this spell was kicked, choose any number instead") is asked first, both being
     * part of the one announcement of CR 601.2b.
     *
     * @return the request with its modes announced
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when no mode can be chosen
     */
    CastRequest announceModes(GameData gameData, UUID playerId, Card physicalCard, Card face, CastRequest request) {
        if (!request.isOpen(CastStep.MODES)) {
            return request;
        }
        ChooseOneEffect modal = face == null ? null : modalOf(face);
        if (modal == null || face != physicalCard && physicalCard.isModalDoubleFaced()) {
            return request.answering(CastStep.MODES);
        }
        if (selectsFace(physicalCard)) {
            // Its face, announced already (CR 712.8b), is the mode: the front face casts the first.
            return withModes(request, modal, List.of(0));
        }
        ChooseOneEffect castModal = modalAsCast(gameData, face, modal, gameData.castSourceOf(playerId));
        if (request.isOpen(CastStep.KICKER) && CastPayability.kickerChangesModeCount(face)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (kicker != null && offersKicker(gameData, playerId, gameData.castingSourceZone(playerId), physicalCard,
                    face, kicker, paysManaCost(gameData, playerId, physicalCard))) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
        }
        ModeQuestion question = modeQuestion(gameData, playerId, physicalCard.getId(), face, modal, castModal,
                List.of(), request.kicked(), gameData.castSourceOf(playerId));
        if (question.offered().isEmpty()) {
            throw new IllegalStateException("No mode of the spell can be chosen");
        }
        Map<String, Integer> allModes = allModesAnswer(gameData, playerId, physicalCard.getId(), face, castModal,
                question, request.kicked());
        if (allModes.isEmpty() && question.offered().size() == 1 && !question.mayStop()
                && question.maximumChoices() == 1) {
            return withModes(request, castModal, List.copyOf(question.offered().values()));
        }
        throw new CastStepStop(request, cast -> askModes(gameData, cast, face, question, List.of(), allModes));
    }

    /**
     * The answer of the modes step that pays {@code face}'s optional additional cost whose payment makes it choose
     * every mode ({@link #allModesCost}), announced with the modes (CR 601.2b, 700.2): offered, beside the modes the
     * spell may choose without paying it ({@code question}), when every mode of {@code castModal} could be chosen and
     * its caster could pay the cost: a creature they control could get its counters, or their untapped creatures
     * have the total power teamwork asks. A spell with entwine is offered its entwine answer instead
     * ({@link #entwineAnswer}). Empty otherwise.
     */
    private Map<String, Integer> allModesAnswer(GameData gameData, UUID playerId, UUID cardId, Card face,
                                                ChooseOneEffect castModal, ModeQuestion question, boolean kicked) {
        EscalateCost escalate = escalateOf(face);
        if (escalate != null && escalate.kind() == EscalateCost.Kind.ENTWINE) {
            return entwineAnswer(gameData, playerId, cardId, face, castModal, escalate, kicked);
        }
        CostEffect cost = allModesCost(face);
        if (cost == null || question.offered().size() < castModal.options().size()) {
            return Map.of();
        }
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        boolean payable = cost instanceof TeamworkCost teamwork
                ? totalPower(gameData, candidates) >= teamwork.requiredPower()
                : !candidates.isEmpty();
        return payable ? Map.of(PAY_FOR_ALL_MODES, ChoiceContext.CastStepChoice.ALL_MODES) : Map.of();
    }

    /**
     * The answer of the modes step that pays {@code face}'s entwine cost and chooses every mode of {@code castModal}
     * instead of the number specified (CR 702.42a), announced with the modes (CR 601.2b): offered when the spell has
     * more modes than it must choose, every mode chosen together has a legal set of targets (CR 601.2c), and its
     * caster could pay entwine beside the rest of the cast ({@link #escalatePayable}, CR 601.2h). Empty otherwise.
     */
    private Map<String, Integer> entwineAnswer(GameData gameData, UUID playerId, UUID cardId, Card face,
                                               ChooseOneEffect castModal, EscalateCost entwine, boolean kicked) {
        int every = castModal.options().size();
        if (every <= castModal.choicesRequired()
                || !escalatePayable(gameData, playerId, cardId, face, gameData.castSourceOf(playerId), castModal,
                entwine, every)) {
            return Map.of();
        }
        List<Integer> allButLast = new ArrayList<>();
        for (int i = 0; i < every - 1; i++) {
            allButLast.add(i);
        }
        boolean legal = exileFreeCastQueueSupport.legalNextModeIndices(gameData, face.createRuntimeCopy(), playerId,
                castModal, allButLast, every, kicked).contains(every - 1);
        return legal ? Map.of(ENTWINE, ChoiceContext.CastStepChoice.ALL_MODES) : Map.of();
    }

    /** {@code face}'s escalate or entwine cost, or {@code null}. */
    static EscalateCost escalateOf(Card face) {
        return face.getCastingCosts().stream()
                .filter(EscalateCost.class::isInstance)
                .map(EscalateCost.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * Whether the caster {@code playerId} could pay {@code escalate}, the escalate or entwine cost of {@code face}
     * whose card is {@code cardId}, cast from {@code source}, for {@code modes} modes of {@code modal}, beside the
     * rest of the cast (CR 601.2h, 702.42a, 702.120a): its mana with the mana cost or the price the cast pays instead, with the
     * cost changes that apply, from the mana window (a cast without paying its mana cost still pays it, an additional
     * cost, CR 118.9d); a card of their hand, the card cast aside, to discard for each payment; or the untapped
     * permanents to tap, or the permanents to sacrifice, each payment takes.
     */
    private boolean escalatePayable(GameData gameData, UUID playerId, UUID cardId, Card face, CastSource source,
                                    ChooseOneEffect modal, EscalateCost escalate, int modes) {
        int payments = escalate.payments(modes, modal.choicesRequired());
        if (payments == 0) {
            return true;
        }
        if (escalate.manaCost() != null) {
            String price = source != null && source.resolution() != null
                    && source.resolution().replacementManaCost() != null
                    ? source.resolution().replacementManaCost()
                    : paysManaCost(gameData, cardId, source) ? gameData.baseManaCostOf(face) : "";
            String cost = (price == null ? "" : price.replace("{X}", "")) + escalate.manaCost().repeat(payments);
            int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, 0,
                    source == null ? Zone.HAND : source.zone());
            ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
            return new ManaCost(cost).canPay(potential, spendContext(gameData, playerId, potential, face,
                    source == null ? null : source.resolution()), 0, modifier);
        }
        if (escalate.discards()) {
            return additionalSpellCostService.costCardCandidates(gameData, playerId, cardId,
                    escalate.perModeCost()).size() >= payments;
        }
        return additionalSpellCostService.costPermanentCandidates(gameData, playerId, escalate.perModeCost()).size()
                >= escalate.permanentsPerPayment() * payments;
    }

    /**
     * {@code face}'s optional additional cost whose payment makes its spell choose every mode ("you may blight 2 ...
     * If this spell's additional cost was paid, choose both instead", Pyrrhic Strike; a teamwork cost that does the
     * same), or {@code null}: its caster announces it with the modes, before the costs step names its objects.
     */
    static CostEffect allModesCost(Card face) {
        ChooseOneEffect modal = modalOf(face);
        if (modal == null || !modal.allModesWhenOptionalCostPaid()) {
            return null;
        }
        return face.getCastingCosts().stream()
                .filter(cost -> cost instanceof PutCounterOnControlledCreatureCost counters && counters.optional()
                        || cost instanceof TeamworkCost)
                .findFirst().orElse(null);
    }

    /**
     * Whether the cast {@code request} of {@code face} chose every mode of its modal spell, as it does when it pays the
     * cost {@link #allModesCost} names.
     */
    private static boolean choosesEveryMode(Card face, CastRequest request) {
        ChooseOneEffect modal = modalOf(face);
        return modal != null && modal.decodeModeIndices(request.xValue()).size() == modal.options().size();
    }

    /**
     * {@code cast}'s request with every mode of {@code face}'s modal spell chosen, the modes step closed: the answer
     * that pays its optional cost whose payment chooses every mode ({@link #allModesCost}).
     */
    CastRequest withAllModes(GameData gameData, GameData.SpellCastReplay cast, Card face) {
        ChooseOneEffect castModal = modalAsCast(gameData, face, modalOf(face), cast.castSource());
        List<Integer> every = new ArrayList<>();
        for (int i = 0; i < castModal.options().size(); i++) {
            every.add(i);
        }
        return withModes(cast.request(), castModal, every);
    }

    /** The total power of the permanents {@code permanentIds}. */
    private int totalPower(GameData gameData, List<UUID> permanentIds) {
        int total = 0;
        for (UUID id : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                total += gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        return total;
    }

    /**
     * Asks the next mode of the cast {@code cast} of {@code face} after {@code chosen}, or, when its caster stopped
     * ({@code finished}) or none is left to choose, closes the step with the modes chosen.
     *
     * @return the request with its modes announced, or {@code null} when its caster is asked
     * @throws IllegalStateException when the modes chosen are too few and no other can be chosen
     */
    CastRequest nextMode(GameData gameData, GameData.SpellCastReplay cast, Card face, List<Integer> chosen,
                         boolean finished) {
        ChooseOneEffect modal = modalOf(face);
        ChooseOneEffect castModal = modalAsCast(gameData, face, modal, cast.castSource());
        ModeQuestion question = modeQuestion(gameData, cast.player().getId(), cast.castCardId(), face, modal,
                castModal, chosen, cast.request().kicked(), cast.castSource());
        if (finished || chosen.size() >= question.maximumChoices() || question.offered().isEmpty()) {
            if (!question.mayStop()) {
                throw new IllegalStateException("Too few modes of the spell can be chosen");
            }
            return withModes(cast.request(), castModal, chosen);
        }
        askModes(gameData, cast, face, question, chosen, Map.of());
        return null;
    }

    /**
     * {@code request} with the modes {@code chosen} of {@code modal}, the modes step closed, encoded by the modes the
     * spell prints, as a hand cast encodes them: a spell that may choose more modes only when kicked names its one
     * mode as a selection of its modes, not by its index.
     */
    static CastRequest withModes(CastRequest request, ChooseOneEffect modal, List<Integer> chosen) {
        int[] indices = chosen.stream().mapToInt(Integer::intValue).toArray();
        int encoding = modal.modesMayRepeat() ? modal.encodeRepeatedSelection(indices)
                : ChooseOneEffect.encodeModeSelection(modal, indices);
        return request.answering(CastStep.MODES).toBuilder().xValue(encoding).build();
    }

    private void askModes(GameData gameData, GameData.SpellCastReplay cast, Card face, ModeQuestion question,
                          List<Integer> chosen, Map<String, Integer> allModes) {
        Map<String, Integer> answers = new LinkedHashMap<>(question.offered());
        answers.putAll(allModes);
        if (question.mayStop()) {
            answers.put(ChooseOneEffect.FINISH_MODE_SELECTION, ChoiceContext.CastStepChoice.FINISH_MODES);
        }
        String prompt = question.maximumChoices() > 1
                ? face.getName() + " - Choose modes, or Done." : face.getName() + " - Choose one.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(cast.player().getId(), null,
                null, new ChoiceContext.CastStepChoice(cast, CastStep.MODES, face, answers, chosen),
                new ArrayList<>(answers.keySet()), prompt));
    }

    /**
     * The modes the cast from {@code source} may choose next after {@code chosen}, by label, and whether it may stop
     * choosing: how many modes it chooses comes from {@code ExileFreeCastQueueSupport.modeCount}, and up to as many
     * more as {@code castModal}, the modal as the cast reads it ({@link #modalAsCast}), adds; which modes are legal
     * from {@code ExileFreeCastQueueSupport.legalNextModeIndices} (each needs a legal target, CR 601.2c). A split
     * card's half is offered as {@link #splitHalfMayBeCast} judges it.
     */
    private ModeQuestion modeQuestion(GameData gameData, UUID playerId, UUID cardId, Card face,
                                      ChooseOneEffect modal, ChooseOneEffect castModal, List<Integer> chosen,
                                      boolean kicked, CastSource source) {
        ExileFreeCastQueueSupport.ModeCount printed = exileFreeCastQueueSupport.modeCount(gameData, playerId, face,
                cardId, modal, kicked);
        if (printed == null) {
            throw new IllegalStateException("The spell's modes can't be chosen");
        }
        ExileFreeCastQueueSupport.ModeCount count = castModal == modal ? printed
                : new ExileFreeCastQueueSupport.ModeCount(printed.modeChoice(), Math.min(modal.options().size(),
                printed.maximumChoices() + castModal.choicesMax() - modal.choicesMax()), printed.requiredOrAllModes());
        EscalateCost escalate = escalateOf(face);
        if (escalate != null && escalate.kind() == EscalateCost.Kind.ENTWINE) {
            // Every mode is chosen only by the entwine answer (entwineAnswer, CR 702.42a).
            count = new ExileFreeCastQueueSupport.ModeCount(count.modeChoice(),
                    count.modeChoice().choicesRequired(), false);
        } else if (escalate != null) {
            // A mode beyond the first only while its caster could pay one more escalate payment (CR 702.120a).
            int most = Math.max(count.modeChoice().choicesRequired(), 1);
            while (most < castModal.choicesMax()
                    && escalatePayable(gameData, playerId, cardId, face, source, castModal, escalate, most + 1)) {
                most++;
            }
            count = new ExileFreeCastQueueSupport.ModeCount(count.modeChoice(), most, false);
        }
        Card copy = face.createRuntimeCopy();
        List<Integer> legal = SplitCards.isSplitCard(face)
                ? exileFreeCastQueueSupport.legalNextModeIndices(gameData, copy, playerId, count.modeChoice(), chosen,
                count.maximumChoices(), kicked,
                modeIndex -> splitHalfMayBeCast(gameData, playerId, face, modeIndex, source))
                : exileFreeCastQueueSupport.legalNextModeIndices(gameData, copy, playerId, count.modeChoice(), chosen,
                count.maximumChoices(), kicked);
        Map<String, Integer> offered = new LinkedHashMap<>();
        for (int modeIndex : legal) {
            offered.put(modal.options().get(modeIndex).label(), modeIndex);
        }
        int size = chosen.size();
        boolean mayStop = size >= count.modeChoice().choicesRequired() && (!count.requiredOrAllModes()
                || size == count.modeChoice().choicesRequired() || size >= count.maximumChoices());
        return new ModeQuestion(offered, count.maximumChoices(), mayStop);
    }

    /**
     * Whether the mode {@code modeIndex} of the split card {@code card} may be cast from {@code source}: the half it
     * casts, judged alone (CR 709.3a), is one the effect lets the card be cast as and may be cast from there; both
     * halves together only from its caster's own hand, by a card with fuse (CR 702.102a). A cast an effect makes while
     * it resolves is offered only a half its caster could pay for ({@link #resolutionHalfPayable}), so the choice of
     * half doesn't lead to a cast that can't be made.
     */
    private boolean splitHalfMayBeCast(GameData gameData, UUID playerId, Card card, int modeIndex,
                                       CastSource source) {
        SpellFace face = splitFace(card, modeIndex);
        CastSource.ResolutionCast resolution = source == null ? null : source.resolution();
        if (resolution != null && !resolution.allows(face)) {
            return false;
        }
        if (face == SpellFace.CARD && !(card.hasKeyword(Keyword.FUSE) && source instanceof CastSource.Hand hand
                && playerId.equals(hand.ownerId()))) {
            return false;
        }
        Card characteristics = characteristics(card, face);
        Zone zone = source == null ? Zone.HAND : source.zone();
        return characteristics != null && faceMayBeCast(gameData, playerId, characteristics, zone)
                && (resolution == null
                || resolutionHalfPayable(gameData, playerId, characteristics, zone, resolution));
    }

    /**
     * Whether {@code playerId} could pay for {@code half}, cast from {@code zone} by {@code resolution}, with the mana
     * in their pool and the mana their permanents can make, X counting as 0 (CR 709.3b, 601.2h): the price the effect
     * sets, or else the half's mana cost or an alternative cost a permanent offers instead (CR 118.9), with its cost
     * increases and reductions (CR 601.2f), or the life equal to its mana value the effect or an exile permission lets
     * it pay instead (CR 119.4).
     */
    private boolean resolutionHalfPayable(GameData gameData, UUID playerId, Card half, Zone zone,
                                          CastSource.ResolutionCast resolution) {
        String price = resolution.replacementManaCost();
        // Only the half is evaluated (CR 709.3a): life equal to its own mana value.
        CastSource source = gameData.castSourceOf(playerId);
        if (price == null && (resolution.paysLifeEqualToManaValue() || source instanceof CastSource.Exile exile
                && spellCastingService.exileLifePermission(gameData, playerId, exile.cardId()))
                && castingCostService.canPayLifeEqualToManaValue(gameData, playerId, half)) {
            return true;
        }
        String cost = price != null ? price : gameData.baseManaCostOf(half);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, half, 0, zone);
        if ((cost == null || cost.isBlank()) && modifier <= 0) {
            return true;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(cost == null || cost.isBlank() ? "{0}" : cost).canPay(potential,
                spendContext(gameData, playerId, potential, half, resolution), 0, modifier)
                || price == null && offersAlternativeCost(gameData, playerId, half,
                zone);
    }

    private record ModeQuestion(Map<String, Integer> offered, int maximumChoices, boolean mayStop) {
    }

    /**
     * {@code modal} as the cast from {@code source} chooses its modes: with one more mode when a permission to cast it
     * from outside the game gives one (Your Wish Is My Command), as the cast itself reads it
     * ({@link SpellCastingService#withAdditionalMode}), so the modes chosen are encoded as it decodes them.
     */
    private static ChooseOneEffect modalAsCast(GameData gameData, Card face, ChooseOneEffect modal,
                                               CastSource source) {
        // A split card's halves are no modes of a modal spell (CR 709.3), nor a modal double-faced card's faces
        // (CR 712.8b).
        return source instanceof CastSource.OutsideGame outside && !SplitCards.isSplitCard(face) && !selectsFace(face)
                && gameData.mayChooseAdditionalModeFromOutsideGame(outside.cardId())
                ? SpellCastingService.withAdditionalMode(modal) : modal;
    }

    /**
     * The mode selection the targets of a division in {@code modal}'s modes are judged by (CR 601.2d): of the modes
     * {@code encoding} selects, the one that divides, alone, as though it were the only mode chosen, so the other
     * modes' target groups don't judge them; {@code encoding} itself when it selects one mode, or a selection that
     * can't name one mode alone (a budget, or modes that may repeat).
     */
    private static int dividingModeSelection(ChooseOneEffect modal, int encoding) {
        if (modal.isBudgeted() || modal.modesMayRepeat() || !modal.variableModeCount() && modal.choicesRequired() == 1) {
            return encoding;
        }
        List<Integer> chosen;
        try {
            chosen = modal.decodeModeIndices(encoding);
        } catch (IllegalStateException ex) {
            return encoding;
        }
        List<Integer> dividing = chosen.stream()
                .filter(mode -> modal.options().get(mode).effectsForSelection().stream()
                        .anyMatch(CastAnnouncer::divides))
                .toList();
        return chosen.size() > 1 && dividing.size() == 1
                ? ChooseOneEffect.encodeModeSelection(1, modal.options().size(), new int[] {dividing.getFirst()})
                : encoding;
    }

    /**
     * Whether {@code card} is a modal double-faced card whose spell chooses the face it is cast as by a mode: the first
     * mode casts its front face, the second its back face (CR 712.8b). The cast session announces that face in its
     * face step, each judged alone (CR 712.8c), and never asks the mode.
     */
    public static boolean selectsFace(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal);
    }

    /** The modal of {@code face} its caster chooses modes from as it is cast, or {@code null}. */
    static ChooseOneEffect modalOf(Card face) {
        return face.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * The least X a resolution cast's price may be announced with: the price's own "X can't be 0" (a suspend X cost
     * paid for The Face of Boe); 0 for a player's own cast.
     */
    private static int priceMinimumX(GameData gameData) {
        CastSource.ResolutionCast resolution = gameData.castSource == null ? null : gameData.castSource.resolution();
        return resolution == null ? 0 : resolution.priceMinimumX();
    }

    /**
     * Announces whether the spell pays its kicker and its buyback, its X, how many of its Phyrexian mana symbols it
     * pays with life and its targets (CR 601.2b, 601.2c), once the cost it pays is known. Does nothing when none is
     * open; otherwise the cast stops, to ask the first that has a choice to make, or, when none has, to be made again
     * with each closed.
     *
     * @param faceDown     whether the card is cast face down, without its kicker
     * @param paysManaCost whether the cast pays {@code face}'s mana cost: its X and how its Phyrexian mana symbols
     *                     are paid are announced then (CR 107.3b, 601.2b); a kicker or a buyback is announced either
     *                     way, an additional cost (CR 702.27a, 702.33a)
     * @param xPrice       the price that includes {X} a resolution cast pays instead of the mana cost (a miracle,
     *                     madness or suspend cost), whose X is announced instead (CR 107.3b, 601.2b); {@code null} for
     *                     none
     * @throws CastStepStop whenever a step was open
     * @throws IllegalStateException when the spell has no legal target
     */
    void announceCosts(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                       CastRequest request, boolean faceDown, boolean paysManaCost, String xPrice) {
        if (!request.isOpen(CastStep.COST_WAY) && !request.isOpen(CastStep.KICKER)
                && !request.isOpen(CastStep.BUYBACK) && !request.isOpen(CastStep.REPEATS)
                && !request.isOpen(CastStep.X) && !request.isOpen(CastStep.PHYREXIAN)
                && !request.isOpen(CastStep.TARGETS) && !request.isOpen(CastStep.COSTS)
                && !request.isOpen(CastStep.REVEAL) && !request.isOpen(CastStep.DELVE)
                && !request.isOpen(CastStep.CONVOKE)) {
            return;
        }
        if (request.isOpen(CastStep.COST_WAY)) {
            request = announceCostWays(gameData, playerId, zone, physicalCard, face, request);
        }
        if (request.isOpen(CastStep.KICKER)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (!faceDown && kicker != null
                    && offersKicker(gameData, playerId, zone, physicalCard, face, kicker, paysManaCost)) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
        }
        if (request.isOpen(CastStep.BUYBACK)) {
            BuybackEffect buyback = CastCosts.buybackOf(face);
            if (!faceDown && buyback != null && !request.buyback()
                    && offersBuyback(gameData, playerId, zone, physicalCard, face, buyback, request.kicked())) {
                askBuyback(gameData, playerId, face, buyback, request);
            }
            request = request.answering(CastStep.BUYBACK);
        }
        if (request.isOpen(CastStep.REPEATS)) {
            RepeatQuestion repeat = repeatQuestion(gameData, playerId, zone, physicalCard.getId(), face, request,
                    gameData.castSourceOf(playerId), List.of());
            if (repeat.answered() == null) {
                CastRequest asked = request;
                throw new CastStepStop(asked, cast -> askRepeat(gameData, cast, face, repeat));
            }
            request = repeat.answered();
        }
        if (request.isOpen(CastStep.X)) {
            ManaCost manaCost = gameData.manaCostOf(face);
            // A modal spell's X, and a modal double-faced card's back face's, is announced beside the X that
            // selects its modes or its face.
            boolean modalX = modalOf(face) != null || physicalCard.isModalDoubleFaced() && face != physicalCard;
            boolean paysOwnX = paysManaCost && manaCost != null && manaCost.hasX();
            String xCost = paysOwnX ? gameData.baseManaCostOf(face) : xPrice;
            // An X only in an additional cost ("pay X life") is announced whatever pays the mana cost (CR 107.3a);
            // one also in a mana cost that isn't paid is 0 (CR 107.3b).
            XBounds costX = additionalCostX(gameData, playerId, physicalCard, face);
            boolean asksCostX = xCost == null && costX != null && (manaCost == null || !manaCost.hasX());
            // A kicker with {X} has its X announced when it is paid, whatever pays the mana cost (CR 107.3a).
            KickerEffect xKicker = xCost == null && request.kicked() ? kickerWithX(gameData, face) : null;
            if (xCost != null || asksCostX || xKicker != null) {
                int minimum = Math.max(0, Math.max(face.getMinimumXValue(),
                        xCost == null || paysOwnX ? 0 : priceMinimumX(gameData)));
                int maximum = Math.min(xTargetCardCap(gameData, playerId, face), xValueCap(gameData, playerId, face));
                if (xCost != null) {
                    maximum = Math.min(maximum, maxX(gameData, playerId, zone, physicalCard, face, xCost,
                            request.kicked(), request.repeatedAdditionalCosts()));
                }
                if (xKicker != null) {
                    maximum = Math.min(maximum, kickerMaxX(gameData, playerId, zone, physicalCard, face, xKicker,
                            request.repeatedAdditionalCosts()));
                }
                if (costX != null) {
                    minimum = Math.max(minimum, costX.minimum());
                    maximum = Math.min(maximum, costX.maximum());
                }
                maximum = Math.min(maximum, waterbendXCap(gameData, playerId, physicalCard, face, request,
                        paysManaCost, xPrice));
                maximum = Math.min(maximum, exactlyXDivisionCap(gameData, playerId, face, request.kicked()));
                if (maximum > minimum) {
                    CastRequest asked = request;
                    int least = minimum;
                    int most = maximum;
                    boolean lifeX = costX != null && costX.life();
                    String xMana = xCost != null ? xCost : xKicker != null ? xKicker.cost() : null;
                    Map<String, Integer> answers = Map.of(ChoiceContext.CastStepChoice.MODAL_X, modalX ? 1 : 0);
                    throw new CastStepStop(asked, cast -> interactionHandlerRegistry.begin(gameData,
                            new PendingInteraction.XValueChoice(playerId, least, most,
                                    GameText.builder().text("Choose a value for X to cast ")
                                            .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                                    GameText.of(FaceDownVisibility.ref(gameData, face)),
                                    xMana != null, xMana, null, null, lifeX, null,
                                    new ChoiceContext.CastStepChoice(cast, CastStep.X, face, answers, List.of()))));
                }
                request = withX(request, minimum, modalX);
            } else {
                request = request.answering(CastStep.X);
            }
        }
        if (request.isOpen(CastStep.PHYREXIAN)) {
            request = announcePhyrexian(gameData, playerId, face, request, paysManaCost);
        }
        if (request.isOpen(CastStep.TARGETS)) {
            Card prepared = face.createRuntimeCopy();
            if (paymentsBuyTargets(face)) {
                prepared.setTargetGroupCount(0, 1 + request.repeatedAdditionalCosts().size());
            }
            List<CardEffect> effects = new ArrayList<>(prepared.getCastingCostsAndSpellEffects());
            int xValue = request.xValue();
            ChooseOneEffect printedModal = modalOf(face);
            boolean modal = printedModal != null;
            if (modal) {
                ChooseOneEffect castModal = modalAsCast(gameData, face, printedModal, gameData.castSourceOf(playerId));
                if (castModal != printedModal && effects.contains(printedModal)) {
                    effects.set(effects.indexOf(printedModal), castModal);
                }
                additionalSpellCostService.extractAndRemove(gameData, playerId, prepared, effects, false);
                // Where it is cast from, a split card cast from its caster's hand fused, comes from the cast source.
                xValue = spellCastingService.prepareModalSpellCast(gameData, playerId, prepared, effects,
                        request.xValue(), null, request.kicked());
            }
            // A kicked spell may divide instead (Fight with Fire), so the division is read from the effects as cast:
            // a modal spell's from the modes it chooses (Fire // Ice's Fire), however many.
            List<CardEffect> asCast = EffectResolution.resolveEffects(effects, request.kicked(), null);
            CardEffect division = sessionDivision(prepared, asCast);
            if (division == null && EffectResolution.needsDamageDistribution(asCast)) {
                // One amount map can't carry two divisions, nor a division the steps can't name targets for: the cast
                // fails as one that can't be made, and the effect's "if you don't" follows.
                throw new IllegalStateException("The cast session can't announce the division of "
                        + face.getName() + " (CR 601.2d)");
            }
            if (division != null) {
                if (request.damageAssignments() == null) {
                    // A modal spell's targets are judged by the modes chosen, which its request's X encodes, its
                    // division's by its dividing mode alone; its own X, beside them, is what it divides (Shatterskull
                    // Smashing).
                    announceDivision(gameData, playerId, face, prepared, effects, asCast, division, request,
                            modal && request.modalXValue() != null ? request.modalXValue() : xValue,
                            modal ? dividingModeSelection(printedModal, request.xValue()) : xValue);
                }
                if (divisionBesideOtherTargets(prepared, division)) {
                    // The targets its other target groups take are chosen with the division's, judged with them
                    // (CR 601.2c): Fiery Justice's opponent, Magma Opus's two permanents to tap.
                    askTargetsBesideDivision(gameData, playerId, face, prepared, effects, division, request,
                            xValue);
                }
            } else if (needsTarget(prepared, effects)) {
                List<UUID> candidates = castTargetSupport.firstSlotCandidates(gameData, prepared, effects,
                        playerId, xValue);
                if (candidates.isEmpty() && choosesUpToZeroTargets(prepared, xValue)) {
                    // "Up to N targets" with nothing to target is cast with none, unasked (CR 601.2c).
                    throw new CastStepStop(request.answering(CastStep.TARGETS), null);
                }
                if (!candidates.isEmpty() && candidates.stream().allMatch(id -> inAGraveyard(gameData, id))
                        && spellCastingService.choosesGraveyardTargetsAsCast(gameData, playerId, prepared, effects,
                        xValue)) {
                    // Graveyard cards whose number is chosen as it is cast ("X target creature cards") are asked
                    // together by the cast itself before it is paid for (CR 601.2c, 601.2h).
                    throw new CastStepStop(request.answering(CastStep.TARGETS), null);
                }
                // A modal spell's targets are judged by the modes chosen, which its request's X encodes.
                // A spell that targets exactly X needs X legal targets, X announced by now (CR 601.2c).
                boolean hasLegalTargets = paymentsSetTargets(prepared)
                        ? legalTargetCount(gameData, playerId, prepared, xValue, request.kicked()) >= xValue
                        : prepared.getMaxTargets() > 1
                        ? castTargetSupport.hasLegalTargetSet(gameData, prepared, playerId,
                        modal ? request.xValue() : null)
                        : !candidates.isEmpty();
                if (!hasLegalTargets) {
                    throw new IllegalStateException("The spell has no legal target");
                }
                int targetX = xValue;
                throw new CastStepStop(request, cast -> castTargetSupport.begin(gameData, playerId,
                        new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, targetX,
                        cast.request().kicked(), candidates, "Choose a target for " + face.getName() + "."));
            }
            request = request.answering(CastStep.TARGETS);
        }
        if (request.isOpen(CastStep.COSTS)) {
            request = announceCostObjects(gameData, playerId, zone, physicalCard, face, request, paysManaCost, xPrice);
        }
        if (request.isOpen(CastStep.REVEAL)) {
            request = announceReveal(gameData, playerId, face, request);
        }
        if (request.isOpen(CastStep.DELVE)) {
            request = announceDelve(gameData, playerId, zone, physicalCard, face, request, paysManaCost, xPrice);
        }
        if (request.isOpen(CastStep.CONVOKE)) {
            request = announceConvoke(gameData, playerId, zone, physicalCard, face, request, faceDown, paysManaCost,
                    xPrice);
        }
        throw new CastStepStop(request, null);
    }

    /**
     * The next question of the repeats step for the cast of {@code face} from {@code zone} by {@code source}
     * ({@link CastStep#REPEATS}, CR 601.2b): how many times its caster pays the payment option of its repeatable
     * additional cost after the {@code counts} already announced, one count for each option in order. An option its
     * caster's mana couldn't pay even once, with the mana the cast pays besides (CR 601.2h), is announced 0 times
     * unasked; when no option is left to ask, the request is returned with the payments announced
     * ({@link #withRepeats}).
     */
    private RepeatQuestion repeatQuestion(GameData gameData, UUID playerId, Zone zone, UUID physicalCardId,
                                          Card face, CastRequest request, CastSource source, List<Integer> counts) {
        RepeatableAdditionalManaCost repeatable = additionalSpellCostService.peek(gameData, playerId, face)
                .repeatableManaCost();
        if (repeatable == null) {
            return new RepeatQuestion(request.answering(CastStep.REPEATS), List.of(), -1, 0);
        }
        List<Integer> announced = new ArrayList<>(counts);
        List<RepeatableAdditionalManaCost.PaymentOption> options = repeatable.paymentOptions();
        while (announced.size() < options.size()) {
            int option = announced.size();
            int most = mostRepeats(gameData, playerId, zone, physicalCardId, face, request, source, repeatable,
                    announced);
            if (most > 0) {
                return new RepeatQuestion(null, List.copyOf(announced), option, most);
            }
            announced.add(0);
        }
        return new RepeatQuestion(withRepeats(request, face, repeatable, announced), announced, -1, 0);
    }

    /**
     * Asks the next count {@code question} holds of the repeats step of {@code cast}: whether to pay an option that may
     * be paid once, or how many times to pay one that may be paid more.
     */
    private void askRepeat(GameData gameData, GameData.SpellCastReplay cast, Card face, RepeatQuestion question) {
        UUID playerId = cast.player().getId();
        RepeatableAdditionalManaCost.PaymentOption option = additionalSpellCostService
                .peek(gameData, playerId, face).repeatableManaCost().paymentOptions().get(question.option());
        ChoiceContext.CastStepChoice context = new ChoiceContext.CastStepChoice(cast, CastStep.REPEATS, face,
                Map.of(), question.counts());
        if (option.maxPayments() == 1) {
            Map<String, Integer> answers = new LinkedHashMap<>();
            answers.put("Pay " + option.manaCost(), 1);
            answers.put("Don't pay " + option.manaCost(), 0);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                    new ChoiceContext.CastStepChoice(cast, CastStep.REPEATS, face, answers, question.counts()),
                    new ArrayList<>(answers.keySet()),
                    "Pay the additional cost " + option.manaCost() + " for " + face.getName() + "?"));
            return;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.XValueChoice.forCastStep(playerId, 0,
                question.most(),
                GameText.builder().text("Choose how many times to pay " + option.manaCost() + " for ")
                        .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                GameText.of(FaceDownVisibility.ref(gameData, face)), option.manaCost(), context));
    }

    /**
     * Takes {@code count}, the times its caster pays the option of {@code cast}'s repeatable additional cost the step
     * {@code context} asked, and asks the next option, or closes the step.
     *
     * @return the request with every option's payments announced, or {@code null} when its caster is asked
     */
    CastRequest nextRepeat(GameData gameData, ChoiceContext.CastStepChoice context, int count) {
        GameData.SpellCastReplay cast = context.cast();
        List<Integer> counts = new ArrayList<>(context.chosenModes());
        counts.add(count);
        CastSource source = cast.castSource();
        RepeatQuestion question = repeatQuestion(gameData, cast.player().getId(),
                source == null ? Zone.HAND : source.zone(), cast.castCardId(), context.face(), cast.request(),
                source, counts);
        if (question.answered() != null) {
            return question.answered();
        }
        askRepeat(gameData, cast, context.face(), question);
        return null;
    }

    /**
     * The most times the option after {@code counts} of {@code repeatable} may be paid: as often as the option lets,
     * and as its caster's mana and mana abilities could pay for it, beside the mana the cast pays otherwise and the
     * options already announced (CR 601.2h); for a spell whose number of targets the payments set, or that each
     * payment buys one more target ({@link #paymentsBuyTargets}), no more than it has legal targets for (CR 601.2c).
     */
    private int mostRepeats(GameData gameData, UUID playerId, Zone zone, UUID physicalCardId, Card face,
                            CastRequest request, CastSource source, RepeatableAdditionalManaCost repeatable,
                            List<Integer> counts) {
        List<RepeatableAdditionalManaCost.PaymentOption> options = repeatable.paymentOptions();
        RepeatableAdditionalManaCost.PaymentOption option = options.get(counts.size());
        StringBuilder paid = new StringBuilder(paidMana(gameData, face, request, source, physicalCardId));
        int earlier = 0;
        for (int i = 0; i < counts.size(); i++) {
            paid.append(options.get(i).manaCost().repeat(counts.get(i)));
            earlier += counts.get(i);
        }
        int most = Math.min(option.maxPayments(), MOST_REPEATS);
        if (paymentsSetTargets(face) || paymentsBuyTargets(face)) {
            most = Math.min(most, legalTargetCount(gameData, playerId, face, MOST_REPEATS, request.kicked()) - 1
                    - earlier);
        }
        most = Math.min(most, cardsForRepeats(gameData, playerId, physicalCardId, face) - earlier);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, 0, zone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        var context = spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution());
        int payable = 0;
        while (payable < most) {
            String cost = paid + option.manaCost().repeat(payable + 1);
            if (!new ManaCost(cost.isEmpty() ? "{0}" : cost).canPay(potential, context, 0, modifier)) {
                break;
            }
            payable++;
        }
        return payable;
    }

    /**
     * How many payments of {@code face}'s repeatable additional costs the cards they take could pay: its caster's
     * graveyard cards, or hand cards, the card cast aside, over the cards each payment exiles or discards (squad,
     * CR 702.157a); unbounded when no payment takes cards.
     */
    private static int cardsForRepeats(GameData gameData, UUID playerId, UUID physicalCardId, Card face) {
        int most = MOST_REPEATS;
        for (CostEffect cost : face.getCastingCosts()) {
            if (cost instanceof RepeatableAdditionalManaCost repeatable) {
                most = Math.min(most, cardsPerPayment(gameData.playerGraveyards, playerId, physicalCardId,
                        repeatable.repeatedGraveyardCardCount()));
                most = Math.min(most, cardsPerPayment(gameData.playerHands, playerId, physicalCardId,
                        repeatable.repeatedHandCardCount()));
            }
        }
        return most;
    }

    private static int cardsPerPayment(Map<UUID, List<Card>> zone, UUID playerId, UUID physicalCardId, int perPayment) {
        if (perPayment <= 0) {
            return MOST_REPEATS;
        }
        long cards = zone.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(physicalCardId)).count();
        return (int) (cards / perPayment);
    }

    /** How many objects and players {@code face}, cast with {@code xValue}, could choose as its targets. */
    private int legalTargetCount(GameData gameData, UUID playerId, Card face, int xValue, boolean kicked) {
        var valid = validTargetService.computeValidTargetsForSpell(gameData, face, playerId, List.of(), xValue,
                kicked);
        return gameQueryService.choosablePermanentIds(gameData, valid.validPermanentIds()).size()
                + valid.validPlayerIds().size();
    }

    /** The most times one option of a repeatable additional cost is asked to be paid. */
    private static final int MOST_REPEATS = 20;

    /**
     * The mana the cast of {@code face} from {@code source} pays besides its repeatable additional cost, its X 0: its
     * mana cost, or the price the effect sets, and its kicker when it is kicked.
     */
    private static String paidMana(GameData gameData, Card face, CastRequest request, CastSource source,
                                   UUID physicalCardId) {
        return paidMana(gameData, face, request.kicked(), source, physicalCardId);
    }

    /** {@link #paidMana(GameData, Card, CastRequest, CastSource, UUID)} with its kicker when {@code kicked}. */
    private static String paidMana(GameData gameData, Card face, boolean kicked, CastSource source,
                                   UUID physicalCardId) {
        String paid = paidPrice(gameData, face, source, physicalCardId);
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        return (paid == null ? "" : paid.replace("{X}", ""))
                + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "");
    }

    /**
     * The mana the cast of {@code face} from {@code source} pays as its mana cost, {X} and all: the price the effect
     * sets, its mana cost, or none for another alternative cost; {@code null} for a face without a mana cost.
     */
    private static String paidPrice(GameData gameData, Card face, CastSource source, UUID physicalCardId) {
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCardId);
        return price != null ? price
                : alternativeCostId == null || HandAlternativeCost.MANA_COST_ID.equals(alternativeCostId)
                ? gameData.baseManaCostOf(face) : "";
    }

    /**
     * Whether {@code face} has a target group whose count is exactly X: for a spell with a repeatable additional
     * cost, X is its payments plus one (Primitive Justice).
     */
    private static boolean paymentsSetTargets(Card face) {
        return face.getTargetGroups().stream().anyMatch(group -> group.isExactlyXScaled());
    }

    /**
     * Whether each payment of {@code face}'s multikicker buys it one more target ("choose target creature, then another
     * target creature for each time this spell was kicked": Comet Storm, Strength of the Tajuru), so it has as many
     * targets as its payments plus one (CR 601.2c, 702.33c).
     */
    private static boolean paymentsBuyTargets(Card face) {
        return face.getAdditionalCostPerExtraTarget() > 0 && !face.getTargetGroups().isEmpty();
    }

    /**
     * {@code request} paying each option of {@code repeatable} as many times as {@code counts} says, the repeats step
     * closed; a spell whose number of targets the payments set announces X as that number
     * ({@link #paymentsSetTargets}).
     */
    static CastRequest withRepeats(CastRequest request, Card face, RepeatableAdditionalManaCost repeatable,
                                   List<Integer> counts) {
        List<String> payments = new ArrayList<>();
        for (int i = 0; i < counts.size(); i++) {
            for (int paid = 0; paid < counts.get(i); paid++) {
                payments.add(repeatable.paymentOptions().get(i).manaCost());
            }
        }
        CastRequest.Builder builder = request.answering(CastStep.REPEATS).toBuilder()
                .repeatedAdditionalCosts(payments);
        if (paymentsSetTargets(face)) {
            builder.xValue(1 + payments.size());
        }
        return builder.build();
    }

    /**
     * A repeats step's next question: {@code answered} the request with every count announced when none is left to
     * ask, else the {@code counts} announced so far, the {@code option} asked next and the {@code most} times it may
     * be paid.
     */
    private record RepeatQuestion(CastRequest answered, List<Integer> counts, int option, int most) {
    }

    /**
     * Announces the card {@code face} reveals from its caster's hand for its additional cost (CR 601.2b): of the cards
     * the cost asks for, one of each name, as revealing either of two same-named cards is the same. A cost that must
     * be paid with one such card names it unasked, and one no card can pay leaves the cast to fail; an optional one
     * ("you may reveal") is asked with not revealing among its answers, and with no card to reveal is left unpaid.
     *
     * @return the request with the card named, the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceReveal(GameData gameData, UUID playerId, Card face, CastRequest request) {
        RevealCardFromHandCost reveal = additionalSpellCostService.peek(gameData, playerId, face).revealCardCost();
        CostKey key = reveal == null ? null : castCosts.additionalCosts(gameData, playerId, face).stream()
                .filter(part -> part.cost() instanceof RevealCardFromHandCost).map(CastCosts.PayableCost::key)
                .findFirst().orElse(null);
        if (key == null || request.names(key)) {
            return request.answering(CastStep.REVEAL);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        Map<String, Integer> answers = new LinkedHashMap<>();
        for (int index = 0; index < hand.size(); index++) {
            Card card = hand.get(index);
            if (!card.getId().equals(face.getId()) && (reveal.predicate() == null
                    || predicateEvaluationService.matchesCardPredicate(card, reveal.predicate(), card.getId(),
                    gameData))) {
                answers.putIfAbsent("Reveal " + card.getName(), index);
            }
        }
        if (answers.isEmpty()) {
            return request.answering(CastStep.REVEAL);
        }
        if (!reveal.optional() && answers.size() == 1) {
            return withReveal(request, key, answers.values().iterator().next());
        }
        if (reveal.optional()) {
            answers.put("Don't reveal a card", ChoiceContext.CastStepChoice.NONE);
        }
        List<String> options = new ArrayList<>(answers.keySet());
        answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
        String label = reveal.label() == null ? "a card" : "a " + reveal.label() + " card";
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.REVEAL, face, answers, List.of()), options,
                        (reveal.optional() ? "You may reveal " : "Reveal ") + label + " from your hand to cast "
                                + face.getName() + ".")));
    }

    /**
     * {@code request} revealing the hand card at {@code handIndex} for the additional cost keyed {@code key}, or none
     * for {@link ChoiceContext.CastStepChoice#NONE}, the reveal step closed. The index is the card's in the hand as
     * the cast pays it, the card cast already out of it (CR 601.2a).
     */
    static CastRequest withReveal(CastRequest request, CostKey key, int handIndex) {
        CastRequest answered = request.answering(CastStep.REVEAL);
        return handIndex == ChoiceContext.CastStepChoice.NONE ? answered
                : answered.toBuilder().pay(CostPayment.handCard(key, handIndex)).build();
    }

    /**
     * Announces the cards {@code face} exiles from its caster's graveyard for delve (CR 702.66a), once its total cost
     * is known (CR 702.66b): up to one for each generic mana of that cost, at least as many as its caster's mana
     * couldn't pay otherwise (CR 601.2h). With no card to exile or no generic mana to pay, it exiles none unasked.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceDelve(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                      CastRequest request, boolean paysManaCost, String xPrice) {
        CostKey key = castCosts.additionalCosts(gameData, playerId, face).stream()
                .filter(part -> part.cost() instanceof com.github.laxika.magicalvibes.model.effect.DelveCost)
                .map(CastCosts.PayableCost::key).findFirst().orElse(null);
        if (key == null || request.names(key)) {
            return request.answering(CastStep.DELVE);
        }
        List<Card> candidates = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(physicalCard.getId())).toList();
        int x = announcedX(physicalCard, face, request);
        String paidManaCost = paidManaCost(gameData, playerId, paysManaCost, xPrice);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, x, null, request.kicked(),
                false);
        int most = Math.min(candidates.size(), castingCostService.maximumDelveReduction(gameData, playerId, face, x,
                modifier, paidManaCost));
        if (most <= 0) {
            return request.answering(CastStep.DELVE);
        }
        int fewest = leastGenericReduction(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                most);
        String prompt = fewest > 0
                ? "Choose " + fewest + " to " + most + " cards to exile from your graveyard for delve to cast "
                + face.getName() + "."
                : "Choose up to " + most + " cards to exile from your graveyard for delve to cast " + face.getName()
                + ".";
        throw new CastStepStop(request, cast -> {
            gameData.graveyardTargetOperation.castCostCards =
                    new GraveyardTargetOperationState.CastCostCards(cast, key, CastStep.DELVE, Zone.GRAVEYARD);
            playerInputService.beginMultiGraveyardChoice(gameData, playerId, candidates, most, fewest, prompt);
        });
    }

    /**
     * Announces the creatures {@code face}, a spell with convoke, taps for its total cost (CR 702.51a), once that cost
     * is known (CR 702.51b): its caster's untapped creatures, up to one for each mana of the mana cost or the price it
     * pays with its cost changes and X (CR 601.2f), at least as many as their mana and mana abilities leave unpaid
     * (CR 601.2h). A spell without convoke, one cast face down (CR 708.4), one with no mana to pay or a caster with no
     * creature to tap taps none unasked, as does one even every creature couldn't help pay: its payment decides.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceConvoke(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                        CastRequest request, boolean faceDown, boolean paysManaCost, String xPrice) {
        CastRequest answered = request.answering(CastStep.CONVOKE);
        if (faceDown || !request.convokeCreatureIds().isEmpty() || !face.getKeywords().contains(Keyword.CONVOKE)
                && !gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, face, Keyword.CONVOKE, zone)) {
            return answered;
        }
        String paid = paysManaCost ? gameData.baseManaCostOf(face) : paidManaCost(gameData, playerId, false, xPrice);
        if (paid == null || paid.isBlank()) {
            return answered;
        }
        ManaCost cost = new ManaCost(paid);
        int x = announcedX(physicalCard, face, request);
        int additionalGeneric = castingCostService.getCastCostModifier(gameData, playerId, face, x, null,
                request.kicked(), false) + (cost.hasX() ? x * cost.getXSymbolCount() : 0);
        int colored = cost.getManaValue() - cost.getGenericCost();
        int mana = Math.min(cost.getManaValue() + (cost.hasX() ? x * cost.getXSymbolCount() : 0),
                colored + Math.max(0, cost.getGenericCost() + additionalGeneric));
        Map<Set<ManaColor>, List<UUID>> creaturesByColors = new LinkedHashMap<>();
        for (Permanent creature : convokeCandidates(gameData, playerId)) {
            creaturesByColors.computeIfAbsent(convokeColors(gameData, creature), colors -> new ArrayList<>())
                    .add(creature.getId());
        }
        List<UUID> candidates = creaturesByColors.values().stream().flatMap(List::stream).toList();
        int most = Math.min(mana, candidates.size());
        if (most <= 0) {
            return answered;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        CastSource source = gameData.castSourceOf(playerId);
        var context = spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution());
        List<UUID> fewest = null;
        int least = 0;
        while (least <= most && fewest == null) {
            fewest = convokeSet(cost, potential, context, additionalGeneric,
                    new ArrayList<>(creaturesByColors.entrySet()), 0, least, new ArrayList<>(), new ArrayList<>());
            if (fewest == null) {
                least++;
            }
        }
        if (fewest == null) {
            return answered;
        }
        if (least == candidates.size()) {
            return answered.toBuilder().convokeCreatureIds(candidates).build();
        }
        int minimum = least;
        List<UUID> witness = fewest;
        String prompt = (minimum > 0 ? "Choose " + minimum + " to " + most : "You may choose up to " + most)
                + " untapped creatures to tap for convoke to cast " + face.getName() + ".";
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, most, new MultiPermanentChoiceContext.CastStepConvoke(cast, minimum, paid,
                        additionalGeneric, context, witness), prompt));
    }

    /**
     * A set of {@code count} creatures, taken from the groups of creatures of the same colors from {@code index} on,
     * whose convoke together with {@code pool} pays {@code cost} with {@code additionalGeneric} more generic mana
     * (CR 702.51a), the colors of the ones taken so far in {@code colors}; {@code null} when there is none.
     */
    private static List<UUID> convokeSet(ManaCost cost, ManaPool pool, ManaSpendContext context, int additionalGeneric,
                                         List<Map.Entry<Set<ManaColor>, List<UUID>>> groups, int index, int count,
                                         List<Set<ManaColor>> colors, List<UUID> taken) {
        if (count == 0) {
            return ConvokePaymentSupport.choose(cost, pool, context, additionalGeneric, colors) != null
                    ? List.copyOf(taken) : null;
        }
        if (index == groups.size()) {
            return null;
        }
        Map.Entry<Set<ManaColor>, List<UUID>> group = groups.get(index);
        for (int fromGroup = Math.min(count, group.getValue().size()); fromGroup >= 0; fromGroup--) {
            for (int i = 0; i < fromGroup; i++) {
                colors.add(group.getKey());
                taken.add(group.getValue().get(i));
            }
            List<UUID> found = convokeSet(cost, pool, context, additionalGeneric, groups, index + 1,
                    count - fromGroup, colors, taken);
            for (int i = 0; i < fromGroup; i++) {
                colors.removeLast();
                taken.removeLast();
            }
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * Whether the untapped creatures {@code creatureIds} of {@code playerId}, at least {@code convoke}'s minimum, may be
     * tapped for convoke and, with their mana and mana abilities, pay the total cost {@code convoke} names
     * (CR 702.51a, 601.2h).
     */
    boolean convokePays(GameData gameData, UUID playerId, MultiPermanentChoiceContext.CastStepConvoke convoke,
                        List<UUID> creatureIds) {
        if (creatureIds.size() < convoke.minimum()) {
            return false;
        }
        List<Permanent> candidates = convokeCandidates(gameData, playerId);
        List<Set<ManaColor>> colors = new ArrayList<>();
        for (UUID id : creatureIds) {
            Permanent creature = candidates.stream().filter(permanent -> permanent.getId().equals(id)).findFirst()
                    .orElse(null);
            if (creature == null) {
                return false;
            }
            colors.add(convokeColors(gameData, creature));
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return ConvokePaymentSupport.choose(new ManaCost(convoke.totalCost()), potential, convoke.spendContext(),
                convoke.additionalGeneric(), colors) != null;
    }

    /** {@code playerId}'s untapped creatures that could be tapped for convoke. */
    private List<Permanent> convokeCandidates(GameData gameData, UUID playerId) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent) && !permanent.isTapped()
                        && !permanent.isTapRestrictedUnlessAttacking()
                        && !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
    }

    /** The colors of mana {@code creature} may pay for convoke: its colors (CR 702.51a). */
    private Set<ManaColor> convokeColors(GameData gameData, Permanent creature) {
        return gameQueryService.getEffectiveColors(gameData, creature).stream()
                .map(color -> ManaColor.fromCode(color.getCode()))
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    /** The X the cast {@code request} announces for {@code face}: a modal spell's, or a back face's, its modal X. */
    private static int announcedX(Card physicalCard, Card face, CastRequest request) {
        boolean modalX = modalOf(face) != null || physicalCard.isModalDoubleFaced() && face != physicalCard;
        return modalX ? (request.modalXValue() == null ? 0 : request.modalXValue()) : request.xValue();
    }

    /**
     * The mana a cast that doesn't pay its mana cost pays instead: the price the effect sets, or the price with {X}
     * ({@code xPrice}), else nothing; {@code null} when it pays its mana cost.
     */
    private static String paidManaCost(GameData gameData, UUID playerId, boolean paysManaCost, String xPrice) {
        CastSource source = gameData.castSourceOf(playerId);
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        return paysManaCost ? null : price != null ? price : xPrice != null ? xPrice : "";
    }

    /**
     * The fewest generic mana, up to {@code most}, a reduction of the total cost of the cast {@code request} of
     * {@code face} must take off for its caster's mana and mana abilities to pay the rest (CR 601.2h): its mana cost or
     * the price paid instead, its kicker and its repeated costs, with the cost changes that apply to it.
     */
    private int leastGenericReduction(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                      CastRequest request, boolean paysManaCost, String xPrice, int most) {
        return Math.min(most, reductionNeeded(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                "", most));
    }

    /**
     * The fewest generic mana, up to {@code most}, a reduction must take off the total cost of the cast
     * {@code request} of {@code face} with {@code extraMana} more to pay ({@link #leastGenericReduction}) for its
     * caster's mana and mana abilities to pay the rest (CR 601.2h), or {@code most + 1} when even {@code most} isn't
     * enough.
     */
    private int reductionNeeded(GameData gameData, UUID playerId, Card physicalCard, Card face, CastRequest request,
                                boolean paysManaCost, String xPrice, String extraMana, int most) {
        int least = 0;
        while (least <= most && !totalPayable(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                extraMana, least)) {
            least++;
        }
        return least;
    }

    /**
     * Whether its caster's mana and mana abilities could pay the total cost of the cast {@code request} of
     * {@code face}, with {@code extraMana} more to pay and {@code reduction} generic mana less (CR 601.2f, 601.2h):
     * its mana cost or the price paid instead, its kicker, its repeated costs and the escalate or entwine mana its
     * modes owe, with the cost changes that apply.
     */
    private boolean totalPayable(GameData gameData, UUID playerId, Card physicalCard, Card face, CastRequest request,
                                 boolean paysManaCost, String xPrice, String extraMana, int reduction) {
        int x = announcedX(physicalCard, face, request);
        CastSource source = gameData.castSourceOf(playerId);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, x, null, request.kicked(),
                false);
        String cost = (paysManaCost ? gameData.baseManaCostOf(face) : paidManaCost(gameData, playerId, false, xPrice))
                + (request.kicked() && gameData.kickerOf(face) != null && gameData.kickerOf(face).hasManaCost()
                ? gameData.kickerOf(face).cost() : "")
                + String.join("", request.repeatedAdditionalCosts()) + escalateMana(face, request) + extraMana;
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        var context = spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution());
        ManaCost total = new ManaCost(cost == null || cost.isBlank() ? "{0}" : cost);
        return total.canPay(potential, context, x, modifier - reduction);
    }

    /**
     * The escalate or entwine mana the modes the cast {@code request} of {@code face} chose owe (CR 702.42a,
     * 702.120a), empty when it has none or its modes aren't chosen yet.
     */
    private String escalateMana(Card face, CastRequest request) {
        EscalateCost escalate = escalateOf(face);
        if (escalate == null || escalate.manaCost() == null || request.isOpen(CastStep.MODES)) {
            return "";
        }
        return additionalSpellCostService.escalateManaSuffix(face, escalate,
                additionalSpellCostService.countChosenModes(face, request.xValue()));
    }

    /**
     * The most X may be for {@code face}'s waterbend X costs (CR 701.67a), unbounded when it has none: one for each
     * untapped artifact or creature its caster could tap, which pay only the waterbend's generic mana (CR 701.67b),
     * and one for each generic mana their mana and mana abilities could pay beside the rest of the cast's cost.
     */
    private int waterbendXCap(GameData gameData, UUID playerId, Card physicalCard, Card face, CastRequest request,
                              boolean paysManaCost, String xPrice) {
        int most = Integer.MAX_VALUE;
        for (CostEffect cost : face.getCastingCosts()) {
            if (cost instanceof WaterbendCost waterbend && waterbend.scalesWithX()) {
                int taps = additionalSpellCostService.costPermanentCandidates(gameData, playerId, waterbend).size();
                int mana = potentialManaService.buildManaWindowPool(gameData, playerId).getTotalAllMana();
                int generic = 0;
                while (generic < mana && totalPayable(gameData, playerId, physicalCard, face, request, paysManaCost,
                        xPrice, "{" + (generic + 1) + "}", 0)) {
                    generic++;
                }
                most = Math.min(most, taps + generic);
            }
        }
        return most;
    }

    /**
     * {@code request} exiling {@code cardIds}, cards of its caster's graveyard, for delve under {@code key}, the delve
     * step closed: each is named by its place in that graveyard as the cast pays it, the card cast already out of it
     * (CR 601.2a).
     */
    static CastRequest withDelve(GameData gameData, GameData.SpellCastReplay cast, CostKey key, List<UUID> cardIds) {
        List<Integer> indices = zoneIndices(gameData, cast, Zone.GRAVEYARD, cardIds);
        CastRequest answered = cast.request().answering(CastStep.DELVE);
        return indices.isEmpty() ? answered
                : answered.toBuilder().pay(CostPayment.graveyardCards(key, indices)).build();
    }

    /**
     * {@code request} of {@code cast} naming {@code cardIds}, cards of its caster's graveyard or hand ({@code zone}),
     * for the additional cost keyed {@code key} (CR 601.2b), or that cost paid with none when there are none: each is
     * named by its place in that zone as the cast pays it, the card cast already out of it (CR 601.2a).
     *
     * @throws IllegalStateException when a card is no longer there
     */
    static CastRequest withCostCards(GameData gameData, GameData.SpellCastReplay cast, CostKey key, Zone zone,
                                     List<UUID> cardIds) {
        List<Integer> indices = zoneIndices(gameData, cast, zone, cardIds);
        CastRequest.Builder request = cast.request().toBuilder();
        if (indices.isEmpty()) {
            return request.announce(key).build();
        }
        return request.pay(zone == Zone.HAND ? CostPayment.handCards(key, indices)
                : CostPayment.graveyardCards(key, indices)).build();
    }

    /**
     * The places of {@code cardIds} in {@code cast}'s caster's graveyard or hand ({@code zone}) without the card cast,
     * except in the hand a player casts it from themself, whose cost cards the cast counts with it still there
     * ({@code SpellCastingService}'s hand cost index).
     *
     * @throws IllegalStateException when a card is no longer there
     */
    private static List<Integer> zoneIndices(GameData gameData, GameData.SpellCastReplay cast, Zone zone,
                                             List<UUID> cardIds) {
        UUID playerId = cast.player().getId();
        boolean countsCastCard = zone == Zone.HAND && cast.castSource() == null;
        List<Card> cards = (zone == Zone.HAND ? gameData.playerHands : gameData.playerGraveyards)
                .getOrDefault(playerId, List.of()).stream()
                .filter(card -> countsCastCard || !card.getId().equals(cast.castCardId())).toList();
        List<Integer> indices = new ArrayList<>();
        for (UUID cardId : cardIds) {
            int index = -1;
            for (int i = 0; i < cards.size(); i++) {
                if (cards.get(i).getId().equals(cardId)) {
                    index = i;
                }
            }
            if (index < 0) {
                throw new IllegalStateException("The card is no longer in the " + (zone == Zone.HAND ? "hand"
                        : "graveyard"));
            }
            indices.add(index);
        }
        return indices;
    }

    /**
     * Announces the targets {@code prepared} divides {@code division}'s amount among, then how much each gets
     * (CR 601.2c, 601.2d): its caster chooses one target for each part at most, every target getting at least one, so
     * the amount caps their number. An amount of 0 divides nothing among no target; so does a division that may have
     * no target (CR 115.6) when there is none to choose. A division among a target group of exactly X targets (Meteor
     * Swarm) takes X of them, none for X 0, and can't be cast with more targets than its amount; a division bound to
     * the first of several target groups (Magma Opus) is offered only targets that leave the other groups a legal set
     * (CR 601.2c). The amount is read as the spell is cast: a condition on its X chooses it (Shatterskull Smashing's
     * "if X is 6 or more"), and a cast for its madness cost counts that (Avacyn's Judgment).
     *
     * @param effects       the spell's effects as prepared, which its target legality reads
     * @param asCast        its effects as cast, a kicker's branch chosen, which its division is read from
     * @param targetsXValue the X its targets are judged with: a modal spell's mode selection, else {@code xValue}
     * @throws CastStepStop always: to ask the targets, or with the division announced
     * @throws IllegalStateException when the spell has no legal set of targets
     */
    private void announceDivision(GameData gameData, UUID playerId, Card face, Card prepared, List<CardEffect> effects,
                                  List<CardEffect> asCast, CardEffect division, CastRequest request, int xValue,
                                  int targetsXValue) {
        CardEffect divides = divisionAsCast(gameData, playerId, division, xValue, request.kicked());
        int total = divisionTotal(gameData, playerId, divides, xValue);
        boolean exactlyX = dividesAmongExactlyX(prepared, division);
        if (total <= 0 || exactlyX && xValue == 0) {
            throw new CastStepStop(withDivision(request, Map.of()), null);
        }
        // A division of its own beside a target group (Fiery Justice) is judged without that group and its effect.
        boolean ownTargets = prepared.getEffectTargetIndex(division) < 0 && !prepared.getTargetGroups().isEmpty();
        Card divider = prepared;
        if (ownTargets) {
            divider = prepared.createRuntimeCopy();
            divider.clearRuntimeSpellTargets();
            divider.removeEffectsIf(effect -> effect != division
                    && EffectResolution.needsTarget(List.of(effect), List.of(), false, false));
        }
        var valid = validTargetService.computeValidTargetsForSpell(gameData, divider, playerId, List.of(),
                targetsXValue, request.kicked());
        List<UUID> permanents = gameQueryService.choosablePermanentIds(gameData, valid.validPermanentIds());
        List<UUID> players = valid.validPlayerIds();
        if (!ownTargets && divisionBesideOtherTargets(prepared, division)) {
            Set<UUID> leavingALegalSet = Set.copyOf(castTargetSupport.castableTargets(gameData, prepared, effects,
                    playerId, xValue, request.kicked(), List.of()));
            permanents = permanents.stream().filter(leavingALegalSet::contains).toList();
            players = players.stream().filter(leavingALegalSet::contains).toList();
        }
        boolean mayChooseNone = !exactlyX && divisionAllowsNoTargets(divides);
        int candidates = permanents.size() + players.size();
        if (candidates == 0) {
            if (mayChooseNone) {
                throw new CastStepStop(withDivision(request, Map.of()), null);
            }
            throw new IllegalStateException("The spell has no legal target");
        }
        int maxTargets = exactlyX ? xValue
                : Math.min(Math.min(total, divisionMaxTargets(prepared, divides, total)), candidates);
        int minTargets = exactlyX ? xValue : mayChooseNone ? 0 : 1;
        if (minTargets > Math.min(total, candidates)) {
            throw new IllegalStateException("The spell has no legal set of targets");
        }
        CounterType counterType = divides instanceof DistributeCountersAmongTargetsEffect counters
                ? counters.counterType() : null;
        boolean partial = divides instanceof DistributeCountersAmongTargetsEffect counters
                && counters.allowsPartialDistribution();
        String amount = counterType != null
                ? total + " " + counterType.name().toLowerCase().replace('_', ' ') + " counters"
                : divides instanceof PreventDividedDamageEffect ? "the prevention of " + total + " damage"
                : total + " damage";
        String prompt = (minTargets == maxTargets ? "Choose " + maxTargets : "Choose up to " + maxTargets)
                + " targets to divide " + amount + " among for " + face.getName() + ".";
        List<UUID> permanentCandidates = permanents;
        List<UUID> playerCandidates = players;
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentOrPlayerChoice(gameData,
                playerId, permanentCandidates, playerCandidates, maxTargets,
                new MultiPermanentChoiceContext.CastStepDivision(new PermanentChoiceContext.CastStepTargets(cast),
                        prepared, asCast, counterType, total, minTargets, partial),
                prompt));
    }

    /**
     * Asks the targets of the spell's target groups other than the one its division's targets, already announced,
     * make (CR 601.2c): a division of its own beside one other target (Fiery Justice's "target opponent") has that
     * target asked as a spell with one target is; a division bound to its first target group (Magma Opus) has the
     * groups after it asked with its targets held as chosen, each judged with them.
     *
     * @throws CastStepStop always, to ask them
     * @throws IllegalStateException when the other groups have no legal set of targets
     */
    private void askTargetsBesideDivision(GameData gameData, UUID playerId, Card face, Card prepared,
                                          List<CardEffect> effects, CardEffect division, CastRequest request,
                                          int xValue) {
        String prompt = "Choose a target for " + face.getName() + ".";
        if (prepared.getEffectTargetIndex(division) < 0) {
            List<UUID> candidates = castTargetSupport.firstSlotCandidates(gameData, prepared, effects, playerId,
                    xValue);
            if (candidates.isEmpty()) {
                throw new IllegalStateException("The spell has no legal target");
            }
            throw new CastStepStop(request, cast -> castTargetSupport.begin(gameData, playerId,
                    new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, xValue,
                    cast.request().kicked(), candidates, prompt));
        }
        List<UUID> divided = List.copyOf(request.damageAssignments().keySet());
        throw new CastStepStop(request, cast -> castTargetSupport.beginAfterFirstGroup(gameData, playerId,
                new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, xValue, cast.request().kicked(),
                divided));
    }

    /**
     * The effect dividing an amount among {@code face}'s targets the cast session announces (CR 601.2d), or
     * {@code null}: of {@code effects}, its effects as cast (a kicker's branch chosen), the one that divides damage,
     * prevention or counters, alone or inside a condition (Sundering Stroke's "if seven or more red mana was spent",
     * which the division is announced for all the same) or a condition choosing between two divisions (Shatterskull
     * Smashing); a modal spell's, from the effects of the modes it chooses, its dividing mode's target group declared
     * first (Fire // Ice's Fire, or a dividing mode chosen with others). Its spell's other effects may target
     * what it divides among (the same target group: Biogenic Upgrade's doubling; or its own targets when it and they
     * name no target group: Mythos of Vadrok), and other target groups when it divides among the first of them (Magma
     * Opus) or, naming none, beside one group of a single target (Fiery Justice). A target group whose number X sets
     * is only the division's own, of exactly X targets (Meteor Swarm). Any other division, two divisions among them,
     * has none, and the target step refuses it.
     */
    public static CardEffect sessionDivision(Card face, List<CardEffect> effects) {
        List<CardEffect> dividing = effects.stream().filter(CastAnnouncer::divides).toList();
        if (dividing.size() != 1) {
            return null;
        }
        CardEffect division = dividing.getFirst();
        int index = face.getEffectTargetIndex(division);
        for (var group : face.getTargetGroups()) {
            if (group.isXScaled() && !(group.getIndex() == index && group.isExactlyXScaled())) {
                return null;
            }
        }
        List<CardEffect> others = effects.stream().filter(effect -> effect != division).toList();
        if (EffectResolution.needsSpellTarget(others)) {
            return null;
        }
        for (CardEffect other : others) {
            int otherIndex = face.getEffectTargetIndex(other);
            boolean unboundTargeting = otherIndex < 0 && EffectResolution.needsTarget(List.of(other), List.of(),
                    false, false);
            if (unboundTargeting && (index >= 0 || !face.getTargetGroups().isEmpty())) {
                return null;
            }
        }
        boolean otherGroups = face.getTargetGroups().stream().anyMatch(group -> group.getIndex() != index);
        if (otherGroups && index > 0) {
            return null;
        }
        if (otherGroups && index < 0 && (face.getTargetGroups().size() != 1
                || face.getTargetGroups().getFirst().getMaxTargets() != 1)) {
            return null;
        }
        return division;
    }

    /** Whether {@code effect} divides an amount among its spell's targets as the session announces it (CR 601.2d). */
    static boolean divides(CardEffect effect) {
        return switch (effect) {
            case DealDividedDamageEffect damage -> EffectResolution.distributesAmountsAmongTargets(damage);
            case DistributeCountersAmongTargetsEffect counters ->
                    EffectResolution.distributesAmountsAmongTargets(counters);
            case PreventDividedDamageEffect ignored -> true;
            case ConditionalEffect conditional -> divides(conditional.wrapped());
            case ConditionalReplacementEffect replacement -> replacement.baseEffect() != null
                    && replacement.upgradedEffect() != null && divides(replacement.baseEffect())
                    && divides(replacement.upgradedEffect());
            default -> false;
        };
    }

    /**
     * The division {@code division} makes as the spell is cast with {@code xValue}: the division a condition wraps,
     * announced whether or not the condition will hold (CR 601.2d), or the one of two a condition chooses between, as
     * the cast's check of the announced division chooses it.
     */
    private CardEffect divisionAsCast(GameData gameData, UUID playerId, CardEffect division, int xValue,
                                      boolean kicked) {
        return switch (division) {
            case ConditionalEffect conditional -> divisionAsCast(gameData, playerId, conditional.wrapped(), xValue,
                    kicked);
            case ConditionalReplacementEffect replacement -> divisionAsCast(gameData, playerId,
                    conditionEvaluationService.isMet(gameData, replacement.condition(),
                            ConditionContext.forCasting(playerId, kicked, false).withXValue(xValue))
                            ? replacement.upgradedEffect() : replacement.baseEffect(), xValue, kicked);
            default -> division;
        };
    }

    /**
     * The most X {@code face} may be announced with when it divides an amount among exactly X targets (Meteor Swarm):
     * each target gets at least one of its amount (CR 601.2d) and is a legal target (CR 601.2c); unbounded otherwise.
     */
    private int exactlyXDivisionCap(GameData gameData, UUID playerId, Card face, boolean kicked) {
        CardEffect division = sessionDivision(face, EffectResolution.resolveEffects(
                face.getCastingCostsAndSpellEffects(), kicked, null));
        if (division == null || !dividesAmongExactlyX(face, division)) {
            return Integer.MAX_VALUE;
        }
        int total = divisionTotal(gameData, playerId, divisionAsCast(gameData, playerId, division, 0, kicked), 0);
        return Math.min(total, legalTargetCount(gameData, playerId, face, total, kicked));
    }

    /** Whether {@code division} divides among a target group of {@code face} whose number is exactly X. */
    private static boolean dividesAmongExactlyX(Card face, CardEffect division) {
        int index = face.getEffectTargetIndex(division);
        return face.getTargetGroups().stream()
                .anyMatch(group -> group.getIndex() == index && group.isExactlyXScaled());
    }

    /**
     * Whether {@code face} has target groups other than the one {@code division} divides among, whose targets are
     * asked once the division is announced ({@link #askTargetsBesideDivision}).
     */
    private static boolean divisionBesideOtherTargets(Card face, CardEffect division) {
        int index = face.getEffectTargetIndex(division);
        return face.getTargetGroups().stream().anyMatch(group -> group.getIndex() != index);
    }

    /**
     * The amount {@code division} divides, as the spell is cast with {@code xValue} (for its madness cost when the
     * resolution cast names it, CR 702.35a); the same the cast's check of the announced division reads.
     */
    private int divisionTotal(GameData gameData, UUID playerId, CardEffect division, int xValue) {
        boolean madness = SpellCastingService.castForMadnessCost(gameData, playerId);
        return switch (division) {
            case DealDividedDamageEffect damage -> amountEvaluationService.evaluate(gameData, damage.totalDamage(),
                    AmountContext.forCasting(playerId, xValue, madness));
            case DistributeCountersAmongTargetsEffect counters -> amountEvaluationService.evaluate(gameData,
                    counters.total(), AmountContext.forCasting(playerId, xValue, madness));
            case PreventDividedDamageEffect prevention -> amountEvaluationService.evaluate(gameData,
                    prevention.amount(), AmountContext.forCasting(playerId));
            default -> throw new IllegalArgumentException("Not a division: " + division);
        };
    }

    /**
     * The most targets {@code division} names: its own limit, else the target group it divides among ("one or two
     * targets", a dividing mode's, beside the other modes' groups), else its spell's, else {@code total}, one each.
     */
    private static int divisionMaxTargets(Card face, CardEffect division, int total) {
        if (division instanceof DealDividedDamageEffect damage && damage.maxTargets() > 0) {
            return damage.maxTargets();
        }
        if (division instanceof PreventDividedDamageEffect) {
            return total;
        }
        int index = face.getEffectTargetIndex(division);
        for (var group : face.getTargetGroups()) {
            if (group.getIndex() == index && group.getMaxTargets() > 0) {
                return group.getMaxTargets();
            }
        }
        return face.getMaxTargets() > 0 ? face.getMaxTargets() : total;
    }

    /** Whether {@code division} may be cast with no target (CR 115.6), dividing nothing. */
    private static boolean divisionAllowsNoTargets(CardEffect division) {
        return division instanceof DealDividedDamageEffect damage && damage.allowsZeroTargetsWithPositiveTotal()
                || division instanceof DistributeCountersAmongTargetsEffect counters && counters.allowsNoTargets();
    }

    /**
     * {@code request} with the division {@code assignments} announced, its targets the keys; the targets step then
     * closes, or asks the spell's other target groups ({@link #askTargetsBesideDivision}).
     */
    static CastRequest withDivision(CastRequest request, Map<UUID, Integer> assignments) {
        return request.toBuilder().targetId(null).targetIds(List.of()).damageAssignments(assignments).build();
    }

    /**
     * Announces the side of each of {@code face}'s "[A] or [B]" additional costs (CR 601.2b) the request doesn't name
     * yet: the only side its caster could pay is named for them; with several, the cast stops to ask which. A side of
     * life is one they could pay with their life total (CR 119.4), a side of mana one their mana and mana abilities
     * could pay beside the mana the cast pays otherwise (CR 601.2h), any other one that its objects could pay
     * (CR 118.3). A cost no side of which could be paid leaves the payment to refuse the cast.
     *
     * @return the request with every side named, the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceCostWays(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                         CastRequest request) {
        List<CardEffect> costs = additionalSpellCostService.peek(gameData, playerId, face).extractedCosts();
        for (int position = 0; position < costs.size(); position++) {
            if (!(costs.get(position) instanceof AnyOfCost anyOf) || announcesSide(request, position)) {
                continue;
            }
            Map<String, Integer> answers = new LinkedHashMap<>();
            for (CastPayability.CostWay way
                    : castPayability.payableWays(gameData, playerId, face, anyOf)) {
                int side = anyOf.alternatives().indexOf(way.alternative());
                if (side >= 0 && !answers.containsValue(side) && !(way.alternative() instanceof PayManaCost)) {
                    answers.put(AdditionalSpellCostService.alternativeLabel(way.alternative()), side);
                }
            }
            for (int side = 0; side < anyOf.alternatives().size(); side++) {
                if (anyOf.alternatives().get(side) instanceof PayManaCost mana
                        && manaSidePayable(gameData, playerId, zone, physicalCard, face, request, mana)) {
                    answers.put(AdditionalSpellCostService.alternativeLabel(mana), side);
                }
            }
            if (answers.size() == 1) {
                request = withCostWay(request, position, answers.values().iterator().next());
            } else if (answers.size() > 1) {
                Map<String, Integer> ordered = new LinkedHashMap<>();
                answers.entrySet().stream().sorted(Map.Entry.comparingByValue())
                        .forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
                List<String> options = new ArrayList<>(ordered.keySet());
                ordered.put(ChoiceContext.CastStepChoice.COST_POSITION, position);
                throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.ColorChoice(playerId, null, null,
                                new ChoiceContext.CastStepChoice(cast, CastStep.COST_WAY, face, ordered, List.of()),
                                options, "Choose how to pay the additional cost of " + face.getName() + ".")));
            }
        }
        return request.answering(CastStep.COST_WAY);
    }

    /**
     * Whether its caster's mana and mana abilities could pay {@code mana}, a side of an "[A] or [B]" additional cost of
     * the cast {@code request} of {@code face}, beside the mana the cast pays otherwise, its X 0, with the cost changes
     * that apply to it (CR 601.2h).
     */
    private boolean manaSidePayable(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                    CastRequest request, PayManaCost mana) {
        CastSource source = gameData.castSourceOf(playerId);
        String cost = paidMana(gameData, face, request, source, physicalCard.getId()) + mana.manaCost();
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, 0, zone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(cost.isEmpty() ? "{0}" : cost).canPay(potential,
                spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution()), 0,
                modifier);
    }

    /**
     * Announces the objects each of {@code face}'s additional costs takes that the cast {@code request} doesn't name
     * yet (CR 601.2b, 601.2h), one cost at a time in the order of its costs ({@link CastStep#COSTS}): the permanents
     * of the costs {@link #asksPermanents} names, the graveyard or hand cards of those {@link #asksCards} names
     * ({@link #askCostCards}), a forage's Food or graveyard cards ({@link #announceForage}), each also as the side of an
     * "[A] or [B]" cost the cast announced, and the cards each payment of a repeatable cost exiles or discards. A cost
     * whose only legal answer takes every object that could pay it names them unasked, and one nothing could pay that
     * may take none is left unpaid; a single sacrifice, and a single discard that isn't a side, is asked as the cast
     * pays it ({@code SpellCastingService.unnamedSourceCastCost}). Each answer is made again through
     * {@link CastSessionService#answerCosts} or {@link CastSessionService#answerCostCards}.
     *
     * @return the request with every such cost named, the step closed
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when a cost can't be paid
     */
    private CastRequest announceCostObjects(GameData gameData, UUID playerId, Zone zone, Card physicalCard,
                                            Card face, CastRequest request, boolean paysManaCost, String xPrice) {
        request = announceCostChoices(gameData, playerId, face, request);
        List<CastCosts.PayableCost> parts = new ArrayList<>(castCosts.additionalCosts(gameData, playerId, face));
        parts.addAll(castCosts.optionalCosts(gameData, face, request.kicked(), request.buyback(),
                request.repeatedAdditionalCosts()));
        for (CastCosts.PayableCost part : parts) {
            CostKey key = part.key();
            if (key.choosesAlternative() ? !request.names(key) || !request.payment(key).isEmpty()
                    : request.names(key)) {
                continue;
            }
            if (key.group() == CostKey.Group.REPEATED) {
                request = askCostCards(gameData, playerId, face, request, key,
                        repeatedCardsQuestion(gameData, playerId, physicalCard, face, part));
                continue;
            }
            if (key.group() == CostKey.Group.KICKER && part.cost() instanceof KickerEffect kicker) {
                request = announceKickerObjects(gameData, playerId, physicalCard, face, request, part, kicker);
                continue;
            }
            if (key.group() == CostKey.Group.BUYBACK && part.cost() instanceof BuybackEffect buyback) {
                request = announceBuybackObjects(gameData, playerId, physicalCard, face, request, part, buyback);
                continue;
            }
            if (!(part.cost() instanceof CostEffect cost)) {
                continue;
            }
            if (cost instanceof EscalateCost escalate) {
                request = announceEscalate(gameData, playerId, physicalCard, face, request, key, escalate);
                continue;
            }
            if (cost instanceof ForageCost forage) {
                if (key.choosesAlternative()) {
                    request = announceForage(gameData, playerId, physicalCard, face, request, key, forage);
                }
                continue;
            }
            if (asksChosenObjects(face, cost)) {
                request = announceChoosingCost(gameData, playerId, zone, physicalCard, face, request, key, cost,
                        paysManaCost, xPrice);
                continue;
            }
            if (asksCards(cost, key.choosesAlternative())) {
                CardCostQuestion question = cardCostQuestion(gameData, playerId, zone, physicalCard, face, request,
                        cost, paysManaCost, xPrice);
                if (question != null) {
                    request = askCostCards(gameData, playerId, face, request, key, question);
                }
                continue;
            }
            if (!asksPermanents(face, cost)) {
                continue;
            }
            List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
            CostObjectQuestion question = costObjectQuestion(gameData, playerId, physicalCard, face, request, cost,
                    candidates.size(), paysManaCost, xPrice);
            if (candidates.size() < question.minimum()) {
                throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
            }
            int most = Math.min(question.maximum(), candidates.size());
            if (most == 0) {
                continue;
            }
            if (question.minimum() == candidates.size()) {
                request = request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
                continue;
            }
            CastRequest asked = request;
            throw new CastStepStop(asked, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    candidates, most, new MultiPermanentChoiceContext.CastStepCosts(cast, key, question.minimum()),
                    question.prompt()));
        }
        return request.answering(CastStep.COSTS);
    }

    /**
     * Names or asks the objects {@code part}, a cost of the kicker the cast {@code request} pays, takes (CR 702.33a,
     * 601.2h): the permanents it sacrifices, the untapped permanent it taps or the permanent it returns to its owner's
     * hand, among those its caster controls that could pay it; the card of their hand it discards; or a forage's Food
     * or graveyard cards (CR 701.61a). The objects are named unasked when only they could pay it.
     *
     * @return the request with the objects named
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the kicker can't be paid
     */
    private CastRequest announceKickerObjects(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                              CastRequest request, CastCosts.PayableCost part, KickerEffect kicker) {
        CostKey key = part.key();
        String forKicker = " for the kicker of " + face.getName() + ".";
        CostEffect cost = CastPayability.nonManaKickerCosts(kicker).stream()
                .filter(candidate -> switch (part.action()) {
                    case SACRIFICE -> candidate instanceof SacrificePermanentCost;
                    case TAP -> candidate instanceof TapMultiplePermanentsCost;
                    case RETURN_TO_HAND -> candidate instanceof ReturnPermanentToHandCost;
                    case DISCARD -> candidate instanceof DiscardCardTypeCost;
                    case FORAGE -> candidate instanceof ForageCost;
                    default -> false;
                })
                .findFirst().orElseThrow(() -> new IllegalStateException("No kicker cost for " + part.label()));
        if (cost instanceof ForageCost forage) {
            return announceForage(gameData, playerId, physicalCard, face, request, key, forage);
        }
        if (cost instanceof DiscardCardTypeCost discard) {
            List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                    physicalCard.getId(), discard);
            return askCostCards(gameData, playerId, face, request, key, new CardCostQuestion(Zone.HAND, candidates,
                    1, 1, null, "Choose a " + kicker.discardDescription() + " card to discard" + forKicker));
        }
        String prompt = switch (cost) {
            case SacrificePermanentCost ignored -> "Choose " + kicker.sacrificeDescription() + " to sacrifice"
                    + forKicker;
            case TapMultiplePermanentsCost ignored -> "Choose " + kicker.tapDescription() + " to tap" + forKicker;
            default -> "Choose " + kicker.returnDescription() + " to return to its owner's hand" + forKicker;
        };
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        int count = part.count();
        if (candidates.size() < count) {
            throw new IllegalStateException("The kicker of " + face.getName() + " can't be paid");
        }
        if (candidates.size() == count) {
            return request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
        }
        CastRequest asked = request;
        throw new CastStepStop(asked, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, count, new MultiPermanentChoiceContext.CastStepCosts(cast, key, count), prompt));
    }

    /**
     * Names or asks the objects {@code part}, a cost of the buyback the cast {@code request} pays, takes (CR 702.27a,
     * 601.2h): the permanents it sacrifices, among those its caster controls that could pay it, or the cards of their
     * hand it discards. The objects are named unasked when only they could pay it; a random discard names none.
     *
     * @return the request with the objects named
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the buyback can't be paid
     */
    private CastRequest announceBuybackObjects(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                               CastRequest request, CastCosts.PayableCost part, BuybackEffect buyback) {
        CostKey key = part.key();
        int count = part.count();
        String forBuyback = " for the buyback of " + face.getName() + ".";
        if (part.action() == CostAction.DISCARD) {
            List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                    physicalCard.getId(), new DiscardCardTypeCost(null, "card", count));
            return askCostCards(gameData, playerId, face, request, key, new CardCostQuestion(Zone.HAND, candidates,
                    count, count, null, "Choose " + (count == 1 ? "a card" : count + " cards") + " to discard"
                    + forBuyback));
        }
        SacrificePermanentCost sacrifice = count > 1
                ? SacrificePermanentCost.of(count, buyback.sacrificePredicate(), buyback.sacrificeDescription())
                : new SacrificePermanentCost(buyback.sacrificePredicate(), buyback.sacrificeDescription());
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, sacrifice);
        if (candidates.size() < count) {
            throw new IllegalStateException("The buyback of " + face.getName() + " can't be paid");
        }
        if (candidates.size() == count) {
            return request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
        }
        CastRequest asked = request;
        throw new CastStepStop(asked, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, count, new MultiPermanentChoiceContext.CastStepCosts(cast, key, count),
                "Choose " + buyback.sacrificeDescription() + " to sacrifice" + forBuyback));
    }

    /**
     * Names or asks the objects {@code escalate}, the escalate or entwine cost of {@code face} keyed {@code key}, takes
     * for the modes the cast {@code request} chose (CR 702.42a, 702.120a, 601.2h): a card of its caster's hand to
     * discard, a permanent to tap, or the permanents to sacrifice, for each payment owed. A mana cost, or no payment
     * owed, takes none: its mana is paid with the spell's. Every object that could pay it is named unasked when the
     * payments take them all.
     *
     * @return the request with the objects named, or as it was
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest announceEscalate(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                         CastRequest request, CostKey key, EscalateCost escalate) {
        int payments = additionalSpellCostService.escalatePayments(face, escalate,
                additionalSpellCostService.countChosenModes(face, request.xValue()));
        if (payments == 0 || escalate.manaCost() != null) {
            return request;
        }
        String to = " to " + escalate.verb() + " " + face.getName() + ".";
        if (escalate.discards()) {
            return askCostCards(gameData, playerId, face, request, key, new CardCostQuestion(Zone.HAND,
                    additionalSpellCostService.costCardCandidates(gameData, playerId, physicalCard.getId(),
                            escalate.perModeCost()), payments, payments, null,
                    "Choose " + payments + " " + cards(payments) + " to discard" + to));
        }
        int required = escalate.permanentsPerPayment() * payments;
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                escalate.perModeCost());
        if (candidates.size() < required) {
            throw new IllegalStateException("The " + escalate.verb() + " cost of " + face.getName()
                    + " can't be paid");
        }
        if (candidates.size() == required) {
            return request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
        }
        String prompt = "Choose " + required + " " + (required == 1 ? "permanent" : "permanents") + " to "
                + (escalate.sacrifices() ? "sacrifice" : "tap") + to;
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, required, new MultiPermanentChoiceContext.CastStepCosts(cast, key, required), prompt));
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks {@code cost}, an additional cost of {@code face}, by
     * what it chooses ({@link #announceChoosingCost}, {@link #announceCostChoices}): casualty's creature (CR 702.153a),
     * teamwork's creatures, a waterbend's artifacts and creatures to tap (CR 701.67a), what a behold reveals or chooses
     * (CR 701.4a), a creature chosen or a creature card revealed, a creature type chosen, a creature or warped card
     * chosen, an opponent's card put from exile into their graveyard, and the optional cost whose payment makes the
     * spell choose every mode ({@link #allModesCost}).
     */
    public static boolean asksChosenObjects(Card face, CostEffect cost) {
        return cost instanceof CasualtyCost || cost instanceof TeamworkCost || cost instanceof WaterbendCost
                || cost instanceof BeholdCost || cost instanceof ChooseCreatureOrRevealCreatureCardCost
                || cost instanceof ChooseCreatureTypeCost || cost instanceof ChooseCreatureOrWarpedCardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost
                || cost.equals(allModesCost(face));
    }

    /**
     * Announces what {@code face}'s additional costs that take no object choose, as the costs step's first questions
     * (CR 601.2b): the creature type "choose a creature type" names, every creature type offered, those most common
     * among the creatures on the battlefield first; and the creature its caster controls or warped creature card they
     * own in exile a cost chooses, or the card an opponent owns in exile it puts into that player's graveyard, each
     * named unasked when it is the only one. Each is kept on the request, not as a payment.
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when no object could be chosen
     */
    private CastRequest announceCostChoices(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<CostEffect> costs = face.getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            CostEffect cost = costs.get(position);
            if (cost instanceof ChooseCreatureTypeCost && request.beholdChosenSubtype() == null) {
                askCreatureType(gameData, playerId, face, request, CostKey.additional(position),
                        creatureTypesByCount(gameData), false, "Choose a creature type to cast " + face.getName()
                                + ".");
            }
            if (!(cost instanceof ChooseCreatureOrWarpedCardCost
                    || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost)
                    || request.chosenAdditionalCostObjectId() != null) {
                continue;
            }
            List<UUID> permanents = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
            List<UUID> exiled = additionalSpellCostService.costExiledCardCandidates(gameData, playerId, cost);
            if (permanents.isEmpty() && exiled.isEmpty()) {
                throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
            }
            if (permanents.size() + exiled.size() == 1) {
                request = request.toBuilder().chosenAdditionalCostObjectId(permanents.isEmpty() ? exiled.getFirst()
                        : permanents.getFirst()).build();
                continue;
            }
            CostKey key = CostKey.additional(position);
            String prompt = cost instanceof ChooseCreatureOrWarpedCardCost
                    ? "Choose a creature you control or a warped creature card you own in exile to cast "
                    + face.getName() + "."
                    : "Choose a card an opponent owns in exile to put into its owner's graveyard to cast "
                    + face.getName() + ".";
            throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    permanents, exiled, 1, new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1, false, 0,
                            true), prompt));
        }
        return request;
    }

    /**
     * Names or asks what {@code cost}, keyed {@code key}, takes or chooses for the cast {@code request} of
     * {@code face} ({@link #asksChosenObjects}):
     * <ul>
     *   <li>casualty: a creature with the power it names, or X announced, or greater to sacrifice, or none
     *       (CR 702.153a);</li>
     *   <li>teamwork: untapped creatures with at least the total power it names to tap, or none, when theirs could
     *       reach it;</li>
     *   <li>waterbend: whether an optional one is paid, when its caster could pay it, and then up to as many untapped
     *       artifacts and creatures to tap as its generic mana, at least as many as the mana leaves unpaid
     *       (CR 701.67a, 701.67b, 601.2h);</li>
     *   <li>behold: the permanents and hand cards of its quality (CR 701.4a), as many as it beholds, or none for an
     *       optional one or one its caster pays mana for instead, which needs that mana; for a behold of a creature
     *       type chosen, the type first, among those with enough creatures; a behold paid only by a flashback cast is
     *       asked only of a cast from a graveyard;</li>
     *   <li>a creature its caster controls or a creature card revealed from their hand;</li>
     *   <li>the optional cost whose payment makes the spell choose every mode ({@link #allModesCost}): paid when the
     *       spell chose every mode, else declined unasked.</li>
     * </ul>
     *
     * @return the request with the cost named, or as it was when nothing is named yet
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest announceChoosingCost(GameData gameData, UUID playerId, Zone zone, Card physicalCard,
                                             Card face, CastRequest request, CostKey key, CostEffect cost,
                                             boolean paysManaCost, String xPrice) {
        String to = " to cast " + face.getName() + ".";
        boolean allModesCost = cost.equals(allModesCost(face));
        if (allModesCost && !choosesEveryMode(face, request)) {
            return request.toBuilder().announce(key).build();
        }
        switch (cost) {
            case CasualtyCost casualty -> {
                int power = casualty.powerAtLeastChosenX() ? announcedX(physicalCard, face, request)
                        : casualty.minimumPower();
                List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        casualty).stream().filter(id -> totalPower(gameData, List.of(id)) >= power).toList();
                return askCostObjects(gameData, playerId, request, key, candidates, List.of(), 0, 1, 0,
                        "You may choose a creature with power " + power + " or greater to sacrifice for casualty"
                                + to);
            }
            case TeamworkCost teamwork -> {
                List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        teamwork);
                if (totalPower(gameData, candidates) < teamwork.requiredPower()) {
                    if (allModesCost) {
                        throw new IllegalStateException("The additional cost of " + face.getName()
                                + " can't be paid");
                    }
                    return request.toBuilder().announce(key).build();
                }
                return askCostObjects(gameData, playerId, request, key, candidates, List.of(), allModesCost ? 1 : 0,
                        Integer.MAX_VALUE, teamwork.requiredPower(), (allModesCost ? "Choose" : "You may choose")
                                + " untapped creatures with total power " + teamwork.requiredPower()
                                + " or greater to tap for teamwork" + to);
            }
            case WaterbendCost waterbend -> {
                return announceWaterbend(gameData, playerId, physicalCard, face, request, key, waterbend,
                        paysManaCost, xPrice);
            }
            case BeholdCost behold when behold.chosenCreatureType() -> {
                if (request.beholdChosenSubtype() == null) {
                    List<CardSubtype> types = creatureTypesByCount(gameData).stream()
                            .filter(type -> additionalSpellCostService.creatureBeholdCandidates(gameData, playerId,
                                    physicalCard.getId(), type).size() >= behold.count())
                            .toList();
                    if (types.isEmpty()) {
                        if (!behold.optional()) {
                            throw new IllegalStateException("The additional cost of " + face.getName()
                                    + " can't be paid");
                        }
                        return request.toBuilder().announce(key).build();
                    }
                    askCreatureType(gameData, playerId, face, request, key, types, behold.optional(),
                            (behold.optional() ? "You may choose" : "Choose") + " a creature type and behold "
                                    + behold.count() + " creatures of that type" + to);
                }
                List<UUID> candidates = additionalSpellCostService.creatureBeholdCandidates(gameData, playerId,
                        physicalCard.getId(), request.beholdChosenSubtype());
                List<UUID> permanents = candidates.stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null).toList();
                List<UUID> cards = candidates.stream().filter(id -> !permanents.contains(id)).toList();
                return askCostObjects(gameData, playerId, request, key, permanents, cards, behold.count(),
                        behold.count(), 0, "Choose " + behold.count() + " " + request.beholdChosenSubtype().name()
                                + " creatures you control or creature cards in your hand to behold" + to);
            }
            case BeholdCost behold -> {
                if (!behold.optional() && zone != Zone.GRAVEYARD) {
                    // A behold paid only as part of flashback's cost (CR 702.34a).
                    return request;
                }
                List<UUID> permanents = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        behold);
                List<UUID> cards = additionalSpellCostService.costCardCandidates(gameData, playerId,
                        physicalCard.getId(), behold).stream().map(Card::getId).toList();
                boolean mayDecline = behold.optional() && (behold.alternativeManaCost() == null
                        || manaSidePayable(gameData, playerId, zone, physicalCard, face, request,
                        new PayManaCost(behold.alternativeManaCost())));
                String subtype = behold.subtype().name();
                return askCostObjects(gameData, playerId, request, key, permanents, cards,
                        mayDecline ? 0 : behold.count(), behold.count(), 0,
                        (mayDecline ? "You may choose " : "Choose ") + behold.count() + " " + subtype
                                + (behold.count() == 1 ? " permanent or card" : " permanents or cards")
                                + " you control or hold to behold"
                                + (behold.alternativeManaCost() != null ? ", or pay " + behold.alternativeManaCost()
                                : "") + to);
            }
            case ChooseCreatureOrRevealCreatureCardCost reveal -> {
                List<UUID> permanents = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        reveal);
                List<UUID> cards = additionalSpellCostService.costCardCandidates(gameData, playerId,
                        physicalCard.getId(), reveal).stream().map(Card::getId).toList();
                return askCostObjects(gameData, playerId, request, key, permanents, cards, 1, 1, 0,
                        "Choose a creature you control or a creature card in your hand to reveal" + to);
            }
            case PutCounterOnControlledCreatureCost counters -> {
                List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        counters);
                return askCostObjects(gameData, playerId, request, key, candidates, List.of(), 1, 1, 0,
                        "Choose a creature you control to put the counters on" + to);
            }
            default -> {
                return request;
            }
        }
    }

    /**
     * Names or asks the permanents a waterbend cost, keyed {@code key}, taps for the cast {@code request} of
     * {@code face} (CR 701.67a): an optional one its caster could pay is first asked whether it is paid
     * ({@link CastRequest#waterbendPaid}), one they couldn't is declined; one paid taps up to as many untapped
     * artifacts and creatures as its generic mana, each paying for {1} of it alone (CR 701.67b), at least as many as
     * their mana and mana abilities leave unpaid beside the rest of the cast's cost (CR 601.2h).
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when a waterbend that must be paid can't be
     */
    private CastRequest announceWaterbend(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                         CastRequest request, CostKey key, WaterbendCost waterbend,
                                         boolean paysManaCost, String xPrice) {
        int amount = waterbend.effectiveAmount(announcedX(physicalCard, face, request));
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, waterbend);
        int most = Math.min(amount, candidates.size());
        int least = reductionNeeded(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                "{" + amount + "}", most);
        if (waterbend.optional() && !Boolean.TRUE.equals(request.waterbendPaid())) {
            if (Boolean.FALSE.equals(request.waterbendPaid()) || least > most) {
                return request.toBuilder().waterbendPaid(false).announce(key).build();
            }
            Map<String, Integer> answers = new LinkedHashMap<>();
            answers.put(WATERBEND + " {" + amount + "}", 1);
            answers.put(DONT_WATERBEND, 0);
            List<String> options = new ArrayList<>(answers.keySet());
            answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
            answers.put(ChoiceContext.CastStepChoice.COST_QUESTION, ChoiceContext.CastStepChoice.WATERBEND);
            throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                    new PendingInteraction.ColorChoice(playerId, null, null,
                            new ChoiceContext.CastStepChoice(cast, CastStep.COSTS, face, answers, List.of()),
                            options, "Waterbend {" + amount + "} to cast " + face.getName() + "?")));
        }
        if (least > most) {
            throw new IllegalStateException("The waterbend cost of " + face.getName() + " can't be paid");
        }
        CastRequest named = askCostObjects(gameData, playerId, request, key, candidates, List.of(), least, most, 0,
                "Choose up to " + most + " untapped artifacts and creatures to tap, each paying for {1} of waterbend {"
                        + amount + "}, to cast " + face.getName() + ".");
        return named.toBuilder().announce(key).build();
    }

    /**
     * Names or asks the objects a cost keyed {@code key} takes or chooses among {@code permanents} and {@code cards}
     * (cards of its caster's hand, or in exile for a chosen object): at least {@code minimum} and at most
     * {@code maximum}, with a total power of at least {@code minimumTotalPower} when any are chosen. A cost no set of
     * them could pay fails the cast; one that takes none at most is left as it is; one whose only legal answer takes
     * every object offered names them unasked; otherwise the cast stops to ask, the answer taken by
     * {@link CastSessionService#answerCosts}.
     *
     * @return the request with the objects named, or as it was
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest askCostObjects(GameData gameData, UUID playerId, CastRequest request, CostKey key,
                                       List<UUID> permanents, List<UUID> cards, int minimum, int maximum,
                                       int minimumTotalPower, String prompt) {
        int available = permanents.size() + cards.size();
        if (available < minimum) {
            throw new IllegalStateException("The additional cost can't be paid");
        }
        int most = Math.min(maximum, available);
        if (most == 0) {
            return request;
        }
        if (minimum == available) {
            List<UUID> all = new ArrayList<>(permanents);
            all.addAll(cards);
            return withCostObjects(gameData, playerId, request, key, all);
        }
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                permanents, cards, most, new MultiPermanentChoiceContext.CastStepCosts(cast, key, minimum, false,
                        minimumTotalPower, false), prompt));
    }

    /**
     * {@code request} naming {@code objectIds} for the cost keyed {@code key}: the permanents among them, and the cards
     * of its caster's hand by their places there without the card cast (CR 601.2a); the cost paid with none when there
     * are none.
     *
     * @throws IllegalStateException when a hand card is no longer there
     */
    static CastRequest withCostObjects(GameData gameData, UUID playerId, CastRequest request, CostKey key,
                                       List<UUID> objectIds) {
        if (objectIds.isEmpty()) {
            return request.toBuilder().announce(key).build();
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        UUID castCardId = request.cardId();
        List<Card> handWithoutCast = hand.stream().filter(card -> !card.getId().equals(castCardId)).toList();
        List<UUID> permanentIds = new ArrayList<>();
        List<Integer> handIndices = new ArrayList<>();
        for (UUID id : objectIds) {
            int index = -1;
            for (int i = 0; i < handWithoutCast.size(); i++) {
                if (handWithoutCast.get(i).getId().equals(id)) {
                    index = i;
                }
            }
            if (index >= 0) {
                handIndices.add(index);
            } else {
                permanentIds.add(id);
            }
        }
        return request.toBuilder().pay(CostPayment.of(key, permanentIds, handIndices, List.of())).build();
    }

    /**
     * Asks the creature type a cost keyed {@code key} chooses among {@code types}, or none for an {@code optional}
     * one, answered through {@link CastSessionService#answerChoice} ({@link ChoiceContext.CastStepChoice#CREATURE_TYPE}).
     *
     * @throws CastStepStop always
     */
    private void askCreatureType(GameData gameData, UUID playerId, Card face, CastRequest request, CostKey key,
                                 List<CardSubtype> types, boolean optional, String prompt) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        for (CardSubtype type : types) {
            answers.put(type.name(), type.ordinal());
        }
        if (optional) {
            answers.put(DONT_CHOOSE_TYPE, ChoiceContext.CastStepChoice.NONE);
        }
        List<String> options = new ArrayList<>(answers.keySet());
        answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
        answers.put(ChoiceContext.CastStepChoice.COST_QUESTION, ChoiceContext.CastStepChoice.CREATURE_TYPE);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.COSTS, face, answers, List.of()), options,
                        prompt)));
    }

    /**
     * Every creature type, those of the most creatures on the battlefield first, then in their order: what a creature
     * type choice offers.
     */
    private List<CardSubtype> creatureTypesByCount(GameData gameData) {
        List<Permanent> creatures = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent)).toList();
        Map<CardSubtype, Long> counts = new LinkedHashMap<>();
        for (CardSubtype type : CardSubtype.values()) {
            if (!gameQueryService.isCreatureSubtype(type)) {
                continue;
            }
            var hasType = new com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate(type);
            counts.put(type, creatures.stream().filter(permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, hasType)).count());
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<CardSubtype, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey).toList();
    }

    /**
     * {@code cast}'s request with the answer {@code answer} to a costs step question of the kind {@code question} for
     * the cost at {@code position}: whether an optional waterbend is paid, 1 paying it
     * ({@link ChoiceContext.CastStepChoice#WATERBEND}); or the creature type a cost chooses by its ordinal,
     * {@link ChoiceContext.CastStepChoice#NONE} declining an optional one
     * ({@link ChoiceContext.CastStepChoice#CREATURE_TYPE}).
     */
    static CastRequest withCostChoice(CastRequest request, int question, int position, int answer) {
        CostKey key = CostKey.additional(position);
        if (question == ChoiceContext.CastStepChoice.WATERBEND) {
            return answer == 1 ? request.toBuilder().waterbendPaid(true).build()
                    : request.toBuilder().waterbendPaid(false).announce(key).build();
        }
        return answer == ChoiceContext.CastStepChoice.NONE ? request.toBuilder().announce(key).build()
                : request.toBuilder().beholdChosenSubtype(CardSubtype.values()[answer]).build();
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks the cards {@code cost}, an additional cost or, when
     * {@code side}, a side of an "[A] or [B]" one, takes: exiling a number of cards from its caster's graveyard (N, X,
     * or any number up to a bound), collecting evidence by mana value (CR 701.59a), discarding X cards, or several,
     * or, as a side, one, exiling any number of cards from their hand, and, as a side, foraging (CR 701.61a).
     */
    public static boolean asksCards(CostEffect cost, boolean side) {
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile -> exile.exactFromYourGraveyard() || exile.xForm()
                    || exile.anyNumberForm();
            case CollectEvidenceCost evidence -> evidence.manaSymbolColor() == null;
            case DiscardCardTypeCost discard -> (side || discard.count() > 1) && !discard.sameName()
                    && !discard.manaValueEqualsX();
            case DiscardXCardsCost ignored -> true;
            case ExileCardFromHandCost exile -> exile.anyNumberForm();
            case ForageCost ignored -> side;
            default -> false;
        };
    }

    /**
     * The question for the cards {@code cost} takes for the cast {@code request} of {@code face} from {@code zone}, or
     * {@code null} when it takes none: an exact number of graveyard cards; X of them, X announced by now (CR 107.3a);
     * any number up to its bound, at least as many as its caster's mana leaves unpaid at the reduction each gives
     * (CR 601.2h); evidence of the total mana value it names, or of its targets' (CR 701.59a), which optional evidence
     * may decline; N or X hand cards to discard, a random discard naming none; any number of hand cards to exile, at
     * least as many as the mana leaves unpaid. A graveyard cost that applies only to a cast from a graveyard applies to
     * no other.
     */
    private CardCostQuestion cardCostQuestion(GameData gameData, UUID playerId, Zone zone, Card physicalCard,
                                              Card face, CastRequest request, CostEffect cost, boolean paysManaCost,
                                              String xPrice) {
        List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                physicalCard.getId(), cost);
        String to = " to cast " + face.getName() + ".";
        int x = announcedX(physicalCard, face, request);
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.onlyFromGraveyard() && zone != Zone.GRAVEYARD -> null;
            case ExileCardsFromGraveyardCost exile when exile.xForm() -> new CardCostQuestion(Zone.GRAVEYARD,
                    candidates, x, x, null, "Choose " + x + " " + cards(x) + " to exile from your graveyard" + to);
            case ExileCardsFromGraveyardCost exile when exile.anyNumberForm() -> {
                int least = leastCardsReducing(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                        Math.min(exile.maxCards(), candidates.size()), exile.genericReductionPerCard());
                yield new CardCostQuestion(Zone.GRAVEYARD, candidates, least, exile.maxCards(), null,
                        (least > 0 ? "Choose at least " + least : "You may choose")
                                + " cards to exile from your graveyard, each reducing the cost by {"
                                + exile.genericReductionPerCard() + "}" + to);
            }
            case ExileCardsFromGraveyardCost exile -> new CardCostQuestion(Zone.GRAVEYARD, candidates,
                    exile.count(), exile.count(), null,
                    "Choose " + exile.count() + " " + cards(exile.count()) + " to exile from your graveyard" + to);
            case CollectEvidenceCost evidence -> {
                int total = additionalSpellCostService.resolveCollectEvidenceMinimumManaValue(gameData, evidence,
                        request.targetId(), request.targetIds());
                yield new CardCostQuestion(Zone.GRAVEYARD, candidates, evidence.optional() || total == 0 ? 0 : 1,
                        Integer.MAX_VALUE, total, (evidence.optional() ? "You may collect evidence " : "Collect evidence ")
                        + total + ": choose cards with total mana value " + total
                        + " or greater to exile from your graveyard" + to);
            }
            case DiscardCardTypeCost discard -> new CardCostQuestion(Zone.HAND, candidates, discard.count(),
                    discard.count(), null, "Choose " + discard.count() + " " + cards(discard.count())
                    + " to discard" + to);
            case DiscardXCardsCost discard when discard.randomSelection() -> null;
            case DiscardXCardsCost ignored -> new CardCostQuestion(Zone.HAND, candidates, x, x, null,
                    "Choose " + x + " " + cards(x) + " to discard" + to);
            case ExileCardFromHandCost exile -> {
                int least = leastCardsReducing(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                        candidates.size(), exile.genericReductionPerCard());
                yield new CardCostQuestion(Zone.HAND, candidates, least, Integer.MAX_VALUE, null,
                        (least > 0 ? "Choose at least " + least : "You may choose")
                                + " cards to exile from your hand, each reducing the cost by {"
                                + exile.genericReductionPerCard() + "}" + to);
            }
            default -> null;
        };
    }

    /**
     * The question for the cards the payments of a repeatable additional cost the cast announced take, {@code part}:
     * as many graveyard cards to exile, or hand cards to discard, as each payment takes times its payments
     * (CR 702.157a).
     */
    private CardCostQuestion repeatedCardsQuestion(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                                   CastCosts.PayableCost part) {
        boolean graveyard = part.graveyardCards() != com.github.laxika.magicalvibes.model.Takes.NONE;
        List<Card> candidates = (graveyard ? gameData.playerGraveyards : gameData.playerHands)
                .getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(physicalCard.getId())).toList();
        int count = part.count();
        return new CardCostQuestion(graveyard ? Zone.GRAVEYARD : Zone.HAND, candidates, count, count, null,
                "Choose " + count + " " + cards(count) + " to " + (graveyard ? "exile from your graveyard"
                        : "discard") + " to cast " + face.getName() + ".");
    }

    /**
     * The fewest of up to {@code most} cards, each taking {@code reductionPerCard} generic mana off the cast's total
     * cost, its caster must exile for their mana and mana abilities to pay the rest (CR 601.2h).
     */
    private int leastCardsReducing(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                   CastRequest request, boolean paysManaCost, String xPrice, int most,
                                   int reductionPerCard) {
        if (most <= 0 || reductionPerCard <= 0) {
            return 0;
        }
        int least = leastGenericReduction(gameData, playerId, physicalCard, face, request, paysManaCost, xPrice,
                most * reductionPerCard);
        return Math.min(most, (least + reductionPerCard - 1) / reductionPerCard);
    }

    /**
     * Names or asks the cards {@code question} says the cost keyed {@code key} takes: a cost no set of the cards
     * offered could pay fails the cast, but for one that may take none, which is left unpaid (evidence its caster
     * can't collect can't be chosen, CR 701.59b); a cost that takes every card offered names them unasked; otherwise
     * the cast stops to ask, with a choice of the cards whose answer {@link CastSessionService#answerCostCards} takes.
     *
     * @return the request with the cards named, or as it was
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest askCostCards(GameData gameData, UUID playerId, Card face, CastRequest request, CostKey key,
                                     CardCostQuestion question) {
        List<Card> candidates = question.candidates();
        boolean evidence = question.minimumTotal() != null;
        boolean payable = evidence
                ? candidates.stream().mapToInt(gameData::manaValueOf).sum() >= question.minimumTotal()
                : candidates.size() >= question.minimum();
        if (!payable) {
            if (question.minimum() == 0) {
                return request;
            }
            throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
        }
        int most = Math.min(question.maximum(), candidates.size());
        if (most == 0) {
            return request;
        }
        if (!evidence && question.minimum() == candidates.size()) {
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < candidates.size(); i++) {
                all.add(zoneIndexOf(gameData, playerId, question.zone(), candidates.get(i)));
            }
            return request.toBuilder().pay(question.zone() == Zone.HAND ? CostPayment.handCards(key, all)
                    : CostPayment.graveyardCards(key, all)).build();
        }
        throw new CastStepStop(request, cast -> {
            gameData.graveyardTargetOperation.castCostCards =
                    new GraveyardTargetOperationState.CastCostCards(cast, key, CastStep.COSTS, question.zone());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.MultiGraveyardChoice(playerId,
                    candidates, most, question.prompt(), question.minimum(), question.minimumTotal(), null, null));
        });
    }

    /** The place of {@code card} in {@code playerId}'s graveyard or hand ({@code zone}), the card cast out of it. */
    private static int zoneIndexOf(GameData gameData, UUID playerId, Zone zone, Card card) {
        return (zone == Zone.HAND ? gameData.playerHands : gameData.playerGraveyards)
                .getOrDefault(playerId, List.of()).indexOf(card);
    }

    /**
     * Names or asks how the cast pays {@code forage}, the side keyed {@code key} of an "[A] or [B]" cost: exiling three
     * cards of its caster's graveyard or sacrificing a Food (CR 701.61a). A way that alone could be taken is asked
     * alone, a Food or the three cards named unasked when they are the only ones; with both, one choice offers the
     * Foods and the graveyard cards, answered by {@link CastSessionService#answerCosts}.
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when neither way could be taken
     */
    private CastRequest announceForage(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                       CastRequest request, CostKey key, ForageCost forage) {
        List<UUID> foods = castPayability.foodCandidates(gameData, playerId, forage);
        List<Card> cards = additionalSpellCostService.costCardCandidates(gameData, playerId, physicalCard.getId(),
                forage);
        int count = ForageCost.GRAVEYARD_CARD_COUNT;
        String to = " to forage for " + face.getName() + ".";
        if (foods.isEmpty()) {
            return askCostCards(gameData, playerId, face, request, key, new CardCostQuestion(Zone.GRAVEYARD, cards,
                    count, count, null, "Choose " + count + " cards to exile from your graveyard" + to));
        }
        if (cards.size() < count) {
            if (foods.size() == 1) {
                return request.toBuilder().pay(CostPayment.permanents(key, foods)).build();
            }
            throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    foods, 1, new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1), "Choose a Food to sacrifice"
                            + to));
        }
        List<UUID> cardIds = cards.stream().map(Card::getId).toList();
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                foods, cardIds, count, new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1, true),
                "Choose a Food to sacrifice, or " + count + " cards to exile from your graveyard" + to));
    }

    private static String cards(int count) {
        return count == 1 ? "card" : "cards";
    }

    /**
     * A costs step question for cards: at least {@code minimum} and at most {@code maximum} of the {@code candidates}
     * in its caster's graveyard or hand ({@code zone}), with a total mana value of at least {@code minimumTotal} when
     * that isn't {@code null} (evidence), asked with {@code prompt}.
     */
    private record CardCostQuestion(Zone zone, List<Card> candidates, int minimum, int maximum, Integer minimumTotal,
                                    String prompt) {
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks the permanents {@code cost}, an additional cost of
     * {@code face} or a side of one, takes: a sacrifice of several, of any number or of half of them, or an optional
     * one; a tap of N, of any number, or of creatures that each pay for {1}; a return of one or of any number of
     * permanents its caster controls; putting counters on a creature they control, but for an optional one whose
     * payment makes the spell choose every mode, which its caster announces before the modes; and exiling a
     * permanent they control.
     */
    public static boolean asksPermanents(Card face, CostEffect cost) {
        return switch (cost) {
            case SacrificePermanentCost sacrifice -> (sacrifice.multiple() || sacrifice.optional())
                    && !sacrifice.xForm() && !sacrifice.allForm();
            case TapMultiplePermanentsCost tap -> tap.count() instanceof Fixed;
            case TapAnyNumberOfPermanentsCost ignored -> true;
            case TapCreaturesForManaCost ignored -> true;
            case ReturnPermanentToHandCost returned -> !returned.anyController() && returned.count() == 1;
            case PutCounterOnControlledCreatureCost counters -> (counters.amount() instanceof Fixed
                    || counters.amount() instanceof XValue && face.getXValueCap() != null)
                    && !counters.equals(CastPayability.optionalAllModesCost(face));
            case ExilePermanentCost ignored -> true;
            default -> false;
        };
    }

    /**
     * How many of the {@code available} permanents that could pay {@code cost} the costs step takes, and its prompt: an
     * exact count, any number (at least as many creatures tapped to pay for {1} each as its caster's mana leaves
     * unpaid, CR 601.2h), half the permanents its filter matches rounded up, or none for a cost that may be declined.
     */
    private CostObjectQuestion costObjectQuestion(GameData gameData, UUID playerId, Card physicalCard, Card face,
                                                  CastRequest request, CostEffect cost, int available,
                                                  boolean paysManaCost, String xPrice) {
        String to = " to cast " + face.getName() + ".";
        return switch (cost) {
            case SacrificePermanentCost sacrifice when sacrifice.halfForm() -> {
                int required = sacrifice.halfOf((int) gameData.playerBattlefields.getOrDefault(playerId, List.of())
                        .stream().filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData,
                                permanent, sacrifice.filter())).count());
                yield new CostObjectQuestion(required, required,
                        "Choose " + required + " " + permanents(sacrifice.description()) + " to sacrifice" + to);
            }
            case SacrificePermanentCost sacrifice when sacrifice.anyNumberForm() -> new CostObjectQuestion(0,
                    sacrifice.count(), "Choose any number of " + permanents(sacrifice.description())
                    + " to sacrifice" + to);
            case SacrificePermanentCost sacrifice when sacrifice.optional() -> new CostObjectQuestion(0, 1,
                    "You may choose " + permanent(sacrifice.description()) + " to sacrifice" + to);
            case SacrificePermanentCost sacrifice -> new CostObjectQuestion(sacrifice.count(), sacrifice.count(),
                    "Choose " + sacrifice.count() + " " + permanents(sacrifice.description()) + " to sacrifice" + to);
            case TapMultiplePermanentsCost tap -> {
                int count = ((Fixed) tap.count()).value();
                yield new CostObjectQuestion(count, count, "Choose " + count + " untapped "
                        + (count == 1 ? "permanent" : "permanents") + " to tap" + to);
            }
            case TapAnyNumberOfPermanentsCost ignored -> new CostObjectQuestion(0, Integer.MAX_VALUE,
                    "Choose any number of untapped permanents to tap" + to);
            case TapCreaturesForManaCost ignored -> {
                int least = leastGenericReduction(gameData, playerId, physicalCard, face, request, paysManaCost,
                        xPrice, available);
                yield new CostObjectQuestion(least, Integer.MAX_VALUE,
                        "Choose untapped creatures to tap, each paying for {1}" + to);
            }
            case ReturnPermanentToHandCost returned when returned.anyNumber() -> new CostObjectQuestion(0,
                    Integer.MAX_VALUE, "Choose any number of permanents to return to their owner's hand" + to);
            case ReturnPermanentToHandCost ignored -> new CostObjectQuestion(1, 1,
                    "Choose a permanent to return to its owner's hand" + to);
            case PutCounterOnControlledCreatureCost counters -> new CostObjectQuestion(counters.optional() ? 0 : 1,
                    1, (counters.optional() ? "You may choose" : "Choose")
                    + " a creature you control to put the counters on" + to);
            case ExilePermanentCost exile -> new CostObjectQuestion(1, 1,
                    "Choose " + permanent(exile.description()) + " to exile" + to);
            default -> throw new IllegalStateException("No permanents to ask for " + cost);
        };
    }

    private static String permanents(String description) {
        return description == null ? "permanents" : description;
    }

    private static String permanent(String description) {
        return description == null ? "a permanent" : description;
    }

    /**
     * A costs step question: at least {@code minimum} and at most {@code maximum} permanents, asked with
     * {@code prompt}.
     */
    private record CostObjectQuestion(int minimum, int maximum, String prompt) {
    }

    /**
     * The least and the most X may be for the X in {@code face}'s additional costs (CR 107.3a), or {@code null} when
     * none has one: the life its caster could pay for "pay X life" (none when they can't pay life, CR 119.4, 119.8),
     * a "choose a number" cost's range, the cards of its caster's graveyard or hand, the card cast aside, that "exile X
     * cards from your graveyard" or "discard X cards" could take (CR 118.3), and no bound for "blight X", whose bound
     * the card sets ({@link #xValueCap}); {@code life} when X is paid in life.
     */
    private XBounds additionalCostX(GameData gameData, UUID playerId, Card physicalCard, Card face) {
        XBounds bounds = null;
        for (CostEffect cost : face.getCastingCosts()) {
            XBounds own = switch (cost) {
                case ExileCardsFromGraveyardCost exile when exile.xForm() -> new XBounds(
                        exile.requireAtLeastOne() ? 1 : 0, additionalSpellCostService.costCardCandidates(gameData,
                        playerId, physicalCard.getId(), exile).size(), false);
                case DiscardXCardsCost discard -> new XBounds(0, additionalSpellCostService.costCardCandidates(
                        gameData, playerId, physicalCard.getId(), discard).size(), false);
                case PayLifeCost life when life.amount() instanceof XValue -> new XBounds(0,
                        gameQueryService.canPayLifeForCosts(gameData, playerId)
                                ? Math.max(0, gameData.getLife(playerId)) : 0, true);
                case PutCounterOnControlledCreatureCost counters when counters.amount() instanceof XValue ->
                        new XBounds(0, Integer.MAX_VALUE, false);
                case ChooseXValueCost choose -> new XBounds(choose.minValue(), choose.maxValue(), false);
                default -> null;
            };
            if (own != null) {
                bounds = bounds == null ? own : new XBounds(Math.max(bounds.minimum(), own.minimum()),
                        Math.min(bounds.maximum(), own.maximum()), bounds.life() || own.life());
            }
        }
        return bounds;
    }

    /** The bounds of an X in additional costs ({@link #additionalCostX}). */
    private record XBounds(int minimum, int maximum, boolean life) {
    }

    /**
     * The most X may be by {@code face}'s own bound on it ("X can't be greater than the greatest toughness among
     * creatures you control"), unbounded when it has none.
     */
    private int xValueCap(GameData gameData, UUID playerId, Card face) {
        return face.getXValueCap() == null ? Integer.MAX_VALUE : Math.max(0, amountEvaluationService.evaluate(
                gameData, face.getXValueCap(), AmountContext.forCasting(playerId, 0, face)));
    }

    private static boolean announcesSide(CastRequest request, int position) {
        return request.costPayments().stream().anyMatch(payment -> payment.key().group() == CostKey.Group.ADDITIONAL
                && payment.key().part() == position && payment.key().choosesAlternative());
    }

    /**
     * {@code request} announcing side {@code side} of the "[A] or [B]" additional cost at {@code position} (CR 601.2b)
     * by a payment keyed to it that names no object: a side that takes objects has them asked as the cast pays it.
     */
    static CastRequest withCostWay(CastRequest request, int position, int side) {
        return request.toBuilder().announce(CostKey.alternative(CostKey.Group.ADDITIONAL, position, side)).build();
    }

    /** Stops the cast to ask whether {@code face}'s {@code kicker} is paid. */
    private void askKicker(GameData gameData, UUID playerId, Card face, KickerEffect kicker, CastRequest request) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Pay the kicker cost (" + CastPayability.kickerWords(kicker, kicker.cost())
                + ")", 1);
        answers.put("Don't pay the kicker cost", 0);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.KICKER, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Pay the kicker cost of " + face.getName() + "?")));
    }

    /** Stops the cast to ask whether {@code face}'s {@code buyback} cost is paid (CR 601.2b, 702.27a). */
    private void askBuyback(GameData gameData, UUID playerId, Card face, BuybackEffect buyback, CastRequest request) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Pay the buyback cost (" + CastPayability.buybackWords(buyback) + ")", 1);
        answers.put("Don't pay the buyback cost", 0);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.BUYBACK, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Pay the buyback cost of " + face.getName() + "?")));
    }

    /**
     * Whether the cast is offered {@code buyback} (CR 601.2b, 702.27a): its costs other than mana could be paid with
     * what its caster has (the permanents it sacrifices, the cards it discards, the life it pays, CR 118.3); and its
     * mana, with its buyback cost changes, could be paid beside the mana the cast pays otherwise ({@link #paidMana},
     * its kicker's when {@code kicked}), spent as though of any type when the cast an effect makes lets it be
     * (CR 609.4b).
     */
    private boolean offersBuyback(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                  BuybackEffect buyback, boolean kicked) {
        if (!CastPayability.nonManaBuybackCosts(buyback).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true))) {
            return false;
        }
        if (!buyback.hasManaCost()) {
            return true;
        }
        CastSource source = gameData.castSourceOf(playerId);
        String paid = paidMana(gameData, face, kicked, source, physicalCard.getId()) + buyback.cost();
        Card costed = costed(physicalCard, face);
        int spellModifier = castingCostService.getCastCostModifier(gameData, playerId, costed, 0, zone);
        // The buyback's own cost changes, without the spell's reduction its generic mana couldn't absorb, which the
        // spell's modifier already takes off the total here (CR 601.2f).
        ManaCost ownManaCost = gameData.manaCostOf(face);
        int buybackModifier = castingCostService.getBuybackCostModifier(gameData, playerId, face)
                - Math.min(0, castingCostService.getCastCostModifier(gameData, playerId, face)
                + (ownManaCost == null ? 0 : ownManaCost.getGenericCost()));
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(paid).canPay(potential, spendContext(gameData, playerId, potential, face, kicked,
                source == null ? null : source.resolution()), 0, spellModifier + buybackModifier);
    }

    /**
     * Announces how many of the Phyrexian mana symbols of {@code face}'s mana cost the cast pays with 2 life each
     * rather than with mana ({@link CastStep#PHYREXIAN}, CR 601.2b, 107.4f): its black symbols count among them while
     * its caster may pay life for black mana. Asked only when the cast pays that mana cost ({@code paysManaCost}) and
     * the request doesn't announce it, from 0 to as many as its caster's life could pay for (CR 119.4); with only 0
     * possible, 0 is announced unasked.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announcePhyrexian(GameData gameData, UUID playerId, Card face, CastRequest request,
                                          boolean paysManaCost) {
        CastRequest answered = request.answering(CastStep.PHYREXIAN);
        int symbols = paysManaCost && request.phyrexianLifeCount() == null
                ? phyrexianSymbols(gameData, playerId, face) : 0;
        if (symbols == 0) {
            return answered;
        }
        boolean lifePayable = gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameQueryService.canPayLifeForCosts(gameData, playerId);
        int most = lifePayable ? Math.min(symbols, Math.max(0, gameData.getLife(playerId)) / 2) : 0;
        if (most == 0) {
            return answered.toBuilder().phyrexianLifeCount(0).build();
        }
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.XValueChoice(playerId, 0, most,
                        GameText.builder()
                                .text("Choose how many Phyrexian mana symbols to pay with 2 life each to cast ")
                                .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                        GameText.of(FaceDownVisibility.ref(gameData, face)), false, null, null, null, false, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.PHYREXIAN, face, Map.of(), List.of()))));
    }

    /**
     * The Phyrexian mana symbols of {@code face}'s mana cost, its black mana symbols among them while
     * {@code playerId} may pay 2 life for each black mana (K'rrik), as the payment reads them.
     */
    private int phyrexianSymbols(GameData gameData, UUID playerId, Card face) {
        ManaCost cost = gameData.manaCostOf(face);
        if (cost == null) {
            return 0;
        }
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        return cost.getPhyrexianManaCount();
    }

    /**
     * Whether the cast in progress by {@code playerId} of {@code physicalCard} pays its mana cost, known before its
     * modes: not when the effect that casts it sets a price ({@link CastSource.ResolutionCast#price}) or names
     * an alternative cost for it.
     */
    private static boolean paysManaCost(GameData gameData, UUID playerId, Card physicalCard) {
        return paysManaCost(gameData, physicalCard.getId(), gameData.castSourceOf(playerId));
    }

    /** {@link #paysManaCost(GameData, UUID, Card)} for the card {@code physicalCardId} cast from {@code source}. */
    private static boolean paysManaCost(GameData gameData, UUID physicalCardId, CastSource source) {
        if (source != null && source.resolution() != null && source.resolution().replacementManaCost() != null) {
            return false;
        }
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCardId);
        return alternativeCostId == null || HandAlternativeCost.MANA_COST_ID.equals(alternativeCostId);
    }

    /**
     * Whether {@code playerId}'s mana abilities could add mana to what they have now (CR 605.3a): only then is a cast
     * their mana can't pay stopped to let them activate those abilities before paying (CR 601.2g).
     */
    boolean manaAbilitiesCouldAddMana(GameData gameData, UUID playerId) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        return potentialManaService.buildManaWindowPool(gameData, playerId).getTotalAllMana()
                > (pool == null ? 0 : pool.getTotalAllMana());
    }

    /**
     * The mana the cast {@code cast} of {@code face} pays at its payment step (CR 601.2g), as announced so far, for a
     * player who activates mana abilities before answering it (the AI): its mana cost or the price the effect sets,
     * less the Phyrexian symbols it announced paying with life, its kicker, its buyback, its repeated additional costs
     * and the escalate or entwine mana its modes owe (CR 601.2f), its {X} paid as generic mana. Its cost increases and
     * reductions aren't counted in it.
     *
     * @param manaCost the mana symbols it pays, without {X}; never empty
     * @param xValue the X announced for it, 0 when its cost has no {X}
     * @param xGeneric the generic mana its {X} symbols pay
     */
    public record PaymentCost(String manaCost, int xValue, int xGeneric) {
    }

    /**
     * The {@link PaymentCost} of the cast {@code cast}, of {@code face}, asked its payment step, the escalate or
     * entwine mana its modes owe judged by {@code additionalSpellCostService}.
     */
    public static PaymentCost paymentCost(GameData gameData, GameData.SpellCastReplay cast, Card face,
                                          AdditionalSpellCostService additionalSpellCostService) {
        CastRequest request = cast.request();
        EscalateCost escalate = escalateOf(face);
        String escalateMana = escalate == null || escalate.manaCost() == null || request.isOpen(CastStep.MODES) ? ""
                : additionalSpellCostService.escalateManaSuffix(face, escalate,
                additionalSpellCostService.countChosenModes(face, request.xValue()));
        String price = paidPrice(gameData, face, cast.castSource(), cast.castCardId());
        int xSymbols = price == null ? 0 : (price.length() - price.replace("{X}", "").length()) / 3;
        int x = xSymbols == 0 ? 0 : request.xValue();
        if (price != null && !price.isEmpty() && request.phyrexianLifeCount() != null
                && request.phyrexianLifeCount() > 0) {
            // The Phyrexian symbols announced as paid with life aren't paid with mana (CR 601.2b, 107.4f).
            price = new ManaCost(price).withoutPhyrexianSymbols(request.phyrexianLifeCount()).toManaCostString();
        }
        KickerEffect kicker = request.kicked() ? gameData.kickerOf(face) : null;
        BuybackEffect buyback = request.buyback() ? CastCosts.buybackOf(face) : null;
        String cost = (price == null ? "" : price.replace("{X}", ""))
                + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "")
                + (buyback != null && buyback.hasManaCost() ? buyback.cost() : "")
                + String.join("", request.repeatedAdditionalCosts()) + escalateMana;
        return new PaymentCost(cost.isBlank() ? "{0}" : cost, x, x * xSymbols);
    }

    /**
     * Asks the caster of {@code cast}, whose mana can't pay its total cost, to activate mana abilities and pay, or not
     * cast it (CR 601.2g, 601.2h); the question is a mana payment, so mana abilities may be activated while it is
     * open (CR 605.3a). A cast its caster must make if able ({@link CastSource.ResolutionCast#mustCast}) isn't offered
     * to be left uncast while the mana they could make would pay for {@code card}: its offered options (kicker, X)
     * were bounded by that mana, so paying is then possible.
     */
    void askPayment(GameData gameData, GameData.SpellCastReplay cast, Card card) {
        UUID playerId = cast.player().getId();
        boolean mustPay = cast.castSource() != null && cast.castSource().resolution() != null
                && cast.castSource().resolution().mustCast()
                && gameActionAvailabilityService.isCardPlayable(gameData, playerId, card,
                potentialManaService.buildManaWindowPool(gameData, playerId), 0);
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put(PAY, 1);
        if (!mustPay) {
            answers.put(DONT_PAY, 0);
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null,
                null, new ChoiceContext.CastStepChoice(cast, CastStep.PAYMENT, card, answers, List.of()),
                new ArrayList<>(answers.keySet()), mustPay
                ? "Activate mana abilities to pay for " + card.getName() + ", then pay: it must be cast if able."
                : "Activate mana abilities to pay for " + card.getName() + ", then pay, or don't cast it."));
    }

    /**
     * Whether the cast is offered {@code kicker} (CR 601.2b, 702.33a): its costs other than mana could be paid with what
     * its caster has (a permanent to sacrifice, tap or return, a card to discard, life, a forage); its mana could be
     * paid beside the mana the cast pays otherwise ({@link #paidMana}), with the spell's mana cost when
     * {@code paysManaCost}, spent as though of any type when the cast an effect makes lets it be (CR 609.4b); a kicker
     * with {X} for at least the card's least X (CR 107.3a), unless the price the cast pays has an {X} of its own; and,
     * when kicking the spell asks for targets, with those targets (CR 601.2c).
     */
    private boolean offersKicker(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                 KickerEffect kicker, boolean paysManaCost) {
        if (!castTargetSupport.kickedTargetsExist(gameData, face, playerId)
                || !CastPayability.nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true))) {
            return false;
        }
        CastSource source = gameData.castSourceOf(playerId);
        if (kickerWithX(gameData, face) == kicker) {
            String price = paidPrice(gameData, face, source, physicalCard.getId());
            return (price == null || price.isEmpty() || !new ManaCost(price).hasX())
                    && kickerMaxX(gameData, playerId, zone, physicalCard, face, kicker, List.of())
                    >= Math.max(0, face.getMinimumXValue());
        }
        if (!kicker.hasManaCost()) {
            return true;
        }
        com.github.laxika.magicalvibes.model.AnyManaSpending spending = source != null
                && source.resolution() != null && source.resolution().anyManaType()
                ? com.github.laxika.magicalvibes.model.AnyManaSpending.ANY_TYPE
                : com.github.laxika.magicalvibes.model.AnyManaSpending.NONE;
        if (!(paysManaCost
                ? castPayability.kickerPayableWithManaCost(gameData, playerId, face, zone, kicker,
                spending)
                : castPayability.kickerPayable(gameData, playerId, face, zone, kicker))) {
            return false;
        }
        String paid = paidMana(gameData, face, true, source, physicalCard.getId());
        int tax = castingCostService.getCastCostModifier(gameData, playerId, costed(physicalCard, face), 0, zone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(paid).canPay(potential, spendContext(gameData, playerId, potential, face, true,
                source == null ? null : source.resolution()), 0, tax);
    }

    /**
     * The greatest X its caster's mana could pay for {@code xCost}, {@code face}'s mana cost or the price paid instead,
     * with its kicker when it is kicked and the payments of its repeatable additional costs announced,
     * {@code repeatedPayments}.
     */
    private int maxX(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face, String xCost,
                     boolean kicked, List<String> repeatedPayments) {
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        String cost = xCost + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "")
                + String.join("", repeatedPayments);
        CastSource source = gameData.castSourceOf(playerId);
        // A price whose {X} is reduced once X is announced (CR 601.2f) lets X go as far beyond the mana as it reduces.
        int tax = castingCostService.getCastCostModifier(gameData, playerId, costed(physicalCard, face), 0, zone)
                - (source == null || source.resolution() == null ? 0 : source.resolution().priceXReduction());
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(cost).calculateMaxX(potential, spendContext(gameData, playerId, potential, face, kicked,
                source == null ? null : source.resolution()), tax);
    }

    /**
     * {@code face} as its cost is judged: a cost change kept for the card (an exile cast's reduction) applies to
     * whichever face it is cast as, so an Adventure face is judged with the card's identity, as its cast pays.
     */
    private static Card costed(Card physicalCard, Card face) {
        return face.getId().equals(physicalCard.getId()) ? face : physicalCard.createRuntimeCopyWithFace(face);
    }

    /** {@code face}'s kicker when its mana has an {X} ("Kicker {X}"), else {@code null}. */
    private static KickerEffect kickerWithX(GameData gameData, Card face) {
        KickerEffect kicker = gameData.kickerOf(face);
        return kicker != null && kicker.hasManaCost() && new ManaCost(kicker.cost()).hasX() ? kicker : null;
    }

    /**
     * The greatest X of {@code kicker}, a kicker with {X} (CR 107.3a), its caster's mana and mana abilities could pay
     * with the mana the cast of {@code face} pays besides ({@link #paidMana}) and the payments of its repeatable
     * additional costs announced, {@code repeatedPayments} (CR 601.2f, 601.2h): X spent only in the colors the kicker
     * names, each color at most once when it says so (Emblazoned Golem); -1 when not even X 0 could be paid.
     */
    private int kickerMaxX(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                           KickerEffect kicker, List<String> repeatedPayments) {
        CastSource source = gameData.castSourceOf(playerId);
        ManaCost cost = new ManaCost(paidMana(gameData, face, false, source, physicalCard.getId()) + kicker.cost()
                + String.join("", repeatedPayments));
        int tax = castingCostService.getCastCostModifier(gameData, playerId, costed(physicalCard, face), 0, zone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        var context = spendContext(gameData, playerId, potential, face, true,
                source == null ? null : source.resolution());
        if (!kicker.hasXColorRestriction()) {
            return cost.canPay(potential, context, 0, tax) ? cost.calculateMaxX(potential, context, tax) : -1;
        }
        int most = kicker.xUsesEachColorAtMostOnce()
                ? (int) kicker.xColorRestrictions().stream().filter(color -> potential.get(color) > 0).count()
                : MOST_REPEATS;
        int payable = -1;
        while (payable < most
                && cost.canPay(potential, context, payable + 1, kicker.xColorRestrictions(), tax)) {
            payable++;
        }
        return payable;
    }

    /**
     * How {@code playerId} may spend the mana of {@code pool} on {@code face}, with mana spent as though it were mana
     * of any type when the cast {@code resolution} makes says so (CR 609.4b); {@code resolution} {@code null} for a cast
     * no effect makes.
     */
    private com.github.laxika.magicalvibes.model.ManaSpendContext spendContext(GameData gameData, UUID playerId,
                                                                             ManaPool pool, Card face,
                                                                             CastSource.ResolutionCast resolution) {
        return spendContext(gameData, playerId, pool, face, false, resolution);
    }

    /**
     * {@link #spendContext(GameData, UUID, ManaPool, Card, CastSource.ResolutionCast)} for {@code face} cast kicked
     * when {@code kicked}, which mana spendable only on kicked spells may pay for.
     */
    private com.github.laxika.magicalvibes.model.ManaSpendContext spendContext(GameData gameData, UUID playerId,
                                                                             ManaPool pool, Card face,
                                                                             boolean kicked,
                                                                             CastSource.ResolutionCast resolution) {
        ManaPaidFor.Spell spell = ManaPaidFor.Spell.of(face, kicked, 0);
        if (manaSpendRules == null || resolution == null || !resolution.anyManaType()) {
            return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, spell);
        }
        return manaSpendRules.contextFor(gameData, playerId, pool, spell,
                com.github.laxika.magicalvibes.model.ManaSpendPermissions.of(
                        com.github.laxika.magicalvibes.model.AnyManaSpending.AS_THOUGH_ANY_COLOR));
    }

    /**
     * The most X can be when {@code face} returns exactly X target cards from its caster's graveyard ("Return X target
     * creature cards from your graveyard to the battlefield"): the number of legal targets, so the X announced leaves a
     * legal set of targets (CR 601.2c). Unbounded for any other spell.
     */
    private int xTargetCardCap(GameData gameData, UUID playerId, Card face) {
        for (CardEffect effect : face.getCastingCostsAndSpellEffects()) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                    && returnEffect.xScaled()) {
                return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(card -> predicateEvaluationService.matchesCardPredicate(card, returnEffect.filter(),
                                face.getId(), gameData, playerId))
                        .count();
            }
        }
        return Integer.MAX_VALUE;
    }

    /** Whether {@code cardId} is a card in a graveyard. */
    private static boolean inAGraveyard(GameData gameData, UUID cardId) {
        return gameData.playerGraveyards.values().stream()
                .anyMatch(graveyard -> graveyard.stream().anyMatch(card -> card.getId().equals(cardId)));
    }

    /** {@code request} with X {@code x}, the modal X when {@code modalX}, the X step closed. */
    static CastRequest withX(CastRequest request, int x, boolean modalX) {
        CastRequest.Builder builder = request.answering(CastStep.X).toBuilder();
        return (modalX ? builder.modalXValue(x) : builder.xValue(x)).build();
    }

    /**
     * Whether {@code card} declares a single group of targets, all optional ("up to N"), so it may be cast choosing
     * none.
     */
    private static boolean choosesUpToZeroTargets(Card card, int xValue) {
        return !card.isAura() && card.getTargetGroups().size() == 1
                && !card.hasDynamicTargetCount() && card.getEffectiveMinTargets(xValue) == 0;
    }

    private static boolean needsTarget(Card card, List<CardEffect> effects) {
        return EffectResolution.needsTarget(effects, List.of(), card.isAuraThatRequiresAttachment(),
                card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(effects)
                || EffectResolution.requiresTargetOnlyThroughTargetGroup(card, effects, card.getTargetFilter());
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
        return castPayability.manaPayableWithManaAbilities(gameData, playerId,
                new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(zone)), cost);
    }
}
