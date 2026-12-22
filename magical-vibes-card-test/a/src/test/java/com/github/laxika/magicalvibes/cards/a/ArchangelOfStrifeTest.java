package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RiseOfTheDarkRealms;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchangelOfStrife.class, ActOfTreason.class, Clone.class, GrizzlyBears.class, RiseOfTheDarkRealms.class})
class ArchangelOfStrifeTest extends BaseCardTest {

    @Test
    @DisplayName("Each player chooses as it enters and their creatures get the matching boost")
    void eachPlayerChoosesAndTheirCreaturesGetTheMatchingBoost() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArchangelOfStrife(), "{5}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, "War");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Peace");

        Permanent archangel = findPermanent(player1, "Archangel of Strife");
        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponentBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentBear)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(6);
    }

    @Test
    @DisplayName("Both players can choose war, and creatures entering later get the boost")
    void bothPlayersCanChooseWar() {
        Permanent archangel = harness.enterBattlefieldAndReturn(player1, new ArchangelOfStrife());
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "War");

        Permanent opponentBear = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, opponentBear)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, opponentBear)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Both players can choose peace, and creatures entering later get the boost")
    void bothPlayersCanChoosePeace() {
        Permanent archangel = harness.enterBattlefieldAndReturn(player1, new ArchangelOfStrife());
        harness.handleListChoice(player1, "Peace");
        harness.handleListChoice(player2, "Peace");

        Permanent opponentBear = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(9);
        assertThat(gqs.getEffectivePower(gd, opponentBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentBear)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Two Archangels keep separate choices, and a boost ends when its Archangel leaves")
    void multipleArchangelsKeepIndependentChoicesAndBoostsEndWhenTheyLeave() {
        Permanent first = harness.enterBattlefieldAndReturn(player1, new ArchangelOfStrife());
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "Peace");

        Permanent second = harness.enterBattlefieldAndReturn(player2, new ArchangelOfStrife());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, "Peace");
        harness.handleListChoice(player2, "War");

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(9);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(9);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, first));

        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(6);
    }

    @Test
    @DisplayName("The active player chooses first even when the other player controls the Archangel")
    void activePlayerChoosesFirstEvenWhenTheOtherPlayerControlsTheArchangel() {
        harness.forceActivePlayer(player2);
        Permanent archangel = harness.enterBattlefieldAndReturn(player1, new ArchangelOfStrife());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "War");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, "Peace");

        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(9);
    }

    @Test
    @DisplayName("An Archangel that returns to the battlefield asks for new choices")
    void returningArchangelRequiresNewChoices() {
        harness.setHand(player1, List.of());
        Permanent archangel = harness.enterBattlefieldAndReturn(player1, new ArchangelOfStrife());
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "Peace");
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, archangel));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Peace");
        harness.handleListChoice(player2, "War");

        Permanent returned = findPermanent(player1, "Archangel of Strife");
        assertThat(returned.getId()).isNotEqualTo(archangel.getId());
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(9);
    }

    @Test
    @DisplayName("A stolen Archangel gets its new controller's boost while each player keeps their own choice")
    void stolenArchangelUsesItsNewControllersChoice() {
        Permanent archangel = harness.enterBattlefieldAndReturn(player2, new ArchangelOfStrife());
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "Peace");
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(9);

        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, archangel.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(archangel);
        assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponentBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentBear)).isEqualTo(5);
    }

    @Test
    @DisplayName("A Clone entering as a copy asks each player for a choice of its own")
    void cloneOfArchangelAsksForItsOwnChoices() {
        Permanent original = harness.enterBattlefieldAndReturn(player2, new ArchangelOfStrife());
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "Peace");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        harness.handleListChoice(player1, "Peace");
        harness.handleListChoice(player2, "War");

        Permanent copy = findPermanent(player1, "Archangel of Strife");
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(9);
        assertThat(gqs.getEffectivePower(gd, original)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, original)).isEqualTo(9);
    }

    @Test
    @DisplayName("Two Archangels entering at the same time each ask every player for a choice")
    void simultaneouslyEnteringArchangelsEachAskEveryPlayer() {
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new ArchangelOfStrife(), new ArchangelOfStrife()));

        harness.castFromHand(player1, new RiseOfTheDarkRealms(), "{7}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "War");
        harness.handleListChoice(player1, "War");
        harness.handleListChoice(player2, "Peace");

        assertThat(findPermanents(player1, "Archangel of Strife")).hasSize(2).allSatisfy(archangel -> {
            assertThat(gqs.getEffectivePower(gd, archangel)).isEqualTo(12);
            assertThat(gqs.getEffectiveToughness(gd, archangel)).isEqualTo(6);
        });
        assertThat(gqs.getEffectivePower(gd, opponentBear)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, opponentBear)).isEqualTo(5);
    }
}
