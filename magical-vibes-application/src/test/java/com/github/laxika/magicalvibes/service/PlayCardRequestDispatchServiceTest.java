package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Routing tests for the single shared {@link PlayCardRequest} → {@link GameService} translation.
 * These lock the pass-through of every request field so a newly added field that is not threaded
 * through shows up as a test change here, not as a silent engine rejection in one adapter.
 */
@ExtendWith(MockitoExtension.class)
class PlayCardRequestDispatchServiceTest {

    @Mock private GameService gameService;

    private PlayCardRequestDispatchService dispatchService;

    private GameData gameData;
    private Player player;

    @BeforeEach
    void setUp() {
        dispatchService = new PlayCardRequestDispatchService(gameService);
        gameData = new GameData(UUID.randomUUID(), "test-game", UUID.randomUUID(), "creator");
        player = new Player(UUID.randomUUID(), "tester");
    }

    /** All-null request except the fields a plain cast uses. */
    private static PlayCardRequest plainCast(int cardIndex) {
        return new PlayCardRequest(cardIndex, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Test
    @DisplayName("Plain cast routes to the fullest playCard overload with defaults filled")
    void plainCastRoutesToFullOverload() {
        dispatchService.dispatch(gameData, player, plainCast(3));

        verify(gameService).playCard(eq(gameData), eq(player), eq(3), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(List.of()),
                eq(false), isNull(), isNull(), eq(List.of()), eq(List.of()), isNull(), isNull(),
                eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Every cast-shaping field of the request is passed through to playCard")
    void allFieldsPassedThrough() {
        UUID targetId = UUID.randomUUID();
        UUID extraTarget = UUID.randomUUID();
        UUID convoke = UUID.randomUUID();
        UUID sacrifice = UUID.randomUUID();
        UUID altSacrifice = UUID.randomUUID();
        UUID imposedSacrifice = UUID.randomUUID();
        UUID multiSacrifice = UUID.randomUUID();
        UUID beholdPermanent = UUID.randomUUID();
        UUID multiBeholdPermanent = UUID.randomUUID();
        Map<UUID, Integer> damage = Map.of(targetId, 2);

        PlayCardRequest request = new PlayCardRequest(1, 4, targetId, damage,
                List.of(extraTarget), List.of(convoke), true,
                sacrifice, 2, null,
                List.of(altSacrifice), null, List.of(6, 7),
                true, null, null,
                8, List.of(9, 10), List.of(imposedSacrifice), List.of(multiSacrifice),
                List.of("{1}{G}"), true, null,
                beholdPermanent, 11, List.of(multiBeholdPermanent), List.of(12, 13),
                null, "ELF", false, "GOBLIN", null, true, true, false, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(1), eq(4), eq(targetId), eq(damage),
                eq(List.of(extraTarget)), eq(List.of(convoke)), eq(true), eq(sacrifice), eq(2),
                eq(List.of(altSacrifice)), eq(List.of(6, 7)), eq(true), eq(8),
                eq(List.of(9, 10)), eq(List.of(imposedSacrifice)), eq(List.of(multiSacrifice)),
                eq(List.of("{1}{G}")), eq(true), eq(beholdPermanent), eq(11),
                eq(List.of(multiBeholdPermanent)), eq(List.of(12, 13)), eq(CardSubtype.ELF),
                eq(CardSubtype.GOBLIN), eq(true), eq(true), isNull(), isNull(), isNull(), eq(false), eq(false),
                eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast paying a discard alternative cost keeps its other announced cost choices")
    void alternativeCostDiscardKeepsOtherCostChoices() {
        UUID beholdPermanent = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, 1,
                beholdPermanent, null, null, null,
                null, "ELF", null, "GOBLIN", null, true, true, null, null, null, chosenObject);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), eq(beholdPermanent), isNull(),
                eq(List.of()), eq(List.of()), eq(CardSubtype.ELF), eq(CardSubtype.GOBLIN), eq(true), eq(true),
                eq(chosenObject), isNull(), eq(1), eq(false), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A casualty cast keeps its other announced cost choices")
    void casualtyKeepsOtherCostChoices() {
        UUID casualty = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, null, null, null, true, null, null, 2,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, "GOBLIN", null, true, true, null, null, null, chosenObject,
                List.of(casualty), null, null, null, null, null, 4);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true), eq(2),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(),
                eq(List.of()), eq(List.of()), isNull(), eq(CardSubtype.GOBLIN), eq(true), eq(true),
                eq(chosenObject), eq(4), isNull(), eq(false), eq(false), eq(List.of(casualty)), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast promising a gift keeps its other announced cost choices")
    void giftKeepsOtherCostChoices() {
        UUID sacrificed = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, List.of(target), null, null,
                sacrificed, null, null, null, null, null, true, null, null, 1,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, true, true, null, null, true, null,
                null, null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of(target)), eq(List.of()), eq(false), eq(sacrificed), isNull(), isNull(), isNull(), eq(true),
                eq(1), isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(),
                eq(List.of()), eq(List.of()), isNull(), isNull(), eq(true), eq(true),
                isNull(), isNull(), isNull(), eq(false), eq(true), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A warp cast is a cast for an alternative cost that keeps its other announced cost choices")
    void warpKeepsOtherCostChoices() {
        Card warpCard = new Card();
        warpCard.setKeywords(Set.of(Keyword.WARP));
        gameData.playerHands.put(player.getId(), new ArrayList<>(List.of(warpCard)));
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, List.of(), null, null, true, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, true, true, null, null, null, chosenObject,
                null, null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true),
                isNull(), isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(),
                eq(List.of()), eq(List.of()), isNull(), isNull(), eq(true), eq(true),
                eq(chosenObject), isNull(), isNull(), eq(true), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for a warp cast is refused, since the engine reads X there as the mode")
    void modalXValueRefusedForWarp() {
        Card warpCard = new Card();
        warpCard.setKeywords(Set.of(Keyword.WARP));
        gameData.playerHands.put(player.getId(), new ArrayList<>(List.of(warpCard)));
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, List.of(), null, null, null, null, null, null, null, null, null)
                .withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Empty cost lists mean 'cost not used' and are normalized to null")
    void emptyCostListsNormalizedToNull() {
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, List.of(), null, List.of(), null, null, null, null,
                List.of(), List.of(), List.of());

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(List.of()),
                eq(false), isNull(), isNull(), eq(List.of()), eq(List.of()), isNull(), isNull(),
                eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X is passed to playCard beside its mode selection")
    void modalXValuePassedThrough() {
        dispatchService.dispatch(gameData, player, plainCast(2).withModalXValue(3));

        verify(gameService).playCard(eq(gameData), eq(player), eq(2), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(List.of()),
                eq(false), isNull(), isNull(), eq(List.of()), eq(List.of()), isNull(), isNull(),
                eq(false), isNull(), isNull(), eq(3), isNull(), eq(false), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X is passed through a commander cast to playCard")
    void modalXValuePassedThroughCommanderCast() {
        UUID commandCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, commandCardId).withModalXValue(2);

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castCommander(eq(gameData), eq(player), eq(commandCardId), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(List.of()),
                eq(false), isNull(), isNull(), eq(List.of()), eq(List.of()), isNull(), isNull(),
                eq(false), isNull(), isNull(), eq(2), isNull(), eq(false), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a graveyard cast in its cost choices")
    void modalXValuePassedThroughGraveyardCast() {
        PlayCardRequest request = new PlayCardRequest(0, 1, null, null, null, null, null,
                null, null, null, null, true, null, null, null, null, null, null, null, null)
                .withModalXValue(3);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(eq(gameData), eq(player), eq(0), eq(1), isNull(),
                eq(List.of()), isNull(), isNull(), eq(List.of()), isNull(), isNull(),
                eq(List.of()), isNull(), eq(List.of()), eq(List.of()), isNull(), eq(List.of()),
                eq(CastCostChoices.NONE.withModalXValue(3)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a cast from the top of a library in its cost choices")
    void modalXValuePassedThroughLibraryTopCast() {
        PlayCardRequest request = new PlayCardRequest(0, 1, null, null, null, null, null,
                null, null, null, null, null, null, null, true, null, null, null, null, null)
                .withModalXValue(2);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), eq(1), isNull(), eq(List.of()),
                eq(List.of()), eq(List.of()), eq(false), eq(false), isNull(),
                eq(CastCostChoices.NONE.withModalXValue(2)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a cast from exile in its cost choices")
    void modalXValuePassedThroughExileCast() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, 1, null, null, null, null, null,
                null, null, exileCardId, null, null, null, null, null, null, null, null, null, null)
                .withModalXValue(4);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), eq(1), isNull(),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(CastCostChoices.NONE.withModalXValue(4)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal Adventure's announced X is passed to playCard beside its mode selection")
    void modalXValuePassedThroughAdventureCast() {
        PlayCardRequest request = new PlayCardRequest(1, 2, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, null)
                .withModalXValue(3);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(1), eq(2), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), eq(3), isNull(), eq(false),
                eq(false), eq(List.of()), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for an Adventure cast from a graveyard is refused, since that route can't carry it")
    void modalXValueRefusedForGraveyardAdventureCast() {
        PlayCardRequest request = new PlayCardRequest(1, null, null, null, null, null, true, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, null)
                .withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for a flashforward cast from exile is refused, since that route can't carry it")
    void modalXValueRefusedForFlashforwardCast() {
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, null, null,
                UUID.randomUUID(), null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, true)
                .withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An explicit alternate cost forces the alternative cost on the fullest playCard overload")
    void alternateCostRoutes() {
        PlayCardRequest request = new PlayCardRequest(
                2, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, true);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(2), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true),
                eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast forced onto its alternative cost keeps its kicker, waterbend, chosen object, behold, convoke and Phyrexian choices")
    void alternateCostKeepsEveryOtherAnnouncedChoice() {
        UUID convoker = UUID.randomUUID();
        UUID beheld = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, List.of(convoker), null,
                null, 2, null, null, null, null, true, null, null, null,
                null, null, null, null, null, null,
                beheld, null, null, null, null, null, null, null, null, true, null, null, true, null, chosenObject,
                null, null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of(convoker)), eq(false), isNull(), eq(2), isNull(), isNull(), eq(true),
                isNull(), isNull(), isNull(), isNull(), eq(List.of()), eq(false), eq(beheld), isNull(),
                eq(List.of()), eq(List.of()), isNull(), isNull(), eq(true), isNull(),
                eq(chosenObject), isNull(), isNull(), eq(true), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast forced onto its alternative cost keeps the gift it promises and the creature its casualty sacrifices")
    void alternateCostKeepsGiftAndCasualty() {
        UUID casualty = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, true, true, null,
                List.of(casualty), null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(0), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false),
                isNull(), isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(),
                eq(List.of()), eq(List.of()), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(true), eq(true), eq(List.of(casualty)), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An alternative-cost cast carries the objects that pay its additional costs, as a hand cast names them")
    void alternateCostCarriesAdditionalCostChoices() {
        UUID sacrificed = UUID.randomUUID();
        UUID tapped = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(
                2, null, null, null, null, null, null, sacrificed, null, null,
                null, null, List.of(0, 1), null, null, null, 3, null, null,
                List.of(tapped), null, null, null, null, null, null, null, null, null,
                null, null, null, null, true, null, true);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(2), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), eq(sacrificed), isNull(), isNull(), eq(List.of(0, 1)),
                eq(false), eq(3), isNull(), isNull(), eq(List.of(tapped)), eq(List.of()), eq(false), isNull(),
                isNull(), eq(List.of()), eq(List.of()), isNull(), isNull(), eq(true), eq(true), isNull(), isNull(),
                isNull(), eq(true), eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named alternative cost is announced around the cast, which is dispatched without it")
    void namedAlternativeCostIsAnnouncedAroundTheCast() {
        dispatchService.dispatch(gameData, player, namingAlternativeCost(2, null, true, "perpetual-1"));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq("perpetual-1"), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(eq(gameData), eq(player), eq(2), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true),
                eq(false), eq(List.of()), eq(false));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named alternative cost is refused for a cast that isn't from hand")
    void namedAlternativeCostIsRefusedOutsideTheHand() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                namingAlternativeCost(0, true, null, "printed")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A granted Adventure is announced around the Adventure cast, which is dispatched without it")
    void grantedAdventureIsAnnouncedAroundTheCast() {
        dispatchService.dispatch(gameData, player, namingGrantedAdventure(2, null, true));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castAsGrantedAdventure(eq(gameData), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(eq(gameData), eq(player), eq(2), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false),
                eq(false), eq(List.of()), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A granted Adventure is refused for a cast that isn't an Adventure cast from hand")
    void grantedAdventureIsRefusedOutsideAHandAdventureCast() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, namingGrantedAdventure(0, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, namingGrantedAdventure(0, true, true)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    /** A request naming the granted Adventure; every other field unset. */
    private static PlayCardRequest namingGrantedAdventure(int cardIndex, Boolean fromGraveyard, Boolean adventure) {
        return new PlayCardRequest(cardIndex, null, null, null, null, null, fromGraveyard, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, adventure, null,
                null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, true);
    }

    /** A request naming the alternative cost {@code alternativeCostId}; every other field unset. */
    private static PlayCardRequest namingAlternativeCost(int cardIndex, Boolean fromGraveyard, Boolean alternateCost,
                                                         String alternativeCostId) {
        return new PlayCardRequest(cardIndex, null, null, null, null, null, fromGraveyard, null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, alternateCost, null, null, null,
                null, null, null, alternativeCostId);
    }

    @Test
    @DisplayName("A cast from exile naming its mana cost announces it around the exile cast")
    void exileCastNamingManaCostIsAnnounced() {
        UUID exiled = UUID.randomUUID();
        dispatchService.dispatch(gameData, player, new PlayCardRequest(0, null, null, null, null, null, null, null,
                null, exiled, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, HandAlternativeCost.MANA_COST_ID));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.MANA_COST_ID),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exiled), isNull(), isNull(),
                eq(List.of()), eq(List.of()));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A graveyard cast can't name its mana cost, nor a cast from exile another alternative cost")
    void manaCostRefusedOnGraveyardCastAndOtherIdsOnExileCast() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                namingAlternativeCost(1, true, null, HandAlternativeCost.MANA_COST_ID)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, new PlayCardRequest(0, null, null, null,
                null, null, null, null, null, UUID.randomUUID(), null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, "perpetual-0")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named graveyard cast permission is announced around the graveyard cast, which is dispatched without it")
    void namedCastPermissionIsAnnouncedAroundTheGraveyardCast() {
        dispatchService.dispatch(gameData, player, namingCastPermission(1, true, "emblem"));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castThroughGraveyardPermission(eq(gameData), eq("emblem"), cast.capture());
        cast.getValue().run();
        verify(gameService).playFlashbackSpell(eq(gameData), eq(player), eq(1), isNull(), isNull(),
                eq(List.of()), isNull(), isNull(), eq(List.of()), isNull(), isNull(),
                eq(List.of()), isNull(), eq(List.of()), eq(List.of()), isNull(), eq(List.of()),
                eq(CastCostChoices.NONE));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named graveyard cast permission is refused for a cast that isn't from a graveyard")
    void namedCastPermissionIsRefusedOutsideTheGraveyard() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, namingCastPermission(0, null, "emblem")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    /** A request naming the graveyard cast permission {@code castPermissionId}; every other field unset. */
    private static PlayCardRequest namingCastPermission(int cardIndex, Boolean flashback, String castPermissionId) {
        return new PlayCardRequest(cardIndex, null, null, null, null, null, null, null, null, null, null, flashback,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, castPermissionId);
    }

    @Test
    @DisplayName("Flashback cast passes retrace discard and tap payments through")
    void flashbackPassesRetraceAndTapPayments() {
        UUID targetId = UUID.randomUUID();
        UUID tapPayment = UUID.randomUUID();

        PlayCardRequest request = new PlayCardRequest(2, 1, targetId, null,
                null, null, null, null, null, null,
                List.of(tapPayment), true,
                List.of(4), null, null, "CREATURE", 3, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(eq(gameData), eq(player), eq(2), eq(1), eq(targetId),
                eq(List.of()), eq(List.of(4)), eq(CardType.CREATURE), eq(List.of(tapPayment)), eq(3), isNull(),
                eq(List.of()), isNull(), eq(List.of()), eq(List.of()), isNull(), eq(List.of()),
                eq(new CastCostChoices(null, List.of(tapPayment), List.of(4), 3, false)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked graveyard cast routes with its kicker and repeated payments announced in its cost choices")
    void kickedGraveyardCastRoutesWithTheKickerAndRepeatedPayments() {
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, sacrificed, null, null,
                null, true, null, true, null, null, null, null, null, null, List.of("{1}{G}", "{1}{G}"), null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(eq(gameData), eq(player), eq(0), isNull(), isNull(),
                eq(List.of()), isNull(), isNull(), eq(List.of()), isNull(), eq(sacrificed),
                eq(List.of()), isNull(), eq(List.of()), eq(List.of()), isNull(), eq(List.of()),
                eq(new CastCostChoices(sacrificed, List.of(), List.of(), null, false, true,
                        List.of("{1}{G}", "{1}{G}"))));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile paying a repeatable cost routes with the payments as cost choices")
    void exileCastPayingRepeatedCostsRoutesWithThePayments() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, null, null, exileCardId,
                null, null, null, null, null, null, null, null, null, null, List.of("{1}"), null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(CastCostChoices.paying(false, List.of("{1}"))));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked graveyard cast routes with its kicker's and its repeated payments' objects apart")
    void graveyardCastRoutesWithTheOptionalCostObjectsApart() {
        UUID kickerLand = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, null, null, null,
                null, true, List.of(0, 1, 2), true, null, null, null, null, null, null, List.of("{0}"), null)
                .withOptionalCostObjects(List.of(kickerLand), 2, List.of(5), List.of(1), List.of(3, 4));

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(eq(gameData), eq(player), eq(0), isNull(), isNull(),
                eq(List.of()), eq(List.of(0, 1, 2)), isNull(), eq(List.of()), isNull(), isNull(),
                eq(List.of()), isNull(), eq(List.of()), eq(List.of()), isNull(), eq(List.of()),
                eq(new CastCostChoices(null, List.of(), List.of(0, 1, 2), null, false, true, List.of("{0}"),
                        new CastCostChoices.CostObjects(List.of(kickerLand), List.of(2), List.of(5)),
                        new CastCostChoices.CostObjects(List.of(), List.of(1), List.of(3, 4)))));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile naming only its repeated payments' objects routes with them as cost choices")
    void exileCastNamingRepeatedPaymentObjectsRoutesWithThem() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null, null, null, exileCardId,
                null, null, null, null, null, null, null, null, null, null, List.of("{1}"), null)
                .withOptionalCostObjects(null, null, null, List.of(0), null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(CastCostChoices.paying(false, List.of("{1}")).withRepeatedPayments(List.of("{1}"),
                        new CastCostChoices.CostObjects(List.of(), List.of(0), List.of()))));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from a graveyard routes with its cost choices")
    void graveyardAdventureCastRoutesWithItsCostChoices() {
        PlayCardRequest request = new PlayCardRequest(1, null, null, null, null, null, true, null, null, null,
                null, null, null, true, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playAdventureCardFromGraveyard(eq(gameData), eq(player), eq(1), isNull(), isNull(),
                eq(List.of()), isNull(), eq(CastCostChoices.paying(true, List.of())));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand keeps its kicker, convoke, Phyrexian, delve, sacrifice and discard choices")
    void handAdventureCastKeepsEveryOtherAnnouncedChoice() {
        UUID target = UUID.randomUUID();
        UUID convoker = UUID.randomUUID();
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(1, null, target, null, null, List.of(convoker), null,
                sacrificed, 2, null, null, null, List.of(0), true, null, null, 3, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, true, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(1), isNull(), eq(target), isNull(),
                eq(List.of()), eq(List.of(convoker)), eq(false), eq(sacrificed), eq(2), isNull(), eq(List.of(0)),
                eq(true), eq(3), isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(),
                eq(List.of()), eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(),
                eq(false), eq(false), eq(List.of()), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand that also asks for an alternative cost is cast as the Adventure forced onto it")
    void handAdventureCastNamingAlternateCostIsCastAsTheAdventure() {
        PlayCardRequest request = new PlayCardRequest(1, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, true);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(eq(gameData), eq(player), eq(1), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true),
                eq(false), eq(List.of()), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand naming an alternative cost announces it around the Adventure cast")
    void handAdventureCastNamingAlternativeCostIsAnnounced() {
        PlayCardRequest request = new PlayCardRequest(1, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, true, null, null, null, null, null, null,
                HandAlternativeCost.Source.GRANTED_DISCARD.id());

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.Source.GRANTED_DISCARD.id()),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(eq(gameData), eq(player), eq(1), isNull(), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), isNull(), isNull(), isNull(), isNull(), eq(false), isNull(),
                isNull(), isNull(), isNull(), eq(List.of()), eq(false), isNull(), isNull(), eq(List.of()),
                eq(List.of()), isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), isNull(), eq(true),
                eq(false), eq(List.of()), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from exile or the top of a library can't name an alternative cost")
    void zoneAdventureCastNamingAlternativeCostIsRefused() {
        PlayCardRequest fromExile = new PlayCardRequest(0, null, null, null, null, null, null, null, null,
                UUID.randomUUID(), null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, true, null, null, null, null, null, null,
                null, HandAlternativeCost.Source.GRANTED_DISCARD.id());
        PlayCardRequest fromLibraryTop = new PlayCardRequest(0, null, null, null, null, null, null, null, null,
                null, null, null, null, null, true, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, true, null, null, null, null, null, null,
                null, HandAlternativeCost.Source.GRANTED_DISCARD.id());

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, fromExile))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, fromLibraryTop))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from hand naming its optional costs' objects apart is refused")
    void handCastNamingOptionalCostObjectsApartIsRefused() {
        PlayCardRequest request = plainCast(0).withOptionalCostObjects(List.of(UUID.randomUUID()), null, null,
                null, null);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top routes to playCardFromLibraryTop")
    void fromLibraryTopRoutes() {
        PlayCardRequest request = new PlayCardRequest(0, 2, null, null, null, null, null,
                null, null, null, null, null, null, null, true, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), eq(2), isNull());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top naming a discard routes to playCardFromLibraryTop with the discarded card")
    void fromLibraryTopWithDiscardRoutesWithTheDiscard() {
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, null, null, null, null, true, null, 1, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), isNull(), eq(List.of()),
                eq(List.of()), eq(List.of()), eq(false), eq(false), isNull(), eq(CastCostChoices.discarding(1)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top naming tapped permanents and graveyard cards routes with them as cost choices")
    void fromLibraryTopWithCostObjectsRoutesWithTheCostChoices() {
        UUID tapped = UUID.randomUUID();
        UUID blighted = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                blighted, null, null, List.of(tapped), null, List.of(0, 2), null, true, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), isNull(), eq(List.of()),
                eq(List.of()), eq(List.of()), eq(false), eq(false), isNull(),
                eq(new CastCostChoices(blighted, List.of(tapped), List.of(0, 2), null, false)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Adventure cast from library top routes to playCardFromLibraryTop as an Adventure")
    void adventureFromLibraryTopRoutes() {
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, targetId, null, null, null, null,
                null, null, null, null, null, null, null, true, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                true, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), eq(targetId),
                eq(List.of()), eq(List.of()), eq(false), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Adventure cast from exile routes to playCardFromExile as an Adventure")
    void adventureFromExileRoutes() {
        UUID exileCardId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, targetId, null, null, null, null,
                null, null, exileCardId, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                true, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), eq(targetId),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(new CastCostChoices(null, List.of(), List.of(), null, false, false)), eq(true));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from exile naming another source is refused")
    void adventureFromExileWithAnotherSourceIsRefused() {
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, true,
                null, null, UUID.randomUUID(), null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                true, null);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from a named library top routes to playCardFromLibraryTop with that library's owner")
    void fromNamedLibraryTopRoutesWithLibraryOwner() {
        UUID libraryOwnerId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, null, null, null, null, null, true,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                libraryOwnerId);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(false), eq(false), eq(libraryOwnerId));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile naming a discard routes to playCardFromExile with the discarded card")
    void fromExileWithDiscardRoutesWithTheDiscard() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, exileCardId, null, null, null, null, null, null, 2, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(false), eq(CastCostChoices.discarding(2)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile naming exiled graveyard cards routes to playCardFromExile with them as cost choices")
    void fromExileWithGraveyardExileRoutesWithTheCostChoices() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, null, null, null,
                null, null, exileCardId, null, null, List.of(1, 3), null, null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(),
                eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(new CastCostChoices(null, List.of(), List.of(1, 3), null, false)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from library top routes with the kicker announced in its cost choices")
    void kickedFromLibraryTopRoutesWithTheKicker() {
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, targetId, null, null, null, null,
                null, null, null, null, null, null, true, true, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), eq(targetId), eq(List.of()),
                eq(List.of()), eq(List.of()), eq(false), eq(false), isNull(),
                eq(new CastCostChoices(null, List.of(), List.of(), null, false, true)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from library top with several targets routes with every target")
    void kickedFromLibraryTopWithSeveralTargetsRoutesWithTheTargets() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, List.of(first, second), null, null,
                sacrificed, null, null, null, null, null, true, true, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), isNull(), isNull(),
                eq(List.of(first, second)), eq(List.of()), eq(List.of()), eq(false), eq(false), isNull(),
                eq(new CastCostChoices(sacrificed, List.of(), List.of(), null, false, true)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from exile with several targets routes with the targets and the kicker")
    void kickedFromExileWithTargetsRoutesWithTargetsAndKicker() {
        UUID exileCardId = UUID.randomUUID();
        UUID landId = UUID.randomUUID();
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        PlayCardRequest request = new PlayCardRequest(0, null, null, null, targetIds, null, null,
                landId, null, exileCardId, null, null, null, true, null, null, null, null, null, null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(),
                eq(targetIds), eq(List.of()), eq(List.of()), eq(List.of()), eq(false),
                eq(new CastCostChoices(landId, List.of(), List.of(), null, false, true)));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile routes to playCardFromExile")
    void fromExileRoutes() {
        UUID exileCardId = UUID.randomUUID();
        UUID convokeCreatureId = UUID.randomUUID();
        PlayCardRequest request = new PlayCardRequest(
                0, null, null, null,
                null, List.of(convokeCreatureId), null, null,
                null, exileCardId, null, null,
                null, null, null,
                null, null, null, null,
                null);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(
                eq(gameData), eq(player), eq(exileCardId), isNull(), isNull(), eq(List.of()),
                eq(List.of(convokeCreatureId)));
        verifyNoMoreInteractions(gameService);
    }
}
