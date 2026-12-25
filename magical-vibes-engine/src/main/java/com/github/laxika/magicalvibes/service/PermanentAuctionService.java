package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Runs a permanent auction (e.g. Thieves' Auction): exile every nontoken permanent into a shared
 * pool, then (starting with the controller, in turn order and wrapping) have each player choose one
 * exiled card and put it onto the battlefield tapped under their control. A player is offered only the
 * cards they can put there and is skipped when there is none (CR 608.2d); the auction ends when the pool is
 * empty or no player can put a card left in it onto the battlefield, and those cards stay exiled. Each card
 * enters as it is chosen, so its as-enters choices are made before the next player picks; an Aura enters
 * attached to an object its controller chooses (it does not target). The auction state travels on the
 * {@link PendingInteraction.PermanentAuctionChoice} record; each answered pick begins a fresh record for the
 * next chooser.
 */
@Slf4j
@Component
public class PermanentAuctionService {

    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final AuraAttachmentService auraAttachmentService;
    private final PlayerInputService playerInputService;
    private final CreatureControlService creatureControlService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    // @Lazy mirrors ExileSupport: the completion epilogue resumes effect resolution, which reaches
    // this service again through the effect-handler registry.
    public PermanentAuctionService(PermanentRemovalService permanentRemovalService,
                                   DepartureService departureService,
                                   BattlefieldEntryService battlefieldEntryService,
                                   GameLogService gameLogService,
                                   InteractionHandlerRegistry interactionHandlerRegistry,
                                   @Lazy InputCompletionService inputCompletionService,
                                   GameQueryService gameQueryService,
                                   AuraAttachmentService auraAttachmentService,
                                   PlayerInputService playerInputService,
                                   CreatureControlService creatureControlService,
                                   BattlefieldEntryBatchSupport battlefieldEntryBatchSupport) {
        this.permanentRemovalService = permanentRemovalService;
        this.departureService = departureService;
        this.battlefieldEntryService = battlefieldEntryService;
        this.gameLogService = gameLogService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.inputCompletionService = inputCompletionService;
        this.gameQueryService = gameQueryService;
        this.auraAttachmentService = auraAttachmentService;
        this.playerInputService = playerInputService;
        this.creatureControlService = creatureControlService;
        this.battlefieldEntryBatchSupport = battlefieldEntryBatchSupport;
    }

    /** Exiles all nontoken permanents and begins the auction with the controller. */
    public void beginAuction(GameData gameData, UUID controllerId, String sourceName) {
        List<Permanent> toExile = new ArrayList<>();
        gameData.forEachBattlefield((playerId, battlefield) -> {
            for (Permanent perm : battlefield) {
                if (!perm.getCard().isToken()) {
                    toExile.add(perm);
                }
            }
        });

        List<Card> pool = new ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(toExile, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor == Zone.EXILE) {
                        for (Card card : permanent.cardsLeavingBattlefield()) {
                            pool.add(card);
                            gameLogService.append(gameData, GameLog.cardThen(card, " is exiled."));
                        }
                    }
                }));
        permanentRemovalService.removeOrphanedAuras(gameData);

        if (pool.isEmpty()) {
            // Nothing to auction, and nothing has paused: this still runs inside the spell's
            // resolution, so the effect loop and StackResolutionService carry it the rest of the
            // way. Auto-passing from here would advance the game with the spell still on the stack.
            gameLogService.append(gameData, GameLog.text(sourceName + " exiles no permanents."));
            return;
        }

        // Turn order starting with the controller.
        List<UUID> ordered = new ArrayList<>(gameData.orderedPlayerIds);
        int start = ordered.indexOf(controllerId);
        List<UUID> playerOrder = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            playerOrder.add(ordered.get((start + i) % ordered.size()));
        }

        nextPick(gameData, controllerId, pool, playerOrder).ifPresent(pick -> beginPick(gameData, pick));
    }

    /** Applies one player's auction pick and advances the auction (or finishes it). */
    public void applyPick(GameData gameData, Player player, List<UUID> cardIds) {
        PendingInteraction.PermanentAuctionChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentAuctionChoice.class);
        if (choice == null || !player.getId().equals(choice.choosingPlayerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<Card> pool = new ArrayList<>(choice.pool());
        if (cardIds == null || cardIds.size() != 1 || !choice.validCardIds().contains(cardIds.getFirst())) {
            throw new IllegalStateException("Choose one of the auctioned cards");
        }

        UUID chosenId = cardIds.getFirst();
        Card chosen = pool.stream().filter(c -> c.getId().equals(chosenId)).findFirst().orElseThrow();
        UUID chooserId = player.getId();
        gameData.interaction.clearAwaitingInput();

        pool.removeIf(c -> c.getId().equals(chosenId));
        PendingInteraction.PermanentAuctionChoice next = turnAfter(chooserId, pool, choice.playerOrder());
        List<UUID> hosts = chosen.isAura() ? auraHosts(gameData, chooserId, chosen) : List.of();
        if (hosts.size() > 1) {
            gameData.pendingAuctionNext = next;
            var context = new PermanentChoiceContext.PermanentAuctionAuraHost(chooserId, chosenId);
            if (auraAttachmentService.enchantsGraveyardCard(chosen)) {
                battlefieldEntryBatchSupport.beginGraveyardCardHostChoice(gameData, chooserId, chosen,
                        auraAttachmentService.enchantableObjects(gameData, chosen, chooserId).graveyardCards(),
                        context);
                return;
            }
            playerInputService.beginRulePermanentChoice(gameData, chooserId, hosts, context,
                    "Choose what to enchant with " + chosen.getName() + ".");
            return;
        }
        enterPermanent(gameData, chooserId, chosen, hosts.isEmpty() ? null : hosts.getFirst());
        continueAfterEntry(gameData, next);
    }

    /** Completes a pick whose Aura had several legal hosts: it enters attached to the chosen permanent. */
    public void completeAuraHostChoice(GameData gameData, UUID hostId,
                                       PermanentChoiceContext.PermanentAuctionAuraHost context) {
        var exiledAura = gameData.findExiledCard(context.auraCardId());
        Card aura = exiledAura == null ? null : exiledAura.card();
        PendingInteraction.PermanentAuctionChoice next = gameData.pendingAuctionNext;
        gameData.pendingAuctionNext = null;
        if (aura != null && auraHosts(gameData, context.controllerId(), aura).contains(hostId)) {
            enterPermanent(gameData, context.controllerId(), aura, hostId);
        }
        continueAfterEntry(gameData, next);
    }

    /** Continues the auction once an as-enters or Aura host choice for the previous pick has been answered. */
    public void resumeAuction(GameData gameData) {
        PendingInteraction.PermanentAuctionChoice next = gameData.pendingAuctionNext;
        gameData.pendingAuctionNext = null;
        if (next != null) {
            continueAfterEntry(gameData, next);
        }
    }

    private void enterPermanent(GameData gameData, UUID chooserId, Card card, UUID attachedTo) {
        gameData.removeFromExile(card.getId());
        Permanent permanent = new Permanent(card);
        permanent.setEnteredFromExile(true);
        permanent.tap();
        if (attachedTo != null) {
            permanent.setAttachedTo(attachedTo);
        }
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, chooserId, permanent);
        creatureControlService.reconcileControl(gameData);
        String chooserName = gameData.playerIdToName.get(chooserId);
        gameLogService.append(gameData, GameLog.textCardText(chooserName + " puts ", card,
                " onto the battlefield tapped."));
        battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, chooserId, card, null, false);
    }

    /** What {@code aura} could enchant as it enters: permanents, players or cards in graveyards (CR 303.4f). */
    private List<UUID> auraHosts(GameData gameData, UUID chooserId, Card aura) {
        var enchantable = auraAttachmentService.enchantableObjects(gameData, aura, chooserId);
        List<UUID> hosts = new ArrayList<>(enchantable.permanentIds());
        hosts.addAll(enchantable.playerIds());
        enchantable.graveyardCards().forEach(card -> hosts.add(card.getId()));
        return hosts;
    }

    /** The turn after {@code chooserId}'s, whose offer is made once the picked card has entered ({@link #nextPick}). */
    private PendingInteraction.PermanentAuctionChoice turnAfter(UUID chooserId, List<Card> pool, List<UUID> order) {
        return new PendingInteraction.PermanentAuctionChoice(
                order.get((order.indexOf(chooserId) + 1) % order.size()), pool, List.of(), order);
    }

    private void continueAfterEntry(GameData gameData, PendingInteraction.PermanentAuctionChoice turn) {
        if (gameData.interaction.isAwaitingInput()) {
            // An as-enters choice must be answered first; the auction resumes from InputCompletionService.
            gameData.pendingAuctionNext = turn;
            return;
        }
        Optional<PendingInteraction.PermanentAuctionChoice> pick = turn == null ? Optional.empty()
                : nextPick(gameData, turn.choosingPlayerId(), turn.pool(), turn.playerOrder());
        if (pick.isPresent()) {
            beginPick(gameData, pick.get());
        } else {
            finishAuction(gameData);
        }
    }

    /**
     * The pick of the first player, from {@code firstPlayerId} on in {@code order}, who can put a card of {@code pool}
     * onto the battlefield; empty when no player can.
     */
    private Optional<PendingInteraction.PermanentAuctionChoice> nextPick(GameData gameData, UUID firstPlayerId,
                                                                         List<Card> pool, List<UUID> order) {
        int first = order.indexOf(firstPlayerId);
        for (int i = 0; i < order.size(); i++) {
            UUID chooserId = order.get((first + i) % order.size());
            List<UUID> offered = pool.stream()
                    .filter(card -> canPutOntoBattlefield(gameData, chooserId, card))
                    .map(Card::getId)
                    .toList();
            if (!offered.isEmpty()) {
                return Optional.of(new PendingInteraction.PermanentAuctionChoice(chooserId, pool, offered, order));
            }
        }
        return Optional.empty();
    }

    /** Whether {@code card} can enter from exile under {@code chooserId}'s control (CR 303.4g, 400.4a). */
    private boolean canPutOntoBattlefield(GameData gameData, UUID chooserId, Card card) {
        return !gameQueryService.cantEnterFaceUp(card)
                && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.EXILE)
                && !auraAttachmentService.hasNothingToEnchant(gameData, card, chooserId);
    }

    private void beginPick(GameData gameData, PendingInteraction.PermanentAuctionChoice pick) {
        inputCompletionService.publishStateAfterInput(gameData);
        interactionHandlerRegistry.begin(gameData, pick);
    }

    /**
     * The auction is over, so its pick ends the spell's resolution. The picks were answered
     * mid-resolution, so this must end through {@link InputCompletionService}: it resumes the stack
     * entry parked in {@code GameData.pendingEffectResolutionEntry}, and leaving it parked would wedge
     * {@code GameData.deferPlayerLossCheck} for the rest of the game.
     */
    private void finishAuction(GameData gameData) {
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.finish(gameData);
        }
    }
}
