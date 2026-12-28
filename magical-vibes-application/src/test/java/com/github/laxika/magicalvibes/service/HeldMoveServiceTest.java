package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KarnLiberated;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.m.Megrim;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.cards.w.WildMongrel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.KarnRestartGameEffect;
import com.github.laxika.magicalvibes.model.replacement.HeldMove;
import com.github.laxika.magicalvibes.service.effect.normalfx.KarnRestartGameEffectHandler;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GrizzlyBears.class, KarnLiberated.class, LeylineOfTheVoid.class, Megrim.class, MindRot.class,
        SerraAngel.class, WheelOfSunAndMoon.class, WildMongrel.class})
class HeldMoveServiceTest extends BaseCardTest {

    private static final String TO_LIBRARY = "Put it on the bottom of its owner's library";
    private static final String EXILE = "Exile it";

    private final Card bears = new GrizzlyBears();
    private final Card angel = new SerraAngel();

    @BeforeEach
    void setUpReplacements() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        harness.addToBattlefieldAndReturn(player1, new WheelOfSunAndMoon()).setAttachedTo(player2.getId());
    }

    private void discardBothToMindRot() {
        harness.setHand(player2, List.of(bears, angel));
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player2, 0);
        }
    }

    @Test
    @DisplayName("Each discarded card's owner chooses where it goes, and the cards arrive together")
    void eachCardIsChosenFor() {
        discardBothToMindRot();

        assertThat(harness.promptText(player2)).contains("Grizzly Bears");
        assertThat(harness.optionLabels(player2)).containsExactly(TO_LIBRARY, EXILE,
                TO_LIBRARY + ", and the card after it", EXILE + ", and the card after it");
        harness.handleListChoice(player2, TO_LIBRARY);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(bears);
        assertThat(harness.promptText(player2)).contains("Serra Angel");
        harness.handleListChoice(player2, EXILE);

        assertThat(gd.heldMoves).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).last().isEqualTo(bears);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(angel);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Mind Rot");
    }

    @Test
    @DisplayName("One answer can settle the alike cards after it, whose owner then orders the ones put on the bottom")
    void oneAnswerForAlikeCards() {
        discardBothToMindRot();

        harness.handleListChoice(player2, TO_LIBRARY + ", and the card after it");

        assertThat(gd.heldMoves).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
    }

    @Test
    @DisplayName("Milled cards are chosen for one by one and none counts as put into the graveyard")
    void milledCards() {
        harness.setLibrary(player2, List.of(bears, angel, new GrizzlyBears()));
        harness.inMutationScope(() -> assertThat(GameTestEngineContext.get().getBean(GraveyardService.class)
                .resolveMillPlayer(gd, player2.getId(), 2)).isEmpty());
        harness.runStateBasedActions();

        harness.handleListChoice(player2, EXILE);
        harness.handleListChoice(player2, TO_LIBRARY);

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2).last().isEqualTo(angel);
    }

    @Test
    @DisplayName("Nobody gets priority, no creature dies and no trigger is put on the stack while a card is held")
    void nothingHappensWhileACardIsHeld() {
        harness.addToBattlefield(player1, new Megrim());
        Permanent doomed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        doomed.setMarkedDamage(2);
        gd.playerHands.get(player2.getId()).clear();
        harness.setHand(player2, List.of(bears));
        harness.setHand(player1, List.of(new MindRot()));
        harness.inMutationScope(() -> {
            gd.playerHands.get(player2.getId()).clear();
            GameTestEngineContext.get().getBean(GraveyardService.class).discardCard(gd, player2.getId(), bears, false);
        });
        harness.runStateBasedActions();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(doomed);
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> gs.passPriority(gd, player1)).isInstanceOf(IllegalStateException.class);

        harness.handleListChoice(player2, EXILE);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(doomed);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A trigger on the discard targets and resolves only once the cards have arrived")
    void discardTriggersFollowTheArrival() {
        harness.addToBattlefield(player1, new Megrim());
        discardBothToMindRot();
        assertThatThrownBy(() -> gs.passPriority(gd, player1)).isInstanceOf(IllegalStateException.class);
        harness.handleListChoice(player2, EXILE);
        assertThatThrownBy(() -> gs.passPriority(gd, player1)).isInstanceOf(IllegalStateException.class);
        harness.handleListChoice(player2, EXILE);
        harness.assertLife(player2, 20);
        resolveAllTriggers();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A card discarded as a cost is chosen for before anybody gets priority with the ability on the stack")
    void discardedAsACost() {
        addCreatureReady(player2, new WildMongrel());
        harness.setHand(player2, List.of(bears));
        harness.forceActivePlayer(player2);
        harness.ensurePriority(player2);

        harness.activateAbility(player2, 0, null, null);
        harness.handleCardChosen(player2, 0);

        assertThat(harness.optionLabels(player2)).containsExactly(TO_LIBRARY, EXILE);
        harness.handleListChoice(player2, TO_LIBRARY);
        assertThat(gd.playerDecks.get(player2.getId())).last().isEqualTo(bears);
        assertThat(gd.heldMoves).isEmpty();
    }

    @Test
    @DisplayName("A simulation copy holds the same cards and answers for itself")
    void simulationCopyKeepsHeldCards() {
        discardBothToMindRot();

        GameData copy = gd.simulationCopy();

        assertThat(copy.heldMoves).extracting(HeldMove::card).containsExactly(bears, angel);
        copy.heldMoves.clear();
        assertThat(gd.heldMoves).hasSize(2);
    }

    @Test
    @DisplayName("A player can concede while a card is held")
    void concedingWhileACardIsHeld() {
        discardBothToMindRot();

        gs.surrender(gd, player2);

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A held card belongs to its owner's library in a restarted game, and to them after a subgame")
    void heldCardsAreNotLost() {
        discardBothToMindRot();
        SubgameService subgames = GameTestEngineContext.get().getBean(SubgameService.class);
        assertThat(PhysicalCards.collect(gd)).containsKeys(bears.getId(), angel.getId());

        var karn = TestStackDoor.triggered(new KarnLiberated(), player1.getId(), "Restart", List.of());
        harness.inMutationScope(() -> {
            gd.interaction.clearAwaitingInput();
            GameTestEngineContext.get().getBean(KarnRestartGameEffectHandler.class)
                    .resolve(gd, karn, new KarnRestartGameEffect());
        });

        assertThat(gd.heldMoves).isEmpty();
        List<Card> cards = new java.util.ArrayList<>(gd.playerDecks.get(player2.getId()));
        cards.addAll(gd.playerHands.get(player2.getId()));
        assertThat(cards).contains(bears, angel);
    }
}
