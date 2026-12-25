package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ZukoConflicted.class, Forest.class})
class ZukoConflictedTest extends BaseCardTest {

    @Test
    void drawsACardAsChosenMode() {
        harness.setLibrary(player1, List.of(new Forest()));
        int handSize = gd.playerHands.get(player1.getId()).size();
        addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, "Draw a card");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize + 1);
    }

    @Test
    void putsACounterOnItselfAsChosenMode() {
        Permanent zuko = addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, "Put a +1/+1 counter on Zuko");
        harness.passBothPriorities();

        assertThat(zuko.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void addsRedManaAsChosenMode() {
        addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, "Add {R}");
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    void returnsUnderAnOpponentsControlAsChosenMode() {
        addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1,
                "Exile Zuko, then return him to the battlefield under an opponent's control");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof ZukoConflicted);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof ZukoConflicted);
    }

    @Test
    void chosenModeIsNotOfferedAgain() {
        addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, "Add {R}");
        harness.passBothPriorities();

        advanceToPrecombatMain(player1);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).doesNotContain("Add {R}");
        assertThat(choice.options()).contains("Draw a card");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Draw a card",
            "Put a +1/+1 counter on Zuko",
            "Add {R}",
            "Exile Zuko, then return him to the battlefield under an opponent's control"
    })
    void losesTwoLifeWhenAnyChosenModeResolves(String mode) {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest()));
        addZuko(player1);

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, mode);
        harness.assertLife(player1, 20);
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    void returningUnderOpponentControlResetsModesAndRemovesCounters() {
        Permanent original = addZuko(player1);
        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1, "Put a +1/+1 counter on Zuko");
        harness.passBothPriorities();

        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1,
                "Exile Zuko, then return him to the battlefield under an opponent's control");
        harness.passBothPriorities();

        Permanent returned = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof ZukoConflicted)
                .findFirst().orElseThrow();
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        advanceToPrecombatMain(player2);
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Draw a card", "Put a +1/+1 counter on Zuko", "Add {R}",
                "Exile Zuko, then return him to the battlefield under an opponent's control");
        harness.handleListChoice(player2, "Put a +1/+1 counter on Zuko");
        harness.passBothPriorities();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent addZuko(Player player) {
        return harness.addToBattlefieldAndReturn(player, new ZukoConflicted());
    }

    private void advanceToPrecombatMain(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.DRAW);
        harness.passUntil(player, TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("With two opponents, he returns under the control of the one chosen, then the life is lost")
    void controllerChoosesTheOpponent() {
        Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player1, 20);
        addZuko(player1);
        advanceToPrecombatMain(player1);
        harness.handleListChoice(player1,
                "Exile Zuko, then return him to the battlefield under an opponent's control");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validPlayerIds()).containsExactly(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        harness.assertOnBattlefield(player3, "Zuko, Conflicted");
        harness.assertNotOnBattlefield(player1, "Zuko, Conflicted");
        harness.assertLife(player1, 18);
    }
}
