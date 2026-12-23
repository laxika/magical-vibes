package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CloneOperationState;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingEntryCopyChoice;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

@Slf4j
@Component
@RequiredArgsConstructor
public class CloneService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final LegendRuleService legendRuleService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PermanentCopierService permanentCopierService;
    private final AmountEvaluationService amountEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final AuraAttachmentService auraAttachmentService;
    @Autowired
    @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;
    @Autowired
    @Lazy
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Autowired
    @Lazy
    private BattlefieldPlacementService battlefieldPlacementService;
    @Autowired
    @Lazy
    private ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;

    /**
     * Offers an "enter as a copy" replacement (CR 614.1c) to a permanent whose entry reached battlefield
     * placement without that choice having been offered, such as a card put onto the battlefield by a
     * library search or another effect. Returns {@code true} when placement is paused for the choice;
     * the answered copy resumes the same entry request. When another copy choice is already open (two
     * Clones entering together), the entry waits in {@link GameData#pendingEntryCopyChoices} for its own
     * choice.
     */
    public boolean beginEntryCopyChoice(GameData gameData, BattlefieldEntryRequest request) {
        return beginEntryCopyChoice(gameData, request, null);
    }

    private boolean beginEntryCopyChoice(GameData gameData, BattlefieldEntryRequest request,
                                         Set<UUID> copyablePermanentIds) {
        Permanent permanent = request.permanent();
        if (permanent.isCopyEntryResolved() || permanent.isFaceDown()) {
            return false;
        }
        if (gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, request.controllerId(), permanent)
                || !hasEntryCopyReplacement(gameData, request.controllerId(), permanent.getCard())) {
            permanent.setCopyEntryResolved(true);
            return false;
        }
        Set<UUID> copyable = copyablePermanentIds != null ? copyablePermanentIds
                : permanentsOnBattlefieldBefore(gameData, request);
        if (gameData.cloneOperation.card != null) {
            gameData.pendingEntryCopyChoices.add(new PendingEntryCopyChoice(request, copyable));
            return true;
        }
        gameData.cloneOperation.entryRequest = request;
        gameData.cloneOperation.copyablePermanentIds = copyable;
        if (!prepareCloneReplacementEffect(gameData, request.controllerId(), permanent.getCard(), targetOf(request),
                request.xValue(), filterX(request, request.xValue()), permanent.getOriginalCard(), false)) {
            gameData.cloneOperation.entryRequest = null;
            gameData.cloneOperation.copyablePermanentIds = null;
            permanent.setCopyEntryResolved(true);
            return false;
        }
        gameData.cloneOperation.preparedPermanent = permanent;
        return true;
    }

    /** Whether {@code permanent}, not on the battlefield yet, is still to be offered an "enter as a copy" choice. */
    public boolean offersEntryCopy(GameData gameData, UUID controllerId, Permanent permanent) {
        return !permanent.isCopyEntryResolved() && !permanent.isFaceDown()
                && hasEntryCopyReplacement(gameData, controllerId, permanent.getCard())
                && !gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent);
    }

    /** The target of the spell {@code request}'s permanent resolved from, which its entry abilities read. */
    private static UUID targetOf(BattlefieldEntryRequest request) {
        return request == null || request.sourceStackEntry() == null ? null : request.sourceStackEntry().getTargetId();
    }

    /** The X a copy choice's filter reads: for a spell the mana spent to cast it (Mockingbird), else {@code xValue}. */
    private static int filterX(BattlefieldEntryRequest request, int xValue) {
        return request == null || request.sourceStackEntry() == null ? xValue
                : request.sourceStackEntry().getManaSpentToCast();
    }

    /**
     * Offers the next entry waiting in {@link GameData#pendingEntryCopyChoices} its copy choice once no
     * other choice is open. An entry with nothing left to copy enters as itself. Returns {@code true}
     * when a choice was started.
     */
    public boolean beginNextQueuedEntryCopyChoice(GameData gameData) {
        while (!gameData.pendingEntryCopyChoices.isEmpty() && gameData.cloneOperation.card == null
                && gameData.pendingMayAbilities.isEmpty() && !gameData.interaction.isAwaitingInput()) {
            PendingEntryCopyChoice next = gameData.pendingEntryCopyChoices.removeFirst();
            BattlefieldEntryRequest request = next.request();
            if (beginEntryCopyChoice(gameData, request, next.copyablePermanentIds())) return true;
            Permanent permanent = request.permanent();
            battlefieldPlacementService.place(gameData, request);
            gameLogService.append(gameData, GameLog.entersBattlefieldUnder(
                    permanent.getCard(), gameData.playerIdToName.get(request.controllerId())));
            battlefieldEntryService.handleCreatureEnteredBattlefield(
                    gameData, request.controllerId(), permanent.getCard(), null, false);
            if (!gameData.interaction.isAwaitingInput()) {
                legendRuleService.checkLegendRule(gameData, request.controllerId());
            }
        }
        return false;
    }

    /**
     * Whether {@code permanent} may be chosen by the open copy choice. A permanent put onto the
     * battlefield by an effect can copy only what was already there as it entered, not the permanents
     * entering with it or after it.
     */
    public boolean isCopyableByOpenChoice(GameData gameData, Permanent permanent) {
        Set<UUID> copyable = gameData.cloneOperation.copyablePermanentIds;
        return copyable == null || copyable.contains(permanent.getId());
    }

    private Set<UUID> permanentsOnBattlefieldBefore(GameData gameData, BattlefieldEntryRequest request) {
        Set<UUID> enteringTogether = new HashSet<>();
        for (Permanent entering : request.simultaneouslyEntered()) {
            enteringTogether.add(entering.getId());
        }
        Set<UUID> ids = new HashSet<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (!enteringTogether.contains(permanent.getId())) ids.add(permanent.getId());
        });
        return ids;
    }

    /**
     * Whether {@code card} would have none of its printed abilities as it would exist on the battlefield, so its
     * "enter as a copy" doesn't apply (CR 614.12: Clone cast while Humility is on the battlefield).
     */
    private boolean entersWithoutPrintedAbilities(GameData gameData, UUID controllerId, Card card) {
        Permanent entering = new Permanent(card);
        return gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData,
                battlefieldPlacementService.resolveEnteringController(gameData, controllerId, entering), entering);
    }

    private boolean hasEntryCopyReplacement(GameData gameData, UUID controllerId, Card card) {
        return findCopyEffect(gameData, controllerId, card) != null || findGraveyardCopyEffect(card) != null;
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId) {
        return prepareCloneReplacementEffect(gameData, controllerId, card, targetId, 0, false);
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                 int xValue) {
        return prepareCloneReplacementEffect(gameData, controllerId, card, targetId, xValue, card, false);
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                 int xValue, Card physicalCard, boolean transformed) {
        return prepareCloneReplacementEffect(
                gameData, controllerId, card, targetId, xValue, xValue, physicalCard, transformed);
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                 int xValue, int filterXValue,
                                                 Card physicalCard, boolean transformed) {
        CopyCreatureCardInGraveyardOnEnterEffect cardCopyEffect = findGraveyardCopyEffect(card);
        if (cardCopyEffect != null
                && prepareCardCopyReplacementEffect(
                        gameData, controllerId, card, targetId, physicalCard, transformed, cardCopyEffect, xValue)) {
            return true;
        }

        boolean prepared = prepareCloneReplacementEffect(
                gameData, controllerId, card, targetId, xValue, filterXValue, false);
        if (prepared) {
            gameData.cloneOperation.physicalCard = physicalCard;
            gameData.cloneOperation.transformed = transformed;
        }
        return prepared;
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                 int xValue, boolean landPlay) {
        return prepareCloneReplacementEffect(gameData, controllerId, card, targetId, xValue, xValue, landPlay);
    }

    public boolean prepareNinjutsuCloneReplacementEffect(GameData gameData, UUID controllerId, Card card,
                                                        UUID attackTargetId) {
        boolean prepared = prepareCloneReplacementEffect(gameData, controllerId, card, null, 0, false);
        if (prepared) {
            gameData.cloneOperation.ninjutsuEntry = true;
            gameData.cloneOperation.ninjutsuAttackTargetId = attackTargetId;
            gameData.cloneOperation.entersTapped = true;
        }
        return prepared;
    }

    private boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                  int xValue, int filterXValue, boolean landPlay) {
        CopyPermanentOnEnterEffect copyEffect = findCopyEffect(gameData, controllerId, card);
        if (copyEffect == null || entersWithoutPrintedAbilities(gameData, controllerId, card)) return false;

        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(controllerId)
                .withXValue(filterXValue);
        List<UUID> validIds = new ArrayList<>();
        if (copyEffect.cardFilter() != null) {
            for (UUID graveyardOwnerId : gameData.orderedPlayerIds) {
                for (Card graveyardCard : gameData.playerGraveyards.getOrDefault(graveyardOwnerId, List.of())) {
                    if (predicateEvaluationService.matchesCardPredicate(
                            graveyardCard, copyEffect.cardFilter(), null, gameData, graveyardOwnerId)) {
                        validIds.add(graveyardCard.getId());
                    }
                }
            }
        } else {
            gameData.forEachPermanent((pid, p) -> {
                if (isCopyableByOpenChoice(gameData, p)
                        && predicateEvaluationService.matchesPermanentPredicate(p, copyEffect.filter(), filterContext)) {
                    validIds.add(p.getId());
                }
            });
        }

        if (validIds.isEmpty()) return false;

        gameData.cloneOperation.card = card;
        gameData.cloneOperation.physicalCard = card;
        gameData.cloneOperation.transformed = false;
        gameData.cloneOperation.controllerId = controllerId;
        gameData.cloneOperation.etbTargetId = targetId;
        gameData.cloneOperation.powerOverride = copyEffect.powerOverride();
        gameData.cloneOperation.toughnessOverride = copyEffect.toughnessOverride();
        gameData.cloneOperation.copyPowerToughnessFromSource = copyEffect.copyPowerToughnessFromSource();
        gameData.cloneOperation.additionalTypesOverride = copyEffect.additionalTypesOverride();
        gameData.cloneOperation.cardTypesOverride = copyEffect.cardTypesOverride();
        gameData.cloneOperation.additionalActivatedAbilities = copyEffect.additionalActivatedAbilities();
        gameData.cloneOperation.nameOverride = copyEffect.nameOverride();
        gameData.cloneOperation.additionalSupertypesOverride = copyEffect.additionalSupertypesOverride();
        gameData.cloneOperation.removedSupertypesOverride = copyEffect.removedSupertypesOverride();
        gameData.cloneOperation.addTypeAppropriateCounters = copyEffect.addTypeAppropriateCounters();
        gameData.cloneOperation.embalmColorOverride = copyEffect.embalmColorOverride();
        gameData.cloneOperation.embalmAddedSubtype = copyEffect.embalmAddedSubtype();
        gameData.cloneOperation.embalmRemoveManaCost = copyEffect.embalmRemoveManaCost();
        gameData.cloneOperation.additionalPlusOnePlusOneCounters = copyEffect.additionalPlusOnePlusOneCounters();
        gameData.cloneOperation.additionalSupertypesOverride = copyEffect.additionalSupertypesOverride();
        gameData.cloneOperation.additionalKeywordsOverride = copyEffect.additionalKeywordsOverride();
        gameData.cloneOperation.additionalColorsOverride = Set.of();
        gameData.cloneOperation.additionalCreatureOnlyCharacteristics = copyEffect.additionalCreatureOnlyCharacteristics();
        gameData.cloneOperation.additionalSubtypesOverride = copyEffect.additionalSubtypesOverride();
        gameData.cloneOperation.additionalAbilities = copyEffect.additionalAbilities();
        gameData.cloneOperation.reflexiveEffects = copyEffect.reflexiveEffects();
        gameData.cloneOperation.shieldCounterIfControllerControlsCopiedPermanent =
                copyEffect.shieldCounterIfControllerControlsCopiedPermanent();
        gameData.cloneOperation.copyColor = copyEffect.copyColor();
        gameData.cloneOperation.copyUntilEndOfTurn = copyEffect.copyUntilEndOfTurn();
        gameData.cloneOperation.addVanishingIfCopiedPermanentLacksIt =
                copyEffect.addVanishingIfCopiedPermanentLacksIt();
        gameData.cloneOperation.entersTapped = copyEffect.entersTapped();
        gameData.cloneOperation.copyUntilEndOfTurn = copyEffect.copyUntilEndOfTurn();
        gameData.cloneOperation.landPlay = landPlay;
        gameData.cloneOperation.xValue = xValue;
        gameData.cloneOperation.copyCardFilter = copyEffect.cardFilter();
        gameData.cloneOperation.graveyardCopyChoicePending = false;
        gameData.cloneOperation.graveyardCopyEffect = null;
        gameData.cloneOperation.exileCopiedGraveyardCardAfterEntry = false;
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.CloneCopy());

        String sourceDescription = copyEffect.cardFilter() == null ? "on the battlefield" : "in a graveyard";
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                card,
                controllerId,
                List.of(copyEffect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(" — You may have it enter as a copy of any " + copyEffect.typeLabel() + " "
                                + sourceDescription + ".")
                        .build()
        ).withEventValue(filterXValue));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /**
     * Offers "you may have it enter as a copy of [a card the candidates name]" when a candidate exists (two for The
     * Mimeoplasm's exile of two), its exceptions part of the copy's copiable values (CR 707.9b).
     */
    private boolean prepareCardCopyReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                     Card physicalCard, boolean transformed,
                                                     CopyCreatureCardInGraveyardOnEnterEffect copyEffect,
                                                     int xValue) {
        int requiredCards = copyEffect.exileTwoAndAddOtherPowerCounters() ? 2 : 1;
        if (copyCandidates(gameData, controllerId, copyEffect).size() < requiredCards
                || entersWithoutPrintedAbilities(gameData, controllerId, card)) {
            return false;
        }

        CopyExceptions exceptions = copyEffect.exceptions();
        CloneOperationState operation = gameData.cloneOperation;
        operation.card = card;
        operation.physicalCard = physicalCard;
        operation.transformed = transformed;
        operation.controllerId = controllerId;
        operation.etbTargetId = copyEffect.choosesFromExile() ? targetId : null;
        operation.powerOverride = exceptions.power();
        operation.toughnessOverride = exceptions.toughness();
        operation.copyPowerToughnessFromSource = false;
        operation.additionalTypesOverride = exceptions.addedCardTypes();
        operation.cardTypesOverride = Set.of();
        operation.additionalActivatedAbilities = List.of();
        operation.nameOverride = exceptions.name();
        operation.additionalSupertypesOverride = exceptions.addedSupertypes();
        operation.removedSupertypesOverride = Set.of();
        operation.addTypeAppropriateCounters = false;
        operation.embalmColorOverride = null;
        operation.embalmAddedSubtype = null;
        operation.embalmRemoveManaCost = false;
        operation.additionalPlusOnePlusOneCounters = null;
        operation.additionalKeywordsOverride = exceptions.addedKeywords();
        operation.additionalColorsOverride = exceptions.addedColors();
        operation.additionalCreatureOnlyCharacteristics = false;
        operation.additionalSubtypesOverride = new LinkedHashSet<>(exceptions.addedSubtypes());
        operation.additionalAbilities = exceptions.addedAbilities();
        operation.grantHasteUntilEndOfTurn = copyEffect.grantHaste();
        operation.shieldCounterIfControllerControlsCopiedPermanent = false;
        operation.copyColor = true;
        operation.copyUntilEndOfTurn = false;
        operation.addVanishingIfCopiedPermanentLacksIt = false;
        operation.entersTapped = false;
        operation.xValue = xValue;
        operation.copyCardFilter = null;
        operation.graveyardCopyChoicePending = !copyEffect.choosesFromExile();
        operation.graveyardCopyEffect = copyEffect;
        operation.exileCopiedGraveyardCardAfterEntry = copyEffect.exileCopiedGraveyardCardAfterEntry();
        operation.exileTwoAndAddOtherPowerCounters = copyEffect.exileTwoAndAddOtherPowerCounters();
        operation.selectedGraveyardCopyCardIds = List.of();

        String offer = copyEffect.exileTwoAndAddOtherPowerCounters()
                ? " — You may exile two creature cards from graveyards to copy one."
                : copyEffect.choosesFromExile()
                ? " — You may have it enter as a copy of a creature card in exile."
                : " — You may have it enter as a copy of a creature card in a graveyard.";
        gameData.pendingMayAbilities.add(new PendingMayAbility(card, controllerId, List.of(copyEffect),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, card)).text(offer).build()));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /** The cards {@code copyEffect}'s candidates name for a card {@code controllerId} puts onto the battlefield. */
    public List<LocatedCard> copyCandidates(GameData gameData, UUID controllerId,
                                            CopyCreatureCardInGraveyardOnEnterEffect copyEffect) {
        return SubjectResolutionService.namedCards(gameData, null, controllerId, copyEffect.candidates(),
                (candidate, ownerId, filter) -> predicateEvaluationService.matchesCardPredicate(
                        candidate, filter, null, gameData, ownerId));
    }

    /** Whether {@code cardId} is one of {@code copyEffect}'s candidates. */
    public boolean isCopyCandidate(GameData gameData, UUID controllerId, UUID cardId,
                                   CopyCreatureCardInGraveyardOnEnterEffect copyEffect) {
        return copyEffect != null && copyCandidates(gameData, controllerId, copyEffect).stream()
                .anyMatch(candidate -> candidate.card().getId().equals(cardId));
    }

    private CopyCreatureCardInGraveyardOnEnterEffect findGraveyardCopyEffect(Card card) {
        for (CardEffect effect : card.getStaticEffects()) {
            if (effect instanceof CopyCreatureCardInGraveyardOnEnterEffect copyEffect) {
                return copyEffect;
            }
        }
        return null;
    }

    private CopyPermanentOnEnterEffect findCopyEffect(GameData gameData, UUID controllerId, Card card) {
        ConditionContext conditionContext = ConditionContext.forCard(card, controllerId);
        for (CardEffect effect : card.getStaticEffects()) {
            if (effect instanceof CopyPermanentOnEnterEffect copyEffect) {
                return copyEffect;
            }
            if (effect instanceof ConditionalReplacementEffect conditional) {
                CardEffect selected = conditionEvaluationService.isMet(
                        gameData, conditional.condition(), conditionContext)
                        ? conditional.upgradedEffect() : conditional.baseEffect();
                if (selected instanceof CopyPermanentOnEnterEffect copyEffect) {
                    return copyEffect;
                }
            }
        }
        return null;
    }

    public void completeCloneEntry(GameData gameData, UUID targetId) {
        completeCloneEntry(gameData, targetId, null, false);
    }

    public void completeCloneEntryFromGraveyard(GameData gameData, UUID cardId) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardId);
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        if (graveyardCard == null || graveyardOwnerId == null
                || gameData.cloneOperation.copyCardFilter == null
                || !predicateEvaluationService.matchesCardPredicate(
                graveyardCard, gameData.cloneOperation.copyCardFilter, null, gameData, graveyardOwnerId)) {
            completeCloneEntry(gameData, null, null, false);
            return;
        }
        completeCloneEntry(gameData, null, graveyardCard, false);
    }

    public void completeCloneEntryFromGraveyard(GameData gameData, Card graveyardCard) {
        completeCloneEntry(gameData, null, graveyardCard, true);
    }

    public void completeCloneEntryFromCard(GameData gameData, Card targetCard) {
        completeCloneEntry(gameData, null, targetCard, false);
    }

    public void completeCloneEntryFromGraveyardChoice(GameData gameData, Card targetCard) {
        completeCloneEntry(gameData, null, targetCard,
                gameData.cloneOperation.exileCopiedGraveyardCardAfterEntry);
    }

    private void completeCloneEntry(GameData gameData, UUID targetId, Card targetCard,
                                    boolean exileCopiedGraveyardCard) {
        Card card = gameData.cloneOperation.card;
        Card physicalCard = gameData.cloneOperation.physicalCard;
        Permanent preparedPermanent = gameData.cloneOperation.preparedPermanent;
        PermanentChoiceContext.AuraEntryBatchChoice battlefieldEntryBatch = gameData.cloneOperation.battlefieldEntryBatch;
        BattlefieldEntryRequest entryRequest = gameData.cloneOperation.entryRequest;
        Set<UUID> copyablePermanentIds = gameData.cloneOperation.copyablePermanentIds;
        boolean transformed = gameData.cloneOperation.transformed;
        UUID controllerId = gameData.cloneOperation.controllerId;
        UUID etbTargetId = gameData.cloneOperation.etbTargetId;
        Integer powerOverride = gameData.cloneOperation.powerOverride;
        Integer toughnessOverride = gameData.cloneOperation.toughnessOverride;
        boolean copyPowerToughnessFromSource = gameData.cloneOperation.copyPowerToughnessFromSource;
        Set<CardType> additionalTypesOverride = gameData.cloneOperation.additionalTypesOverride;
        Set<CardType> cardTypesOverride = gameData.cloneOperation.cardTypesOverride;
        List<ActivatedAbility> additionalActivatedAbilities = gameData.cloneOperation.additionalActivatedAbilities;
        String nameOverride = gameData.cloneOperation.nameOverride;
        Set<CardSupertype> additionalSupertypesOverride = gameData.cloneOperation.additionalSupertypesOverride;
        Set<CardSupertype> removedSupertypesOverride = gameData.cloneOperation.removedSupertypesOverride;
        boolean addTypeAppropriateCounters = gameData.cloneOperation.addTypeAppropriateCounters;
        CardColor embalmColorOverride = gameData.cloneOperation.embalmColorOverride;
        CardSubtype embalmAddedSubtype = gameData.cloneOperation.embalmAddedSubtype;
        boolean embalmRemoveManaCost = gameData.cloneOperation.embalmRemoveManaCost;
        DynamicAmount additionalPlusOnePlusOneCounters = gameData.cloneOperation.additionalPlusOnePlusOneCounters;
        Set<Keyword> additionalKeywordsOverride = gameData.cloneOperation.additionalKeywordsOverride;
        Set<CardColor> additionalColorsOverride = gameData.cloneOperation.additionalColorsOverride;
        boolean additionalCreatureOnlyCharacteristics = gameData.cloneOperation.additionalCreatureOnlyCharacteristics;
        Set<CardSubtype> additionalSubtypesOverride = gameData.cloneOperation.additionalSubtypesOverride;
        List<Ability> additionalAbilities = gameData.cloneOperation.additionalAbilities;
        boolean grantHasteUntilEndOfTurn = gameData.cloneOperation.grantHasteUntilEndOfTurn;
        List<CardEffect> reflexiveEffects = gameData.cloneOperation.reflexiveEffects;
        boolean shieldCounterIfControllerControlsCopiedPermanent =
                gameData.cloneOperation.shieldCounterIfControllerControlsCopiedPermanent;
        boolean copyColor = gameData.cloneOperation.copyColor;
        boolean copyUntilEndOfTurn = gameData.cloneOperation.copyUntilEndOfTurn;
        boolean addVanishingIfCopiedPermanentLacksIt =
                gameData.cloneOperation.addVanishingIfCopiedPermanentLacksIt;
        boolean entersTapped = gameData.cloneOperation.entersTapped;
        boolean ninjutsuEntry = gameData.cloneOperation.ninjutsuEntry;
        UUID ninjutsuAttackTargetId = gameData.cloneOperation.ninjutsuAttackTargetId;
        boolean landPlay = gameData.cloneOperation.landPlay;
        int xValue = gameData.cloneOperation.xValue;
        List<CloneOperationState.OwedReflexiveAbility> owedAbilities =
                new ArrayList<>(gameData.cloneOperation.owedReflexiveAbilities);
        if (exileCopiedGraveyardCard && targetCard != null) {
            owedAbilities.add(new CloneOperationState.OwedReflexiveAbility(card.getName(), null, List.of(), targetCard));
        }
        gameData.cloneOperation.owedReflexiveAbilities = List.of();

        gameData.cloneOperation.card = null;
        gameData.cloneOperation.physicalCard = null;
        gameData.cloneOperation.preparedPermanent = null;
        gameData.cloneOperation.battlefieldEntryBatch = null;
        gameData.cloneOperation.entryRequest = null;
        gameData.cloneOperation.copyablePermanentIds = null;
        gameData.cloneOperation.transformed = false;
        gameData.cloneOperation.controllerId = null;
        gameData.cloneOperation.etbTargetId = null;
        gameData.cloneOperation.powerOverride = null;
        gameData.cloneOperation.toughnessOverride = null;
        gameData.cloneOperation.copyPowerToughnessFromSource = false;
        gameData.cloneOperation.additionalTypesOverride = Set.of();
        gameData.cloneOperation.cardTypesOverride = Set.of();
        gameData.cloneOperation.additionalActivatedAbilities = List.of();
        gameData.cloneOperation.nameOverride = null;
        gameData.cloneOperation.additionalSupertypesOverride = Set.of();
        gameData.cloneOperation.removedSupertypesOverride = Set.of();
        gameData.cloneOperation.addTypeAppropriateCounters = false;
        gameData.cloneOperation.embalmColorOverride = null;
        gameData.cloneOperation.embalmAddedSubtype = null;
        gameData.cloneOperation.embalmRemoveManaCost = false;
        gameData.cloneOperation.additionalPlusOnePlusOneCounters = null;
        gameData.cloneOperation.additionalSupertypesOverride = Set.of();
        gameData.cloneOperation.additionalKeywordsOverride = Set.of();
        gameData.cloneOperation.additionalColorsOverride = Set.of();
        gameData.cloneOperation.additionalCreatureOnlyCharacteristics = false;
        gameData.cloneOperation.additionalSubtypesOverride = Set.of();
        gameData.cloneOperation.additionalAbilities = List.of();
        gameData.cloneOperation.grantHasteUntilEndOfTurn = false;
        gameData.cloneOperation.reflexiveEffects = List.of();
        gameData.cloneOperation.shieldCounterIfControllerControlsCopiedPermanent = false;
        gameData.cloneOperation.copyColor = true;
        gameData.cloneOperation.copyUntilEndOfTurn = false;
        gameData.cloneOperation.addVanishingIfCopiedPermanentLacksIt = false;
        gameData.cloneOperation.entersTapped = false;
        gameData.cloneOperation.copyUntilEndOfTurn = false;
        gameData.cloneOperation.ninjutsuEntry = false;
        gameData.cloneOperation.ninjutsuAttackTargetId = null;
        gameData.cloneOperation.landPlay = false;
        gameData.cloneOperation.xValue = 0;
        gameData.cloneOperation.copyCardFilter = null;
        gameData.cloneOperation.graveyardCopyChoicePending = false;
        gameData.cloneOperation.graveyardCopyEffect = null;
        gameData.cloneOperation.exileCopiedGraveyardCardAfterEntry = false;
        gameData.cloneOperation.exileTwoAndAddOtherPowerCounters = false;
        gameData.cloneOperation.selectedGraveyardCopyCardIds = List.of();

        Permanent perm = preparedPermanent != null ? preparedPermanent
                : new Permanent(physicalCard != null ? physicalCard : card);
        if (transformed) {
            perm.setCard(card);
            perm.setTransformed(true);
        }

        Permanent targetPerm = targetId == null ? null : gameQueryService.findPermanentById(gameData, targetId);
        Card copiedCard = targetCard != null ? targetCard : targetPerm == null ? null
                : permanentCopierService.copiableCard(targetPerm);
        if (copiedCard != null) {
            boolean copiedPermanentHasVanishing = targetPerm != null
                    && gameQueryService.hasKeyword(gameData, targetPerm, Keyword.VANISHING);
            Card preCopyCard = perm.getCard();
            Integer effectivePowerOverride = copyPowerToughnessFromSource ? card.getPower() : powerOverride;
            Integer effectiveToughnessOverride = copyPowerToughnessFromSource ? card.getToughness() : toughnessOverride;
            permanentCopierService.applyCloneCopy(
                    perm, copiedCard, effectivePowerOverride, effectiveToughnessOverride,
                    additionalTypesOverride, List.of(), copyColor);
            permanentCopierService.applyCardTypesOverride(perm, cardTypesOverride);
            if (cardTypesOverride != null && !cardTypesOverride.isEmpty()
                    && !cardTypesOverride.contains(CardType.CREATURE)) {
                // Creature subtypes don't correspond to any of the copy's types (CR 205.3d), so the
                // copiable values keep none; it doesn't regain them when it is later crewed.
                perm.getCard().setSubtypes(perm.getCard().getSubtypes().stream()
                        .filter(subtype -> !gameQueryService.isCreatureSubtype(subtype))
                        .toList());
            }
                boolean creatureOnlyCharacteristicsApply = !additionalCreatureOnlyCharacteristics
                        || perm.getCard().hasType(CardType.CREATURE);
                applyAdditionalCopyCharacteristics(perm.getCard(), additionalSupertypesOverride,
                        creatureOnlyCharacteristicsApply ? additionalKeywordsOverride : Set.of());
                applyAdditionalColors(perm.getCard(), additionalColorsOverride);
                // "except it has..." — add additional abilities to the copy (e.g. Evil Twin)
                for (ActivatedAbility extraAbility : additionalActivatedAbilities) {
                    perm.getCard().addActivatedAbility(extraAbility);
                }
                if (nameOverride != null) {
                    perm.getCard().setName(nameOverride);
                }
                applyAdditionalSupertypes(perm.getCard(), additionalSupertypesOverride);
                applyRemovedSupertypes(perm.getCard(), removedSupertypesOverride);
                // "except it's an [subtype] in addition to its other types and it has ..." (Phantasmal Image)
                applyAdditionalSubtypes(perm.getCard(), additionalSubtypesOverride);
                additionalAbilities.forEach(perm.getCard()::addAbility);
                // Vizier of Many Faces embalm exception: a token that re-clones stays a token (so it
                // still ceases to exist on death), and the white / no-mana-cost / added-Zombie
                // transformation is re-applied on top of the freshly copied card — but only for an
                // embalm token; a hard-cast Clone keeps the copied creature's own color, cost, and types.
                if (card.isToken()) {
                    perm.getCard().setToken(true);
                    applyEmbalmExceptionToCopy(perm.getCard(), embalmColorOverride, embalmAddedSubtype, embalmRemoveManaCost);
                }
                // Altered Ego: "except it enters with X additional +1/+1 counters" — only when copying.
                // Instructed here (not via EnterWithCountersEffect) because the copy overwrites the card's
                // effects before the placement gathers its entry counters.
                if (creatureOnlyCharacteristicsApply) {
                    applyAdditionalPlusOnePlusOneCounters(gameData, controllerId, perm,
                            additionalPlusOnePlusOneCounters, xValue);
                }
                if (addVanishingIfCopiedPermanentLacksIt && !copiedPermanentHasVanishing) {
                    applyAdditionalCopyCharacteristics(perm.getCard(), Set.of(), Set.of(Keyword.VANISHING));
                    perm.getCard().addStaticEffect(new EnterWithCountersEffect(CounterType.TIME, new Fixed(3)));
                    // Vanishing's upkeep ability: "if this permanent has a time counter on it" (CR 702.63a).
                    perm.getCard().addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                            TriggerOptions.DEFAULT.withInterveningIf(new SourceCounterThreshold(1, CounterType.TIME)),
                            RemoveCountersEffect.fromSelf(CounterType.TIME, 1));
                }
                if (addTypeAppropriateCounters) {
                    applyTypeAppropriateCounters(gameData, controllerId, perm);
                }
                if (shieldCounterIfControllerControlsCopiedPermanent
                        && targetPerm != null
                        && controllerId.equals(gameQueryService.findPermanentController(gameData, targetPerm.getId()))) {
                    applyAdditionalShieldCounter(perm);
                }
                if (entersTapped) {
                    perm.tap();
                }
                if (copyUntilEndOfTurn) {
                    PermanentCopierService.beginCopy(gameData, card.getName(), perm.getId(), controllerId, perm,
                            preCopyCard, Duration.UNTIL_END_OF_TURN);
                }
        }

        if (ninjutsuEntry) {
            perm.tap();
        }

        if (grantHasteUntilEndOfTurn && copiedCard != null) {
            gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, perm).renderPublic(), null, controllerId,
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), perm.getId(), Duration.UNTIL_END_OF_TURN);
        }

        gameData.cloneOperation.entryRequest = entryRequest;
        gameData.cloneOperation.copyablePermanentIds = copyablePermanentIds;
        if (targetPerm != null && !reflexiveEffects.isEmpty()) {
            owedAbilities.add(new CloneOperationState.OwedReflexiveAbility(card.getName(), targetPerm.getId(),
                    reflexiveEffects, null));
        }
        // The copied text's own "enter as a copy" ability, on a battlefield or in a graveyard, applies to this entry too
        // (CR 707.5, 616.1f); the one just used was overwritten by the copy.
        if (copiedCard != null && prepareCloneReplacementEffect(gameData, controllerId,
                perm.getCard(), etbTargetId, xValue, filterX(entryRequest, xValue), perm.getOriginalCard(),
                transformed)) {
            gameData.cloneOperation.preparedPermanent = perm;
            gameData.cloneOperation.battlefieldEntryBatch = battlefieldEntryBatch;
            gameData.cloneOperation.owedReflexiveAbilities = List.copyOf(owedAbilities);
            return;
        }
        gameData.cloneOperation.entryRequest = null;
        gameData.cloneOperation.copyablePermanentIds = null;
        perm.setCopyEntryResolved(true);

        if (battlefieldEntryBatch != null) {
            List<StackEntry> triggers = new ArrayList<>();
            owedAbilities.forEach(owed -> triggers.add(owedReflexiveAbility(gameData, perm, controllerId, owed)));
            battlefieldEntryBatchSupport.completeClonePreparation(gameData, perm, triggers, battlefieldEntryBatch);
            return;
        }

        // X in a copied mana cost is 0; a copy effect whose own exception uses X (Altered Ego) passes
        // the spell's X on to the copied enters abilities (CR 107.3m).
        int copiedEntryX = copiedCard != null && additionalPlusOnePlusOneCounters == null ? 0 : xValue;
        BattlefieldEntryRequest resumedEntry = entryRequest == null ? null
                : entryRequest.withPermanent(perm, entryRequest.simultaneouslyEntered()).withXValue(copiedEntryX);

        if (perm.getCard().isAura() && !perm.isAttached()) {
            var enchantable = auraAttachmentService.enchantableObjects(gameData, perm.getCard(), controllerId);
            if (!enchantable.isEmpty()) {
                gameData.interaction.setPendingAuraCard(perm.getCard());
                gameData.interaction.setPendingAuraOriginalCard(perm.getOriginalCard());
                gameData.interaction.setPendingAuraOwnerId(controllerId);
                gameData.interaction.setPendingAuraEntryRequest(resumedEntry);
                var context = new PermanentChoiceContext.PendingAuraPlacement();
                if (!enchantable.graveyardCards().isEmpty()) {
                    battlefieldEntryBatchSupport.beginGraveyardCardHostChoice(gameData, controllerId, perm.getCard(),
                            enchantable.graveyardCards(), context);
                    return;
                }
                List<UUID> hosts = new ArrayList<>(enchantable.permanentIds());
                hosts.addAll(enchantable.playerIds());
                playerInputService.beginRulePermanentChoice(gameData, controllerId, hosts, context,
                        "Choose what the copied Aura will enchant.");
                return;
            }
        }

        Zone landPlayZone = entryRequest != null ? entryRequest.landPlayZone()
                : !landPlay ? null : perm.getEnteredFromZone() == null ? Zone.HAND : perm.getEnteredFromZone();
        if (resumedEntry != null) {
            battlefieldPlacementService.place(gameData, resumedEntry);
        } else if (landPlay) {
            battlefieldEntryService.putLandOntoBattlefield(gameData, controllerId, perm, landPlayZone);
        } else {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm, copiedEntryX, false);
        }
        if (ninjutsuEntry) {
            perm.setAttacking(true);
            perm.setAttackTarget(ninjutsuAttackTargetId);
        }

        // The copy enters under the control its copied abilities name (CR 707.5), which its entry goes on with.
        UUID holderId = gameQueryService.findPermanentController(gameData, perm.getId());
        UUID enteredControllerId = holderId == null ? controllerId : holderId;
        String playerName = gameData.playerIdToName.get(enteredControllerId);
        Card enteredCard = perm.getCard();
        StackEntry parkedEntry = gameData.pendingEffectResolutionEntry;
        if (preparedPermanent != null && parkedEntry != null
                && perm.getId().equals(parkedEntry.getTargetId())) {
            parkedEntry.rememberLastKnownPermanentCard(perm.getId(), enteredCard);
        }
        if (copiedCard != null) {
            gameLogService.append(gameData, GameLog.builder()
                    .card(enteredCard)
                    .text(" enters the battlefield as a copy of ")
                    .card(copiedCard)
                    .text(" under " + playerName + "'s control.")
                    .build());
            log.info("Game {} - {} enters as copy of {} for {}", gameData.id, enteredCard.getName(),
                    copiedCard.getName(), playerName);
        } else {
            gameLogService.append(gameData, GameLog.entersBattlefieldUnder(enteredCard, playerName));
            log.info("Game {} - {} enters battlefield without copying for {}", gameData.id, enteredCard.getName(), playerName);
        }

        if (landPlayZone != null) {
            // An entry that paused again for another choice is played once that choice completes it.
            if (holderId != null) {
                battlefieldEntryService.processLandETBEffects(gameData, enteredControllerId, perm.getCard());
                ActionEvents.landPlayed(gameData, controllerId, perm.getCard(), landPlayZone);
            }
        } else {
            int stackSizeBeforeEtb = gameData.stack.size();
            StackEntry spell = resumedEntry == null ? null : resumedEntry.sourceStackEntry();
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, enteredControllerId, perm.getCard(), etbTargetId,
                    perm.wasCastFrom(Zone.HAND), 0, copiedEntryX, false, List.of());
            if (spell != null) {
                resolvedPermanentSpellEntrySupport.carryCastContextToEntryTriggers(gameData, perm.getCard(), spell,
                        stackSizeBeforeEtb);
            }
        }

        for (CloneOperationState.OwedReflexiveAbility owed : owedAbilities) {
            triggeredAbilityStackService.putMade(gameData, owedReflexiveAbility(gameData, perm, controllerId, owed));
        }

        if (!gameData.interaction.isAwaitingInput()) {
            legendRuleService.checkLegendRule(gameData, enteredControllerId);
        }
        beginNextQueuedEntryCopyChoice(gameData);
    }

    private static StackEntry owedReflexiveAbility(GameData gameData, Permanent perm, UUID controllerId,
                                                   CloneOperationState.OwedReflexiveAbility owed) {
        return owed.exiledGraveyardCard() != null
                ? exileCopiedCardAbility(gameData, perm, controllerId, owed.exiledGraveyardCard())
                : copiedPermanentAbility(owed.sourceName(), perm, controllerId, owed.copiedPermanentId(), owed.effects());
    }

    /**
     * The reflexive ability the copy's entering makes when it copied a card in a graveyard ("when you do, exile that
     * card", CR 603.12), with the copy as its source. It names the card in the graveyard stay it has as the copy
     * enters, so a card that left the graveyard and came back before it resolves is a new object it leaves alone
     * (CR 400.7).
     */
    private static StackEntry exileCopiedCardAbility(GameData gameData, Permanent perm, UUID controllerId,
                                                     Card copiedCard) {
        StackEntry ability = TriggeredAbilityStackService.madeAbility(perm.getCard(), controllerId,
                FaceDownVisibility.ref(gameData, perm).renderPublic() + "'s reflexive ability",
                List.of(ExileCardsEffect.cards(Subjects.triggeringCards())), 0, perm.getId());
        ability.setTriggeringCard(copiedCard.getId(), gameData.graveyardEntryVersion(copiedCard.getId()));
        return ability;
    }

    /**
     * The reflexive ability the copy's entering makes about the permanent it copied ("when you do, tap the copied
     * creature", Wall of Stolen Identity, CR 603.12), which acts on that permanent without targeting it.
     */
    private static StackEntry copiedPermanentAbility(String sourceName, Permanent perm, UUID controllerId,
                                                     UUID copiedPermanentId, List<CardEffect> effects) {
        StackEntry ability = TriggeredAbilityStackService.madeAbility(perm.getCard(), controllerId,
                sourceName + "'s reflexive ability", effects, 0, perm.getId());
        ability.setTargetId(copiedPermanentId);
        ability.setNonTargeting(true);
        return ability;
    }

    /**
     * Instructs the entering copy to enter with {@code amount} additional +1/+1 counters ("except it enters with X
     * additional +1/+1 counters", Altered Ego). {@code BattlefieldPlacementService} puts them with its other entry
     * counters as one event (CR 122.6), so each counter replacement applies to them once.
     */
    private void applyAdditionalPlusOnePlusOneCounters(GameData gameData, UUID controllerId, Permanent perm,
                                                       DynamicAmount amount, int xValue) {
        if (amount == null) return;
        int count = amountEvaluationService.evaluate(gameData, amount,
                new AmountContext(controllerId, perm, null, xValue, 0));
        if (count > 0) {
            perm.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, count);
        }
    }

    private void applyAdditionalShieldCounter(Permanent perm) {
        perm.enterWithCounters(CounterType.SHIELD, 1);
    }

    private void applyAdditionalCopyCharacteristics(Card copy, Set<CardSupertype> additionalSupertypes,
                                                    Set<Keyword> additionalKeywords) {
        if (additionalSupertypes != null && !additionalSupertypes.isEmpty()) {
            EnumSet<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
            supertypes.addAll(copy.getSupertypes());
            supertypes.addAll(additionalSupertypes);
            copy.setSupertypes(supertypes);
        }
        if (additionalKeywords != null && !additionalKeywords.isEmpty()) {
            if (additionalKeywords.contains(Keyword.DETHRONE) && copy.getKeywords().contains(Keyword.DETHRONE)) {
                // A second dethrone (CR 702.105b): "whenever this creature attacks the player with the most life or
                // tied for most life" is the trigger event, while the copy still has dethrone.
                copy.addTrigger(Triggers.attacks(),
                        TriggerOptions.DEFAULT.withEventCondition(new SourceMatchesPermanentPredicate(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentAttacksPlayerWithMostLifePredicate(),
                                        new PermanentHasKeywordPredicate(Keyword.DETHRONE))))),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
            }
            EnumSet<Keyword> keywords = EnumSet.noneOf(Keyword.class);
            keywords.addAll(copy.getKeywords());
            keywords.addAll(additionalKeywords);
            copy.setKeywords(keywords);
        }
    }

    private void applyAdditionalColors(Card copy, Set<CardColor> additionalColors) {
        if (additionalColors == null || additionalColors.isEmpty()) return;
        EnumSet<CardColor> colors = EnumSet.noneOf(CardColor.class);
        colors.addAll(copy.getColors());
        if (copy.getColor() != null) {
            colors.add(copy.getColor());
        }
        colors.addAll(additionalColors);
        copy.setColors(List.copyOf(colors));
        copy.setColor(colors.size() == 1 ? colors.iterator().next() : null);
    }

    private void applyAdditionalSubtypes(Card copy, Set<CardSubtype> additionalSubtypes) {
        if (additionalSubtypes == null || additionalSubtypes.isEmpty()) return;
        List<CardSubtype> subtypes = new ArrayList<>(copy.getSubtypes());
        // A copy of a noncreature (Glasspool Mimic copying an animated land) can't gain creature
        // types (CR 205.3d).
        boolean canHaveCreatureTypes = copy.hasType(CardType.CREATURE) || copy.hasType(CardType.KINDRED);
        for (CardSubtype subtype : additionalSubtypes) {
            if (!canHaveCreatureTypes && StaticEffectSupport.isCreatureSubtype(subtype)) {
                continue;
            }
            if (!subtypes.contains(subtype)) {
                subtypes.add(subtype);
            }
        }
        copy.setSubtypes(subtypes);
    }

    private void applyRemovedSupertypes(Card copy, Set<CardSupertype> removedSupertypes) {
        if (removedSupertypes == null || removedSupertypes.isEmpty()) return;
        Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
        supertypes.addAll(copy.getSupertypes());
        supertypes.removeAll(removedSupertypes);
        copy.setSupertypes(supertypes);
    }

    private void applyTypeAppropriateCounters(GameData gameData, UUID controllerId, Permanent perm) {
        // Creature-ness is evaluated on the entering copy, so a copy of a permanent that is a creature only
        // on some turns (Gideon Blackblade during its controller's turn) gets the creature counter too.
        if (gameQueryService.isCreature(gameData, perm, controllerId)) {
            applyAdditionalPlusOnePlusOneCounters(gameData, controllerId, perm,
                    new Fixed(1), 0);
        }
        if (perm.getCard().hasType(CardType.PLANESWALKER)) {
            // Its starting loyalty is its printed loyalty plus one, instructed in place of the printed one.
            int printedLoyalty = perm.getCard().getLoyalty() != null ? perm.getCard().getLoyalty() : 0;
            perm.enterWithCounters(CounterType.LOYALTY, printedLoyalty + 1);
        }
    }

    private void applyAdditionalSupertypes(Card copy, Set<CardSupertype> additionalSupertypes) {
        if (additionalSupertypes == null || additionalSupertypes.isEmpty()) return;
        Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
        supertypes.addAll(copy.getSupertypes());
        supertypes.addAll(additionalSupertypes);
        copy.setSupertypes(supertypes);
    }

    private void applyEmbalmExceptionToCopy(Card copy, CardColor embalmColorOverride,
                                            CardSubtype embalmAddedSubtype, boolean embalmRemoveManaCost) {
        if (embalmColorOverride != null) {
            copy.setColor(embalmColorOverride);
            copy.setColors(List.of(embalmColorOverride));
        }
        if (embalmRemoveManaCost) {
            copy.setManaCost("");
        }
        if (embalmAddedSubtype != null && !copy.getSubtypes().contains(embalmAddedSubtype)) {
            List<CardSubtype> subtypes = new ArrayList<>(copy.getSubtypes());
            subtypes.add(embalmAddedSubtype);
            copy.setSubtypes(subtypes);
        }
    }
}
