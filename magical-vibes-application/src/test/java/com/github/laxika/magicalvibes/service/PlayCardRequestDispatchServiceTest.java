package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Routing tests for the single shared {@link PlayCardRequest} → {@link GameService} translation.
 * These lock the pass-through of every request field so a newly added field that is not threaded
 * through shows up as a test change here, not as a silent engine rejection in one adapter.
 */
@ExtendWith(MockitoExtension.class)
class PlayCardRequestDispatchServiceTest {

    private static final CostKey IMPOSED = CostKey.of(CostKey.Group.IMPOSED, 0);
    private static final CostKey CASUALTY = CostKey.of(CostKey.Group.CASUALTY, 0);
    private static final CostKey CONSPIRE = CostKey.of(CostKey.Group.CONSPIRE, 0);
    private static final CostKey SPLICE = CostKey.of(CostKey.Group.SPLICE, 0);

    /** The life side of an "[A] or [B]" additional cost, which a payment naming nothing announces. */
    private static final CostKey LIFE_SIDE = CostKey.alternative(CostKey.Group.ADDITIONAL, 7, 1);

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
        return PlayCardRequest.forCard(cardIndex).build();
    }

    @Test
    @DisplayName("A plain cast routes to playCard with a request naming only the card")
    void plainCastRoutesToFullOverload() {
        dispatchService.dispatch(gameData, player, plainCast(3));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(3).build());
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

        PlayCardRequest request = PlayCardRequest.forCard(1).xValue(4).targetId(targetId)
                .damageAssignments(damage).targetIds(List.of(extraTarget)).convokeCreatureIds(List.of(convoke))
                .phyrexianLifeCount(2).kicked(true)
                .repeatedAdditionalCosts(List.of("{1}{G}")).buyback(true).beholdCreatureType("ELF").morph(false)
                .chosenCreatureType("GOBLIN").waterbendPaid(true).announce(LIFE_SIDE)
                .adventure(false).pay(CostPayment.permanent(CostKey.additional(0), sacrifice))
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(altSacrifice)))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(6, 7)))
                .pay(CostPayment.handCard(CostKey.additional(2), 8))
                .pay(CostPayment.handCards(CostKey.additional(3), List.of(9, 10)))
                .pay(CostPayment.permanents(IMPOSED, List.of(imposedSacrifice)))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(multiSacrifice)))
                .pay(CostPayment.permanent(CostKey.additional(5), beholdPermanent))
                .pay(CostPayment.of(CostKey.additional(6), List.of(multiBeholdPermanent), List.of(12, 13), null))
                .build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).xValue(4).targetId(targetId)
                .targetIds(List.of(extraTarget)).damageAssignments(damage)
                .convokeCreatureIds(List.of(convoke)).phyrexianLifeCount(2)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrifice))
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(altSacrifice)))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(6, 7)))
                .kicked(true).pay(CostPayment.handCard(CostKey.additional(2), 8))
                .pay(CostPayment.handCards(CostKey.additional(3), List.of(9, 10)))
                .pay(CostPayment.permanents(IMPOSED, List.of(imposedSacrifice)))
                .pay(CostPayment.permanents(CostKey.additional(4),
                        List.of(multiSacrifice))).repeatedAdditionalCosts(List.of("{1}{G}"))
                .buyback(true).pay(CostPayment.permanent(CostKey.additional(5), beholdPermanent))
                .pay(CostPayment.permanents(CostKey.additional(6), List.of(multiBeholdPermanent)))
                .pay(CostPayment.handCards(CostKey.additional(6), List.of(12, 13)))
                .beholdChosenSubtype(CardSubtype.ELF).chosenCreatureType(CardSubtype.GOBLIN).waterbendPaid(true)
                .announce(LIFE_SIDE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast paying a discard alternative cost keeps its other announced cost choices")
    void alternativeCostDiscardKeepsOtherCostChoices() {
        UUID beholdPermanent = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).beholdCreatureType("ELF")
                .chosenCreatureType("GOBLIN").waterbendPaid(true).announce(LIFE_SIDE)
                .chosenAdditionalCostObjectId(chosenObject)
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1))
                .pay(CostPayment.permanent(CostKey.additional(5), beholdPermanent)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0)
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1))
                .pay(CostPayment.permanent(CostKey.additional(5), beholdPermanent)).beholdChosenSubtype(CardSubtype.ELF)
                .chosenCreatureType(CardSubtype.GOBLIN).waterbendPaid(true).announce(LIFE_SIDE)
                .chosenAdditionalCostObjectId(chosenObject).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A casualty cast keeps its other announced cost choices")
    void casualtyKeepsOtherCostChoices() {
        UUID casualty = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).kicked(true).chosenCreatureType("GOBLIN")
                .waterbendPaid(true).announce(LIFE_SIDE).chosenAdditionalCostObjectId(chosenObject)
                .modalXValue(4).pay(CostPayment.handCard(CostKey.additional(2), 2))
                .pay(CostPayment.permanents(CASUALTY, List.of(casualty))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).modalXValue(4).kicked(true)
                .pay(CostPayment.handCard(CostKey.additional(2), 2)).chosenCreatureType(CardSubtype.GOBLIN).waterbendPaid(true)
                .announce(LIFE_SIDE).chosenAdditionalCostObjectId(chosenObject)
                .pay(CostPayment.permanents(CASUALTY, List.of(casualty))).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast promising a gift keeps its other announced cost choices")
    void giftKeepsOtherCostChoices() {
        UUID sacrificed = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).targetIds(List.of(target)).kicked(true)
                .waterbendPaid(true).announce(LIFE_SIDE).giftPromised(true)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .pay(CostPayment.handCard(CostKey.additional(2), 1)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).targetIds(List.of(target))
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed)).kicked(true)
                .pay(CostPayment.handCard(CostKey.additional(2), 1)).waterbendPaid(true)
                .announce(LIFE_SIDE).giftPromised(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A warp cast names its warp cost and keeps its other announced cost choices")
    void warpKeepsOtherCostChoices() {
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).kicked(true).waterbendPaid(true)
                .announce(LIFE_SIDE).chosenAdditionalCostObjectId(chosenObject)
                .alternativeCostId(HandAlternativeCost.Source.GRANTED_WARP.id()).build();

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.Source.GRANTED_WARP.id()),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).kicked(true)
                .waterbendPaid(true).announce(LIFE_SIDE).chosenAdditionalCostObjectId(chosenObject).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A warp card cast without naming its alternative cost is a plain cast")
    void warpCardWithoutAlternativeCostPaymentIsPlainCast() {
        Card warpCard = new Card();
        warpCard.setKeywords(Set.of(Keyword.WARP));
        gameData.playerHands.put(player.getId(), new ArrayList<>(List.of(warpCard)));

        dispatchService.dispatch(gameData, player, plainCast(0));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Plotting the top card of the player's own library reaches its own action")
    void plotsTheTopOfTheLibrary() {
        dispatchService.dispatch(gameData, player, PlayCardRequest.builder().fromLibraryTop(true)
                .libraryOwnerId(player.getId()).plot(true).build());

        verify(gameService).plotFromLibraryTop(gameData, player);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("The top card of another player's library can't be plotted")
    void refusesPlottingFromAnotherLibrary() {
        PlayCardRequest request = PlayCardRequest.builder().fromLibraryTop(true).libraryOwnerId(UUID.randomUUID())
                .plot(true).build();

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A request flagged to plot plots the hand card, a special action")
    void plotRequestPlotsTheCard() {
        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(2).plot(true).build());

        verify(gameService).plotCard(gameData, player, 2);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A plot request is refused when it also names a payment keyed to a cost")
    void plotRequestRefusesKeyedPayments() {
        PlayCardRequest request = PlayCardRequest.forCard(0).plot(true)
                .pay(CostPayment.permanent(CostKey.alternativeCost(0), UUID.randomUUID())).build();

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A plot request naming a card outside its player's hand is refused")
    void plotRequestFromAnotherZoneIsRefused() {
        PlayCardRequest request = PlayCardRequest.forCard(0).plot(true).fromGraveyard(true).build();

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A plot card cast without the plot flag is cast, not plotted")
    void plotCardWithoutPlotFlagIsCast() {
        Card plotCard = new Card();
        plotCard.setKeywords(Set.of(Keyword.PLOT));
        gameData.playerHands.put(player.getId(), new ArrayList<>(List.of(plotCard)));

        dispatchService.dispatch(gameData, player, plainCast(0));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A hand cast passes on its conspire and splice payments under their keys, as every other payment")
    void handCastPassesConspireAndSplicePayments() {
        UUID conspirer = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0)
                .pay(CostPayment.permanents(CONSPIRE, List.of(conspirer)))
                .pay(CostPayment.handCards(SPLICE, List.of(1)))
                .pay(CostPayment.handCard(CostKey.additional(2), 2)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0)
                .pay(CostPayment.permanents(CONSPIRE, List.of(conspirer)))
                .pay(CostPayment.handCards(SPLICE, List.of(1)))
                .pay(CostPayment.handCard(CostKey.additional(2), 2)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for a plot is refused, since plotting announces nothing")
    void modalXValueRefusedForPlot() {
        PlayCardRequest request = PlayCardRequest.forCard(0).plot(true).build().withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Empty cost lists mean 'cost not used' and are normalized to null")
    void emptyCostListsNormalizedToNull() {
        PlayCardRequest request = PlayCardRequest.forCard(0)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of()))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of()))
                .pay(CostPayment.handCards(CostKey.additional(3), List.of()))
                .pay(CostPayment.permanents(IMPOSED, List.of()))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of())).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X is passed to playCard beside its mode selection")
    void modalXValuePassedThrough() {
        dispatchService.dispatch(gameData, player, plainCast(2).withModalXValue(3));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).modalXValue(3).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X is passed through a commander cast to playCard")
    void modalXValuePassedThroughCommanderCast() {
        UUID commandCardId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).commandCardId(commandCardId).build().withModalXValue(2);

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castCommander(eq(gameData), eq(player), eq(commandCardId), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).modalXValue(2).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a graveyard cast in its cost choices")
    void modalXValuePassedThroughGraveyardCast() {
        PlayCardRequest request = PlayCardRequest.forCard(0).xValue(1).flashback(true).build()
                .withModalXValue(3);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(0).xValue(1)
                .costChoices(CastCostChoices.NONE.withModalXValue(3)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a cast from the top of a library as it reaches a hand cast")
    void modalXValuePassedThroughLibraryTopCast() {
        PlayCardRequest request = PlayCardRequest.forCard(0).xValue(1).fromLibraryTop(true).build()
                .withModalXValue(2);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).xValue(1)
                .modalXValue(2).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal spell's announced X reaches a cast from exile as it reaches a hand cast")
    void modalXValuePassedThroughExileCast() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).xValue(1).fromExileCardId(exileCardId).build()
                .withModalXValue(4);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).xValue(1)
                .modalXValue(4).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal Adventure's announced X is passed to playCard beside its mode selection")
    void modalXValuePassedThroughAdventureCast() {
        PlayCardRequest request = PlayCardRequest.forCard(1).xValue(2).adventure(true).build()
                .withModalXValue(3);

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).xValue(2).modalXValue(3).adventure(true)
                .build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for an Adventure cast from a graveyard is refused, since that route can't carry it")
    void modalXValueRefusedForGraveyardAdventureCast() {
        PlayCardRequest request = PlayCardRequest.forCard(1).fromGraveyard(true).adventure(true).build()
                .withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A modal X announced for a flashforward cast from exile is refused, since that route can't carry it")
    void modalXValueRefusedForFlashforwardCast() {
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(UUID.randomUUID())
                .alternateCost(true).build()
                .withModalXValue(1);

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An explicit alternate cost forces the alternative cost on the request it casts from hand")
    void alternateCostRoutes() {
        PlayCardRequest request = PlayCardRequest.forCard(2).alternateCost(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).forceAlternateCost(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast forced onto its alternative cost keeps its kicker, waterbend, chosen object, behold, convoke and Phyrexian choices")
    void alternateCostKeepsEveryOtherAnnouncedChoice() {
        UUID convoker = UUID.randomUUID();
        UUID beheld = UUID.randomUUID();
        UUID chosenObject = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).convokeCreatureIds(List.of(convoker))
                .phyrexianLifeCount(2).kicked(true).waterbendPaid(true).alternateCost(true)
                .chosenAdditionalCostObjectId(chosenObject).pay(CostPayment.permanent(CostKey.additional(5), beheld))
                .build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).forceAlternateCost(true)
                .convokeCreatureIds(List.of(convoker)).phyrexianLifeCount(2).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(5), beheld))
                .waterbendPaid(true).chosenAdditionalCostObjectId(chosenObject).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast forced onto its alternative cost keeps the gift it promises and the creature its casualty sacrifices")
    void alternateCostKeepsGiftAndCasualty() {
        UUID casualty = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).alternateCost(true).giftPromised(true)
                .pay(CostPayment.permanents(CASUALTY, List.of(casualty))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).forceAlternateCost(true)
                .giftPromised(true).pay(CostPayment.permanents(CASUALTY, List.of(casualty))).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An alternative-cost cast carries the objects that pay its additional costs, as a hand cast names them")
    void alternateCostCarriesAdditionalCostChoices() {
        UUID sacrificed = UUID.randomUUID();
        UUID tapped = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(2).announce(LIFE_SIDE).alternateCost(true)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 1)))
                .pay(CostPayment.handCard(CostKey.additional(2), 3))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).forceAlternateCost(true)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 1)))
                .pay(CostPayment.handCard(CostKey.additional(2), 3))
                .pay(CostPayment.permanents(CostKey.additional(4),
                        List.of(tapped))).announce(LIFE_SIDE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named alternative cost is announced around the cast, which is dispatched without it")
    void namedAlternativeCostIsAnnouncedAroundTheCast() {
        dispatchService.dispatch(gameData, player, namingAlternativeCost(2, null, true, "perpetual-1"));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq("perpetual-1"), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).forceAlternateCost(true).build());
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
        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).adventure(true).build());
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
        return PlayCardRequest.forCard(cardIndex).fromGraveyard(fromGraveyard).adventure(adventure)
                .grantedAdventure(true).build();
    }

    /** A request naming the alternative cost {@code alternativeCostId}; every other field unset. */
    private static PlayCardRequest namingAlternativeCost(int cardIndex, Boolean fromGraveyard, Boolean alternateCost,
                                                         String alternativeCostId) {
        return PlayCardRequest.forCard(cardIndex).fromGraveyard(fromGraveyard).alternateCost(alternateCost)
                .alternativeCostId(alternativeCostId).build();
    }

    @Test
    @DisplayName("A face-down choice reaches a cast from exile and isn't read as a flashforward cast")
    void faceDownChoicePassedThroughExileCast() {
        UUID exiled = UUID.randomUUID();

        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(0).fromExileCardId(exiled)
                .alternateCost(true).morph(true).build());

        verify(gameService).playCardFromExile(gameData, player,
                CastRequest.forCard(exiled).castFaceDown(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile naming its mana cost announces it around the exile cast")
    void exileCastNamingManaCostIsAnnounced() {
        UUID exiled = UUID.randomUUID();
        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(0).fromExileCardId(exiled)
                .alternativeCostId(HandAlternativeCost.MANA_COST_ID).build());

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.MANA_COST_ID),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exiled).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from a graveyard naming an alternative cost announces it around the graveyard cast")
    void graveyardCastNamingAlternativeCostIsAnnounced() {
        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(1).flashback(true)
                .alternativeCostId(HandAlternativeCost.PRINTED_ID).build());

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.PRINTED_ID), cast.capture());
        cast.getValue().run();
        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A land played from a graveyard can't name a cost")
    void costRefusedOnGraveyardLandPlay() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                namingAlternativeCost(1, true, null, HandAlternativeCost.MANA_COST_ID)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile naming an alternative cost announces it around the exile cast")
    void exileCastNamingAlternativeCostIsAnnounced() {
        UUID exiled = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exiled)
                .alternativeCostId(HandAlternativeCost.Source.FORETELL.id()).build();

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.Source.FORETELL.id()),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exiled).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named graveyard cast permission is announced around the graveyard cast, which is dispatched without it")
    void namedCastPermissionIsAnnouncedAroundTheGraveyardCast() {
        dispatchService.dispatch(gameData, player, namingCastPermission(1, true, "emblem"));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castThroughPermission(eq(gameData), eq("emblem"), cast.capture());
        cast.getValue().run();
        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from the top of a library may name the permission it uses")
    void libraryTopCastNamesItsPermission() {
        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(0).fromLibraryTop(true)
                .castPermissionId("permission").build());

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castThroughPermission(eq(gameData), eq("permission"), cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromLibraryTop(eq(gameData), eq(player), any(CastRequest.class));
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A named cast permission is refused for a cast from hand")
    void namedCastPermissionIsRefusedOutsideTheGraveyard() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, namingCastPermission(0, null, "emblem")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from a graveyard may name the permission it uses")
    void graveyardAdventureCastNamesItsPermission() {
        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(1).fromGraveyard(true).adventure(true)
                .castPermissionId("play-permission").build());

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castThroughPermission(eq(gameData), eq("play-permission"), cast.capture());
        cast.getValue().run();
        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1).targetIds(List.of())
                .costChoices(CastCostChoices.NONE).adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A land played from a graveyard names no cast permission, as it isn't cast")
    void graveyardLandPlayNamingAPermissionIsRefused() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(0)
                .fromGraveyard(true).castPermissionId("play-permission").build()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    /** A request naming the graveyard cast permission {@code castPermissionId}; every other field unset. */
    private static PlayCardRequest namingCastPermission(int cardIndex, Boolean flashback, String castPermissionId) {
        return PlayCardRequest.forCard(cardIndex).flashback(flashback).castPermissionId(castPermissionId)
                .build();
    }

    @Test
    @DisplayName("Flashback cast passes the payments keyed to its permission's and its own costs through as named")
    void flashbackPassesPermissionPaymentsAndChoices() {
        UUID targetId = UUID.randomUUID();
        UUID tapPayment = UUID.randomUUID();
        UUID permissionTap = UUID.randomUUID();
        CostPayment permissionDiscard = CostPayment.handCard(CostKey.permission(1), 5);

        PlayCardRequest request = PlayCardRequest.forCard(2).xValue(1).targetId(targetId).flashback(true)
                .chosenGraveyardType("CREATURE")
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapPayment)))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(4)))
                .pay(CostPayment.permanent(CostKey.permission(0), permissionTap)).pay(permissionDiscard)
                .pay(CostPayment.handCard(CostKey.additional(2), 3)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(2).xValue(1).targetId(targetId)
                .pay(CostPayment.graveyardCards(CostKey.additional(1),
                        List.of(4))).chosenGraveyardType(CardType.CREATURE)
                .pay(CostPayment.permanent(CostKey.permission(0), permissionTap)).pay(permissionDiscard)
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapPayment)))
                .pay(CostPayment.handCard(CostKey.additional(2), 3)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked graveyard cast routes with its kicker and repeated payments announced in its cost choices")
    void kickedGraveyardCastRoutesWithTheKickerAndRepeatedPayments() {
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).flashback(true).kicked(true)
                .repeatedAdditionalCosts(List.of("{1}{G}", "{1}{G}"))
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .costChoices(CastCostChoices.paying(true, List.of("{1}{G}", "{1}{G}")))
                .build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A graveyard cast announcing the life side of an \"[A] or [B]\" cost routes with that announcement")
    void graveyardCastRoutesWithTheAnnouncedLifeSide() {
        PlayCardRequest request = PlayCardRequest.forCard(0).flashback(true).announce(LIFE_SIDE).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(0).announce(LIFE_SIDE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile paying a repeatable cost routes with the payments as a hand cast names them")
    void exileCastPayingRepeatedCostsRoutesWithThePayments() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId)
                .repeatedAdditionalCosts(List.of("{1}")).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .repeatedAdditionalCosts(List.of("{1}")).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked graveyard cast routes with its kicker's and its repeated payments' keyed payments as named")
    void graveyardCastRoutesWithTheOptionalCostPaymentsAsNamed() {
        CostPayment kicker = CostPayment.permanent(CostKey.kicker(0), UUID.randomUUID());
        CostPayment repeated = CostPayment.of(CostKey.repeated(0), List.of(), List.of(1), List.of(3, 4));
        PlayCardRequest request = PlayCardRequest.forCard(0).flashback(true).kicked(true)
                .repeatedAdditionalCosts(List.of("{0}"))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 1, 2)))
                .pay(kicker).pay(repeated).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(0)
                .pay(kicker).pay(repeated)
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 1, 2)))
                .costChoices(CastCostChoices.paying(true, List.of("{0}")))
                .build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile naming its repeated payments' objects routes with their keyed payment as named")
    void exileCastNamingRepeatedPaymentObjectsRoutesWithThem() {
        UUID exileCardId = UUID.randomUUID();
        CostPayment repeated = CostPayment.handCards(CostKey.repeated(0), List.of(0));
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId)
                .repeatedAdditionalCosts(List.of("{1}")).pay(repeated).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .repeatedAdditionalCosts(List.of("{1}")).pay(repeated).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A land play from a graveyard routes to playGraveyardLand with the card and the face X selects")
    void graveyardLandPlayRoutesToItsOwnSpecialAction() {
        Card land = new Card();
        gameData.playerGraveyards.put(player.getId(), new ArrayList<>(List.of(new Card(), land)));

        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(1).fromGraveyard(true).xValue(1).build());

        verify(gameService).playGraveyardLand(gameData, player, land.getId(), 1);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A graveyard card cast naming a permanent's discard rather than its mana cost routes to playFlashbackSpell")
    void graveyardDiscardInsteadCastRoutesToTheGraveyardCast() {
        String discardId = HandAlternativeCost.Source.GRANTED_DISCARD.id();
        PlayCardRequest request = PlayCardRequest.forCard(1).fromGraveyard(true).alternativeCostId(discardId)
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), 0)).build();

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(discardId), cast.capture());
        gameData.announcedAlternativeCostId = discardId;
        cast.getValue().run();
        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1)
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), 0)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A graveyard cast naming an alternative cost other than a permanent's discard is refused")
    void graveyardCastNamingAnotherAlternativeCostIsRefused() {
        PlayCardRequest request = PlayCardRequest.forCard(1).fromGraveyard(true)
                .alternativeCostId(HandAlternativeCost.PRINTED_ID).build();

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from a graveyard routes with its cost choices")
    void graveyardAdventureCastRoutesWithItsCostChoices() {
        PlayCardRequest request = PlayCardRequest.forCard(1).fromGraveyard(true).kicked(true).adventure(true)
                .build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1).targetIds(List.of())
                .costChoices(CastCostChoices.paying(true, List.of())).adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand keeps its kicker, convoke, Phyrexian, delve, sacrifice and discard choices")
    void handAdventureCastKeepsEveryOtherAnnouncedChoice() {
        UUID target = UUID.randomUUID();
        UUID convoker = UUID.randomUUID();
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(1).targetId(target)
                .convokeCreatureIds(List.of(convoker)).phyrexianLifeCount(2).kicked(true).adventure(true)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0)))
                .pay(CostPayment.handCard(CostKey.additional(2), 3)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).targetId(target).adventure(true)
                .convokeCreatureIds(List.of(convoker)).phyrexianLifeCount(2)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0))).kicked(true)
                .pay(CostPayment.handCard(CostKey.additional(2), 3)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand that also asks for an alternative cost is cast as the Adventure forced onto it")
    void handAdventureCastNamingAlternateCostIsCastAsTheAdventure() {
        PlayCardRequest request = PlayCardRequest.forCard(1).adventure(true).alternateCost(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).forceAlternateCost(true).adventure(true)
                .build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from hand naming an alternative cost announces it around the Adventure cast")
    void handAdventureCastNamingAlternativeCostIsAnnounced() {
        PlayCardRequest request = PlayCardRequest.forCard(1).adventure(true).alternateCost(true)
                .alternativeCostId(HandAlternativeCost.Source.GRANTED_DISCARD.id()).build();

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.Source.GRANTED_DISCARD.id()),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).forceAlternateCost(true).adventure(true)
                .build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from exile naming an alternative cost announces it around the Adventure cast")
    void exileAdventureCastNamingAlternativeCostIsAnnounced() {
        UUID exiled = UUID.randomUUID();
        PlayCardRequest fromExile = PlayCardRequest.forCard(0).fromExileCardId(exiled)
                .adventure(true).alternativeCostId(HandAlternativeCost.Source.GRANTED_DISCARD.id()).build();

        dispatchService.dispatch(gameData, player, fromExile);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData),
                eq(HandAlternativeCost.Source.GRANTED_DISCARD.id()), cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exiled).adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from the top of a library naming an alternative cost announces it around the cast, forced onto it")
    void libraryTopCastNamingAlternativeCostIsAnnounced() {
        PlayCardRequest request = PlayCardRequest.forCard(0).fromLibraryTop(true).adventure(true).alternateCost(true)
                .alternativeCostId(HandAlternativeCost.Source.GRANTED_DISCARD.id()).build();

        dispatchService.dispatch(gameData, player, request);

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq(HandAlternativeCost.Source.GRANTED_DISCARD.id()),
                cast.capture());
        cast.getValue().run();
        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).forceAlternateCost(true)
                .adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A payment keyed to a cost of the spell reaches a hand cast as it is named")
    void keyedPaymentReachesHandCast() {
        CostPayment keyed = CostPayment.permanent(CostKey.kicker(0), UUID.randomUUID());

        dispatchService.dispatch(gameData, player, plainCast(1).withPayment(keyed));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).pay(keyed).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A payment keyed to a cost of the spell reaches a flashback cast as it is named")
    void keyedPaymentReachesFlashbackCast() {
        CostPayment keyed = CostPayment.handCard(CostKey.of(CostKey.Group.PERMISSION, 0), 2);

        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(3).flashback(true).pay(keyed).build());

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(3).pay(keyed).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A payment keyed to a cost of the spell reaches casts from the top of a library and from exile")
    void keyedPaymentReachesLibraryTopAndExileCasts() {
        UUID exiled = UUID.randomUUID();
        CostPayment keyed = CostPayment.graveyardCards(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1),
                List.of(0, 1));

        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(0).fromLibraryTop(true).pay(keyed).build());
        dispatchService.dispatch(gameData, player,
                PlayCardRequest.builder().fromExileCardId(exiled).pay(keyed).build());

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).pay(keyed).build());
        verify(gameService).playCardFromExile(gameData, player,
                CastRequest.forCard(exiled).cardIndex(-1).pay(keyed).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A route that carries no cost payments refuses a keyed one rather than dropping it")
    void keyedPaymentRefusedWhereNoPaymentsGo() {
        CostPayment keyed = CostPayment.permanent(CostKey.of(CostKey.Group.ADDITIONAL, 0), UUID.randomUUID());

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).morph(true).pay(keyed).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).foretell(true).pay(keyed).build()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A payment keyed to a cost of its permission reaches an Adventure cast from a graveyard")
    void keyedPaymentReachesGraveyardAdventureCast() {
        CostPayment keyed = CostPayment.graveyardCards(CostKey.permission(0), List.of(0, 1, 2));

        dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(1).fromGraveyard(true).adventure(true).pay(keyed).build());

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(1).targetIds(List.of())
                .costPayments(List.of(keyed)).costChoices(CastCostChoices.NONE).adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top routes to playCardFromLibraryTop")
    void fromLibraryTopRoutes() {
        PlayCardRequest request = PlayCardRequest.forCard(0).xValue(2).fromLibraryTop(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).xValue(2).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top naming a discard routes to playCardFromLibraryTop with the discarded card")
    void fromLibraryTopWithDiscardRoutesWithTheDiscard() {
        PlayCardRequest request = PlayCardRequest.forCard(0).fromLibraryTop(true)
                .pay(CostPayment.handCard(CostKey.additional(2), 1)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0)
                .pay(CostPayment.handCard(CostKey.additional(2), 1)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from library top naming tapped permanents and graveyard cards routes with them as a hand cast's payments")
    void fromLibraryTopWithCostObjectsRoutesWithTheCostChoices() {
        UUID tapped = UUID.randomUUID();
        UUID blighted = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromLibraryTop(true)
                .pay(CostPayment.permanent(CostKey.additional(0), blighted))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped)))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 2))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.additional(0), blighted))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped)))
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(0, 2))).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Adventure cast from library top routes to playCardFromLibraryTop as an Adventure")
    void adventureFromLibraryTopRoutes() {
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).targetId(targetId).fromLibraryTop(true)
                .adventure(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).targetId(targetId)
                .adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Adventure cast from exile routes to playCardFromExile as an Adventure")
    void adventureFromExileRoutes() {
        UUID exileCardId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).targetId(targetId).fromExileCardId(exileCardId)
                .adventure(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetId(targetId)
                .adventure(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("An Adventure cast from exile naming another source is refused")
    void adventureFromExileWithAnotherSourceIsRefused() {
        PlayCardRequest request = PlayCardRequest.forCard(0).fromGraveyard(true)
                .fromExileCardId(UUID.randomUUID()).adventure(true).build();

        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from a named library top routes to playCardFromLibraryTop with that library's owner")
    void fromNamedLibraryTopRoutesWithLibraryOwner() {
        UUID libraryOwnerId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromLibraryTop(true).libraryOwnerId(libraryOwnerId)
                .build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0)
                .libraryOwnerId(libraryOwnerId).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile naming a discard routes to playCardFromExile with the discarded card")
    void fromExileWithDiscardRoutesWithTheDiscard() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId)
                .pay(CostPayment.handCard(CostKey.additional(2), 2)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .pay(CostPayment.handCard(CostKey.additional(2), 2)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile naming exiled graveyard cards routes to playCardFromExile with them")
    void fromExileWithGraveyardExileRoutesWithTheCostChoices() {
        UUID exileCardId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId)
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(1, 3))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(1, 3))).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from library top routes with the kicker announced as a hand cast announces it")
    void kickedFromLibraryTopRoutesWithTheKicker() {
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).targetId(targetId).kicked(true)
                .fromLibraryTop(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).targetId(targetId)
                .kicked(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from library top with several targets routes with every target")
    void kickedFromLibraryTopWithSeveralTargetsRoutesWithTheTargets() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID sacrificed = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).targetIds(List.of(first, second)).kicked(true)
                .fromLibraryTop(true).pay(CostPayment.permanent(CostKey.additional(0), sacrificed)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0)
                .targetIds(List.of(first, second)).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(0), sacrificed)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from library top routes its permission's counters and sacrifice and its kicker's keyed payments")
    void libraryTopCastRoutesPermissionAndKickerPayments() {
        CostPayment permissionSacrifice = CostPayment.permanent(CostKey.permission(0), UUID.randomUUID());
        CostPayment counters = CostPayment.permanents(CostKey.permission(1), List.of(UUID.randomUUID()));
        CostPayment kicker = CostPayment.permanents(CostKey.kicker(0), List.of(UUID.randomUUID()));
        PlayCardRequest request = PlayCardRequest.forCard(0).fromLibraryTop(true).kicked(true).morph(true)
                .pay(counters).pay(permissionSacrifice).pay(kicker).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).kicked(true)
                .castFaceDown(true).pay(counters).pay(permissionSacrifice).pay(kicker).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A kicked cast from exile with several targets routes with the targets and the kicker")
    void kickedFromExileWithTargetsRoutesWithTargetsAndKicker() {
        UUID exileCardId = UUID.randomUUID();
        UUID landId = UUID.randomUUID();
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        PlayCardRequest request = PlayCardRequest.forCard(0).targetIds(targetIds).fromExileCardId(exileCardId)
                .kicked(true).pay(CostPayment.permanent(CostKey.additional(0), landId)).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetIds(targetIds)
                .kicked(true).pay(CostPayment.permanent(CostKey.additional(0), landId)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Cast from exile routes to playCardFromExile")
    void fromExileRoutes() {
        UUID exileCardId = UUID.randomUUID();
        UUID convokeCreatureId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).convokeCreatureIds(List.of(convokeCreatureId))
                .fromExileCardId(exileCardId).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .convokeCreatureIds(List.of(convokeCreatureId)).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A flashforward cast from exile naming no other cost routes as a flashforward cast with its target")
    void flashforwardCastFromExileRoutesAsFlashforward() {
        UUID exileCardId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).xValue(2).targetId(targetId)
                .fromExileCardId(exileCardId).alternateCost(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).xValue(2)
                .targetId(targetId).flashforwardCast(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A flashforward cast from exile naming convoke creatures and counters stays a flashforward cast")
    void flashforwardCastNamingOtherCostsStaysFlashforward() {
        UUID exileCardId = UUID.randomUUID();
        UUID convoker = UUID.randomUUID();
        UUID counterSource = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId).alternateCost(true)
                .convokeCreatureIds(List.of(convoker))
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .convokeCreatureIds(List.of(convoker))
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource)))
                .flashforwardCast(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile paying waterbend keeps every target it names")
    void waterbendCastFromExileKeepsEveryTarget() {
        UUID exileCardId = UUID.randomUUID();
        UUID tapped = UUID.randomUUID();
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId).waterbendPaid(true)
                .targetIds(targetIds)
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetIds(targetIds)
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped)))
                .waterbendPaid(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile paying waterbend routes with the permanents it taps and its waterbend answer")
    void exileCastPayingWaterbendRoutesWithItsPermanents() {
        UUID exileCardId = UUID.randomUUID();
        UUID tapped = UUID.randomUUID();
        UUID counterSource = UUID.randomUUID();
        PlayCardRequest request = PlayCardRequest.forCard(0).fromExileCardId(exileCardId).waterbendPaid(true)
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped)))
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource)))
                .pay(CostPayment.permanents(CostKey.additional(4), List.of(tapped)))
                .waterbendPaid(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A cast from exile with several targets and no cost choices routes with its targets")
    void exileCastWithTargetsRoutesWithThem() {
        UUID exileCardId = UUID.randomUUID();
        UUID counterSource = UUID.randomUUID();
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        PlayCardRequest request = PlayCardRequest.forCard(0).targetIds(targetIds).fromExileCardId(exileCardId)
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource))).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetIds(targetIds)
                .pay(CostPayment.permanents(CostKey.permission(0), List.of(counterSource))).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A prototyped cast is passed on from the hand, exile, the top of a library and a graveyard")
    void prototypedCastRoutesFromEveryZone() {
        UUID exileCardId = UUID.randomUUID();

        dispatchService.dispatch(gameData, player, PlayCardRequest.forCard(1).prototyped(true).build());
        dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).fromExileCardId(exileCardId).prototyped(true).build());
        dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).fromLibraryTop(true).prototyped(true).build());
        dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(2).flashback(true).prototyped(true).build());

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).prototyped(true).build());
        verify(gameService).playCardFromExile(gameData, player,
                CastRequest.forCard(exileCardId).prototyped(true).build());
        verify(gameService).playCardFromLibraryTop(gameData, player, CastRequest.forCard(0).prototyped(true).build());
        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(2).prototyped(true).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A prototyped cast that is also an Adventure or face down is refused")
    void prototypedCastRefusesAnotherFace() {
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).prototyped(true).adventure(true).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatch(gameData, player,
                PlayCardRequest.forCard(0).prototyped(true).morph(true).build()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun cast that says whether it is prototyped leaves every step open but its face")
    void beginCastNamingPrototypedClosesItsFace() {
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(1, null, null, null, null, null, null, null, null, null, null, null, null, true));
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(2, null, null, null, null, null, null, null, null, null, null, null, null, false));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).prototyped(true)
                .openSteps(EVERY_STEP_BUT_FACE).build());
        verify(gameService).playCard(gameData, player, CastRequest.forCard(2)
                .openSteps(EVERY_STEP_BUT_FACE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A graveyard cast face down is passed on, and can't be begun step by step")
    void faceDownChoicePassedThroughGraveyardCast() {
        PlayCardRequest request = PlayCardRequest.forCard(2).flashback(true).morph(true).build();

        dispatchService.dispatch(gameData, player, request);

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(2).castFaceDown(true).build());
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player, request))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    private static final Set<CastStep> EVERY_STEP = EnumSet.allOf(CastStep.class);
    private static final Set<CastStep> EVERY_STEP_BUT_FACE = EnumSet.complementOf(EnumSet.of(CastStep.FACE));

    @Test
    @DisplayName("A begun cast from hand routes to playCard with every step open, its face included")
    void beginCastFromHandOpensEveryStep() {
        dispatchService.beginCast(gameData, player, BeginCastRequest.fromHand(2));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(2).openSteps(EVERY_STEP).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun cast that names its Adventure leaves every step open but its face")
    void beginCastNamingTheAdventureClosesItsFace() {
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(1, null, null, null, null, null, null, null, null, null, true, null, null, null));

        verify(gameService).playCard(gameData, player, CastRequest.forCard(1).adventure(true)
                .openSteps(EVERY_STEP_BUT_FACE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun flashback cast routes to the graveyard cast with every step open but its face")
    void beginCastByFlashback() {
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(3, null, null, null, null, null, null, null, null, true, null, null, null, null));

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(3)
                .openSteps(EVERY_STEP_BUT_FACE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun Adventure cast from a graveyard routes to the graveyard cast as the Adventure, stepwise")
    void beginCastOfAGraveyardAdventure() {
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(0, null, true, null, null, null, null, null, null, null, true, null, null, null));

        verify(gameService).playFlashbackSpell(gameData, player, CastRequest.forCard(0).adventure(true)
                .openSteps(EVERY_STEP_BUT_FACE).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun cast from exile routes to the exile cast of that card with every step open")
    void beginCastFromExile() {
        UUID exileCardId = UUID.randomUUID();

        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(0, null, null, exileCardId, null, null, null, null, null, null, null, null, null, null));

        verify(gameService).playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).cardIndex(-1)
                .openSteps(EVERY_STEP).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun commander cast selects the command zone, then casts with every step open")
    void beginCastFromCommandZone() {
        UUID commandCardId = UUID.randomUUID();

        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(0, null, null, null, null, null, commandCardId, null, null, null, null, null,
                        null, null));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castCommander(eq(gameData), eq(player), eq(commandCardId), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).openSteps(EVERY_STEP).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A begun cast naming an alternative cost announces it, then casts with every step open")
    void beginCastNamingAnAlternativeCost() {
        dispatchService.beginCast(gameData, player,
                new BeginCastRequest(0, null, null, null, null, null, null, "printed", null, null, null, null, null, null));

        ArgumentCaptor<Runnable> cast = ArgumentCaptor.forClass(Runnable.class);
        verify(gameService).castForAlternativeCost(eq(gameData), eq("printed"), cast.capture());
        cast.getValue().run();
        verify(gameService).playCard(gameData, player, CastRequest.forCard(0).openSteps(EVERY_STEP).build());
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Foretelling can't be begun step by step")
    void stepwiseForetellIsRefused() {
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player,
                PlayCardRequest.forCard(0).foretell(true).build())).isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("Plotting can't be begun step by step")
    void stepwisePlotIsRefused() {
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player,
                PlayCardRequest.forCard(0).plot(true).build())).isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A face-down cast can't be begun step by step, from hand, the top of a library or exile")
    void stepwiseMorphIsRefused() {
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player,
                PlayCardRequest.forCard(0).morph(true).build())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player,
                PlayCardRequest.forCard(0).morph(true).fromLibraryTop(true).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> dispatchService.dispatchStepwise(gameData, player,
                PlayCardRequest.forCard(0).morph(true).fromExileCardId(UUID.randomUUID()).build()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }

    @Test
    @DisplayName("A land played from a graveyard can't be begun step by step")
    void stepwiseGraveyardLandIsRefused() {
        assertThatThrownBy(() -> dispatchService.beginCast(gameData, player,
                new BeginCastRequest(0, null, true, null, null, null, null, null, null, null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoMoreInteractions(gameService);
    }
}
