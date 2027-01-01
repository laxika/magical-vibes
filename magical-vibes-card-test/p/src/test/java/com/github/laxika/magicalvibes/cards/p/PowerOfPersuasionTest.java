package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.h.HillGiantHerdgorger;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PowerOfPersuasion.class, HillGiantHerdgorger.class, Island.class})
class PowerOfPersuasionTest extends BaseCardTest {

    @Test
    @DisplayName("A result of 9 returns the target to its owner's hand")
    void nineReturnsTargetToHand() {
        harness.forceDieRolls(9);
        Permanent target = addTarget();

        castPowerOfPersuasion(target);

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInHand(player2, "Hill Giant Herdgorger");
        harness.assertInGraveyard(player1, "Power of Persuasion");
    }

    @Test
    @DisplayName("A result of 10 lets the target's owner choose the library destination")
    void tenPutsTargetOnChosenLibraryDestination() {
        harness.forceDieRolls(10);
        Permanent target = addTarget();
        Card topCard = new Island();
        Card nextCard = new Island();
        harness.setLibrary(player2, List.of(topCard, nextCard));

        castPowerOfPersuasion(target);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOf(ChoiceContext.ObjectLibraryEndChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .playerId()).isEqualTo(player2.getId());

        harness.handleListChoice(player2, "Bottom");

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(topCard, nextCard, target.getCard());
    }

    @Test
    @DisplayName("A result of 20 gives control through the caster's next turn")
    void twentyGivesControlThroughNextTurn() {
        harness.forceDieRolls(20);
        Permanent target = addTarget();

        castPowerOfPersuasion(target);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);

        passToCleanup(player2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);

        passToCleanup(player1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Cannot target a creature controlled by its caster")
    void cannotTargetOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        harness.setHand(player1, List.of(new PowerOfPersuasion()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("A result of 1 returns the creature to its owner's hand")
    void oneReturnsTargetToHand() {
        harness.forceDieRolls(1);
        Permanent target = addTarget();

        castPowerOfPersuasion(target);

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInHand(player2, "Hill Giant Herdgorger");
        harness.assertInGraveyard(player1, "Power of Persuasion");
    }

    @Test
    @DisplayName("A result of 19 lets the owner leave the creature on top")
    void nineteenPutsTargetOnTop() {
        harness.forceDieRolls(19);
        Permanent target = addTarget();
        Card previousTop = new Island();
        harness.setLibrary(player2, List.of(previousTop));

        castPowerOfPersuasion(target);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Top");

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(target.getCard(), previousTop);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Power of Persuasion");
    }

    @Test
    @DisplayName("Control persists through the current turn and ends at the next turn's cleanup")
    void controlSurvivesCurrentTurnCleanup() {
        harness.forceDieRolls(20);
        Permanent target = addTarget();
        harness.setHand(player2, List.of());
        target.tap();

        castPowerOfPersuasion(target);

        assertThat(target.isTapped()).isTrue();
        passToCleanup(player1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        passToCleanup(player2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        passToCleanup(player1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("A creature that changes to the caster's control before resolution is illegal")
    void targetBecomingControlledByCasterDoesNotResolve() {
        Permanent target = addTarget();
        harness.setHand(player1, List.of(new PowerOfPersuasion()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        gd.playerBattlefields.get(player1.getId()).add(target);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        harness.assertInGraveyard(player1, "Power of Persuasion");
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(target.getCard());
        assertThat(harness.diceRolled()).isEmpty();
    }

    private Permanent addTarget() {
        return harness.addToBattlefieldAndReturn(player2, new HillGiantHerdgorger());
    }

    private void castPowerOfPersuasion(Permanent target) {
        harness.setHand(player1, List.of(new PowerOfPersuasion()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, target.getId());
    }

    private void passToCleanup(com.github.laxika.magicalvibes.model.Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
