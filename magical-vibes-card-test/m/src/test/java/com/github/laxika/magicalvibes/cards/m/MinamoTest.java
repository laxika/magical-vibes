package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Minamo.class, DarkRitual.class, Forest.class, Opt.class})
class MinamoTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Minamo(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("The player who casts a spell may draw a card")
    void spellCasterMayDraw() {
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new DarkRitual(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Chaos lets each player in APNAP order choose a blue card from their graveyard to return")
    void chaosLetsEachPlayerReturnABlueCard() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setGraveyard(player1, List.of(new Opt(), new Forest()));
        harness.setGraveyard(player2, List.of(new Opt()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(offeredTo()).isEqualTo(player1.getId());
        assertThat(offered()).singleElement().isInstanceOf(Opt.class);
        chooseOfferedCards(player1, 0);

        assertThat(offeredTo()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        chooseOfferedCards(player2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()).getFirst()).isInstanceOf(Forest.class);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId()).getFirst()).isInstanceOf(Opt.class);
    }

    @Test
    @DisplayName("A player with several blue cards returns only the one they choose")
    void choosesAmongMultipleBlueCards() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new Opt(), new Opt()));
        harness.setGraveyard(player2, List.of(new Opt()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        assertThat(offered()).hasSize(2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).maxCount())
                .isEqualTo(1);
        chooseOfferedCards(player1, 0);
        assertThat(offeredTo()).isEqualTo(player2.getId());
        chooseOfferedCards(player2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The player who casts a spell may decline to draw")
    void spellCasterCanDeclineToDraw() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A player without a blue card in their graveyard isn't asked")
    void chaosSkipsPlayerWithoutBlueCardsAndReturnsOpponentsCard() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setGraveyard(player1, List.of(new Forest(), new DarkRitual()));
        harness.setGraveyard(player2, List.of(new Opt(), new Forest()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(offeredTo()).isEqualTo(player2.getId());
        chooseOfferedCards(player2, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).singleElement().isInstanceOf(Opt.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).singleElement().isInstanceOf(Forest.class);
    }

    /** The player the card choice is offered to. */
    private java.util.UUID offeredTo() {
        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        return choice.playerId();
    }

    /** The cards the card choice offers. */
    private List<com.github.laxika.magicalvibes.model.Card> offered() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards();
    }
}
