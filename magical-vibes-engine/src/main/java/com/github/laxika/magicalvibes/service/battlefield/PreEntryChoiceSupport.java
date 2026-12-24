package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.combat.attack.EnteringAttackTargets;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.effect.YouAndOpponentChooseCardNamesOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.Set;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.effect.ChooseCounterTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ReadAheadEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenSubtypeToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.AsEntersGraveyardExileEffect;
import com.github.laxika.magicalvibes.model.effect.AsEntersOpponentExileToGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileUpToXCreatureCardsFromGraveyardOnEnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MayHaveItEnterTappedEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutTwoOpponentOwnedExiledCardsIntoGraveyardEffectHandler;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.DevourEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.RemoveAllCountersAsEntersForCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsAsEntersForCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The as-enters choices asked before the permanent enters: devour
 * (CR 702.82a), "as this enters, sacrifice any number of [permanents]" ({@link
 * SacrificePermanentsAsEntersForCountersEffect}) and "as this enters, remove all counters from any number of
 * [permanents]" or "from all permanents" ({@link RemoveAllCountersAsEntersForCountersEffect}, the latter with no
 * choice to ask), "you may have this permanent enter tapped. If you do, [effect]" ({@link
 * MayHaveItEnterTappedEffect}, CR 614.1d), whose answer instructs the permanent to enter tapped, "as this enters,
 * you may return [permanents] to their owner's hand. If you do, it enters with [counters]" (a static {@link
 * UnlessPaysEffect} paid by you whose "if you do" is an {@link EnterWithCountersEffect}), "this creature enters
 * with your choice of [counters]" ({@link ChooseCounterTypeOnEnterEffect}), tribute ({@link TributeEffect}),
 * "you may reveal a [subtype] card from your hand. If you do, it enters with [counters]" ({@link
 * RevealSubtypeOrEntersWithCountersEffect}),
 * "as this enters, choose a card name" ({@link ChooseCardNameOnEnterEffect}, {@link
 * YouAndOpponentChooseCardNamesOnEnterEffect}) or "a card type" ({@link ChooseCardTypeOnEnterEffect}), and "choose a
 * creature type" when the type can change its entry counters.
 *
 * <p>They are replacement effects that modify how the permanent enters (CR 614.1c), so {@link #begin} asks them
 * while it is still outside the battlefield and pauses its {@link BattlefieldEntryRequest}. Each answer instructs
 * the permanent with the counters it gets ({@link Permanent#enterWithCounters}) and resumes the request:
 * {@code BattlefieldPlacementService} puts those counters with its other entry counters as one event (CR 122.6),
 * so each counter replacement applies to them once. Only permanents already on the battlefield can be chosen or
 * lose their counters.
 */
@Component
@RequiredArgsConstructor
public class PreEntryChoiceSupport {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final DestructionSupport destructionSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final GameLogService gameLogService;

    @Autowired @Lazy
    private BattlefieldPlacementService battlefieldPlacementService;
    @Autowired @Lazy
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Autowired @Lazy
    private ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;
    @Autowired @Lazy
    private InputCompletionService inputCompletionService;
    @Autowired @Lazy
    private BattlefieldEntryService battlefieldEntryService;
    @Autowired @Lazy
    private CardRevealService cardRevealService;

    /**
     * Asks the next unanswered as-enters choice of the entering {@code request} permanent: those of its abilities,
     * which one put face down doesn't have (CR 708.3), then what it attacks when it enters attacking.
     *
     * @return {@code true} if a choice was begun and the entry must wait for its answer
     */
    public boolean begin(GameData gameData, BattlefieldEntryRequest request) {
        UUID controllerId = battlefieldPlacementService.resolveEnteringController(
                gameData, request.controllerId(), request.permanent());
        return !request.permanent().isFaceDown() && beginAbilityChoice(gameData, request, controllerId)
                || beginAttackTargetChoice(gameData, request, controllerId);
    }

    private boolean beginAbilityChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        boolean printedAbilitiesApply = !gameQueryService.hasLostPrintedAbilitiesAsEntering(
                gameData, controllerId, entering);
        return printedAbilitiesApply && beginCardNameChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginTwoCardNamesChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginCardTypeChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginSubtypeChoice(gameData, request, controllerId)
                || beginDevourChoice(gameData, request, controllerId, printedAbilitiesApply)
                || printedAbilitiesApply && beginSacrificeChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginCounterRemovalChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginOpponentExileChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginGraveyardExileChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginEnterTappedChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginAsEntersPayment(gameData, request, controllerId)
                || printedAbilitiesApply && beginCounterTypeChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginTributeChoice(gameData, request, controllerId)
                || printedAbilitiesApply && beginRevealForCountersChoice(gameData, request, controllerId)
                || beginReadAheadChoice(gameData, request, controllerId, printedAbilitiesApply);
    }

    /**
     * A permanent put onto the battlefield attacking ({@link Permanent#enterAttacking} before it enters): the player
     * it enters under chooses what it attacks as it enters, unless the effect specified it ({@link
     * Permanent#getAttackTarget}) or left one choice, so it is attacking that as its entry abilities are checked (CR
     * 508.4, 603.6a). It enters but isn't attacking when it doesn't enter as a creature (CR 506.3a) or under the
     * attacking player's control (CR 506.3b), or when it has nothing left to attack or what the effect specified is no
     * longer legal (CR 508.4a).
     */
    private boolean beginAttackTargetChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (!entering.isAttacking()) {
            return false;
        }
        boolean attacks = controllerId.equals(gameData.activePlayerId)
                && gameData.currentStep != null && gameData.currentStep.isCombatPhase()
                && entersAsCreature(gameData, entering, controllerId);
        EnteringAttackTargets legal = EnteringAttackTargets.of(gameData, gameQueryService, controllerId,
                entering.getEntryAttackSide());
        if (attacks && entering.getAttackTarget() == null && legal.size() > 1) {
            playerInputService.beginRuleAnyTargetChoice(gameData, controllerId, legal.permanentIds(), legal.playerIds(),
                    new PermanentChoiceContext.EntryAttackTarget(controllerId, request.withControllerId(controllerId)),
                    GameText.builder().text("Choose the player, planeswalker, or battle for ")
                            .ref(FaceDownVisibility.ref(gameData, entering)).text(" to attack.").build());
            return true;
        }
        if (attacks && entering.getAttackTarget() == null && legal.size() == 1) {
            entering.setAttackTarget(legal.only());
        } else if (!attacks || !legal.contains(entering.getAttackTarget())) {
            entering.enterAttacking(false);
            entering.setAttackTarget(null);
        }
        return false;
    }

    /**
     * Whether {@code entering} enters as a creature, judged with the counters it enters with (CR 614.12): Kaito, Bane
     * of Nightmares is one as long as he has loyalty counters.
     */
    private boolean entersAsCreature(GameData gameData, Permanent entering, UUID controllerId) {
        Permanent entered = new Permanent(entering);
        entered.takeInstructedEntryCounters().forEach((type, count) ->
                entered.setCounterCount(type, entered.getCounterCount(type) + count));
        Integer printedLoyalty = entered.getCard().getLoyalty();
        if (!entered.isFaceDown() && printedLoyalty != null && entered.getCounterCount(CounterType.LOYALTY) == 0) {
            entered.setCounterCount(CounterType.LOYALTY, printedLoyalty);
        }
        return gameQueryService.isCreature(gameData, entered, controllerId);
    }

    /** Has the entering permanent attack what its controller chose, and resumes its entry. */
    public void completeAttackTarget(GameData gameData, UUID attackTargetId,
                                     PermanentChoiceContext.EntryAttackTarget context) {
        context.entryRequest().permanent().setAttackTarget(attackTargetId);
        resumeEntry(gameData, context.entryRequest());
    }

    /**
     * A Saga with read ahead (its own, or given to its controller's Sagas by a permanent already on the battlefield,
     * never one entering with it, CR 614.12): its controller chooses its first chapter (CR 702.155b), which {@code
     * SagaChapterService.initializeSaga} reads as its lore counters are put on it.
     */
    private boolean beginReadAheadChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId,
                                         boolean printedAbilitiesApply) {
        Permanent entering = request.permanent();
        Card card = entering.getCard();
        if (!card.isSaga() || card.isBedtimeStory() || entering.isEntryChoiceAnswered(ReadAheadEffect.class)
                || card.getSagaFinalChapter() < 1) {
            return false;
        }
        boolean readsAhead = printedAbilitiesApply && firstStaticEffect(card, ReadAheadEffect.class) != null
                || gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> isOnBattlefieldBeforeEntry(request, permanent))
                .flatMap(permanent -> gameQueryService.getActiveStaticEffects(gameData, permanent).stream())
                .anyMatch(effect -> effect instanceof ReadAheadEffect readAhead
                        && readAhead.appliesToAllControlledSagas());
        if (!readsAhead) {
            return false;
        }
        entering.answerEntryChoice(ReadAheadEffect.class);
        playerInputService.beginReadAheadChoice(gameData, controllerId, card.getSagaFinalChapter(),
                request.withControllerId(controllerId));
        return true;
    }

    /**
     * "As this enters, choose a card name" ({@link ChooseCardNameOnEnterEffect}), after its controller saw the hands
     * the effect names. The question is asked, and the hands are shown, once per entry: with no revealed card to name
     * the permanent enters without a name. Answered by {@code CardNameContinuation}.
     */
    private boolean beginCardNameChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.getChosenName() != null || entering.isEntryChoiceAnswered(ChooseCardNameOnEnterEffect.class)) {
            return false;
        }
        ChooseCardNameOnEnterEffect effect =
                firstStaticEffect(entering.getCard(), ChooseCardNameOnEnterEffect.class);
        if (effect == null) {
            return false;
        }
        entering.answerEntryChoice(ChooseCardNameOnEnterEffect.class);
        AsEntersPlayerChoiceSupport.chooseIfForced(gameData, controllerId, entering);
        switch (effect.handAccess()) {
            case LOOK_AT_OPPONENT_HAND -> cardRevealService.lookAtOpponentHand(gameData, controllerId);
            case REVEAL_OPPONENT_HAND -> gameData.orderedPlayerIds.stream()
                    .filter(playerId -> !playerId.equals(controllerId))
                    .forEach(playerId -> cardRevealService.revealHandToAllPlayers(gameData, playerId));
            case NONE -> {
            }
        }
        return playerInputService.beginCardNameChoice(gameData, controllerId, effect,
                request.withControllerId(controllerId));
    }

    /**
     * "As this enters, you and an opponent each choose a card name" ({@link
     * YouAndOpponentChooseCardNamesOnEnterEffect}): its controller names a card first. Answered by {@code
     * CardNameContinuation}, which asks the opponent next.
     */
    private boolean beginTwoCardNamesChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.getChosenName() != null || firstStaticEffect(entering.getCard(),
                YouAndOpponentChooseCardNamesOnEnterEffect.class) == null) {
            return false;
        }
        playerInputService.beginDualCardNameChoice(gameData, new ChoiceContext.DualCardNameChoice(
                entering.getCard(), controllerId, controllerId, null, request.withControllerId(controllerId)));
        return true;
    }

    /**
     * "As this enters, choose a card type" ({@link ChooseCardTypeOnEnterEffect}), after its controller looked at an
     * opponent's hand when the effect says so. Answered by {@code EnterChoiceContinuation}. A type shared by craft
     * materials is chosen as the craft ability returns the card; one that enters otherwise has no materials.
     */
    private boolean beginCardTypeChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.getChosenCardType() != null) {
            return false;
        }
        ChooseCardTypeOnEnterEffect effect =
                firstStaticEffect(entering.getCard(), ChooseCardTypeOnEnterEffect.class);
        if (effect == null || effect.sharedWithCraftMaterials()) {
            return false;
        }
        if (effect.lookAtOpponentHand()) {
            cardRevealService.lookAtOpponentHand(gameData, controllerId);
        }
        playerInputService.beginCardTypeOnEnterChoice(gameData, controllerId, effect.excludedTypes(),
                request.withControllerId(controllerId));
        return true;
    }

    /**
     * "As this enters, choose a creature type" ({@link ChooseSubtypeOnEnterEffect}) when the type chosen can change
     * the counters the permanent enters with ({@link #subtypeChoiceShapesEntryCounters}): its controller chooses
     * before it enters, so its entry counters, its own and other sources', are counted with the chosen type as one
     * event. Answered by {@code ChoiceHandlerService}, which sets the chosen type and resumes the entry. Other
     * creature-type choices, and one an opponent makes, are still asked once the permanent is on the battlefield.
     */
    private boolean beginSubtypeChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.getChosenSubtype() != null) {
            return false;
        }
        ChooseSubtypeOnEnterEffect choice = firstStaticEffect(entering.getCard(), ChooseSubtypeOnEnterEffect.class);
        if (choice == null || choice.opponentChooses() || !subtypeChoiceShapesEntryCounters(entering.getCard())) {
            return false;
        }
        playerInputService.beginAsEntersSubtypeChoice(gameData, controllerId, request.withControllerId(controllerId),
                choice);
        return true;
    }

    /**
     * Whether the creature type {@code card} chooses as it enters can change the counters it enters with: an "enters
     * with a counter for each [creature of the chosen type]" amount (Banner of Kinship), or a creature that is the
     * chosen type and so may or may not get another source's counters for a type (Metallic Mimic under Grumgully,
     * the Generous).
     */
    static boolean subtypeChoiceShapesEntryCounters(Card card) {
        return card.getStaticEffects().stream().anyMatch(effect ->
                effect instanceof EnterWithCountersEffect enterWith && dependsOnChosenSubtype(enterWith)
                        || effect instanceof GrantChosenSubtypeToOwnCreaturesEffect
                        && card.hasType(CardType.CREATURE));
    }

    /** Whether {@code enterWith}'s amount counts permanents of the source's chosen creature type. */
    private static boolean dependsOnChosenSubtype(EnterWithCountersEffect enterWith) {
        return enterWith.count() instanceof PermanentCount count && containsChosenSubtypePredicate(count.filter());
    }

    private static boolean containsChosenSubtypePredicate(PermanentPredicate predicate) {
        return switch (predicate) {
            case PermanentHasSourceChosenSubtypePredicate ignored -> true;
            case PermanentAllOfPredicate all -> all.predicates().stream()
                    .anyMatch(PreEntryChoiceSupport::containsChosenSubtypePredicate);
            case PermanentAnyOfPredicate any -> any.predicates().stream()
                    .anyMatch(PreEntryChoiceSupport::containsChosenSubtypePredicate);
            case PermanentNotPredicate not -> containsChosenSubtypePredicate(not.predicate());
            case null, default -> false;
        };
    }

    /**
     * "This creature enters with your choice of [counters]", or "escapes with" them when it escaped
     * ({@link ChooseCounterTypeOnEnterEffect}, CR 702.138c): its controller chooses before it enters, and each answer
     * instructs it to enter with that counter ({@code ChoiceHandlerService}), the last resuming the entry.
     */
    private boolean beginCounterTypeChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(ChooseCounterTypeOnEnterEffect.class)) {
            return false;
        }
        ChooseCounterTypeOnEnterEffect choice = entering.getCard().getStaticEffects().stream()
                .map(effect -> effect instanceof ConditionalEffect conditional
                        && conditional.condition() instanceof SourceWasCastWithEscape
                        && entering.isEscaped() ? conditional.wrapped() : effect)
                .filter(ChooseCounterTypeOnEnterEffect.class::isInstance)
                .map(ChooseCounterTypeOnEnterEffect.class::cast)
                .findFirst().orElse(null);
        if (choice == null) {
            return false;
        }
        entering.answerEntryChoice(ChooseCounterTypeOnEnterEffect.class);
        playerInputService.beginAsEntersCounterTypeChoice(gameData, new ChoiceContext.AsEntersCounterTypeChoice(
                controllerId, choice.choicesRequired(), choice.counterTypes(), true,
                request.withControllerId(controllerId)));
        return true;
    }

    /**
     * Tribute N (CR 702.104a): the opponent chosen is asked before the creature enters whether to put N +1/+1
     * counters on it, answered by {@code TributeHandler}. With no opponent nothing is asked and tribute isn't paid.
     */
    private boolean beginTributeChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(TributeEffect.class)) {
            return false;
        }
        TributeEffect tribute = firstStaticEffect(entering.getCard(), TributeEffect.class);
        if (tribute == null) {
            return false;
        }
        UUID opponentId = gameQueryService.getOpponentId(gameData, controllerId);
        if (opponentId == null) {
            entering.answerEntryChoice(TributeEffect.class);
            return false;
        }
        gameData.pendingMayAbilities.add(new PendingMayAbility(entering.getCard(), controllerId,
                List.of(tribute.forEntry(request.withControllerId(controllerId))),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" — Put " + tribute.counterCount() + " +1/+1 counter(s) on it to pay tribute?").build(),
                null, null, entering.getId(), 0, 0, null, null, opponentId, null));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /**
     * "As this enters, you may reveal a [subtype] card from your hand. If you do, it enters with [counters]"
     * ({@link RevealSubtypeOrEntersWithCountersEffect}), asked when a card to reveal is in hand and answered by {@code
     * RevealSubtypeOrEntersWithCountersHandler}.
     */
    private boolean beginRevealForCountersChoice(GameData gameData, BattlefieldEntryRequest request,
                                                 UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(RevealSubtypeOrEntersWithCountersEffect.class)) {
            return false;
        }
        RevealSubtypeOrEntersWithCountersEffect effect = battlefieldPlacementService.asEntersEffect(
                gameData, controllerId, entering, RevealSubtypeOrEntersWithCountersEffect.class);
        if (effect == null || revealableForCounters(gameData, controllerId, entering, effect).isEmpty()) {
            return false;
        }
        String counter = effect.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                ? "+1/+1" : effect.counterType().name().toLowerCase().replace('_', ' ');
        gameData.pendingMayAbilities.add(new PendingMayAbility(entering.getCard(), controllerId,
                List.of(effect.forEntry(request.withControllerId(controllerId))),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" — Reveal a " + effect.subtypes().stream().map(CardSubtype::getDisplayName)
                                .collect(Collectors.joining(" or "))
                                + " card from your hand? (If you do, it enters with a " + counter + " counter.)")
                        .build(),
                null, null, entering.getId()));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /** The cards in {@code controllerId}'s hand that {@code effect} lets them reveal, never the entering card itself. */
    public List<Card> revealableForCounters(GameData gameData, UUID controllerId, Permanent entering,
                                            RevealSubtypeOrEntersWithCountersEffect effect) {
        return gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> !card.getId().equals(entering.getOriginalCard().getId()))
                .filter(card -> effect.subtypes().stream().anyMatch(subtype ->
                        gameQueryService.cardHasSubtype(card, subtype, gameData, controllerId)))
                .toList();
    }

    /**
     * "As this enters, you may [return permanents you control to their owner's hand]. If you do, it enters with
     * [counters]" ({@link #asEntersPayment}): its controller chooses among the matching permanents already on the
     * battlefield (Rescuer Sphinx's ruling: never one entering with it), none to decline; answered by {@link
     * #completeAsEntersPayment}. With too few to choose from nothing is asked and it enters without the counters.
     */
    private boolean beginAsEntersPayment(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(UnlessPaysEffect.class)) {
            return false;
        }
        UnlessPaysEffect effect = asEntersPayment(entering.getCard());
        if (effect == null) {
            return false;
        }
        ReturnPermanentToHandCost toHand = (ReturnPermanentToHandCost) effect.ransom();
        List<UUID> candidates = returnCandidates(gameData, request, controllerId, toHand);
        if (candidates.size() < toHand.count()) {
            entering.answerEntryChoice(UnlessPaysEffect.class);
            return false;
        }
        String description = toHand.description() == null ? "permanent you control" : toHand.description();
        playerInputService.beginMultiPermanentChoice(gameData, controllerId, candidates, toHand.count(),
                new MultiPermanentChoiceContext.AsEntersPayment(effect, controllerId,
                        request.withControllerId(controllerId)),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(toHand.count() == 1
                                ? " — You may return a " + description + " to its owner's hand."
                                : " — You may return " + toHand.count() + " " + description
                                + " to their owner's hand.").build());
        return true;
    }

    /**
     * The card's "as this enters, you may [cost]. If you do, it enters with [counters]": a static {@link
     * UnlessPaysEffect} whose "if you do" is an {@link EnterWithCountersEffect}, or {@code null}. Only its controller
     * pays, and only by returning permanents they control to their owner's hand.
     *
     * @throws IllegalStateException for such a static this entry can't ask
     */
    public static UnlessPaysEffect asEntersPayment(Card card) {
        for (var effect : card.getStaticEffects()) {
            if (effect instanceof UnlessPaysEffect unless && unless.ifPaid() instanceof EnterWithCountersEffect counters) {
                if (!(unless.payer() instanceof PlayerSubject.You) || unless.ifNotPaid() != null
                        || !(unless.ransom() instanceof ReturnPermanentToHandCost toHand)
                        || toHand.anyController() || toHand.anyNumber()
                        || counters.cardPredicate() != null) {
                    throw new IllegalStateException("No as-enters payment asks " + unless);
                }
                return unless;
            }
        }
        return null;
    }

    /**
     * The permanents {@code controllerId} could return for {@code toHand} as this permanent enters: their matching
     * ones already on the battlefield, judged by current characteristics, never one that can't be chosen.
     */
    private List<UUID> returnCandidates(GameData gameData, BattlefieldEntryRequest request, UUID controllerId,
                                        ReturnPermanentToHandCost toHand) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(request.permanent().getCard().getId())
                .withSourceControllerId(controllerId);
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> isOnBattlefieldBeforeEntry(request, permanent))
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, toHand.filter(), filterContext))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();
    }

    /**
     * Whether {@code permanentIds} may answer the as-enters payment of {@code context}: none (declining), or exactly
     * the cost's count of permanents its controller could return.
     */
    public boolean isValidAsEntersPayment(GameData gameData, List<UUID> permanentIds,
                                          MultiPermanentChoiceContext.AsEntersPayment context) {
        if (permanentIds.isEmpty()) {
            return true;
        }
        ReturnPermanentToHandCost toHand = (ReturnPermanentToHandCost) context.effect().ransom();
        return permanentIds.size() == toHand.count() && returnCandidates(gameData, context.entryRequest(),
                context.controllerId(), toHand).containsAll(permanentIds);
    }

    /**
     * Pays the as-enters cost with the chosen permanents: they are returned to their owner's hand and the entering
     * permanent is instructed to enter with the counters, which are put with its other entry counters as one event;
     * choosing none declines. The "if you do" checks the choice to pay, not where the permanents went. Then the entry
     * resumes.
     */
    public void completeAsEntersPayment(GameData gameData, List<UUID> permanentIds,
                                        MultiPermanentChoiceContext.AsEntersPayment context) {
        BattlefieldEntryRequest request = context.entryRequest();
        Permanent entering = request.permanent();
        entering.answerEntryChoice(UnlessPaysEffect.class);
        if (!permanentIds.isEmpty()) {
            List<Permanent> returning = permanentIds.stream()
                    .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                    .filter(Objects::nonNull)
                    .toList();
            departureService.departNow(gameData, DepartureBatch.moving(returning, Destination.hand()),
                    DepartureService.Hooks.afterEach((intent, returned, snapshot, leftFor) -> {
                        if (leftFor == Zone.HAND) {
                            gameLogService.append(gameData,
                                    GameLog.cardThen(returned.getCard(), " is returned to its owner's hand."));
                        }
                    }));
            permanentRemovalService.removeOrphanedAuras(gameData);
            EnterWithCountersEffect counters = (EnterWithCountersEffect) context.effect().ifPaid();
            entering.enterWithCounters(counters.type(), amountEvaluationService.evaluate(gameData, counters.count(),
                    new AmountContext(context.controllerId(), entering, null, request.xValue(), 0)));
        }
        resumeEntry(gameData, request);
    }

    /**
     * "You may have this permanent enter tapped. If you do, [effect]" ({@link MayHaveItEnterTappedEffect}): asked
     * before the permanent enters, answered by {@code MayHaveItEnterTappedHandler}, which instructs it to enter tapped
     * and resumes its entry ({@link #resumeEntry}).
     */
    private boolean beginEnterTappedChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(MayHaveItEnterTappedEffect.class)) {
            return false;
        }
        MayHaveItEnterTappedEffect effect = firstStaticEffect(entering.getCard(), MayHaveItEnterTappedEffect.class);
        if (effect == null) {
            return false;
        }
        gameData.pendingMayAbilities.add(new PendingMayAbility(entering.getCard(), controllerId,
                List.of(effect.forEntry(request.withControllerId(controllerId))),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" — Have it enter tapped?").build(),
                null, null, entering.getId()));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /**
     * Each devour instance (printed, then granted) is its own replacement effect with its own sacrifice choice
     * (CR 702.82a); the instances already answered are counted on the entering permanent.
     */
    private boolean beginDevourChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId,
                                      boolean printedAbilitiesApply) {
        Permanent entering = request.permanent();
        List<DevourEffect> instances = devourInstances(entering, printedAbilitiesApply);
        while (entering.getDevourInstancesResolved() < instances.size()) {
            DevourEffect devour = instances.get(entering.getDevourInstancesResolved());
            List<UUID> candidates = candidates(gameData, request, controllerId,
                    permanent -> gameQueryService.isCreature(gameData, permanent));
            if (candidates.isEmpty()) {
                entering.setDevourInstancesResolved(entering.getDevourInstancesResolved() + 1);
                continue;
            }
            playerInputService.beginMultiPermanentChoice(gameData, controllerId, candidates, candidates.size(),
                    new MultiPermanentChoiceContext.DevourSacrifice(devour.multiplier(), controllerId,
                            request.withControllerId(controllerId)),
                    GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                            .text(" — Devour: sacrifice any number of creatures.").build());
            return true;
        }
        return false;
    }

    private static List<DevourEffect> devourInstances(Permanent entering, boolean printedAbilitiesApply) {
        List<DevourEffect> instances = new ArrayList<>();
        if (printedAbilitiesApply) {
            entering.getCard().getStaticEffects().stream()
                    .filter(DevourEffect.class::isInstance)
                    .map(DevourEffect.class::cast)
                    .findFirst().ifPresent(instances::add);
        }
        if (entering.getGrantedDevour() > 0) {
            instances.add(new DevourEffect(entering.getGrantedDevour()));
        }
        return instances;
    }

    private boolean beginSacrificeChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(SacrificePermanentsAsEntersForCountersEffect.class)) {
            return false;
        }
        SacrificePermanentsAsEntersForCountersEffect effect = entering.getCard().getStaticEffects().stream()
                .filter(SacrificePermanentsAsEntersForCountersEffect.class::isInstance)
                .map(SacrificePermanentsAsEntersForCountersEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null) {
            return false;
        }
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entering.getCard().getId())
                .withSourceControllerId(controllerId);
        List<UUID> candidates = candidates(gameData, request, controllerId, permanent ->
                predicateEvaluationService.matchesPermanentPredicate(permanent, effect.filter(), filterContext));
        if (candidates.isEmpty()) {
            // Nothing to sacrifice: it enters with no counters, or keeps its printed 0/0.
            entering.answerEntryChoice(SacrificePermanentsAsEntersForCountersEffect.class);
            return false;
        }
        playerInputService.beginMultiPermanentChoice(gameData, controllerId, candidates, candidates.size(),
                new MultiPermanentChoiceContext.SacrificeAsEntersForCounters(effect, controllerId,
                        request.withControllerId(controllerId)),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" — sacrifice any number of permanents.").build());
        return true;
    }

    private boolean beginCounterRemovalChoice(GameData gameData, BattlefieldEntryRequest request,
                                              UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(RemoveAllCountersAsEntersForCountersEffect.class)) {
            return false;
        }
        RemoveAllCountersAsEntersForCountersEffect effect =
                entering.getCard().getStaticEffects().stream()
                        .filter(RemoveAllCountersAsEntersForCountersEffect.class::isInstance)
                        .map(RemoveAllCountersAsEntersForCountersEffect.class::cast)
                        .findFirst().orElse(null);
        if (effect == null) {
            return false;
        }
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entering.getCard().getId())
                .withSourceControllerId(controllerId);
        List<UUID> eligible = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> isOnBattlefieldBeforeEntry(request, permanent))
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, effect.filter(), filterContext))
                .filter(permanent -> !effect.anyNumber() || !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();
        if (!effect.anyNumber() || eligible.isEmpty()) {
            removeAllCountersForEntry(gameData, entering, controllerId, effect, eligible);
            return false;
        }
        playerInputService.beginMultiPermanentChoice(gameData, controllerId, new ArrayList<>(eligible),
                eligible.size(), new MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters(effect,
                        controllerId, request.withControllerId(controllerId)),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" — choose any number of artifacts, creatures, and enchantments.").build());
        return true;
    }

    /**
     * "As this enters, you may put two cards your opponents own from exile into their owners' graveyards. If you do,
     * it enters with N +1/+1 counters" (Ulamog's Despoiler), offered when two such cards are in exile.
     */
    private boolean beginOpponentExileChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(AsEntersOpponentExileToGraveyardEffect.class)) {
            return false;
        }
        AsEntersOpponentExileToGraveyardEffect effect = entering.getCard().getStaticEffects().stream()
                .filter(AsEntersOpponentExileToGraveyardEffect.class::isInstance)
                .map(AsEntersOpponentExileToGraveyardEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null) {
            return false;
        }
        Set<UUID> enteringTogether = cardIdsEnteringTogether(gameData);
        List<Card> offered = PutTwoOpponentOwnedExiledCardsIntoGraveyardEffectHandler
                .twoCardOffer(gameData, controllerId).stream()
                .filter(cardId -> !enteringTogether.contains(cardId))
                .map(cardId -> gameData.findExiledCard(cardId).card())
                .toList();
        if (offered.size() < 2) {
            entering.answerEntryChoice(AsEntersOpponentExileToGraveyardEffect.class);
            return false;
        }
        gameData.graveyardTargetOperation.asEntersOpponentExileToGraveyard =
                new GraveyardTargetOperationState.AsEntersOpponentExileToGraveyardContext(
                        request.withControllerId(controllerId), controllerId, effect.counterCount());
        playerInputService.beginMultiGraveyardChoice(gameData, controllerId, new ArrayList<>(offered), 2, 0,
                entering.getCard().getName()
                        + " — Put two opponent-owned cards from exile into their owners' graveyards?");
        return true;
    }

    /** The cards of the entry batch now making its choices, all entering the battlefield at the same time. */
    static Set<UUID> cardIdsEnteringTogether(GameData gameData) {
        PermanentChoiceContext.AuraEntryBatchChoice batch = gameData.pendingBattlefieldEntryBatch;
        if (batch == null) {
            return Set.of();
        }
        return Stream.concat(batch.remaining().stream(), batch.ready().stream())
                .map(candidate -> candidate.card().getId())
                .collect(Collectors.toSet());
    }

    /**
     * "As this enters, exile [cards] from a graveyard": up to X creature cards for counters (Mimeoplasm, Revered
     * One), exactly X with a counter choice for each (Frankenstein's Monster, whose "if you can't" the placement
     * applies when too few are there), or matching cards tracked with it ({@link AsEntersGraveyardExileEffect}).
     * The entering card itself and the cards entering together with it aren't offered (CR 614.13a): they may still be
     * in a graveyard while a batch chooses.
     */
    private boolean beginGraveyardExileChoice(GameData gameData, BattlefieldEntryRequest request, UUID controllerId) {
        Permanent entering = request.permanent();
        if (entering.isEntryChoiceAnswered(AsEntersGraveyardExileEffect.class)) {
            return false;
        }
        Card card = entering.getCard();
        ExileUpToXCreatureCardsFromGraveyardOnEnterWithCountersEffect limited = firstStaticEffect(card,
                ExileUpToXCreatureCardsFromGraveyardOnEnterWithCountersEffect.class);
        ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect required = firstStaticEffect(card,
                ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect.class);
        AsEntersGraveyardExileEffect filtered = firstStaticEffect(card, AsEntersGraveyardExileEffect.class);
        if (limited == null && required == null && filtered == null) {
            return false;
        }
        int xValue = request.xValue();
        List<UUID> graveyardOwners = filtered == null ? List.of(controllerId)
                : filtered.graveyardScope().graveyardOwners(gameData.orderedPlayerIds, controllerId);
        Set<UUID> enteringTogether = cardIdsEnteringTogether(gameData);
        List<Card> graveyardCards = graveyardOwners.stream()
                .flatMap(playerId -> gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream())
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId())
                        && !graveyardCard.getId().equals(entering.getOriginalCard().getId())
                        && !enteringTogether.contains(graveyardCard.getId()))
                .filter(graveyardCard -> filtered == null
                        ? gameQueryService.cardHasType(graveyardCard, CardType.CREATURE, gameData)
                        : predicateEvaluationService.matchesCardPredicate(
                        graveyardCard, filtered.filter(), card.getId(), gameData))
                .toList();
        int maxExiledCards;
        int minExiledCards;
        if (filtered != null) {
            maxExiledCards = Math.min(Math.max(filtered.maximumCards(), 0), graveyardCards.size());
            minExiledCards = Math.min(Math.max(filtered.minimumCards(), 0), maxExiledCards);
        } else {
            maxExiledCards = Math.min(Math.max(xValue, 0), graveyardCards.size());
            minExiledCards = required == null ? 0 : maxExiledCards;
        }
        if (graveyardCards.isEmpty() || maxExiledCards <= 0 || required != null && graveyardCards.size() < xValue) {
            if (required == null) {
                entering.answerEntryChoice(AsEntersGraveyardExileEffect.class);
            }
            return false;
        }
        gameData.graveyardTargetOperation.asEntersExile = new GraveyardTargetOperationState.AsEntersGraveyardExileContext(
                request.withControllerId(controllerId), controllerId,
                limited == null ? 0 : limited.countersPerCard(),
                required == null ? List.of() : required.counterTypes());
        String graveyardDescription = filtered != null
                && filtered.graveyardScope() != GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                ? "a graveyard" : "your graveyard";
        playerInputService.beginMultiGraveyardChoice(gameData, controllerId, new ArrayList<>(graveyardCards),
                maxExiledCards, minExiledCards, filtered != null
                        ? card.getName() + " — Exile a matching card from " + graveyardDescription + "."
                        : limited == null
                        ? card.getName() + " — Exile " + xValue + " creature cards from your graveyard."
                        : card.getName() + " — Exile up to " + xValue + " creature cards from your graveyard.");
        return true;
    }

    /**
     * A land's paused entry goes on as its play or put would have: with its land entry abilities and, for a land
     * played, the land-played event the play skipped while the entry waited.
     */
    private void continueLandEntry(GameData gameData, BattlefieldEntryRequest request) {
        Permanent entering = request.permanent();
        if (gameQueryService.findPermanentById(gameData, entering.getId()) == null) {
            return;
        }
        battlefieldEntryService.processLandETBEffects(gameData, request.controllerId(), entering.getCard());
        if (request.landPlayZone() != null) {
            ActionEvents.landPlayed(gameData, request.controllerId(), entering.getCard(), request.landPlayZone());
        }
    }

    private static <T> T firstStaticEffect(Card card, Class<T> type) {
        return card.getStaticEffects().stream().filter(type::isInstance).map(type::cast).findFirst().orElse(null);
    }

    /**
     * Finishes an as-enters graveyard exile once the chosen cards are exiled: the entering permanent is instructed to
     * enter with its counters for them, and either its counter choices begin or its entry resumes.
     */
    public void completeGraveyardExile(GameData gameData,
                                       GraveyardTargetOperationState.AsEntersGraveyardExileContext context,
                                       int exiledCount) {
        BattlefieldEntryRequest request = context.entryRequest();
        Permanent entering = request.permanent();
        entering.answerEntryChoice(AsEntersGraveyardExileEffect.class);
        entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, exiledCount * context.countersPerCard());
        if (!context.counterTypes().isEmpty() && exiledCount > 0) {
            playerInputService.beginAsEntersCounterTypeChoice(gameData, new ChoiceContext.AsEntersCounterTypeChoice(
                    context.controllerId(), exiledCount, context.counterTypes(), false, request));
            return;
        }
        resumeEntry(gameData, request);
    }

    /**
     * Finishes Ulamog's Despoiler's choice once the chosen cards are in their owners' graveyards: with two put there
     * it is instructed to enter with its counters, then its entry resumes.
     */
    public void completeOpponentExile(GameData gameData,
                                      GraveyardTargetOperationState.AsEntersOpponentExileToGraveyardContext context,
                                      boolean cardsMoved) {
        BattlefieldEntryRequest request = context.entryRequest();
        Permanent entering = request.permanent();
        entering.answerEntryChoice(AsEntersOpponentExileToGraveyardEffect.class);
        if (cardsMoved) {
            entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, context.counterCount());
        }
        resumeEntry(gameData, request);
    }

    /** The controller's permanents matching {@code filter} that were on the battlefield before this entry. */
    private List<UUID> candidates(GameData gameData, BattlefieldEntryRequest request, UUID controllerId,
                                  Predicate<Permanent> filter) {
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> isOnBattlefieldBeforeEntry(request, permanent))
                .filter(filter)
                .filter(permanent -> !gameQueryService.cantBeChosenToSacrifice(gameData, permanent))
                // The entering permanent's own ability asks for the sacrifice, whether or not anything resolves.
                .filter(permanent -> !gameQueryService.cantBeAffectedByOwnEffects(gameData, permanent, controllerId))
                .map(Permanent::getId)
                .toList();
    }

    /** Permanents entering together with this one weren't on the battlefield yet (CR 614.12). */
    private static boolean isOnBattlefieldBeforeEntry(BattlefieldEntryRequest request, Permanent permanent) {
        return permanent != request.permanent()
                && request.simultaneouslyEntered().stream().noneMatch(member -> member.getId().equals(permanent.getId()));
    }

    /**
     * Sacrifices the creatures chosen for one devour instance, records them on the entering permanent and instructs
     * it to enter with the multiplier times that many +1/+1 counters, then resumes the entry. Nothing is recorded
     * before the sacrifice: a CR 616.1 death replacement question stops this completion, which then runs again.
     */
    public void completeDevour(GameData gameData, List<UUID> permanentIds,
                               MultiPermanentChoiceContext.DevourSacrifice context) {
        BattlefieldEntryRequest request = context.entryRequest();
        Permanent entering = request.permanent();
        List<Card> devouredSnapshots = new ArrayList<>();
        for (UUID permanentId : permanentIds) {
            Permanent devoured = gameQueryService.findPermanentById(gameData, permanentId);
            if (devoured != null) {
                Card snapshot = devoured.getCard().createRuntimeCopyWithNewId();
                snapshot.setSubtypes(new ArrayList<>(gameQueryService.effectiveCreatureSubtypes(gameData, devoured)));
                devouredSnapshots.add(snapshot);
            }
        }
        destructionSupport.performSimultaneousSacrifice(gameData, permanentIds);
        permanentRemovalService.removeOrphanedAuras(gameData);
        devouredSnapshots.forEach(entering::recordDevouredCreature);
        if (!devouredSnapshots.isEmpty()) {
            int multiplier = amountEvaluationService.evaluate(gameData, context.multiplier(),
                    new AmountContext(context.controllerId(), entering, null, 0, 0));
            entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, multiplier * devouredSnapshots.size());
            gameLogService.append(gameData, GameLog.cardThen(entering.getCard(), " devours "
                    + devouredSnapshots.size() + " creature" + (devouredSnapshots.size() == 1 ? "" : "s") + "."));
        }
        entering.setDevourInstancesResolved(entering.getDevourInstancesResolved() + 1);
        resumeEntry(gameData, request);
    }

    /**
     * Sacrifices the chosen permanents together, then gives the entering permanent the payoff for what was actually
     * sacrificed, the creatures' power and toughness read as they last existed on the battlefield (CR 608.2h), and
     * resumes the entry.
     */
    public void completeSacrifice(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                  MultiPermanentChoiceContext.SacrificeAsEntersForCounters context) {
        BattlefieldEntryRequest request = context.entryRequest();
        Permanent entering = request.permanent();
        SacrificePermanentsAsEntersForCountersEffect effect = context.effect();
        List<Permanent> chosen = permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .toList();
        List<DepartureResult> sacrificed = destructionSupport.sacrificeTogether(gameData, chosen, playerId).results()
                .stream()
                .filter(DepartureResult::sacrificed)
                .toList();
        permanentRemovalService.removeOrphanedAuras(gameData);
        String name = entering.getCard().getName();
        switch (effect.payoff()) {
            case COUNTERS -> entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE,
                    effect.countersPerPermanent() * sacrificed.size());
            case BASE_POWER_TOUGHNESS_TOTAL -> {
                int totalPower = sacrificed.stream()
                        .mapToInt(result -> result.lastKnownPower() == null ? 0 : result.lastKnownPower())
                        .sum();
                int totalToughness = sacrificed.stream()
                        .mapToInt(result -> result.lastKnownToughness() == null ? 0 : result.lastKnownToughness())
                        .sum();
                gameData.addEffectOnPermanent(name, entering.getId(), context.controllerId(),
                        new SetBasePowerToughnessEffect(totalPower, totalToughness, Subjects.target(),
                                Duration.PERMANENT),
                        entering.getId(), Duration.PERMANENT);
                gameLogService.append(gameData, GameLog.cardThen(entering.getCard(),
                        " becomes " + totalPower + "/" + totalToughness + "."));
            }
            case POWER_TOUGHNESS_EQUAL_TO_COUNT -> {
                // A characteristic-defining ability (CR 604.3, layer 7a), so any layer 7b setter wins;
                // timestamp 0 orders this entry before every real 7b effect.
                int count = sacrificed.size();
                gameData.putFloatingEffect(FloatingContinuousEffect.onPermanent(name, entering.getId(),
                        context.controllerId(), new SetBasePowerToughnessEffect(count, count, Subjects.target(),
                                Duration.PERMANENT), entering.getId(), Duration.PERMANENT));
                gameLogService.append(gameData, GameLog.cardThen(entering.getCard(),
                        " becomes " + count + "/" + count + "."));
            }
        }
        entering.answerEntryChoice(SacrificePermanentsAsEntersForCountersEffect.class);
        resumeEntry(gameData, request);
    }

    /** Removes every counter from each chosen permanent that still matches, then resumes the entry. */
    public void completeCounterRemoval(GameData gameData, List<UUID> permanentIds,
                                       MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters context) {
        BattlefieldEntryRequest request = context.entryRequest();
        removeAllCountersForEntry(gameData, request.permanent(), context.controllerId(), context.effect(),
                permanentIds);
        resumeEntry(gameData, request);
    }

    /**
     * Removes every counter from each of {@code permanentIds} that is still on the battlefield and matches, and
     * instructs the entering permanent to enter with the multiplier
     * times that many counters; the entering permanent's controller removes them.
     */
    private void removeAllCountersForEntry(GameData gameData, Permanent entering, UUID controllerId,
                                           RemoveAllCountersAsEntersForCountersEffect effect,
                                           List<UUID> permanentIds) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entering.getCard().getId())
                .withSourceControllerId(controllerId);
        int removed = 0;
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null || permanent == entering
                    || !predicateEvaluationService.matchesPermanentPredicate(
                    permanent, effect.filter(), filterContext)) {
                continue;
            }
            removed += permanentCounterSupport.removeAllCounters(gameData, permanent, controllerId);
        }
        if (removed > 0) {
            entering.enterWithCounters(effect.counterType(), removed * effect.multiplier());
        }
        entering.answerEntryChoice(RemoveAllCountersAsEntersForCountersEffect.class);
    }

    /**
     * Places the paused entry's permanent alone and goes on with its entry as if it hadn't paused: a land's entry
     * abilities and play, or a resolving spell's log and entry abilities. The caller ends the answer.
     */
    void placeAndContinue(GameData gameData, BattlefieldEntryRequest request) {
        battlefieldPlacementService.place(gameData, request);
        Permanent entering = request.permanent();
        if (request.landPlayZone() != null || entering.getCard().hasType(CardType.LAND)
                && !entering.getCard().hasType(CardType.CREATURE)) {
            continueLandEntry(gameData, request);
        } else {
            resolvedPermanentSpellEntrySupport.finishResumedEntry(gameData, request);
        }
    }

    /** Resumes the paused entry: rejoins its native batch, or places it alone and runs its entry choices. */
    public void resumeEntry(GameData gameData, BattlefieldEntryRequest request) {
        if (!battlefieldEntryBatchSupport.completeNativeChoice(gameData, request)) {
            placeAndContinue(gameData, request);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData);
        }
    }
}
