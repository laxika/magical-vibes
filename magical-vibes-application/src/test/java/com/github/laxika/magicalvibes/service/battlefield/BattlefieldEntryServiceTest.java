package com.github.laxika.magicalvibes.service.battlefield;

import java.util.List;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BattlefieldEntryServiceTest {

    private final BattlefieldPlacementService placementService = mock(BattlefieldPlacementService.class);
    private final AsEntersInteractionService interactionService = mock(AsEntersInteractionService.class);
    private final EtbTriggerService triggerService = mock(EtbTriggerService.class);
    private final BattlefieldEntryService service =
            new BattlefieldEntryService(placementService, interactionService, triggerService);

    @Test
    @DisplayName("A land that names a card as it enters waits for the name before it is placed")
    void landNameChoicePausesPlacementUntilNameIsChosen() {
        var input = mock(com.github.laxika.magicalvibes.service.input.PlayerInputService.class);
        var entryService = new BattlefieldEntryService(placementService, interactionService, triggerService, input);
        GameData gameData = mock(GameData.class);
        UUID controllerId = UUID.randomUUID();
        Card land = new Card();
        land.setType(com.github.laxika.magicalvibes.model.CardType.LAND);
        land.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect(
                        com.github.laxika.magicalvibes.model.CardType.LAND));
        Permanent permanent = new Permanent(land);
        org.mockito.Mockito.when(input.beginCardNameChoice(gameData, controllerId, land,
                java.util.List.of(), false, false, null, com.github.laxika.magicalvibes.model.CardType.LAND,
                com.github.laxika.magicalvibes.model.Zone.HAND, permanent)).thenReturn(true);

        entryService.putLandOntoBattlefield(gameData, controllerId, permanent,
                com.github.laxika.magicalvibes.model.Zone.HAND);

        org.mockito.Mockito.verifyNoInteractions(placementService);
    }

    @Test
    @DisplayName("Default placement snapshots the enter-tapped types and delegates to the placement workflow")
    void delegatesDefaultPlacementToPlacementWorkflow() {
        GameData gameData = mock(GameData.class);
        UUID controllerId = UUID.randomUUID();
        Permanent permanent = mock(Permanent.class);

        service.putPermanentOntoBattlefield(gameData, controllerId, permanent);

        verify(placementService).snapshotEnterTappedTypes(gameData);
        verify(placementService).place(eq(gameData), any(BattlefieldEntryRequest.class));
    }

    @Test
    @DisplayName("Entry interaction handling is delegated to the interaction workflow")
    void delegatesEntryInteractionToInteractionWorkflow() {
        GameData gameData = mock(GameData.class);
        UUID controllerId = UUID.randomUUID();
        Card card = mock(Card.class);

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);

        verify(interactionService).handleCreatureEnteredBattlefield(
                gameData, controllerId, card, null, false);
    }

    @Test
    @DisplayName("Enters-the-battlefield trigger collection is delegated to the trigger workflow")
    void delegatesEtbCollectionToTriggerWorkflow() {
        GameData gameData = mock(GameData.class);
        UUID controllerId = UUID.randomUUID();
        Card card = mock(Card.class);

        service.processCreatureETBEffects(gameData, controllerId, card, null, false);

        verify(triggerService).processCreatureETBEffects(
                gameData, controllerId, card, null, false);
    }

    @Test
    @DisplayName("Entering a permanent places it, then runs its entry for the player who controls it")
    void enterBattlefieldPlacesThenRunsTheEntry() {
        GameData gameData = gameWithTwoPlayers();
        UUID intended = gameData.orderedPlayerIds.get(0);
        UUID actual = gameData.orderedPlayerIds.get(1);
        Permanent artifact = permanent(CardType.ARTIFACT);
        doAnswer(call -> gameData.playerBattlefields.get(actual).add(artifact))
                .when(placementService).place(eq(gameData), any(BattlefieldEntryRequest.class));

        service.enterBattlefield(gameData, intended, artifact);

        verify(interactionService).handleCreatureEnteredBattlefield(
                gameData, actual, artifact.getCard(), null, false);
    }

    @Test
    @DisplayName("A permanent whose placement was replaced or paused has no entry to run")
    void processEntryIgnoresAPermanentNotOnTheBattlefield() {
        GameData gameData = gameWithTwoPlayers();

        service.processEntry(gameData, permanent(CardType.ARTIFACT));

        verifyNoInteractions(interactionService, triggerService);
    }

    @Test
    @DisplayName("A land's entry runs the land choices, and a face-down permanent's only the abilities that see it")
    void processEntryPicksTheLandAndFaceDownPaths() {
        GameData gameData = gameWithTwoPlayers();
        UUID controllerId = gameData.orderedPlayerIds.getFirst();
        Permanent land = permanent(CardType.LAND);
        Permanent faceDown = permanent(CardType.CREATURE);
        faceDown.setFaceDownAsCloaked();
        gameData.playerBattlefields.get(controllerId).addAll(List.of(land, faceDown));

        service.processEntry(gameData, land);
        service.processEntry(gameData, faceDown);

        verify(triggerService).processLandETBEffects(gameData, controllerId, land.getCard());
        verify(triggerService).processFaceDownCreatureETBTriggers(gameData, controllerId, faceDown.getCard());
        verifyNoInteractions(interactionService);
    }

    private static GameData gameWithTwoPlayers() {
        GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "alice");
        for (int i = 0; i < 2; i++) {
            UUID playerId = UUID.randomUUID();
            gameData.orderedPlayerIds.add(playerId);
            gameData.playerBattlefields.put(playerId, new ArrayList<>());
        }
        return gameData;
    }

    private static Permanent permanent(CardType type) {
        Card card = new Card();
        card.setType(type);
        return new Permanent(card);
    }
}
