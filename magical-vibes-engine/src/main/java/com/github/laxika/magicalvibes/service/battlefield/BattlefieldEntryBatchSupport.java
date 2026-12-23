package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.BattlefieldEntryLibraryRemainder;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseAttackTargetsForCreatedTokensEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

/**
 * Puts a batch of cards onto the battlefield together, after every choice their entry needs.
 *
 * <p>A card that can't enter stays where it is, and so does an instant or sorcery card unless it enters face down
 * (CR 400.4a). Before any card moves, the batch gathers what each Aura enchants (CR 303.4f, among objects already on the
 * battlefield, never a card entering with it), each battle's protector, each "enter as a copy" choice and each
 * native as-enters choice (riot, unleash, amplify, a name, an entry cost, conflicting tapped-entry choices,
 * devour, then the creature's position). The cards stay in their original zones, in their original order,
 * until every choice is made; an answered choice resumes the batch and never places its card alone. A prepared
 * copy returns to its batch through {@code CloneOperationState.battlefieldEntryBatch}. The members then enter as
 * one event, so each one's entry triggers see the others (CR 603.6a), and every member is marked
 * {@code Permanent.copyEntryResolved} so placement doesn't offer its copy choice again.
 */
@Component
@RequiredArgsConstructor
public class BattlefieldEntryBatchSupport {
    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GraveyardService graveyardService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private CloneService cloneService;
    @Autowired
    @Lazy
    private BattlefieldPlacementService battlefieldPlacementService;
    @Autowired
    @Lazy
    private SagaChapterService sagaChapterService;
    @Autowired
    @Lazy
    private AttachmentTriggers attachmentTriggers;
    @Autowired
    @Lazy
    private ChooseAttackTargetsForCreatedTokensEffectHandler attackTargetChooser;
    @Autowired
    @Lazy
    private GraveyardReturnSupport graveyardReturnSupport;
    @Autowired
    @Lazy
    private PredicateEvaluationService predicateEvaluationService;
    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    @Lazy
    private PermanentControlSupport permanentControlSupport;
    @Autowired
    @Lazy
    private TokenCopySupport tokenCopySupport;

    public void begin(GameData gameData, List<BattlefieldEntryCard> cards) {
        begin(gameData, cards, List.of());
    }

    public void begin(GameData gameData, List<BattlefieldEntryCard> cards,
                      List<BattlefieldEntryLibraryRemainder> libraryRemainders) {
        continueChoices(gameData, cards, new ArrayList<>(), libraryRemainders);
    }

    public void completeChoice(GameData gameData, UUID attachmentId,
                               PermanentChoiceContext.AuraEntryBatchChoice choice) {
        List<BattlefieldEntryCard> ready = new ArrayList<>(choice.ready());
        ready.add(choice.choosingProtector()
                ? choice.remaining().getFirst().withProtector(attachmentId)
                : choice.remaining().getFirst().withAttachment(attachmentId));
        continueChoices(gameData, choice.remaining().subList(1, choice.remaining().size()), ready,
                choice.libraryRemainders());
    }

    public void completeClonePreparation(GameData gameData, Permanent permanent,
                                         List<StackEntry> triggers,
                                         PermanentChoiceContext.AuraEntryBatchChoice choice) {
        List<BattlefieldEntryCard> remaining = new ArrayList<>(choice.remaining());
        remaining.set(0, remaining.getFirst().withPreparedPermanent(permanent, triggers));
        continueChoices(gameData, remaining, new ArrayList<>(choice.ready()), choice.libraryRemainders());
    }

