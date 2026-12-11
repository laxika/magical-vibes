package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.s.SigardaHostOfHerons;
import com.github.laxika.magicalvibes.cards.z.ZulaportCutthroat;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MakeAnExample.class, GrizzlyBears.class, GiantSpider.class, ZulaportCutthroat.class})
class MakeAnExampleTest extends BaseCardTest {

    @Test
    @CardUsed({GravebaneZombie.class, KalitasTraitorOfGhet.class})
    @FailOnLegacyDepartureFallback
    @DisplayName("The chosen pile's death replacements are asked before any of it is sacrificed")
    void chosenPileAsksTheDeathReplacementBeforeAnyOfItIsSacrificed() {
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent gravebane = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(gravebane.getId(), bears.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player2, "Gravebane Zombie");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.handleListChoice(player2, "Kalitas, Traitor of Ghet");

        harness.assertNotOnBattlefield(player2, "Gravebane Zombie");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(gravebane.getCard().getId(), bears.getCard().getId());
        harness.assertInGraveyard(player1, "Make an Example");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The opponent separates their creatures and the controller chooses the pile they sacrifice")
    void controllerChoosesPileForOpponentToSacrifice() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());

        cast();

        PendingInteraction.MultiPermanentChoice separation =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(separation.playerId()).isEqualTo(player2.getId());
        assertThat(separation.validIds()).containsExactlyInAnyOrder(bears.getId(), spider.getId());

        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Choosing Pile 2 sacrifices the creatures left out of Pile 1")
    void choosingSecondPileSacrificesTheUnselectedCreatures() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId()));
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Choosing an empty Pile 1 sacrifices nothing")
    void choosingEmptyFirstPileLeavesOpponentCreaturesAlive() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Make an Example");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Choosing a Pile 2 of every creature sacrifices only the opponent's creatures")
    void choosingNonemptySecondPileSacrificesAllOpponentCreaturesOnly() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Giant Spider");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing an empty Pile 2 sacrifices nothing")
    void choosingEmptySecondPileLeavesOpponentCreaturesAlive() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId()));
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An opponent with no creatures separates nothing and nothing is asked")
    void opponentWithNoCreaturesRequiresNoPileChoice() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        cast();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Make an Example");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The creatures of the chosen pile are sacrificed at once and see each other die")
    void creaturesInChosenPileSeeEachOthersSimultaneousDeaths() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new ZulaportCutthroat());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ZulaportCutthroat());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(first.getId(), second.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        for (int i = 0; i < 4 && !gd.stack.isEmpty(); i++) {
            harness.passBothPriorities();
        }
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("Every opponent separates, then the controller chooses, then the chosen piles are sacrificed at once (CR 608.2e)")
    void opponentsSeparateThenControllerChoosesThenAllSacrifice() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent secondBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());
        Permanent thirdBears = harness.addToBattlefieldAndReturn(player3, new GrizzlyBears());
        harness.addToBattlefield(player3, new GiantSpider());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(secondBears.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMultiplePermanentsChosen(player3, List.of(thirdBears.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player3, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
        harness.assertOnBattlefield(player3, "Giant Spider");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player3, "Grizzly Bears");
    }

    @Test
    @CardUsed(SigardaHostOfHerons.class)
    @DisplayName("An opponent whom opponents' spells can't make sacrifice keeps the chosen pile")
    void opponentWhoCantBeMadeToSacrificeKeepsTheChosenPile() {
        Permanent sigarda = harness.addToBattlefieldAndReturn(player2, new SigardaHostOfHerons());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast();
        harness.handleMultiplePermanentsChosen(player2, List.of(sigarda.getId(), bears.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player2, "Sigarda, Host of Herons");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void cast() {
        harness.setHand(player1, List.of(new MakeAnExample()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
    }
}
