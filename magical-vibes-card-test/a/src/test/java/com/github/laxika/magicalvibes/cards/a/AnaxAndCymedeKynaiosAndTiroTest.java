package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DauntlessOnslaught;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnaxAndCymedeKynaiosAndTiro.class, Shock.class, Forest.class, GrizzlyBears.class,
        DauntlessOnslaught.class, Murder.class})
class AnaxAndCymedeKynaiosAndTiroTest extends BaseCardTest {

    @Test
    @DisplayName("Lands enter only after every player chose, and an opponent who declined draws a card")
    void drawsAndPutsChosenLandsTogetherThenDrawsForDecliningOpponents() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Forest playerLand = new Forest();
        Forest opponentLand = new Forest();
        GrizzlyBears playerDraw = new GrizzlyBears();
        GrizzlyBears opponentDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new Shock(), playerLand));
        harness.setHand(player2, List.of(opponentLand));
        harness.setLibrary(player1, List.of(playerDraw));
        harness.setLibrary(player2, List.of(opponentDraw));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());

        PendingInteraction.MultiGraveyardChoice firstChoice =
                gd.interaction.activeInteraction(
                        PendingInteraction.MultiGraveyardChoice.class);
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(playerLand.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(
                permanent -> permanent.getCard().getId().equals(playerLand.getId()));

        harness.handleMultipleCardsChosen(player2, List.of());

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Forest");
    }

    @Test
    @DisplayName("An opponent who puts a land onto the battlefield doesn't draw a card")
    void opponentWhoPutsALandDoesNotDraw() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Forest opponentLand = new Forest();
        GrizzlyBears opponentDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new Shock()));
        harness.setHand(player2, List.of(opponentLand));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(opponentDraw));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.handleMultipleCardsChosen(player2, List.of(opponentLand.getId()));

        harness.assertOnBattlefield(player2, "Forest");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The controller may decline to put a land onto the battlefield and gets no second draw")
    void decliningControllerKeepsLandAndDrawsOnlyOnce() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Forest playerLand = new Forest();
        Forest opponentLand = new Forest();
        GrizzlyBears firstDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new Shock(), playerLand));
        harness.setHand(player2, List.of(opponentLand));
        harness.setLibrary(player1, List.of(firstDraw, new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.handleMultipleCardsChosen(player2, List.of(opponentLand.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(playerLand, firstDraw);
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A land drawn by the ability can be put onto the battlefield, and an opponent with no land draws")
    void drawnLandCanBePutOntoBattlefieldAndLandlessOpponentDraws() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Forest drawnLand = new Forest();
        harness.setHand(player1, List.of(new Shock()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(drawnLand));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.handleMultipleCardsChosen(player1, List.of(drawnLand.getId()));

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertNotInHand(player1, "Forest");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("With no lands in any hand, the controller and the opponent each draw exactly one card")
    void controllerWithoutLandDrawsOnlyOnceWhileLandlessOpponentDraws() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        harness.setHand(player1, List.of(new Shock()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player1, "Forest");
        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Forest");
    }

    @Test
    @DisplayName("A spell with several targets including this creature triggers heroic only once")
    void multiTargetSpellTriggersHeroicOnce() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        GrizzlyBears playerDraw = new GrizzlyBears();
        GrizzlyBears opponentDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(playerDraw, new GrizzlyBears()));
        harness.setLibrary(player2, List.of(opponentDraw, new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0, List.of(other.getId(), source.getId()));
        harness.assertNotInGraveyard(player1, "Dauntless Onslaught");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Dauntless Onslaught");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(playerDraw);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentDraw);
    }

    @Test
    @DisplayName("Heroic still resolves in full after its source is destroyed in response")
    void heroicResolvesAfterSourceDies() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        Forest playerLand = new Forest();
        GrizzlyBears playerDraw = new GrizzlyBears();
        GrizzlyBears opponentDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new Shock(), playerLand));
        harness.setHand(player2, List.of(new Murder()));
        harness.setLibrary(player1, List.of(playerDraw));
        harness.setLibrary(player2, List.of(opponentDraw));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.castInstant(player1, 0, source.getId());
        harness.castAndResolveInstant(player2, 0, source.getId());
        harness.assertInGraveyard(player1, "Anax and Cymede & Kynaios and Tiro");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(playerLand.getId()));

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(playerDraw);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentDraw);
    }

    @Test
    @DisplayName("A spell targeting only another creature doesn't trigger heroic")
    void targetingAnotherPermanentDoesNotTriggerHeroic() {
        harness.addToBattlefield(player1, new AnaxAndCymedeKynaiosAndTiro());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, other.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotInHand(player1, "Forest");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent's spell targeting this creature doesn't trigger heroic")
    void opponentsSpellTargetingSourceDoesNotTriggerHeroic() {
        Permanent source = harness.addToBattlefieldAndReturn(player1,
                new AnaxAndCymedeKynaiosAndTiro());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.passPriority(player1);

        harness.castAndResolveInstant(player2, 0, source.getId());

        harness.assertInGraveyard(player2, "Shock");
        harness.assertNotInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }
}
