package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Completes a card pick from a pool across the library, hand, graveyard, outside the game and face-up exile. */
@Component
@RequiredArgsConstructor
public class SearchLibraryAndOrGraveyardChoiceInteractionHandler
        implements InteractionHandler<PendingInteraction.SearchLibraryAndOrGraveyardChoice> {

    private final GameLogService gameLogService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final GraveyardService graveyardService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final InputCompletionService inputCompletionService;
    private final PlayerInputService playerInputService;
    private final GameQueryService gameQueryService;
    private final ExileService exileService;

    @Override
    public Class<PendingInteraction.SearchLibraryAndOrGraveyardChoice> handledType() {
        return PendingInteraction.SearchLibraryAndOrGraveyardChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardsChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player,
                             PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction,
                             InteractionAnswer answer) {
        if (!player.getId().equals(interaction.decidingPlayerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<UUID> chosenIds = ((InteractionAnswer.CardsChosen) answer).cardIds();
        List<UUID> selectedIds = chosenIds == null ? List.of() : chosenIds;
        Set<UUID> validIds = new HashSet<>(interaction.validCardIds());
        Set<UUID> uniqueIds = new HashSet<>();
        if (selectedIds.size() > interaction.maxCount() || !validIds.containsAll(selectedIds)
                || selectedIds.stream().anyMatch(id -> !uniqueIds.add(id))) {
            throw new IllegalStateException("Choose at most " + interaction.maxCount() + " valid cards");
        }

        // "A card named X and/or a card named Y": a card with every card name can be the one the others aren't.
        if (interaction.differentNames() && !CardNames.differentInSearch(interaction.pool().stream()
                .filter(card -> selectedIds.contains(card.getId())).toList(), card -> true)) {
            throw new IllegalStateException("Choose cards with different names");
        }
        if (selectedIds.isEmpty() && interaction.mustFind()) {
            throw new IllegalStateException("Must find a card in the graveyard");
        }
        complete(gameData, interaction, selectedIds);
    }

    /**
     * Puts the chosen cards where the search sends them, records and shuffles a searched library, and ends through the
     * epilogue; an empty {@code selectedIds} finds nothing. {@link AndOrSearchZonesChoiceInteractionHandler} completes a
     * search with no card to offer here.
     */
    void complete(GameData gameData, PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction,
                  List<UUID> selectedIds) {
        UUID playerId = interaction.playerId();
        boolean toBattlefield = interaction.destination() == LibrarySearchDestination.BATTLEFIELD;
        List<Card> selectedCards = selectedIds.stream()
                .map(id -> interaction.pool().stream()
                        .filter(card -> card.getId().equals(id))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Chosen card is no longer available")))
                .toList();

        if (selectedCards.isEmpty()) {
            finishSearch(gameData, interaction);
            String playerName = gameData.playerIdToName.get(playerId);
            boolean shuffled = interaction.librarySearchAllowed() && interaction.shuffleAfterSearch()
                    && gameData.playerDecks.get(playerId) != null;
            gameLogService.append(gameData, GameLog.text(interaction.librarySearchAllowed()
                    ? playerName + " searches their library but finds no " + interaction.cardLabel() + "."
                            + (shuffled ? " Library is shuffled." : "")
                    : playerName + " finds no " + interaction.cardLabel() + "."));
        } else if (interaction.maxCount() > 1) {
            if (interaction.oppositionAgentControllerId() != null) {
                for (Card card : selectedCards) {
                    removeFromSearchZone(gameData, playerId, card, interaction);
                    exileFoundUnderOppositionAgent(gameData, playerId, card, interaction.oppositionAgentControllerId());
                }
            } else if (toBattlefield) {
                putCardsOntoBattlefield(gameData, playerId, selectedCards, interaction);
            } else {
                putCardsIntoHand(gameData, playerId, selectedCards, interaction);
            }
            finishSearch(gameData, interaction);
        } else {
            boolean awaitingAuraChoice = completeSingleSelection(
                    gameData, playerId, selectedCards.getFirst(), interaction, toBattlefield);
            finishSearch(gameData, interaction);
            if (awaitingAuraChoice) {
                return;
            }
        }

        gameData.interaction.clearAwaitingInput();
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private boolean completeSingleSelection(GameData gameData, UUID playerId, Card chosen,
                                         PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction,
                                         boolean toBattlefield) {
        UUID agentControllerId = interaction.oppositionAgentControllerId();
        Permanent host = agentControllerId == null && toBattlefield && interaction.attachToPermanentId() != null
                ? gameQueryService.findPermanentById(gameData, interaction.attachToPermanentId()) : null;
        if (agentControllerId == null && toBattlefield && interaction.attachToPermanentId() != null
                && (host == null || (chosen.isAura()
                && !auraAttachmentService.canEnchant(gameData, chosen, playerId, host)))) {
            // An Aura that can't enter attached to the permanent it was meant for stays where it is (CR 303.4g).
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(playerId) + " finds ", chosen, host == null
                            ? ", but it can't enter attached to a permanent that is no longer on the battlefield."
                            : ", but it can't legally enchant that permanent, so it remains where it is."));
            return false;
        }
        boolean fromLibrary = interaction.libraryCardIds().contains(chosen.getId());
        boolean fromHand = interaction.handCardIds().contains(chosen.getId());
        boolean fromOutsideGame = interaction.outsideGameCardIds().contains(chosen.getId());
        boolean fromExile = interaction.exileCardIds().contains(chosen.getId());
        List<UUID> attachTargetIds = List.of();
        List<UUID> attachPlayerIds = List.of();
        if (agentControllerId == null && toBattlefield && interaction.attachAuraOrEquipment() && chosen.isAura()) {
            var enchantable = auraAttachmentService.enchantableObjects(gameData, chosen, playerId);
            if (!enchantable.graveyardCards().isEmpty()) {
                gameData.interaction.clearAwaitingInput();
                battlefieldEntryBatchSupport.begin(gameData, List.of(new BattlefieldEntryCard(playerId, playerId, chosen,
                        fromLibrary ? Zone.LIBRARY : fromHand ? Zone.HAND : fromOutsideGame ? Zone.OUTSIDE_GAME
                                : fromExile ? Zone.EXILE : Zone.GRAVEYARD, null)));
                return gameData.interaction.isAwaitingInput();
            }
            attachTargetIds = enchantable.permanentIds();
            attachPlayerIds = enchantable.playerIds();
            if (attachTargetIds.isEmpty() && attachPlayerIds.isEmpty()) {
                gameLogService.append(gameData, GameLog.textCardText(
                        gameData.playerIdToName.get(playerId) + " finds ", chosen,
                        ", but it can't legally enchant anything, so it remains where it is."));
                return false;
            }
        }
        List<Card> zone = fromLibrary
                ? gameData.playerDecks.getOrDefault(playerId, List.of())
                : fromHand
                ? gameData.playerHands.getOrDefault(playerId, List.of())
                : fromOutsideGame
                ? com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId)
                : gameData.playerGraveyards.getOrDefault(playerId, List.of());
        boolean removed = fromExile ? gameData.removeFromExile(chosen.getId())
                : zone.removeIf(card -> card.getId().equals(chosen.getId()));
        if (!removed) {
            throw new IllegalStateException("Chosen card is no longer in its search zone");
        }
        if (fromOutsideGame) {
            gameData.spendPlayFromOutsideGame(chosen.getId());
        }
        if (!fromLibrary && !fromHand && !fromOutsideGame && !fromExile) {
            graveyardService.notifyCardsLeftGraveyard(gameData, playerId, chosen);
        }
        if (agentControllerId != null) {
            exileFoundUnderOppositionAgent(gameData, playerId, chosen, agentControllerId);
            return false;
        }
        if (toBattlefield && interaction.attachAuraOrEquipment() && chosen.isAura()) {
            gameData.interaction.setPendingAuraCard(chosen);
            gameData.interaction.setPendingAuraOwnerId(playerId);
            gameData.interaction.clearAwaitingInput();
            if (attachPlayerIds.isEmpty()) {
                playerInputService.beginRulePermanentChoice(gameData, playerId, attachTargetIds,
                        new PermanentChoiceContext.PendingAuraPlacement(),
                        "Choose a permanent or player for " + chosen.getName() + " to enchant.");
                return true;
            }
            playerInputService.beginRuleAnyTargetChoice(gameData, playerId,
                    attachTargetIds, attachPlayerIds, new PermanentChoiceContext.PendingAuraPlacement(),
                    "Choose a permanent or player for " + chosen.getName() + " to enchant.");
            return true;
        }
        if (toBattlefield) {
            Permanent entered = graveyardReturnSupport.putSearchedCardOntoBattlefield(
                    gameData, playerId, chosen,
                    fromLibrary ? Zone.LIBRARY : fromHand ? Zone.HAND : Zone.GRAVEYARD,
                    interaction.enterWithCounterType(), interaction.enterWithCounterCount(),
                    // A card with all card names found in place of the Aura enters attached to nothing.
                    chosen.isAura() || chosen.getSubtypes().contains(CardSubtype.EQUIPMENT)
                            ? interaction.attachToPermanentId() : null);
            if (entered != null && gameData.pendingEffectResolutionEntry != null) {
                gameData.pendingEffectResolutionEntry.setChosenPermanentId(entered.getId());
            }
            if (entered != null && interaction.attachAuraOrEquipment()
                    && chosen.getSubtypes().contains(CardSubtype.EQUIPMENT)) {
                queueEquipmentAttachmentFollowUp(gameData, entered.getId());
            }
        } else {
            gameData.addCardToHand(playerId, chosen);
        }
        String zoneName = fromLibrary ? "library"
                : fromHand ? "hand"
                : fromOutsideGame ? "sideboard"
                : "graveyard";
        String destination = toBattlefield ? "onto the battlefield" : "into their hand";
        if (fromExile) {
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(playerId) + " puts ", chosen, " from exile " + destination + "."));
            return false;
        }
        gameLogService.append(gameData, GameLog.textCardText(
                gameData.playerIdToName.get(playerId) + " searches their " + zoneName + ", reveals ",
                chosen, ", and puts it " + destination + "."));
        return false;
    }

    /**
     * Opposition Agent: a card the opponent finds in any of the zones searched with their library is exiled instead of
     * going where the search puts it, and the Agent's controller may play it for as long as it remains exiled (the
     * Opposition Agent rulings).
     */
    private void exileFoundUnderOppositionAgent(GameData gameData, UUID searcherId, Card chosen, UUID agentControllerId) {
        exileService.exileCard(gameData, searcherId, chosen);
        gameData.grantExilePlayPermission(chosen.getId(), agentControllerId, Duration.PERMANENT);
        gameData.updateExilePlayPermission(chosen.getId(), granted -> granted.withAnyManaType(true));
        gameLogService.append(gameData, GameLog.textCardText(
                gameData.playerIdToName.get(searcherId) + " exiles ", chosen,
                " and may play it for as long as it remains exiled."));
    }

    private void putCardsIntoHand(GameData gameData, UUID playerId, List<Card> cards,
                                  PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        for (Card card : cards) {
            removeFromSearchZone(gameData, playerId, card, interaction);
            gameData.addCardToHand(playerId, card);
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(playerId) + " searches their " + zoneName(card, interaction)
                            + ", reveals ", card, ", and puts it into their hand."));
        }
    }

    private void putCardsOntoBattlefield(GameData gameData, UUID playerId, List<Card> cards,
                                         PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        Set<com.github.laxika.magicalvibes.model.CardType> enterTappedTypes =
                battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> entered = new java.util.ArrayList<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (Card card : cards) {
                removeFromSearchZone(gameData, playerId, card, interaction);
                Zone origin = interaction.libraryCardIds().contains(card.getId()) ? Zone.LIBRARY
                        : interaction.handCardIds().contains(card.getId()) ? Zone.HAND : Zone.GRAVEYARD;
                Permanent permanent = new Permanent(card, origin);
                if (origin == Zone.GRAVEYARD) {
                    permanent.setEnteredFromGraveyardOwnerId(playerId);
                }
                battlefieldEntryService.putPermanentOntoBattlefield(
                        gameData, playerId, permanent, enterTappedTypes, List.copyOf(entered));
                entered.add(permanent);
                gameLogService.append(gameData, GameLog.textCardText(
                        gameData.playerIdToName.get(playerId) + " searches their " + zoneName(card, interaction)
                                + ", reveals ", card, ", and puts it onto the battlefield."));
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }

        if (gameData.pendingEffectResolutionEntry != null && !entered.isEmpty()) {
            gameData.pendingEffectResolutionEntry.setSearchedPermanentIds(
                    entered.stream().map(Permanent::getId).toList());
            if (entered.size() == 1) {
                gameData.pendingEffectResolutionEntry.setChosenPermanentId(entered.getFirst().getId());
            }
        }
        for (Permanent permanent : entered) {
            battlefieldEntryService.processCreatureETBEffects(
                    gameData, playerId, permanent.getCard(), null, false);
        }
    }

    private void removeFromSearchZone(GameData gameData, UUID playerId, Card card,
                                      PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        boolean fromHand = interaction.handCardIds().contains(card.getId());
        List<Card> zone = interaction.libraryCardIds().contains(card.getId())
                ? gameData.playerDecks.getOrDefault(playerId, List.of())
                : fromHand ? gameData.playerHands.getOrDefault(playerId, List.of())
                : gameData.playerGraveyards.getOrDefault(playerId, List.of());
        if (!zone.removeIf(candidate -> candidate.getId().equals(card.getId()))) {
            throw new IllegalStateException("Chosen card is no longer in its search zone");
        }
        if (!interaction.libraryCardIds().contains(card.getId()) && !fromHand) {
            graveyardService.notifyCardsLeftGraveyard(gameData, playerId, card);
        }
    }

    private String zoneName(Card card, PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        return interaction.libraryCardIds().contains(card.getId()) ? "library"
                : interaction.handCardIds().contains(card.getId()) ? "hand" : "graveyard";
    }

    /**
     * A searched library is shuffled if the search says "if you search your library this way, shuffle", whatever was
     * found: whether it was searched is the zone answer, not the find (the Dark Supplicant rulings). The search was
     * begun, and recorded, when the library was chosen (or, with no zone choice, as the effect resolved). A library
     * that couldn't be searched isn't shuffled (the Leonin Arbiter and Mindlock Orb rulings).
     */
    private void finishSearch(GameData gameData, PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        if (!interaction.librarySearchAllowed()) {
            return;
        }
        if (interaction.shuffleAfterSearch() && gameData.playerDecks.get(interaction.playerId()) != null) {
            LibraryShuffleHelper.shuffleLibrary(gameData, interaction.playerId());
        }
    }

    /**
     * "If an Equipment is put onto the battlefield this way, you may attach it to a creature you control" (Vault 101:
     * Birthday Party) is part of the resolving ability (CR 608.2c), not an ability of its own: the optional attachment
     * is the resolving entry's next step, about the Equipment it put onto the battlefield.
     */
    private void queueEquipmentAttachmentFollowUp(GameData gameData, UUID equipmentId) {
        StackEntry sourceEntry = gameData.pendingEffectResolutionEntry;
        if (sourceEntry == null) {
            return;
        }
        sourceEntry.recordPicks(List.of(equipmentId));
        sourceEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(new MayEffect(
                AttachSourceEquipmentToTargetCreatureEffect.pickedEquipmentToCreatureYouControl(),
                "Attach that Equipment to a creature you control?")));
    }
}
