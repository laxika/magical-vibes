package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.BattlefieldEntryLibraryRemainder;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SettledEntry;
import com.github.laxika.magicalvibes.model.SimultaneousTokenEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
 * devour, then the creature's position). Then each member's entry is settled ({@link SettledEntry}), which may ask its
 * controller which of two effects changes its counters first (CR 616.1). The cards stay in their original zones, in
 * their original order, until every choice is made and every entry settled; an answered choice resumes the batch and never places its card alone. A prepared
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
    private EquipSupport equipSupport;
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
    private PreEntryChoiceSupport preEntryChoiceSupport;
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
    @Autowired
    @Lazy
    private CombatBlockService combatBlockService;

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

    private void continueChoices(GameData gameData, List<BattlefieldEntryCard> remaining,
                                 List<BattlefieldEntryCard> ready,
                                 List<BattlefieldEntryLibraryRemainder> libraryRemainders) {
        for (int i = 0; i < remaining.size(); i++) {
            BattlefieldEntryCard candidate = remaining.get(i);
            // What can't enter is the face-down object, not its card (CR 708.3).
            boolean faceDown = candidate.preparedPermanent() != null && candidate.preparedPermanent().isFaceDown();
            if (faceDown ? gameQueryService.isFaceDownEntryBlockedFromZone(gameData, candidate.card(),
                    candidate.origin(), candidate.preparedPermanent().getFaceDownCardTypes())
                    : gameQueryService.isCardBlockedFromEnteringFromZone(gameData, candidate.card(), candidate.origin())
                    || gameQueryService.cantEnterFaceUp(candidate.enteringCard())) {
                continue;
            }
            if (candidate.preparedPermanent() == null && !entersWithoutAbilities(candidate)
                    && cloneService.prepareCloneReplacementEffect(
                    gameData, candidate.controllerId(), candidate.card(), null)) {
                gameData.cloneOperation.preparedPermanent = new Permanent(candidate.card(), candidate.origin());
                gameData.cloneOperation.battlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(
                        remaining.subList(i, remaining.size()), ready, false, libraryRemainders);
                return;
            }
            // A face-down permanent has no subtypes or enchant ability to choose for.
            if (faceDown) {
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
                List<UUID> equippable = equippableHosts(gameData, candidate);
                if (equippable.size() > 1) {
                    playerInputService.beginPermanentChoice(gameData, candidate.controllerId(), equippable,
                            new PermanentChoiceContext.AuraEntryBatchChoice(remaining.subList(i, remaining.size()), ready, false, libraryRemainders),
                            "Choose what to attach " + enteringCard.getName() + " to.");
                    return;
                }
                if (equippable.isEmpty() && staysWhenNotAttached(candidate)) {
                    continue;
                }
                ready.add(equippable.isEmpty() ? candidate : candidate.withAttachment(equippable.getFirst()));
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
            if (!enteringCard.isEnchantPlayer()) {
                gameData.forEachPermanent((controllerId, permanent) -> {
                    // Only a host choice the effect makes leaves out what can't be chosen; the rule's choice
                    // (CR 303.4f) doesn't.
                    if (!gameQueryService.cantBeEnchantedByOtherAuras(gameData, permanent)
                            && (!effectChoosesHost(candidate) || !gameQueryService.cantBeChosen(gameData, permanent))
                            && auraAttachmentService.canEnchant(gameData, enteringCard, candidate.controllerId(), permanent)) {
                        hosts.add(permanent.getId());
                    }
                });
            }
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (auraAttachmentService.canEnchantPlayer(gameData, enteringCard, candidate.controllerId(), playerId)) {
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
            } else if (!effectChoosesHost(candidate)) {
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

    /** Whether the instruction that puts {@code candidate} there says it has no abilities, so none lets it enter as a copy. */
    private static boolean entersWithoutAbilities(BattlefieldEntryCard candidate) {
        return candidate.entering() != null && candidate.entering().grants().stream()
                .anyMatch(LosesAllAbilitiesEffect.class::isInstance);
    }

    /**
     * Whether the effect that puts {@code candidate} there has its controller choose what it is attached to ("attached
     * to a creature you control"), so a permanent that can't be chosen isn't offered: not when the effect names the
     * host or only narrows the game rule's choice (CR 303.4f).
     */
    private static boolean effectChoosesHost(BattlefieldEntryCard candidate) {
        if (candidate.hosts() == null) {
            return false;
        }
        var host = candidate.entering() == null ? null : candidate.entering().host();
        return host == null || !host.limitsOnly() && (host.permanents() == null || host.permanents().isSet());
    }

    /** Whether the effect that puts {@code candidate} there leaves it where it is unless it enters attached. */
    private static boolean staysWhenNotAttached(BattlefieldEntryCard candidate) {
        var host = candidate.entering() == null ? null : candidate.entering().host();
        return host != null && host.orLeftThere();
    }

    /**
     * What {@code candidate}, no Aura, can enter attached to of what the effect says when it is an Equipment; with the
     * creature gone or none it can equip it enters unattached (Rohirrim Chargers' ruling).
     */
    private List<UUID> equippableHosts(GameData gameData, BattlefieldEntryCard candidate) {
        if (candidate.hosts() == null) {
            return List.of();
        }
        Permanent equipment = candidate.preparedPermanent() != null ? candidate.preparedPermanent()
                : new Permanent(candidate.card(), candidate.origin());
        return candidate.hosts().stream()
                .map(hostId -> gameQueryService.findPermanentById(gameData, hostId))
                .filter(host -> host != null && equipSupport.canAttachEquipment(gameData, equipment, host)
                        && (!effectChoosesHost(candidate) || !gameQueryService.cantBeChosen(gameData, host)))
                .map(Permanent::getId).toList();
    }

    /**
     * The cards in graveyards {@code aura} ("enchant creature card in a graveyard") could enchant as it enters
     * (CR 303.4f): none when the effect names permanents it is attached to or may enchant, and none that leaves its
     * graveyard with this batch.
     */
    private List<Card> enchantableGraveyardCards(GameData gameData, BattlefieldEntryCard candidate, Card aura,
                                                 List<BattlefieldEntryCard> remaining,
                                                 List<BattlefieldEntryCard> ready) {
        if (candidate.hosts() != null) {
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
        if (cardId.equals(batch.settling())) {
            gameData.pendingBattlefieldEntryRequests.put(cardId, request);
            settleAndMove(gameData, batch.ready(), batch.libraryRemainders(), batch.tokenEntry());
            return true;
        }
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
     * Makes the as-enters choices of tokens created together and settles how each enters before any of them does
     * (CR 614.12a), each token in turn. Returns the creation with those entries, for the caller to put its tokens onto
     * the battlefield, or {@code null} when a choice is asked: the creation then goes on once every one is made
     * ({@link #finishTokenEntry}).
     */
    public PendingTokenEntry settleTokenEntry(GameData gameData, PendingTokenEntry tokenEntry) {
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
        if (ready == null || !settle(gameData, ready, List.of(), tokenEntry)) {
            return null;
        }
        gameData.pendingBattlefieldEntryBatch = outerBatch;
        return takeEntries(gameData, tokenEntry, ready);
    }

    /** {@code tokenEntry} with the entries of its tokens that are made {@code ready}, those that don't enter left out. */
    private static PendingTokenEntry takeEntries(GameData gameData, PendingTokenEntry tokenEntry,
                                                 List<BattlefieldEntryCard> ready) {
        return tokenEntry.withEntries(ready.stream()
                .map(token -> gameData.pendingBattlefieldEntryRequests.remove(token.card().getId())
                        .withPermanent(token.preparedPermanent(), List.of()))
                .filter(entry -> entry.settled() == null || entry.settled().fate() != SettledEntry.Fate.STAYS_OUT)
                .toList());
    }

    /**
     * Goes on with a token creation whose tokens' as-enters choices are all made. A creating effect that waits to be
     * resolved again ({@code PermanentControlSupport.waitForTokenCreationOrder}) creates them itself; otherwise they
     * are created now.
     */
    private void finishTokenEntry(GameData gameData, PendingTokenEntry tokenEntry, List<BattlefieldEntryCard> ready) {
        PendingTokenEntry answered = takeEntries(gameData, tokenEntry, ready);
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
        settleAndMove(gameData, tokenEntry != null ? prepared : prepared.stream()
                .filter(member -> isInOrigin(gameData, member)).map(member -> readyToSettle(gameData, member)).toList(),
                remainders, tokenEntry);
    }

    /** {@code member}, whose own choices are made, with what the instruction that puts it there says of its entry. */
    private BattlefieldEntryCard readyToSettle(GameData gameData, BattlefieldEntryCard member) {
        Permanent permanent = member.preparedPermanent();
        if (member.tapped()) permanent.tap();
        permanent.setReturnedWhenSourceLeftId(member.returnedWhenSourceLeftId());
        permanent.setPutOntoBattlefieldBy(member.putOntoBattlefieldBy());
        if (member.origin() == Zone.COMMAND && gameData.isCommander(member.card().getId())) {
            permanent.setCommander(true);
        }
        if (member.origin() == Zone.GRAVEYARD) {
            permanent.setEnteredFromGraveyardOwnerId(member.zoneOwnerId());
        }
        applyEnteringAs(gameData, member, permanent);
        StackEntry putBy = resolving(gameData);
        if (member.recordsStep() == StepKind.RETURN && putBy != null) {
            permanent.setPutOntoBattlefieldWithAbilitySourcePermanentId(putBy.getSourcePermanentId());
        }
        return member;
    }

    /**
     * Settles how each of {@code members} enters, then has them all enter as one event, so a "one or more" ability sees
     * them move at once (CR 603.2c). While a member's entry waits for an answer nothing has moved, and
     * {@link #completeNativeChoice} goes on from there.
     */
    private void settleAndMove(GameData gameData, List<BattlefieldEntryCard> members,
                               List<BattlefieldEntryLibraryRemainder> remainders, PendingTokenEntry tokenEntry) {
        if (tokenEntry != null) {
            if (settle(gameData, members, remainders, tokenEntry)) {
                finishTokenEntry(gameData, tokenEntry, members);
            }
            return;
        }
        List<BattlefieldEntryCard> placed = new ArrayList<>();
        List<Permanent> entered = new ArrayList<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            if (!settle(gameData, members, remainders, null)) return;
            moveMembers(gameData, members, placed, entered);
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        processBatch(gameData, placed, entered, remainders);
    }

    /**
     * Settles the entry of each of {@code members} that isn't yet, in {@code pendingBattlefieldEntryRequests}. The
     * players choose in turn order, each for what enters under their control (CR 616.1). A member that turns out not to
     * enter stays where it is. Returns {@code false} once one waits for an answer.
     */
    private boolean settle(GameData gameData, List<BattlefieldEntryCard> members,
                           List<BattlefieldEntryLibraryRemainder> remainders, PendingTokenEntry tokenEntry) {
        Set<CardType> enterTappedTypes = tokenEntry == null
                ? battlefieldEntryService.snapshotEnterTappedTypes(gameData) : null;
        List<UUID> turnOrder = SubjectResolutionService.apnapOrder(gameData);
        List<BattlefieldEntryCard> inTurnOrder = members.stream()
                .sorted(Comparator.comparingInt(member -> turnOrder.indexOf(battlefieldPlacementService
                        .resolveEnteringController(gameData, member.controllerId(), member.preparedPermanent()))))
                .toList();
        SimultaneousTokenEntry together = tokenEntry == null ? null : gameData.simultaneousTokenEntry;
        List<Permanent> settled = new ArrayList<>(together == null ? List.of() : together.entered());
        for (BattlefieldEntryCard member : inTurnOrder) {
            UUID cardId = member.card().getId();
            Permanent permanent = member.preparedPermanent();
            if (tokenEntry != null && cloneService.offersEntryCopy(gameData, member.controllerId(), permanent)) {
                continue;
            }
            BattlefieldEntryRequest request = gameData.pendingBattlefieldEntryRequests.get(cardId);
            if (request.settled() == null) {
                gameData.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(
                        List.of(), members, false, remainders, tokenEntry, cardId);
                boolean alreadyAsking = gameData.interaction.isAwaitingInput();
                BattlefieldEntryRequest answered = battlefieldPlacementService.settle(gameData, request.withBatchState(
                        permanent, tokenEntry == null ? enterTappedTypes : request.enterTappedTypes(), settled));
                if (answered == null && !alreadyAsking && gameData.interaction.isAwaitingInput()) {
                    return false;
                }
                gameData.pendingBattlefieldEntryRequests.put(cardId, answered != null ? answered
                        : request.withSettled(SettledEntry.elsewhere(SettledEntry.Fate.STAYS_OUT)));
            }
            settled.add(permanent);
        }
        gameData.pendingBattlefieldEntryBatch = null;
        return true;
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
                // What it is now may itself say who controls it as it enters (Abby, Merciless Soldier).
                candidate = candidate.withController(battlefieldPlacementService.resolveEnteringController(
                        gameData, candidate.controllerId(), permanent));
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
            if (prepared.entering() != null && !prepared.entering().grants().isEmpty()) {
                // What it "is" or "has" is so as it enters (CR 611.2e), before its own choices are asked: one that has
                // no abilities has none to ask about.
                grantAsEntering(gameData, prepared, permanent);
                prepared = prepared.withEntering(prepared.entering().withoutGrants());
            }
            boolean attacks = candidate.entering() != null && candidate.entering().attacking();
            if (attacks && permanent.getAttackTarget() == null) {
                // What it attacks is settled as it enters (CR 508.4), after its own as-enters choices.
                permanent.enterAttacking(true);
                permanent.setEntryAttackSide(candidate.entering().attackSide());
            }
            boolean faceDown = candidate.entering() != null && permanent.isFaceDown();
            BattlefieldEntryRequest request = gameData.pendingBattlefieldEntryRequests.get(candidate.card().getId());
            request = request == null ? new BattlefieldEntryRequest(candidate.controllerId(), permanent,
                    enterTappedTypes, List.of(), 0, false, List.of()) : request.withPermanent(permanent, List.of());
            gameData.pendingBattlefieldEntryRequests.put(candidate.card().getId(), request);
            List<BattlefieldEntryCard> pending = new ArrayList<>(remaining.subList(i, remaining.size()));
            pending.set(0, prepared);
            gameData.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(
                    pending, ready, false, remainders, tokenEntry);
            if (faceDown) {
                // Turned face down before it enters, so its card's as-enters choices have no effect (CR 708.3); what
                // others say of how it enters is still asked.
                if (battlefieldPlacementService.asksTappedEntryState(gameData, request)
                        || attacks && preEntryChoiceSupport.begin(gameData, request)) return null;
                ready.add(prepared);
                continue;
            }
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
            if (!remainder.shuffleLibrary()) gameData.random.shuffle(cards);
            deck.addAll(cards);
            if (remainder.shuffleLibrary()) {
                LibraryShuffleHelper.shuffleLibrary(gameData, remainder.playerId());
                String playerName = gameData.playerIdToName.getOrDefault(remainder.playerId(), "Player");
                gameLogService.append(gameData, GameLog.text(playerName + "'s library is shuffled."));
            }
        }
    }

    /**
     * Moves the settled {@code members} in their order, adding each of them to {@code placed} and to {@code entered} if
     * it entered. The caller has opened the event they all move in.
     */
    private void moveMembers(GameData gameData, List<BattlefieldEntryCard> members, List<BattlefieldEntryCard> placed,
                             List<Permanent> entered) {
        for (BattlefieldEntryCard member : members) {
            BattlefieldEntryRequest request = gameData.pendingBattlefieldEntryRequests.remove(member.card().getId());
            if (request.settled().fate() != SettledEntry.Fate.STAYS_OUT && !removeFromOrigin(gameData, member)) continue;
            Permanent permanent = member.preparedPermanent();
            battlefieldPlacementService.place(gameData, request.withPermanent(permanent, entered));
            placed.add(member);
            if (onBattlefield(gameData, permanent)) {
                entered.add(permanent);
                memberEntered(gameData, member, permanent);
            }
        }
    }

    /** Processes the entry of the batch's {@code placed} members, those that {@code entered} among them, as one event. */
    private void processBatch(GameData gameData, List<BattlefieldEntryCard> placed, List<Permanent> entered,
                              List<BattlefieldEntryLibraryRemainder> remainders) {
        List<GraveyardReturnSupport.ReturnedEntry> returned = placed.stream()
                .filter(member -> member.returnRiders() != null)
                .map(member -> new GraveyardReturnSupport.ReturnedEntry(member,
                        onBattlefield(gameData, member.preparedPermanent()) ? member.preparedPermanent() : null))
                .toList();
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
        finishLibraryRemainders(gameData, remainders);
    }

    private boolean onBattlefield(GameData gameData, Permanent permanent) {
        return gameQueryService.findPermanentController(gameData, permanent.getId()) != null;
    }

    /** What the put or return that brought {@code member} does with it as it has just entered. */
    private void memberEntered(GameData gameData, BattlefieldEntryCard member, Permanent permanent) {
        if (member.entering() != null && member.entering().blocking() != null) {
            combatBlockService.markTokenAsBlocking(gameData, permanent, gameQueryService.findPermanentById(
                    gameData, member.entering().blocking().attackerId()));
        }
        if (member.recordsStep() != null) {
            recordEntry(gameData, member, permanent);
        }
        keepUnderNonOwnersControl(gameData, member, permanent);
        gameData.stack.addAll(member.afterEntryTriggers());
        gameLogService.append(gameData, permanent.isFaceDown()
                ? GameLog.text("A face-down card enters the battlefield.")
                : GameLog.cardThen(permanent.getCard(), " enters the battlefield."));
        if (!permanent.isFaceDown() && permanent.getCard().isSaga()) {
            sagaChapterService.initializeSaga(gameData, permanent, permanent.getCard(), member.controllerId());
        }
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
            gameData.permanentsEnteringSimultaneously.add(permanent.getId());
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
        gameData.permanentsEnteringSimultaneously.clear();
        // An outer event that was already collecting keeps its own window; it closes that one itself.
        if (!gameData.entryBatchAsEntersOuterCollecting) {
            gameData.collectingSimultaneousCreatureEntryTriggers = false;
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        return false;
    }

    /** Gives {@code permanent} what the instruction that puts it there says it is or has, a keyword only if it can have it. */
    private void grantAsEntering(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        UUID controllerId = candidate.controllerId();
        for (CardEffect grant : candidate.entering().grants()) {
            CardEffect applied = grant;
            if (grant instanceof GrantKeywordEffect keywordGrant) {
                Set<Keyword> keywords = GainableAbilities.keywordsAsEntering(gameQueryService, gameData, permanent,
                        controllerId, keywordGrant.keywords());
                if (keywords.isEmpty()) {
                    continue;
                }
                applied = new GrantKeywordEffect(keywords, keywordGrant.subject(), keywordGrant.duration());
            }
            gameData.addEffectOnPermanent(candidate.card().getName(), permanent.getId(), controllerId, applied,
                    permanent.getId(), Duration.PERMANENT);
        }
    }

    /** The counters and effects the instruction that puts it onto the battlefield gives it (CR 614.1c). */
    private void applyEnteringAs(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        var as = candidate.entering();
        if (as == null) return;
        UUID controllerId = candidate.controllerId();
        if (as.counter() != null && as.counterCount() > 0 && (as.countersIf() == null
                || predicateEvaluationService.matchesCardPredicate(permanent.getCard(), as.countersIf(), null,
                gameData, controllerId))) {
            instructEntryCounters(permanent, as.counter(), as.counterCount());
        }
        if (as.exiledIfItLeaves()) {
            // "It gains 'If this permanent would leave the battlefield, exile it instead …'" (Realmbreaker).
            gameData.grantAbilityToPermanent(candidate.card().getName(), permanent.getId(), controllerId,
                    ExileIfLeavesBattlefieldEffect.ability(), permanent.getId(), Duration.PERMANENT);
        }
        if (as.tappedIf() != null && entersAs(gameData, permanent, controllerId, as.tappedIf())) {
            permanent.tap();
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
                || type == CardType.CREATURE && gameQueryService.entersAsCreature(gameData, controllerId, permanent);
    }

    /**
     * Adds the permanent to the step that put it there, which ends as its batch enters: a put step's permanent is also
     * "returned this resolution", a conjured one "created this resolution", a manifested or cloaked one that of its
     * {@link StepKind#MANIFEST} step.
     */
    private void recordEntry(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        StackEntry step = resolving(gameData);
        if (step == null) {
            return;
        }
        step.addToStep(candidate.recordsStep(), StepOutcome.ofObjects(List.of(permanent.getId()),
                candidate.zoneOwnerId() == null ? List.of() : List.of(candidate.zoneOwnerId())));
        if (candidate.entering() != null && candidate.entering().faceDown() != null
                && candidate.entering().faceDown().manifestedOrCloaked()) {
            step.addToStep(StepKind.MANIFEST,
                    StepOutcome.ofObjects(List.of(permanent.getId()), List.of(candidate.controllerId())));
        }
        if (candidate.recordsStep() == StepKind.CONJURE) {
            step.getCreatedPermanentIds().add(permanent.getId());
        } else {
            step.rememberReturnedPermanent(permanent.getId());
        }
    }

    /** The spell or ability resolving now, or the one that waits for the batch's choices. */
    private static StackEntry resolving(GameData gameData) {
        return gameData.resolvingEntry != null ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
    }

    /** A permanent put onto the battlefield under another player's control than its owner's stays that player's. */
    private void keepUnderNonOwnersControl(GameData gameData, BattlefieldEntryCard candidate, Permanent permanent) {
        if (candidate.entering() == null) return;
        graveyardReturnSupport.trackStolenCreature(gameData, permanent.getId(), candidate.controllerId(),
                candidate.zoneOwnerId());
    }

    /** Whether {@code candidate}'s card is still where it enters from. */
    private static boolean isInOrigin(GameData gameData, BattlefieldEntryCard candidate) {
        UUID cardId = candidate.card().getId();
        if (candidate.card().isToken() && candidate.origin() == Zone.STACK) return true;
        // A card conjured or drafted onto the battlefield comes from outside the game and is in no zone until it
        // enters; a card in a player's sideboard isn't put onto the battlefield from there.
        if (candidate.origin() == Zone.OUTSIDE_GAME) {
            return candidate.card().isConjured() || OutsideGameCards.view(gameData, candidate.zoneOwnerId()).stream()
                    .noneMatch(card -> card.getId().equals(cardId));
        }
        if (candidate.origin() == Zone.EXILE) return gameData.findExiledCard(cardId) != null;
        List<Card> zone = originZone(gameData, candidate);
        return zone != null && zone.stream().anyMatch(card -> card.getId().equals(cardId));
    }

    private static List<Card> originZone(GameData gameData, BattlefieldEntryCard candidate) {
        return switch (candidate.origin()) {
            case GRAVEYARD -> gameData.playerGraveyards.get(candidate.zoneOwnerId());
            case LIBRARY -> gameData.playerDecks.get(candidate.zoneOwnerId());
            case COMMAND -> gameData.playerCommandZones.get(candidate.zoneOwnerId());
            default -> gameData.playerHands.get(candidate.zoneOwnerId());
        };
    }

    private boolean removeFromOrigin(GameData gameData, BattlefieldEntryCard candidate) {
        if (!isInOrigin(gameData, candidate)) return false;
        if (candidate.origin() == Zone.EXILE) return gameData.removeFromExile(candidate.card().getId());
        if (candidate.origin() == Zone.STACK || candidate.origin() == Zone.OUTSIDE_GAME) return true;
        originZone(gameData, candidate).removeIf(card -> card.getId().equals(candidate.card().getId()));
        if (candidate.origin() == Zone.GRAVEYARD) {
            graveyardService.notifyCardsLeftGraveyard(gameData, candidate.zoneOwnerId(), candidate.card());
        }
        return true;
    }
}
