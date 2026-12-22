package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherTheorist.class, Forest.class})
class AetherTheoristTest extends BaseCardTest {

    @Test
    @DisplayName("The enters trigger uses the stack and adds three energy to what its controller already has")
    void entersTriggerAddsToExistingEnergyOfItsControllerOnly() {
        gd.playerEnergyCounters.put(player1.getId(), 2);
        gd.playerEnergyCounters.put(player2.getId(), 1);
        harness.castFromHand(player1, new AetherTheorist(), "{1}{U}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's energy can't pay for the scry ability")
    void cannotPayWithOpponentsEnergy() {
        Permanent theorist = addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player2.getId(), 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(theorist.isTapped()).isFalse();
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The scry ability still resolves after Aether Theorist has left the battlefield")
    void scryResolvesAfterTheoristLeaves() {
        addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        Forest top = new Forest();
        harness.setLibrary(player1, List.of(top, new Forest()));

        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).containsExactly(top);
    }

    @Test
    @DisplayName("Its controller gets three energy counters when it enters")
    void entersWithThreeEnergyCounters() {
        harness.castFromHand(player1, new AetherTheorist(), "{1}{U}");
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Tapping and paying one energy scries 1")
    void paysEnergyAndTapsToScryOne() {
        Permanent theorist = addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 3);
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        GameData gameData = harness.getGameData();
        assertThat(gameData.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(theorist.isTapped()).isTrue();
        assertThat(gameData.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(1);
    }

    @Test
    @DisplayName("The scry ability can't be activated without energy")
    void cannotActivateWithoutEnergy() {
        addCreatureReady(player1, new AetherTheorist());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one energy counter");
    }

    @Test
    @DisplayName("The last energy is paid on activation and the scried card can go to the bottom")
    void energyIsPaidBeforeResolutionAndLastEnergyCanBeSpent() {
        Permanent theorist = addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        Forest top = new Forest();
        Forest next = new Forest();
        harness.setLibrary(player1, List.of(top, next));

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(theorist.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top, next);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).containsExactly(top);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(), List.of(0)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(next, top);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The scried card can stay on top of the library")
    void canKeepTheTopCardWhenScrying() {
        addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        Forest top = new Forest();
        Forest next = new Forest();
        harness.setLibrary(player1, List.of(top, next));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top, next);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The scry ability can be activated and resolves with an empty library")
    void canScryWithAnEmptyLibrary() {
        Permanent theorist = addCreatureReady(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        harness.setLibrary(player1, List.of());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(theorist.isTapped()).isTrue();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The scry ability can't be activated while Aether Theorist is summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new AetherTheorist());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The scry ability can't be activated while Aether Theorist is tapped")
    void cannotActivateWhileTapped() {
        Permanent theorist = addCreatureReady(player1, new AetherTheorist());
        theorist.tap();
        gd.playerEnergyCounters.put(player1.getId(), 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }
}
