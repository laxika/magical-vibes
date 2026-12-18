package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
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
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport;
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
 * modes, whether it pays its kicker, how many times it pays its repeatable additional costs, its X, its targets, the
 * card it reveals for an additional cost, and the cards it exiles for delve once its total cost is known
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

    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired @Lazy private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    @Autowired @Lazy private FreeCastTargetSupport freeCastTargetSupport;
    @Autowired @Lazy private ExileCastTargetSupport exileCastTargetSupport;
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
    @Autowired @Lazy private ValidTargetService validTargetService;
    @Autowired @Lazy private PlayerInputService playerInputService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.cast.CastingPermissionService
            castingPermissionService;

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
                    && (resolution == null || resolution.allows(face))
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
     * Whether {@code face}, the characteristics a spell is cast with, may be cast from {@code zone} while an effect
     * resolves: no zone restriction (a card cast only from a graveyard), casting prohibition or "cast only during"
     * restriction stops it (CR 601.3).
     */
    private boolean faceMayBeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        return (zone == Zone.GRAVEYARD || !face.isCastOnlyFromGraveyard())
                && gameQueryService.canCastSpellFromZone(gameData, face, zone, playerId)
                && castingPermissionService.canCastDuringResolution(gameData, playerId, face)
                && castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, face);
    }

    /** {@code request} casting {@code face} of its card, the face step closed. */
    static CastRequest withFace(CastRequest request, SpellFace face) {
        CastRequest.Builder builder = request.answering(CastStep.FACE).toBuilder();
        switch (face) {
            case ADVENTURE -> builder.adventure(true);
            case BACK_FACE -> builder.xValue(1);
            case CARD -> { }
            case FIRST_HALF, SECOND_HALF -> throw new IllegalArgumentException("A split card's half is a mode");
        }
        return builder.build();
    }

    /**
     * The characteristics {@code card} is cast with as {@code face}, or {@code null} when it has no such face: a split
     * card's half has that half's characteristics alone (CR 709.3b), and the card cast as itself both halves'
     * (CR 702.102b).
     */
    public static Card characteristics(Card card, SpellFace face) {
        return switch (face) {
            case CARD -> card;
            case ADVENTURE -> CastingPermissionService.adventureSpellCharacteristics(card);
            case BACK_FACE -> CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            case FIRST_HALF -> splitHalf(card, 0);
            case SECOND_HALF -> splitHalf(card, 1);
        };
    }

    /**
     * The faces {@code card} may be cast as whose own characteristics {@code admits} (CR 709.3a, 712.8c, 716.3a): what
     * an effect that lets "a [kind of] spell" be cast offers.
     */
    public static Set<SpellFace> facesWhere(Card card, Predicate<Card> admits) {
        Set<SpellFace> faces = EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.values()) {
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
        ChooseOneEffect castModal = modalAsCast(gameData, face, modal, gameData.castSourceOf(playerId));
        if (request.isOpen(CastStep.KICKER) && FreeCastCostAnnouncementSupport.kickerChangesModeCount(face)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (kicker != null && offersKicker(gameData, playerId, gameData.castingSourceZone(playerId), face, kicker,
                    paysManaCost(gameData, playerId, physicalCard))) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
        }
        ModeQuestion question = modeQuestion(gameData, playerId, physicalCard.getId(), face, modal, castModal,
                List.of(), request.kicked(), gameData.castSourceOf(playerId));
        if (question.offered().isEmpty()) {
            throw new IllegalStateException("No mode of the spell can be chosen");
        }
        if (question.offered().size() == 1 && !question.mayStop() && question.maximumChoices() == 1) {
            return withModes(request, castModal, List.copyOf(question.offered().values()));
        }
        throw new CastStepStop(request, cast -> askModes(gameData, cast, face, question, List.of()));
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
        askModes(gameData, cast, face, question, chosen);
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
                          List<Integer> chosen) {
        Map<String, Integer> answers = new LinkedHashMap<>(question.offered());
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
                || price == null && freeCastCostAnnouncementSupport.offersAlternativeCost(gameData, playerId, half,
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
        // A split card's halves are no modes of a modal spell (CR 709.3).
        return source instanceof CastSource.OutsideGame outside && !SplitCards.isSplitCard(face)
                && gameData.mayChooseAdditionalModeFromOutsideGame(outside.cardId())
                ? SpellCastingService.withAdditionalMode(modal) : modal;
    }

    /** The modal of {@code face} its caster chooses modes from as it is cast, or {@code null}. */
    /**
     * Whether {@code modal} chooses exactly one mode, however it is cast: no kicker, condition, optional cost, budget
     * or X lets it choose more.
     */
    static boolean choosesOneMode(ChooseOneEffect modal) {
        return modal.choicesRequired() == 1 && modal.choicesMax() == 1 && modal.choicesMaxCondition() == null
                && !modal.allModesWhenOptionalCostPaid() && !modal.anyNumberWhenConditionMet()
                && !modal.choicesEqualModalXValue() && !modal.isBudgeted();
    }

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
     * Announces whether the spell pays its kicker, its X and its targets (CR 601.2b, 601.2c), once the cost it pays
     * is known. Does nothing when none is open; otherwise the cast stops, to ask the first that has a choice to make,
     * or, when none has, to be made again with each closed.
     *
     * @param faceDown     whether the card is cast face down, without its kicker
     * @param paysManaCost whether the cast pays {@code face}'s mana cost: its X is announced then (CR 107.3b);
     *                     a kicker is announced either way, an additional cost (CR 702.33a)
     * @param xPrice       the price that includes {X} a resolution cast pays instead of the mana cost (a miracle,
     *                     madness or suspend cost), whose X is announced instead (CR 107.3b, 601.2b); {@code null} for
     *                     none
     * @throws CastStepStop whenever a step was open
     * @throws IllegalStateException when the spell has no legal target
     */
    void announceCosts(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                       CastRequest request, boolean faceDown, boolean paysManaCost, String xPrice) {
        if (!request.isOpen(CastStep.COST_WAY) && !request.isOpen(CastStep.KICKER)
                && !request.isOpen(CastStep.REPEATS) && !request.isOpen(CastStep.X)
                && !request.isOpen(CastStep.TARGETS) && !request.isOpen(CastStep.REVEAL)
                && !request.isOpen(CastStep.DELVE)) {
            return;
        }
        if (request.isOpen(CastStep.COST_WAY)) {
            request = announceCostWays(gameData, playerId, face, request);
        }
        if (request.isOpen(CastStep.KICKER)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (!faceDown && kicker != null && offersKicker(gameData, playerId, zone, face, kicker, paysManaCost)) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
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
            if (xCost != null) {
                int minimum = Math.max(0, Math.max(face.getMinimumXValue(), paysOwnX ? 0 : priceMinimumX(gameData)));
                int maximum = Math.min(maxX(gameData, playerId, zone, physicalCard, face, xCost, request.kicked()),
                        xTargetCardCap(gameData, playerId, face));
                if (maximum > minimum) {
                    CastRequest asked = request;
                    Map<String, Integer> answers = Map.of(ChoiceContext.CastStepChoice.MODAL_X, modalX ? 1 : 0);
                    throw new CastStepStop(asked, cast -> interactionHandlerRegistry.begin(gameData,
                            PendingInteraction.XValueChoice.forCastStep(playerId, minimum, maximum,
                                    GameText.builder().text("Choose a value for X to cast ")
                                            .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                                    GameText.of(FaceDownVisibility.ref(gameData, face)),
                                    xCost,
                                    new ChoiceContext.CastStepChoice(cast, CastStep.X, face, answers, List.of()))));
                }
                request = withX(request, minimum, modalX);
            } else {
                request = request.answering(CastStep.X);
            }
        }
        if (request.isOpen(CastStep.TARGETS)) {
            Card prepared = face.createRuntimeCopy();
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
            // a modal spell's from the one mode it chooses (Fire // Ice's Fire).
            List<CardEffect> asCast = EffectResolution.resolveEffects(effects, request.kicked(), null);
            CardEffect division = modal && !choosesOneMode(printedModal) ? null : sessionDivision(prepared, asCast);
            if (division != null) {
                // A modal spell's targets are judged by the modes chosen, which its request's X encodes.
                announceDivision(gameData, playerId, face, prepared, asCast, division, request, xValue,
                        modal ? request.xValue() : xValue);
            }
            if (needsTarget(prepared, effects)) {
                List<UUID> candidates = exileCastTargetSupport.firstSlotCandidates(gameData, prepared, effects,
                        playerId);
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
                        ? exileCastTargetSupport.hasLegalTargetSet(gameData, prepared, playerId,
                        modal ? request.xValue() : null)
                        : !candidates.isEmpty();
                if (!hasLegalTargets) {
                    throw new IllegalStateException("The spell has no legal target");
                }
                int targetX = xValue;
                throw new CastStepStop(request, cast -> freeCastTargetSupport.begin(gameData, playerId,
                        new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, targetX,
                        cast.request().kicked(), candidates, "Choose a target for " + face.getName() + "."));
            }
            request = request.answering(CastStep.TARGETS);
        }
        if (request.isOpen(CastStep.REVEAL)) {
            request = announceReveal(gameData, playerId, face, request);
        }
        if (request.isOpen(CastStep.DELVE)) {
            request = announceDelve(gameData, playerId, zone, physicalCard, face, request, paysManaCost, xPrice);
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
     * options already announced (CR 601.2h); for a spell whose number of targets the payments set, no more than it
     * has legal targets for (CR 601.2c).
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
        if (paymentsSetTargets(face)) {
            most = Math.min(most, legalTargetCount(gameData, playerId, face, MOST_REPEATS, request.kicked()) - 1
                    - earlier);
        }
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
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCardId);
        String paid = price != null ? price
                : alternativeCostId == null || HandAlternativeCost.MANA_COST_ID.equals(alternativeCostId)
                ? gameData.baseManaCostOf(face) : "";
        KickerEffect kicker = request.kicked() ? gameData.kickerOf(face) : null;
        return (paid == null ? "" : paid.replace("{X}", ""))
                + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "");
    }

    /**
     * Whether {@code face} has a target group whose count is exactly X: for a spell with a repeatable additional
     * cost, X is its payments plus one (Primitive Justice).
     */
    private static boolean paymentsSetTargets(Card face) {
        return face.getTargetGroups().stream().anyMatch(group -> group.isExactlyXScaled());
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
        boolean modalX = modalOf(face) != null || physicalCard.isModalDoubleFaced() && face != physicalCard;
        int x = modalX ? (request.modalXValue() == null ? 0 : request.modalXValue()) : request.xValue();
        CastSource source = gameData.castSourceOf(playerId);
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        String paidManaCost = paysManaCost ? null : price != null ? price : xPrice != null ? xPrice : "";
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, x, null, request.kicked(),
                false);
        int most = Math.min(candidates.size(), castingCostService.maximumDelveReduction(gameData, playerId, face, x,
                modifier, paidManaCost));
        if (most <= 0) {
            return request.answering(CastStep.DELVE);
        }
        String cost = (paysManaCost ? gameData.baseManaCostOf(face) : paidManaCost)
                + (request.kicked() && gameData.kickerOf(face) != null && gameData.kickerOf(face).hasManaCost()
                ? gameData.kickerOf(face).cost() : "")
                + String.join("", request.repeatedAdditionalCosts());
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        var context = spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution());
        ManaCost total = new ManaCost(cost == null || cost.isBlank() ? "{0}" : cost);
        int least = 0;
        while (least < most && !total.canPay(potential, context, x, modifier - least)) {
            least++;
        }
        int fewest = least;
        String prompt = fewest > 0
                ? "Choose " + fewest + " to " + most + " cards to exile from your graveyard for delve to cast "
                + face.getName() + "."
                : "Choose up to " + most + " cards to exile from your graveyard for delve to cast " + face.getName()
                + ".";
        throw new CastStepStop(request, cast -> {
            gameData.graveyardTargetOperation.castDelve =
                    new com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.CastDelve(cast, key);
            playerInputService.beginMultiGraveyardChoice(gameData, playerId, candidates, most, fewest, prompt);
        });
    }

    /**
     * {@code request} exiling {@code cardIds}, cards of its caster's graveyard, for delve under {@code key}, the delve
     * step closed: each is named by its place in that graveyard as the cast pays it, the card cast already out of it
     * (CR 601.2a).
     */
    static CastRequest withDelve(GameData gameData, GameData.SpellCastReplay cast, CostKey key, List<UUID> cardIds) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(cast.player().getId(), List.of()).stream()
                .filter(card -> !card.getId().equals(cast.castCardId())).toList();
        List<Integer> indices = new ArrayList<>();
        for (UUID cardId : cardIds) {
            int index = -1;
            for (int i = 0; i < graveyard.size(); i++) {
                if (graveyard.get(i).getId().equals(cardId)) {
                    index = i;
                }
            }
            if (index < 0) {
                throw new IllegalStateException("The card is no longer in the graveyard");
            }
            indices.add(index);
        }
        CastRequest answered = cast.request().answering(CastStep.DELVE);
        return indices.isEmpty() ? answered
                : answered.toBuilder().pay(CostPayment.graveyardCards(key, indices)).build();
    }

    /**
     * Announces the targets {@code prepared} divides {@code division}'s amount among, then how much each gets
     * (CR 601.2c, 601.2d): its caster chooses one target for each part at most, every target getting at least one, so
     * the amount caps their number. An amount of 0 divides nothing among no target; so does a division that may have
     * no target (CR 115.6) when there is none to choose.
     *
     * @param targetsXValue the X its targets are judged with: a modal spell's mode selection, else {@code xValue}
     * @throws CastStepStop always: to ask the targets, or with the step closed
     * @throws IllegalStateException when the spell has no legal target
     */
    private void announceDivision(GameData gameData, UUID playerId, Card face, Card prepared, List<CardEffect> effects,
                                  CardEffect division, CastRequest request, int xValue, int targetsXValue) {
        int total = divisionTotal(gameData, playerId, division, xValue);
        if (total <= 0) {
            throw new CastStepStop(withDivision(request, Map.of()), null);
        }
        var valid = validTargetService.computeValidTargetsForSpell(gameData, prepared, playerId, List.of(),
                targetsXValue, request.kicked());
        List<UUID> permanents = gameQueryService.choosablePermanentIds(gameData, valid.validPermanentIds());
        List<UUID> players = valid.validPlayerIds();
        boolean mayChooseNone = divisionAllowsNoTargets(division);
        if (permanents.isEmpty() && players.isEmpty()) {
            if (mayChooseNone) {
                throw new CastStepStop(withDivision(request, Map.of()), null);
            }
            throw new IllegalStateException("The spell has no legal target");
        }
        int maxTargets = Math.min(Math.min(total, divisionMaxTargets(prepared, division, total)),
                permanents.size() + players.size());
        CounterType counterType = division instanceof DistributeCountersAmongTargetsEffect counters
                ? counters.counterType() : null;
        boolean partial = division instanceof DistributeCountersAmongTargetsEffect counters
                && counters.allowsPartialDistribution();
        String amount = counterType != null
                ? total + " " + counterType.name().toLowerCase().replace('_', ' ') + " counters"
                : division instanceof PreventDividedDamageEffect ? "the prevention of " + total + " damage"
                : total + " damage";
        String prompt = "Choose up to " + maxTargets + " targets to divide " + amount + " among for "
                + face.getName() + ".";
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentOrPlayerChoice(gameData,
                playerId, permanents, players, maxTargets,
                new MultiPermanentChoiceContext.CastStepDivision(new PermanentChoiceContext.CastStepTargets(cast),
                        prepared, effects, counterType, total, mayChooseNone, partial),
                prompt));
    }

    /**
     * The effect dividing an amount among {@code face}'s targets the cast session announces (CR 601.2d), or
     * {@code null}: of {@code effects}, its effects as cast (a kicker's branch chosen), divided damage, prevention or
     * counters, not inside a condition, whose targets are the spell's only ones and whose target count X doesn't
     * scale; a modal spell's, from the effects of the one mode it chooses. Another division stays with the legacy
     * casts.
     */
    public static CardEffect sessionDivision(Card face, List<CardEffect> effects) {
        List<CardEffect> dividing = effects.stream().filter(EffectResolution::distributesAmountsAmongTargets)
                .toList();
        if (dividing.size() != 1 || face.getTargetGroups().stream().anyMatch(group -> group.isXScaled())) {
            return null;
        }
        CardEffect division = dividing.getFirst();
        if (!(division instanceof DealDividedDamageEffect || division instanceof DistributeCountersAmongTargetsEffect
                || division instanceof PreventDividedDamageEffect)) {
            return null;
        }
        List<CardEffect> others = effects.stream().filter(effect -> effect != division).toList();
        boolean othersTarget = EffectResolution.needsTarget(others, List.of(), false, false)
                || EffectResolution.needsSpellTarget(others)
                || others.stream().anyMatch(effect -> face.getEffectTargetIndex(effect) >= 0);
        return othersTarget ? null : division;
    }

    /**
     * The amount {@code division} divides, as the spell is cast with {@code xValue}; the same the cast's check of the
     * announced division reads.
     */
    private int divisionTotal(GameData gameData, UUID playerId, CardEffect division, int xValue) {
        return switch (division) {
            case DealDividedDamageEffect damage -> amountEvaluationService.evaluate(gameData, damage.totalDamage(),
                    AmountContext.forCasting(playerId, xValue));
            case DistributeCountersAmongTargetsEffect counters -> amountEvaluationService.evaluate(gameData,
                    counters.total(), AmountContext.forCasting(playerId, xValue));
            case PreventDividedDamageEffect prevention -> amountEvaluationService.evaluate(gameData,
                    prevention.amount(), AmountContext.forCasting(playerId));
            default -> throw new IllegalArgumentException("Not a division: " + division);
        };
    }

    /**
     * The most targets {@code division} names: its own limit, else its spell's target group's ("one or two targets"),
     * else {@code total}, one each.
     */
    private static int divisionMaxTargets(Card face, CardEffect division, int total) {
        if (division instanceof DealDividedDamageEffect damage && damage.maxTargets() > 0) {
            return damage.maxTargets();
        }
        if (!(division instanceof PreventDividedDamageEffect) && face.getMaxTargets() > 0) {
            return face.getMaxTargets();
        }
        return total;
    }

    /** Whether {@code division} may be cast with no target (CR 115.6), dividing nothing. */
    private static boolean divisionAllowsNoTargets(CardEffect division) {
        return division instanceof DealDividedDamageEffect damage && damage.allowsZeroTargetsWithPositiveTotal()
                || division instanceof DistributeCountersAmongTargetsEffect counters && counters.allowsNoTargets();
    }

    /** {@code request} with the division {@code assignments} announced, the targets step closed. */
    static CastRequest withDivision(CastRequest request, Map<UUID, Integer> assignments) {
        return request.answering(CastStep.TARGETS).toBuilder().targetId(null).targetIds(List.of())
                .damageAssignments(assignments).build();
    }

    /**
     * Announces the side of each of {@code face}'s "[A] or [B]" additional costs (CR 601.2b) the request doesn't name
     * yet: the only side its caster could pay is named for them; with several, the cast stops to ask which. A
     * life-or-mana cost is left to the pipeline, and a cost no side of which could be paid leaves the payment to
     * refuse the cast.
     *
     * @return the request with every side named, the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceCostWays(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<CardEffect> costs = additionalSpellCostService.peek(gameData, playerId, face).extractedCosts();
        for (int position = 0; position < costs.size(); position++) {
            if (!(costs.get(position) instanceof AnyOfCost anyOf) || anyOf.isLifeOrMana()
                    || announcesSide(request, position)) {
                continue;
            }
            Map<String, Integer> answers = new LinkedHashMap<>();
            for (FreeCastCostAnnouncementSupport.CostWay way
                    : freeCastCostAnnouncementSupport.payableWays(gameData, playerId, face, anyOf)) {
                int side = anyOf.alternatives().indexOf(way.alternative());
                if (side >= 0 && !answers.containsValue(side)) {
                    answers.put(AdditionalSpellCostService.alternativeLabel(way.alternative()), side);
                }
            }
            if (answers.size() == 1) {
                request = withCostWay(request, position, answers.values().iterator().next());
            } else if (answers.size() > 1) {
                List<String> options = new ArrayList<>(answers.keySet());
                answers.put(ChoiceContext.CastStepChoice.COST_POSITION, position);
                throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.ColorChoice(playerId, null, null,
                                new ChoiceContext.CastStepChoice(cast, CastStep.COST_WAY, face, answers, List.of()),
                                options, "Choose how to pay the additional cost of " + face.getName() + ".")));
            }
        }
        return request.answering(CastStep.COST_WAY);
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
        answers.put("Pay the kicker cost (" + kicker.cost() + ")", 1);
        answers.put("Don't pay the kicker cost", 0);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.KICKER, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Pay the kicker cost of " + face.getName() + "?")));
    }

    /**
     * Whether the cast in progress by {@code playerId} of {@code physicalCard} pays its mana cost, known before its
     * modes: not when the effect that casts it sets a price ({@link CastSource.ResolutionCast#price}) or names
     * an alternative cost for it.
     */
    private static boolean paysManaCost(GameData gameData, UUID playerId, Card physicalCard) {
        CastSource source = gameData.castSourceOf(playerId);
        if (source != null && source.resolution() != null && source.resolution().replacementManaCost() != null) {
            return false;
        }
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCard.getId());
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
     * Whether the cast session asks {@code kicker}: a kicker with a mana cost and no {X}; one with another cost
     * (tapping or sacrificing a permanent, discarding, life) or an {X} isn't asked yet.
     */
    public static boolean asksKicker(KickerEffect kicker) {
        return kicker.hasManaCost() && !new ManaCost(kicker.cost()).hasX()
                && FreeCastCostAnnouncementSupport.nonManaKickerCosts(kicker).isEmpty();
    }

    /**
     * Whether the cast is offered {@code kicker}: a kicker of mana alone, with no {X}, that its caster could pay, with
     * the spell's mana cost when {@code paysManaCost} (CR 601.2b, 702.33a), its mana spent as though of any type
     * when the cast an effect makes lets it be (CR 609.4b), and, when kicking the spell asks for targets, with those
     * targets.
     */
    private boolean offersKicker(GameData gameData, UUID playerId, Zone zone, Card face, KickerEffect kicker,
                                 boolean paysManaCost) {
        CastSource source = gameData.castSourceOf(playerId);
        com.github.laxika.magicalvibes.model.AnyManaSpending spending = source != null
                && source.resolution() != null && source.resolution().anyManaType()
                ? com.github.laxika.magicalvibes.model.AnyManaSpending.ANY_TYPE
                : com.github.laxika.magicalvibes.model.AnyManaSpending.NONE;
        return asksKicker(kicker)
                && (paysManaCost
                ? freeCastCostAnnouncementSupport.kickerPayableWithManaCost(gameData, playerId, face, zone, kicker,
                spending)
                : freeCastCostAnnouncementSupport.kickerPayable(gameData, playerId, face, zone, kicker))
                && freeCastTargetSupport.kickedTargetsExist(gameData, face, playerId);
    }

    /**
     * The greatest X its caster's mana could pay for {@code xCost}, {@code face}'s mana cost or the price paid instead,
     * with its kicker when it is kicked.
     */
    private int maxX(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face, String xCost,
                     boolean kicked) {
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        String cost = xCost + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "");
        // A cost change kept for the card (an exile cast's reduction) applies to whichever face it is cast as: an
        // Adventure face is judged with the card's identity, as its cast pays.
        Card costed = face.getId().equals(physicalCard.getId()) ? face : physicalCard.createRuntimeCopyWithFace(face);
        int tax = castingCostService.getCastCostModifier(gameData, playerId, costed, 0, zone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        CastSource source = gameData.castSourceOf(playerId);
        return new ManaCost(cost).calculateMaxX(potential, spendContext(gameData, playerId, potential, face,
                source == null ? null : source.resolution()), tax);
    }

    /**
     * How {@code playerId} may spend the mana of {@code pool} on {@code face}, with mana spent as though it were mana
     * of any type when the cast {@code resolution} makes says so (CR 609.4b); {@code resolution} {@code null} for a cast
     * no effect makes.
     */
    private com.github.laxika.magicalvibes.model.ManaSpendContext spendContext(GameData gameData, UUID playerId,
                                                                             ManaPool pool, Card face,
                                                                             CastSource.ResolutionCast resolution) {
        if (manaSpendRules == null || resolution == null || !resolution.anyManaType()) {
            return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, new ManaPaidFor.Spell(face));
        }
        return manaSpendRules.contextFor(gameData, playerId, pool, new ManaPaidFor.Spell(face),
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
}
