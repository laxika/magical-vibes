package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BurnishedHart;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SadisticShellGame.class, BurnishedHart.class, SolRing.class})
class SadisticShellGameTest extends BaseCardTest {

    @Test
    @DisplayName("The next opponent chooses first, then you, each among creatures you don't control, then both die")
    void startsWithNextOpponentAndDestroysOneChosenCreaturePerPlayer() {
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new BurnishedHart());
        Permanent player1Artifact = harness.addToBattlefieldAndReturn(player1, new SolRing());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        Permanent otherPlayer2Creature = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        Permanent player2Artifact = harness.addToBattlefieldAndReturn(player2, new SolRing());

        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player2.getId());
        assertThat(firstChoice.validPermanentIds()).containsExactlyInAnyOrder(
                player2Creature.getId(), otherPlayer2Creature.getId());

        harness.handlePermanentChosen(player2, player2Creature.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(player2Creature, otherPlayer2Creature);

        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player1.getId());
        assertThat(secondChoice.validPermanentIds()).containsExactlyInAnyOrder(
                player2Creature.getId(), otherPlayer2Creature.getId());

        harness.handlePermanentChosen(player1, otherPlayer2Creature.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(player1Creature, player1Artifact);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(player2Artifact);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(player1Creature.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(
                player2Creature.getCard(), otherPlayer2Creature.getCard());
    }

    @Test
    @DisplayName("Both players choose the one creature you don't control, unasked, and it is destroyed")
    void bothPlayersChooseTheOnlyCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(creature.getCard());
    }

    @Test
    @DisplayName("A player can choose a creature another player already chose")
    void bothPlayersCanChooseTheSameCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        harness.handlePermanentChosen(player2, creature.getId());
        harness.handlePermanentChosen(player1, creature.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(other);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(creature.getCard());
    }

    @Test
    @DisplayName("A player who can choose a creature must choose one")
    void cannotDeclineWhenACreatureCanBeChosen() {
        harness.addToBattlefield(player1, new BurnishedHart());
        harness.addToBattlefield(player2, new BurnishedHart());
        harness.addToBattlefield(player2, new BurnishedHart());
        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player2, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Nothing is chosen or destroyed when only the caster controls creatures")
    void resolvesWithoutChoicesWhenOnlyTheCasterControlsCreatures() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BurnishedHart());
        harness.addToBattlefield(player2, new SolRing());
        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(creature);
        harness.assertOnBattlefield(player2, "Sol Ring");
    }

    @Test
    @DisplayName("Resolves without a choice when neither player controls a creature")
    void resolvesWithoutChoicesWhenNeitherPlayerControlsCreatures() {
        harness.addToBattlefield(player1, new SolRing());
        harness.addToBattlefield(player2, new SolRing());
        harness.castFromHand(player1, new SadisticShellGame(), "{4}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Sol Ring");
        harness.assertOnBattlefield(player2, "Sol Ring");
    }
}