    /**
     * Starts the host choice for one Aura put onto the battlefield by an effect that also gives it an
     * entry replacement (e.g. a shield counter). The replacement is carried to the placement that
     * completes the choice. Returns {@code false} without changing anything when no legal host exists,
     * so the Aura stays in its current zone.
     */
    public boolean beginSingleAuraHostChoice(GameData gameData, Card aura, UUID controllerId,
                                             EnterWithCountersEffect entryReplacement) {
        List<UUID> permanentIds = new ArrayList<>();
        if (!aura.isEnchantPlayer()) {
            gameData.forEachPermanent((ownerId, permanent) -> {
                if (!gameQueryService.cantBeEnchantedByOtherAuras(gameData, permanent)
                        && auraAttachmentService.canEnchant(gameData, aura, controllerId, permanent)) {
                    permanentIds.add(permanent.getId());
                }
            });
        }
        List<UUID> playerIds = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (auraAttachmentService.canEnchantPlayer(gameData, aura, controllerId, playerId)) {
                playerIds.add(playerId);
            }
        }
        if (permanentIds.isEmpty() && playerIds.isEmpty()) {
            return false;
        }
        gameData.interaction.setPendingAuraCard(aura);
        gameData.interaction.setPendingAuraOwnerId(controllerId);
        gameData.interaction.setPendingAuraEntryReplacement(entryReplacement);
        // What the Aura enchants is chosen by the game rule (CR 303.4f), not by the effect.
        if (playerIds.isEmpty()) {
            playerInputService.beginRulePermanentChoice(gameData, controllerId, permanentIds,
                    new PermanentChoiceContext.PendingAuraPlacement(),
                    "Choose what " + aura.getName() + " enchants as it enters.");
        } else {
            playerInputService.beginRuleAnyTargetChoice(gameData, controllerId, permanentIds, playerIds,
                    new PermanentChoiceContext.PendingAuraPlacement(),
                    "Choose what " + aura.getName() + " enchants as it enters.");
        }
        return true;
    }

    private void continueChoices(GameData gameData, List<BattlefieldEntryCard> remaining,
                                 List<BattlefieldEntryCard> ready,
                                 List<BattlefieldEntryLibraryRemainder> libraryRemainders) {
        for (int i = 0; i < remaining.size(); i++) {
            BattlefieldEntryCard candidate = remaining.get(i);
            if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, candidate.card(), candidate.origin())) {
                continue;
            }
            if ((candidate.preparedPermanent() == null || !candidate.preparedPermanent().isFaceDown())
                    && gameQueryService.cantEnterFaceUp(candidate.enteringCard())) {
                continue;
            }
            if (candidate.preparedPermanent() == null && cloneService.prepareCloneReplacementEffect(
                    gameData, candidate.controllerId(), candidate.card(), null)) {
                gameData.cloneOperation.preparedPermanent = new Permanent(candidate.card(), candidate.origin());
                gameData.cloneOperation.battlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(
                        remaining.subList(i, remaining.size()), ready, false, libraryRemainders);
                return;
            }
            // A face-down permanent has no subtypes or enchant ability to choose for.
            if (candidate.preparedPermanent() != null && candidate.preparedPermanent().isFaceDown()) {
                ready.add(candidate);
                continue;
            }
            Card enteringCard = candidate.enteringCard();
            if (enteringCard.getSubtypes().contains(CardSubtype.SIEGE)
                    && candidate.protectorPlayerId() == null) {
                List<UUID> opponents = gameData.orderedPlayerIds.stream()
                        .filter(id -> !id.equals(candidate.controllerId()))
                        .toList();
                if (opponents.size() > 1) {
                    playerInputService.beginPermanentChoice(gameData, candidate.controllerId(), opponents,
                            new PermanentChoiceContext.AuraEntryBatchChoice(remaining.subList(i, remaining.size()), ready, true, libraryRemainders),
                            "Choose an opponent to protect " + enteringCard.getName() + ".");
                    return;
                }
                ready.add(opponents.isEmpty() ? candidate : candidate.withProtector(opponents.getFirst()));
                continue;
            }
            if (!enteringCard.isAura() || enteringCard.isEnchantZone()) {
                ready.add(candidate);
                continue;
            }
            if (auraAttachmentService.enchantsGraveyardCard(enteringCard)) {
                List<Card> cards = enchantableGraveyardCards(gameData, candidate, enteringCard,
                        remaining.subList(i, remaining.size()), ready);
                if (cards.size() > 1) {
                    beginGraveyardCardHostChoice(gameData, candidate.controllerId(), enteringCard, cards,
                            new PermanentChoiceContext.AuraEntryBatchChoice(remaining.subList(i, remaining.size()),
                                    ready, false, libraryRemainders));
                    return;
                }
                if (!cards.isEmpty()) {
                    ready.add(candidate.withAttachment(cards.getFirst().getId()));
                }
                continue;
            }
            List<UUID> hosts = new ArrayList<>();
            // A return may allow fewer hosts than the Aura's enchant ability ("only creatures can be enchanted this
            // way"); the rule still makes the choice among them.
            PermanentPredicate restriction = candidate.returnRiders() == null
                    ? null : candidate.returnRiders().hostRestriction();
            if (!enteringCard.isEnchantPlayer()) {
                gameData.forEachPermanent((controllerId, permanent) -> {
                    // Only a host choice the effect makes leaves out what can't be chosen; the rule's choice
                    // (CR 303.4f) doesn't.
                    if (!gameQueryService.cantBeEnchantedByOtherAuras(gameData, permanent)
                            && (candidate.hosts() == null || !gameQueryService.cantBeChosen(gameData, permanent))
                            && (restriction == null || predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, restriction))
                            && auraAttachmentService.canEnchant(gameData, enteringCard, candidate.controllerId(), permanent)) {
                        hosts.add(permanent.getId());
                    }
                });
            }
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (restriction == null
                        && auraAttachmentService.canEnchantPlayer(gameData, enteringCard, candidate.controllerId(), playerId)) {
                    hosts.add(playerId);
                }
            }
            if (candidate.hosts() != null) {
                // The effect says what it's attached to; the choice is only among those (CR 303.4f).
                hosts.retainAll(candidate.hosts());
            }
            if (hosts.isEmpty()) continue;
            if (hosts.size() == 1) {
                ready.add(candidate.withAttachment(hosts.getFirst()));
            } else if (candidate.hosts() == null) {
                playerInputService.beginRulePermanentChoice(gameData, candidate.controllerId(), hosts,
                        new PermanentChoiceContext.AuraEntryBatchChoice(remaining.subList(i, remaining.size()), ready, false, libraryRemainders),
                        "Choose what " + enteringCard.getName() + " will enchant.");
                return;
            } else {
                playerInputService.beginPermanentChoice(gameData, candidate.controllerId(), hosts,
                        new PermanentChoiceContext.AuraEntryBatchChoice(remaining.subList(i, remaining.size()), ready, false, libraryRemainders),
                        "Choose what " + enteringCard.getName() + " will enchant.");
                return;
            }
        }
        prepareNativeChoices(gameData, ready, new ArrayList<>(), libraryRemainders, null);
    }

    /**
     * The cards in graveyards {@code aura} ("enchant creature card in a graveyard") could enchant as it enters
     * (CR 303.4f): none when the effect names permanents it is attached to or may enchant, and none that leaves its
     * graveyard with this batch.
     */
    private List<Card> enchantableGraveyardCards(GameData gameData, BattlefieldEntryCard candidate, Card aura,
                                                 List<BattlefieldEntryCard> remaining,
                                                 List<BattlefieldEntryCard> ready) {
        if (candidate.hosts() != null
                || candidate.returnRiders() != null && candidate.returnRiders().hostRestriction() != null) {
            return List.of();
        }
        Set<UUID> entering = Stream.concat(remaining.stream(), ready.stream())
                .map(member -> member.card().getId()).collect(Collectors.toSet());
        return auraAttachmentService.enchantableObjects(gameData, aura, candidate.controllerId()).graveyardCards()
                .stream().filter(card -> !entering.contains(card.getId())).toList();
    }

    /**
     * Has {@code controllerId} choose which of {@code cards}, in graveyards, the entering {@code aura} enchants
     * (CR 303.4f); {@code context} goes on with the chosen card, as it does with a chosen permanent.
     */
    public void beginGraveyardCardHostChoice(GameData gameData, UUID controllerId, Card aura, List<Card> cards,
                                             PermanentChoiceContext context) {
        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(controllerId, IntStream.range(0, cards.size()).boxed().toList(),
                        GraveyardChoiceDestination.ENCHANT_GRAVEYARD_CARD,
                        "Choose a card in a graveyard for " + aura.getName() + " to enchant.")
                .cardPool(cards)
                .mandatory(true)
                .auraHostContext(context)
                .build());
    }

    /** Resumes the same batch after a native replacement choice without placing that card alone. */
    public boolean completeNativeChoice(GameData gameData, BattlefieldEntryRequest request) {
        var batch = gameData.pendingBattlefieldEntryBatch;
        UUID cardId = request.permanent().getOriginalCard().getId();
        if (batch == null || !gameData.pendingBattlefieldEntryRequests.containsKey(cardId)) return false;
        List<BattlefieldEntryCard> remaining = new ArrayList<>(batch.remaining());
        if (remaining.isEmpty() || !remaining.getFirst().card().getId().equals(cardId)) return false;
        remaining.set(0, remaining.getFirst().withPreparedPermanent(
                request.permanent(), remaining.getFirst().afterEntryTriggers()));
        gameData.pendingBattlefieldEntryRequests.put(cardId, request);
        prepareNativeChoices(gameData, remaining, new ArrayList<>(batch.ready()), batch.libraryRemainders(),
                batch.tokenEntry());
        return true;
    }

    public boolean completeNativeChoice(GameData gameData, Permanent permanent) {
        var request = gameData.pendingBattlefieldEntryRequests.get(permanent.getOriginalCard().getId());
        return request != null && completeNativeChoice(gameData, request.withPermanent(permanent, List.of()));
    }

    /** Removes a declined entry from its original zone before its replacement destination is applied. */
    public void removeRejectedCardFromOrigin(GameData gameData, Permanent permanent) {
        var batch = gameData.pendingBattlefieldEntryBatch;
        if (batch != null && !batch.remaining().isEmpty()
                && batch.remaining().getFirst().card().getId().equals(permanent.getOriginalCard().getId())) {
            removeFromOrigin(gameData, batch.remaining().getFirst());
        }
    }

    public void completeRejectedEntry(GameData gameData, Permanent permanent) {
        var batch = gameData.pendingBattlefieldEntryBatch;
        if (batch == null || batch.remaining().isEmpty()
                || !batch.remaining().getFirst().card().getId().equals(permanent.getOriginalCard().getId())) return;
        gameData.pendingBattlefieldEntryRequests.remove(permanent.getOriginalCard().getId());
        prepareNativeChoices(gameData, batch.remaining().subList(1, batch.remaining().size()),
                new ArrayList<>(batch.ready()), batch.libraryRemainders(), batch.tokenEntry());
    }

    /**
     * Asks the as-enters choices of tokens created together before any of them enters (CR 614.12a), each token in
     * turn. When nothing is asked this returns {@code false} and the caller puts the tokens onto the battlefield.
     * Otherwise it must stop: the creation goes on with the answered entries once every choice is made ({@link
     * #finishTokenEntry}).
     */
    public boolean waitForTokenEntryChoices(GameData gameData, PendingTokenEntry tokenEntry) {
        var outerBatch = gameData.pendingBattlefieldEntryBatch;
        List<BattlefieldEntryCard> members = new ArrayList<>();
        for (BattlefieldEntryRequest entry : tokenEntry.entries()) {
            Permanent token = entry.permanent();
            gameData.pendingBattlefieldEntryRequests.put(token.getOriginalCard().getId(), entry);
            members.add(new BattlefieldEntryCard(entry.controllerId(), entry.controllerId(), token.getOriginalCard(),
                    Zone.STACK, token.getAttachedTo(), token.getProtectorPlayerId(), token, List.of()));
        }
        List<BattlefieldEntryCard> ready = askNativeChoices(gameData, members, new ArrayList<>(), List.of(),
                tokenEntry);
        if (ready == null) {
            return true;
        }
        ready.forEach(token -> gameData.pendingBattlefieldEntryRequests.remove(token.card().getId()));
        gameData.pendingBattlefieldEntryBatch = outerBatch;
        return false;
    }

    /**
     * Goes on with a token creation whose tokens' as-enters choices are all made. A creating effect that waits to be
     * resolved again ({@code PermanentControlSupport.waitForTokenCreationOrder}) creates them itself; otherwise they
     * are created now.
     */
    private void finishTokenEntry(GameData gameData, PendingTokenEntry tokenEntry, List<BattlefieldEntryCard> ready) {
        PendingTokenEntry answered = tokenEntry.withEntries(ready.stream()
                .map(token -> gameData.pendingBattlefieldEntryRequests.remove(token.card().getId())
                        .withPermanent(token.preparedPermanent(), List.of()))
                .toList());
        if (answered.copies() != null) {
            tokenCopySupport.completeTokenEntryChoices(gameData, answered);
            return;
        }
        StackEntry waiting = gameData.pendingEffectResolutionEntry;
        gameData.answeredTokenEntry = answered;
        if (waiting != null && gameData.rerunCurrentEffectAfterInteraction) {
            gameData.orderedTokenCreation = answered.event();
            return;
        }
        List<UUID> createdIds = permanentControlSupport.applyCreateTokenAfterReplacementOrder(gameData, answered.event());
        StackEntry creating = waiting != null ? waiting : gameData.resolvingEntry;
        if (creating != null) {
            creating.getCreatedPermanentIds().addAll(createdIds);
        }
    }

    private void prepareNativeChoices(GameData gameData, List<BattlefieldEntryCard> remaining,
                                      List<BattlefieldEntryCard> ready,
                                      List<BattlefieldEntryLibraryRemainder> remainders,
                                      PendingTokenEntry tokenEntry) {
        List<BattlefieldEntryCard> prepared = askNativeChoices(gameData, remaining, ready, remainders, tokenEntry);
        if (prepared == null) return;
        if (tokenEntry != null) {
            finishTokenEntry(gameData, tokenEntry, prepared);
            return;
        }
        placeCards(gameData, prepared);
        prepared.forEach(member -> gameData.pendingBattlefieldEntryRequests.remove(member.card().getId()));
        finishLibraryRemainders(gameData, remainders);
    }

    /**
     * Asks each member's native as-enters choices in turn. Returns the members ready to enter, or {@code null} while a
     * member's choice is open (or once a member that doesn't enter has gone on with the rest).
     */
    private List<BattlefieldEntryCard> askNativeChoices(GameData gameData, List<BattlefieldEntryCard> remaining,
                                                        List<BattlefieldEntryCard> ready,
                                                        List<BattlefieldEntryLibraryRemainder> remainders,
                                                        PendingTokenEntry tokenEntry) {
        var enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        for (int i = 0; i < remaining.size(); i++) {
            BattlefieldEntryCard candidate = remaining.get(i);
            Permanent permanent = candidate.preparedPermanent() == null
                    ? new Permanent(candidate.card(), candidate.origin()) : candidate.preparedPermanent();
            if (tokenEntry == null) {
                // continueChoices already offered every member its copy replacement before any of them moved.
                permanent.setCopyEntryResolved(true);
            } else if (cloneService.offersEntryCopy(gameData, candidate.controllerId(), permanent)) {
                // A token that may enter as a copy is asked that first, as it is placed.
                ready.add(candidate);
                continue;
            }
            permanent.setAttachedTo(candidate.attachmentId());
            permanent.setProtectorPlayerId(candidate.protectorPlayerId());
            if (candidate.origin() == Zone.EXILE) permanent.setEnteredFromExile(true);
            BattlefieldEntryCard prepared = candidate.withPreparedPermanent(permanent, candidate.afterEntryTriggers());
            if (prepared.returnRiders() != null && !prepared.returnRiders().prepared()) {
                // What the return gives it as it enters applies before its own choices are asked (no abilities).
                prepared = prepared.withReturnRiders(
                        graveyardReturnSupport.prepareReturnedEntry(gameData, prepared, permanent));
            }
            if (candidate.entering() != null && permanent.isFaceDown()) {
                // Turned face down before it enters, so its card's as-enters choices have no effect (CR 708.3).
                gameData.pendingBattlefieldEntryRequests.remove(candidate.card().getId());
                ready.add(prepared);
                continue;
            }
            BattlefieldEntryRequest request = gameData.pendingBattlefieldEntryRequests.get(candidate.card().getId());
            request = request == null ? new BattlefieldEntryRequest(candidate.controllerId(), permanent,
                    enterTappedTypes, List.of(), 0, false, List.of()) : request.withPermanent(permanent, List.of());
            gameData.pendingBattlefieldEntryRequests.put(candidate.card().getId(), request);
            List<BattlefieldEntryCard> pending = new ArrayList<>(remaining.subList(i, remaining.size()));
            pending.set(0, prepared);
            gameData.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(
                    pending, ready, false, remainders, tokenEntry);
            if (battlefieldPlacementService.prepareNativeBatchChoices(gameData, request)) return null;
            if (request.unleashChoice() == null) request = request.withUnleashChoice(false);
            if (request.riotCounters() == null) request = request.withRiotChoices(0, false);
            gameData.pendingBattlefieldEntryRequests.put(candidate.card().getId(), request);
            ready.add(prepared);
        }
        gameData.pendingBattlefieldEntryBatch = null;
        return ready;
    }

    private void finishLibraryRemainders(GameData gameData, List<BattlefieldEntryLibraryRemainder> remainders) {
        for (BattlefieldEntryLibraryRemainder remainder : remainders) {
            List<Card> deck = gameData.playerDecks.get(remainder.playerId());
            if (deck == null) continue;
            List<Card> cards = new ArrayList<>(remainder.cards());
            var revealedIds = cards.stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
            deck.removeIf(card -> revealedIds.contains(card.getId()));
            if (!remainder.shuffleLibrary()) Collections.shuffle(cards);
            deck.addAll(cards);
            if (remainder.shuffleLibrary()) {
                LibraryShuffleHelper.shuffleLibrary(gameData, remainder.playerId());
                String playerName = gameData.playerIdToName.getOrDefault(remainder.playerId(), "Player");
                gameLogService.append(gameData, GameLog.text(playerName + "'s library is shuffled."));
            }
        }
    }

    private void placeCards(GameData gameData, List<BattlefieldEntryCard> cards) {
        var enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> entered = new ArrayList<>();
        List<GraveyardReturnSupport.ReturnedEntry> returned = new ArrayList<>();
        Map<UUID, AttackTargetRestriction.Side> attackSides = new HashMap<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (BattlefieldEntryCard candidate : cards) {
                if (!removeFromOrigin(gameData, candidate)) continue;
                Permanent permanent = candidate.preparedPermanent() == null
                        ? new Permanent(candidate.card(), candidate.origin()) : candidate.preparedPermanent();
                permanent.setAttachedTo(candidate.attachmentId());
                if (candidate.tapped()) permanent.tap();
                permanent.setReturnedWhenSourceLeftId(candidate.returnedWhenSourceLeftId());
                if (candidate.origin() == Zone.EXILE) permanent.setEnteredFromExile(true);
                if (candidate.origin() == Zone.COMMAND && gameData.isCommander(candidate.card().getId())) {
                    permanent.setCommander(true);
                }
                permanent.setProtectorPlayerId(candidate.protectorPlayerId());
                if (candidate.origin() == Zone.GRAVEYARD) {
                    permanent.setEnteredFromGraveyardOwnerId(candidate.zoneOwnerId());
                }
                applyEnteringAs(gameData, candidate, permanent);
                BattlefieldEntryRequest request = gameData.pendingBattlefieldEntryRequests.get(candidate.card().getId());
                if (request == null) {
                    battlefieldEntryService.putPermanentOntoBattlefield(gameData, candidate.controllerId(), permanent,
                            enterTappedTypes, List.copyOf(entered));
                } else {
                    battlefieldPlacementService.place(gameData,
                            request.withBatchState(permanent, enterTappedTypes, List.copyOf(entered)));
                }
                boolean onBattlefield = gameQueryService.findPermanentController(gameData, permanent.getId()) != null;
                if (candidate.returnRiders() != null) {
                    returned.add(new GraveyardReturnSupport.ReturnedEntry(candidate, onBattlefield ? permanent : null));
                }
                if (onBattlefield) {
                    entered.add(permanent);
                    if (candidate.entering() != null && candidate.entering().attackSide() != null) {
                        attackSides.put(permanent.getId(), candidate.entering().attackSide());
                    }
                    if (candidate.recordsStep() != null) {
                        recordEntry(gameData, candidate, permanent);
                    }
                    keepUnderNonOwnersControl(gameData, candidate, permanent);
                    gameData.stack.addAll(candidate.afterEntryTriggers());
                    gameLogService.append(gameData, permanent.isFaceDown()
                            ? GameLog.text("A face-down card enters the battlefield.")
                            : GameLog.cardThen(permanent.getCard(), " enters the battlefield."));
                    if (!permanent.isFaceDown() && permanent.getCard().isSaga()) {
                        sagaChapterService.initializeSaga(gameData, permanent, permanent.getCard(),
                                candidate.controllerId());
                    }
                }
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        if (!returned.isEmpty()) {
            graveyardReturnSupport.finishReturnedEntries(gameData, returned);
        }
        for (Permanent permanent : entered) {
            if (!permanent.getCard().isAura() && permanent.getAttachedTo() != null
                    && gameQueryService.findPermanentController(gameData, permanent.getId()) != null) {
                attachmentTriggers.equipmentBecameAttached(gameData, permanent, null);
            }
        }
        // A window an answered choice left open closes first, so this batch's event is its own.
        continueAsEntersChoices(gameData);
        // The batch is one event, so a "one or more … enter" ability triggers once for all of it.
        boolean alreadyCollectingEntries = gameData.collectingSimultaneousCreatureEntryTriggers;
        if (!alreadyCollectingEntries) {
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        askAsEntersChoicesInTurn(gameData, entered, alreadyCollectingEntries);
        chooseEnteredAttackTargets(gameData, entered, attackSides);
    }

    /**
     * Has the controller of each member that entered attacking choose what it attacks (CR 508.4), among what the
     * effect's restriction leaves when it named one ({@code attackSides}, by permanent): now, or, while another choice
     * of the batch is open, in a step after the effect that put it there.
     */
    private void chooseEnteredAttackTargets(GameData gameData, List<Permanent> entered,
                                            Map<UUID, AttackTargetRestriction.Side> attackSides) {
        record Chooser(UUID controllerId, AttackTargetRestriction.Side side) {
        }
        Map<Chooser, List<UUID>> attackingByChooser = new LinkedHashMap<>();
        for (Permanent permanent : entered) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            if (controllerId != null && permanent.isAttacking() && permanent.getAttackTarget() == null) {
                attackingByChooser.computeIfAbsent(new Chooser(controllerId, attackSides.get(permanent.getId())),
                        chooser -> new ArrayList<>()).add(permanent.getId());
            }
        }
        attackingByChooser.forEach((chooser, permanentIds) -> attackTargetChooser.enteredAttacking(
                gameData, chooser.controllerId(), permanentIds, chooser.side()));
    }

    /**
     * Runs the entry of permanents their caller placed together, the as-enters choices and enter abilities of every
     * member ({@link #askAsEntersChoicesInTurn}), whatever its card types are.
     * Members that aren't on the battlefield are left out.
     */
    public void processEntries(GameData gameData, List<Permanent> placed) {
        List<Permanent> entered = placed.stream()
                .filter(permanent -> gameQueryService.findPermanentById(gameData, permanent.getId()) != null).toList();
        if (entered.isEmpty()) {
            return;
        }
        boolean alreadyCollectingEntries = gameData.collectingSimultaneousCreatureEntryTriggers;
        if (!alreadyCollectingEntries) {
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        askAsEntersChoicesInTurn(gameData, entered, alreadyCollectingEntries);
    }

    /**
     * Asks the as-enters choices of permanents that entered the battlefield as one event, one after the other
     * ({@link #continueAsEntersChoices}), the event's "one or more enter" window held open until all are made. A caller
     * that placed them itself (a mass graveyard return) passes whether a window was already open before its own, and
     * leaves the window to this when {@code GameData.entryBatchAsEntersOpen} is still set after the call.
     */
    public void askAsEntersChoicesInTurn(GameData gameData, List<Permanent> entered, boolean outerCollecting) {
        gameData.collectingSimultaneousCreatureEntryTriggers = true;
        for (Permanent permanent : entered) {
            gameData.pendingEntryBatchAsEntersIds.add(permanent.getId());
        }
        if (!gameData.entryBatchAsEntersOpen) {
            gameData.entryBatchAsEntersOpen = true;
            gameData.entryBatchAsEntersOuterCollecting = outerCollecting;
        }
        continueAsEntersChoices(gameData);
    }

    /**
     * Asks the entry batch's members their as-enters choices ("choose a color", "pay any amount of life", "choose a
     * number", ...), one member after the other, each member's own enter abilities following its answers (CR 614.1c,
     * 614.12). While one member's choice is open the others wait in {@code GameData.pendingEntryBatchAsEntersIds}, and
     * the input epilogue calls this again once it is answered; until every member is done, the batch's "one or more
     * enter" event stays open, so such an ability still triggers once for the whole batch (CR 603.2c). Returns whether
     * a choice is open.
     */
    public boolean continueAsEntersChoices(GameData gameData) {
        if (!gameData.entryBatchAsEntersOpen) return false;
        while (!gameData.interaction.isAwaitingInput() && !gameData.pendingEntryBatchAsEntersIds.isEmpty()) {
            UUID permanentId = gameData.pendingEntryBatchAsEntersIds.getFirst();
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            PendingMayAbility entersTappedQuestion = permanent == null || permanent.isFaceDown() ? null
                    : EtbTriggerService.entersTappedQuestion(gameData, permanent);
            if (entersTappedQuestion != null) {
                gameData.pendingMayAbilities.remove(entersTappedQuestion);
                gameData.pendingMayAbilities.addFirst(entersTappedQuestion);
                playerInputService.processNextMayAbility(gameData);
                return true;
            }
            gameData.pendingEntryBatchAsEntersIds.removeFirst();
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
            if (permanent == null || controllerId == null) continue;
            if (permanent.isFaceDown()) {
                battlefieldEntryService.processFaceDownCreatureETBTriggers(gameData, controllerId, permanent.getCard());
            } else {
                battlefieldEntryService.handleCreatureEnteredBattlefield(
                        gameData, controllerId, permanent.getCard(), null, false);
            }
        }
        if (gameData.interaction.isAwaitingInput()) return true;
        gameData.entryBatchAsEntersOpen = false;
        // An outer event that was already collecting keeps its own window; it closes that one itself.
        if (!gameData.entryBatchAsEntersOuterCollecting) {
            gameData.collectingSimultaneousCreatureEntryTriggers = false;
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        return false;
    }

    /** The counters and effects the instruction that puts it onto the battlefield gives it (CR 614.1c). */
    private void applyEnteringAs(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        var as = candidate.entering();
        if (as == null) return;
        UUID controllerId = candidate.controllerId();
        if (as.counter() != null && as.counterCount() > 0) {
            instructEntryCounters(permanent, as.counter(), as.counterCount());
        }
        for (CardEffect grant : as.grants()) {
            gameData.addEffectOnPermanent(candidate.card().getName(), permanent.getId(), controllerId, grant,
                    permanent.getId(), Duration.PERMANENT);
        }
        if (as.exiledIfItLeaves()) {
            // "It gains 'If this permanent would leave the battlefield, exile it instead …'" (Realmbreaker).
            gameData.grantAbilityToPermanent(candidate.card().getName(), permanent.getId(), controllerId,
                    ExileIfLeavesBattlefieldEffect.ability(), permanent.getId(), Duration.PERMANENT);
        }
        if (as.tappedIf() != null && entersAs(gameData, permanent, controllerId, as.tappedIf())) {
            permanent.tap();
        }
        // Only a creature entering under the attacking player's control is attacking (CR 506.3a, 506.3b).
        if (as.attacking() && controllerId.equals(gameData.activePlayerId) && gameData.currentStep != null
                && gameData.currentStep.isCombatPhase() && entersAs(gameData, permanent, controllerId, CardType.CREATURE)) {
            permanent.enterAttacking(true);
        }
        for (PutCardsOntoBattlefieldEffect.EntryCounter counter : as.entryCounters()) {
            if (counter.count() <= 0 || counter.ifEntersAs() != null
                    && !entersAs(gameData, permanent, controllerId, counter.ifEntersAs())) {
                continue;
            }
            instructEntryCounters(permanent, counter.counter(), counter.count());
        }
    }

    /**
     * Instructs {@code permanent} to enter with {@code count} more {@code type} counters. Additional loyalty counters
     * add to the loyalty it enters with for its printed number (CR 306.5b).
     */
    private static void instructEntryCounters(Permanent permanent, CounterType type, int count) {
        Integer printedLoyalty = permanent.getCard().getLoyalty();
        permanent.enterWithCounters(type,
                type == CounterType.LOYALTY && printedLoyalty != null ? printedLoyalty + count : count);
    }

    /** Whether {@code permanent} enters as a permanent of the type {@code type}. */
    private boolean entersAs(GameData gameData, Permanent permanent, UUID controllerId, CardType type) {
        return permanent.getCard().hasType(type)
                || type == CardType.CREATURE && gameQueryService.isCreature(gameData, permanent, controllerId);
    }

    /**
     * Adds the permanent to the step that put it there, which ends as its batch enters: a put step's permanent is also
     * "returned this resolution", a conjured one "created this resolution".
     */
    private void recordEntry(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        StackEntry step = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        if (step == null) {
            return;
        }
        step.addToStep(candidate.recordsStep(), StepOutcome.ofObjects(List.of(permanent.getId()),
                candidate.zoneOwnerId() == null ? List.of() : List.of(candidate.zoneOwnerId())));
        if (candidate.recordsStep() == StepKind.CONJURE) {
            step.getCreatedPermanentIds().add(permanent.getId());
        } else {
            step.rememberReturnedPermanent(permanent.getId());
        }
    }

    /** A permanent put onto the battlefield under another player's control than its owner's stays that player's. */
    private void keepUnderNonOwnersControl(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        if (candidate.entering() == null) return;
        if (candidate.controllerId().equals(candidate.zoneOwnerId())
                || gameData.stolenCreatures.containsKey(permanent.getId())) return;
        gameData.stolenCreatures.put(permanent.getId(), candidate.zoneOwnerId());
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), null, null,
                candidate.controllerId(), new GainControlOfTargetEffect(Duration.PERMANENT),
                permanent.getId(), null, null, Duration.PERMANENT, 0));
    }

    private boolean removeFromOrigin(GameData gameData, BattlefieldEntryCard candidate) {
        if (candidate.card().isToken() && candidate.origin() == Zone.STACK) return true;
        // A card conjured or drafted onto the battlefield comes from outside the game and is in no zone until it
        // enters; a card in a player's sideboard isn't put onto the battlefield from there.
        if (candidate.origin() == Zone.OUTSIDE_GAME) {
            return candidate.card().isConjured() || OutsideGameCards.view(gameData, candidate.zoneOwnerId()).stream()
                    .noneMatch(card -> card.getId().equals(candidate.card().getId()));
        }
        List<Card> zone = switch (candidate.origin()) {
            case GRAVEYARD -> gameData.playerGraveyards.get(candidate.zoneOwnerId());
            case LIBRARY -> gameData.playerDecks.get(candidate.zoneOwnerId());
            case COMMAND -> gameData.playerCommandZones.get(candidate.zoneOwnerId());
            default -> gameData.playerHands.get(candidate.zoneOwnerId());
        };
        boolean removed = candidate.origin() == Zone.EXILE
                ? gameData.removeFromExile(candidate.card().getId())
                : zone != null && zone.removeIf(card -> card.getId().equals(candidate.card().getId()));
        if (removed && candidate.origin() == Zone.GRAVEYARD) {
            graveyardService.notifyCardsLeftGraveyard(gameData, candidate.zoneOwnerId(), candidate.card());
        }
        return removed;
    }
}
