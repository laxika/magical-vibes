package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CloneOperationState;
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
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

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
                request.xValue(), filterX(request, request.xValue()))) {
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
                : request.sourceStackEntry().getManaSpentOnCast().total();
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
        return prepareCloneReplacementEffect(gameData, controllerId, card, targetId, 0);
    }

    public boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                 int xValue) {
        return prepareCloneReplacementEffect(gameData, controllerId, card, targetId, xValue, xValue);
    }

    private boolean prepareCloneReplacementEffect(GameData gameData, UUID controllerId, Card card, UUID targetId,
                                                  int xValue, int filterXValue) {
        CopyCreatureCardInGraveyardOnEnterEffect cardCopyEffect = findGraveyardCopyEffect(card);
        if (cardCopyEffect != null
                && prepareCardCopyReplacementEffect(gameData, controllerId, card, targetId, cardCopyEffect, xValue)) {
            return true;
        }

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

        CloneOperationState operation = gameData.cloneOperation;
        operation.card = card;
        operation.controllerId = controllerId;
        operation.etbTargetId = targetId;
        operation.xValue = xValue;
        operation.copyEffect = copyEffect;
        operation.graveyardCopyEffect = null;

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
                                                     CopyCreatureCardInGraveyardOnEnterEffect copyEffect,
                                                     int xValue) {
        int requiredCards = copyEffect.exileTwoAndAddOtherPowerCounters() ? 2 : 1;
        if (copyCandidates(gameData, controllerId, copyEffect).size() < requiredCards
                || entersWithoutPrintedAbilities(gameData, controllerId, card)) {
            return false;
        }

        CloneOperationState operation = gameData.cloneOperation;
        operation.card = card;
        operation.controllerId = controllerId;
        operation.etbTargetId = copyEffect.choosesFromExile() ? targetId : null;
        operation.xValue = xValue;
        operation.copyEffect = null;
        operation.graveyardCopyEffect = copyEffect;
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
        completeCloneEntry(gameData, targetId, null);
    }

    public void completeCloneEntryFromGraveyard(GameData gameData, UUID cardId) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardId);
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        boolean copyable = graveyardCard != null && graveyardOwnerId != null
                && predicateEvaluationService.matchesCardPredicate(graveyardCard,
                gameData.cloneOperation.copyEffect.cardFilter(), null, gameData, graveyardOwnerId);
        completeCloneEntry(gameData, null, copyable ? graveyardCard : null);
    }

    public void completeCloneEntryFromCard(GameData gameData, Card targetCard) {
        completeCloneEntry(gameData, null, targetCard);
    }

    private void completeCloneEntry(GameData gameData, UUID targetId, Card targetCard) {
        CloneOperationState operation = gameData.cloneOperation;
        Card card = operation.card;
        Permanent preparedPermanent = operation.preparedPermanent;
        PermanentChoiceContext.AuraEntryBatchChoice battlefieldEntryBatch = operation.battlefieldEntryBatch;
        BattlefieldEntryRequest entryRequest = operation.entryRequest;
        Set<UUID> copyablePermanentIds = operation.copyablePermanentIds;
        UUID controllerId = operation.controllerId;
        UUID etbTargetId = operation.etbTargetId;
        int xValue = operation.xValue;
        CopyPermanentOnEnterEffect copyEffect = operation.copyEffect;
        CopyCreatureCardInGraveyardOnEnterEffect cardCopyEffect = operation.graveyardCopyEffect;
        int otherExiledCardPower = operation.otherExiledCardPower;
        List<CloneOperationState.OwedReflexiveAbility> owedAbilities = new ArrayList<>(operation.owedReflexiveAbilities);
        if (targetCard != null && cardCopyEffect != null && cardCopyEffect.exileCopiedGraveyardCardAfterEntry()) {
            owedAbilities.add(new CloneOperationState.OwedReflexiveAbility(card.getName(), null, List.of(), targetCard));
        }
        operation.clear();

        Permanent perm = preparedPermanent != null ? preparedPermanent : new Permanent(card);

        Permanent targetPerm = targetId == null ? null : gameQueryService.findPermanentById(gameData, targetId);
        Card copiedCard = targetCard != null ? targetCard : targetPerm == null ? null
                : permanentCopierService.copiableCard(targetPerm);
        if (copiedCard != null) {
            if (copyEffect != null) {
                applyCopy(gameData, copyEffect, card, controllerId, perm, targetPerm, copiedCard, xValue);
            } else {
                permanentCopierService.applyCloneCopy(perm, copiedCard, cardCopyEffect.exceptions());
                if (otherExiledCardPower > 0) {
                    perm.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, otherExiledCardPower);
                }
                if (cardCopyEffect.grantHaste()) {
                    gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, perm).renderPublic(), null,
                            controllerId, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), perm.getId(),
                            Duration.UNTIL_END_OF_TURN);
                }
            }
        }

        operation.entryRequest = entryRequest;
        operation.copyablePermanentIds = copyablePermanentIds;
        if (targetPerm != null && copyEffect != null && !copyEffect.reflexiveEffects().isEmpty()) {
            owedAbilities.add(new CloneOperationState.OwedReflexiveAbility(card.getName(), targetPerm.getId(),
                    copyEffect.reflexiveEffects(), null));
        }
        // The copied text's own "enter as a copy" ability, on a battlefield or in a graveyard, applies to this entry too
        // (CR 707.5, 616.1f); the one just used was overwritten by the copy.
        if (copiedCard != null && prepareCloneReplacementEffect(gameData, controllerId,
                perm.getCard(), etbTargetId, xValue, filterX(entryRequest, xValue))) {
            operation.preparedPermanent = perm;
            operation.battlefieldEntryBatch = battlefieldEntryBatch;
            operation.owedReflexiveAbilities = List.copyOf(owedAbilities);
            return;
        }
        operation.entryRequest = null;
        operation.copyablePermanentIds = null;
        perm.setCopyEntryResolved(true);

        if (battlefieldEntryBatch != null) {
            List<StackEntry> triggers = new ArrayList<>();
            owedAbilities.forEach(owed -> triggers.add(owedReflexiveAbility(gameData, perm, controllerId, owed)));
            battlefieldEntryBatchSupport.completeClonePreparation(gameData, perm, triggers, battlefieldEntryBatch);
            return;
        }

        // X in a copied mana cost is 0; a copy effect whose own exception uses X (Altered Ego) passes
        // the spell's X on to the copied enters abilities (CR 107.3m).
        boolean exceptionUsesX = copyEffect != null && copyEffect.counters().stream()
                .anyMatch(counters -> counters.amount() instanceof XValue);
        int copiedEntryX = copiedCard != null && !exceptionUsesX ? 0 : xValue;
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

        if (resumedEntry != null) {
            battlefieldPlacementService.place(gameData, resumedEntry);
        } else {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm, copiedEntryX, false);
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

        if (entryRequest != null && entryRequest.landPlay() != null) {
            battlefieldEntryService.processLandETBEffects(gameData, enteredControllerId, perm.getCard());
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
     * Has {@code perm}, entering from {@code card}, enter as a copy of {@code copiedCard} ({@code copiedPermanent}'s, or
     * a card in a graveyard when that is {@code null}) as {@code copyEffect} says: with its exceptions (CR 707.9), tapped
     * and with its counters. {@code BattlefieldPlacementService} puts those with its other entry counters as one event
     * (CR 122.6), so each counter replacement applies to them once.
     */
    private void applyCopy(GameData gameData, CopyPermanentOnEnterEffect copyEffect, Card card, UUID controllerId,
                           Permanent perm, Permanent copiedPermanent, Card copiedCard, int xValue) {
        Card preCopyCard = perm.getUnflippedCard();
        Card own = perm.getCard();
        permanentCopierService.applyCloneCopy(perm, copiedCard, copyEffect.exceptions());
        for (CopyPermanentOnEnterEffect.ConditionalExceptions conditional : copyEffect.conditionalExceptions()) {
            if (holds(gameData, conditional.when(), card, controllerId, perm, copiedPermanent)) {
                permanentCopierService.applyExceptions(perm, own, conditional.exceptions());
            }
        }
        for (CopyPermanentOnEnterEffect.EntryCounters counters : copyEffect.counters()) {
            if (holds(gameData, counters.when(), card, controllerId, perm, copiedPermanent)) {
                int count = amountEvaluationService.evaluate(gameData, counters.amount(),
                        new AmountContext(controllerId, perm, null, xValue, 0));
                if (counters.type() == CounterType.LOYALTY && perm.getCard().getLoyalty() != null) {
                    // Its starting loyalty is instructed in place of the printed one.
                    count += perm.getCard().getLoyalty();
                }
                if (count > 0) {
                    perm.enterWithCounters(counters.type(), count);
                }
            }
        }
        if (copyEffect.entersTapped()) {
            perm.tap();
        }
        if (copyEffect.lastsOneTurn()) {
            PermanentCopierService.beginCopy(gameData, card.getName(), perm.getId(), controllerId, perm,
                    preCopyCard, Duration.UNTIL_END_OF_TURN);
        }
    }

    /**
     * Whether an exception that applies only {@code when} something is so applies to {@code perm}, which has the copied
     * values and the effect's other exceptions by now (CR 707.9f). What the copy is counts with the effects that will
     * apply to it, so a copy of a permanent that is a creature only on some turns (Gideon Blackblade during its
     * controller's turn) is one.
     */
    private boolean holds(GameData gameData, CopyPermanentOnEnterEffect.When when, Card card, UUID controllerId,
                          Permanent perm, Permanent copiedPermanent) {
        return switch (when) {
            case ALWAYS -> true;
            case COPY_IS_CREATURE -> gameQueryService.entersAsCreature(gameData, controllerId, perm);
            case COPY_IS_PLANESWALKER -> perm.getCard().hasType(CardType.PLANESWALKER);
            case YOU_CONTROL_THE_COPIED -> copiedPermanent != null
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, copiedPermanent.getId()));
            case COPIED_LACKS_VANISHING -> copiedPermanent == null
                    || !gameQueryService.hasKeyword(gameData, copiedPermanent, Keyword.VANISHING);
            case EMBALMED -> card.isToken();
        };
    }
}
