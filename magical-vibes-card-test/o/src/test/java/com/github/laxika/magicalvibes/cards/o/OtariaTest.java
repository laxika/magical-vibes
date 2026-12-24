package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Otaria.class, Divination.class, Forest.class, Shock.class, ThinkTwice.class})
class OtariaTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Otaria(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    void givesAllPlayersInstantAndSorceryCardsFlashbackForTheirManaCosts() {
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveFlashback(player2, 0, player1.getId());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(shock);
    }

    @Test
    void doesNotGiveLandsFlashback() {
        harness.setGraveyard(player2, List.of(new Forest()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castFlashback(player2, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void givesSorceriesFlashbackForTheirPrintedManaCosts() {
        Divination divination = new Divination();
        harness.setHand(player2, List.of());
        harness.setGraveyard(player2, List.of(divination));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castFlashback(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(divination);
    }

    @Test
    void chaosGivesThePlanarControllerAnExtraTurn() {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    void allowsTheGrantedCostWhenThePrintedFlashbackCostCannotBePaid() {
        ThinkTwice thinkTwice = new ThinkTwice();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setGraveyard(player1, List.of(thinkTwice));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFromGraveyardThrough("static-flashback",
                () -> harness.castFlashback(player1, 0));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(thinkTwice);
    }

    @Test
    void stopsGrantingFlashbackWhenOtariaIsNoLongerFaceUp() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        gd.planechase.faceUp.clear();

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shock);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    void spellAlreadyCastWithFlashbackStillResolvesAndIsExiledAfterOtariaLeaves() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFlashback(player1, 0, player2.getId());
        gd.planechase.faceUp.clear();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
    }

    @Test
    void chaosTriggerKeepsItsControllerAfterOtariaLeaves() {
        harness.inMutationScope(() -> planar.chaos(gd));
        gd.planechase.faceUp.clear();
        gd.planechase.controllerId = player2.getId();
        harness.passBothPriorities();

        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    void repeatedChaosGrantsMultipleExtraTurns() {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId(), player1.getId());
    }
}
