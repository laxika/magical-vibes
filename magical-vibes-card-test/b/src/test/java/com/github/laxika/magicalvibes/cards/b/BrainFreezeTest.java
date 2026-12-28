package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed(BrainFreeze.class)
class BrainFreezeTest extends BaseCardTest {

    @Test
    @DisplayName("Target player mills three cards")
    void targetPlayerMillsThreeCards() {
        harness.setLibrary(player2, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        castBrainFreeze();

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Storm creates one copy for each spell cast before Brain Freeze")
    void stormCreatesCopiesForEachPriorSpell() {
        castEarlierThisTurn(gd, player1.getId(), new BrainFreeze());
        castEarlierThisTurn(gd, player2.getId(), new BrainFreeze());

        castBrainFreeze();

        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(2);
    }

    @Test
    @DisplayName("Storm copy mills the target player when its target is unchanged")
    void stormCopyMillsTargetPlayer() {
        harness.setLibrary(player2, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(),
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        castEarlierThisTurn(gd, player1.getId(), new BrainFreeze());

        castBrainFreeze();

        harness.passBothPriorities();
        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);

        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(6);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A Storm copy may be retargeted to another player")
    void stormCopyMayChooseNewTargetPlayer() {
        harness.setLibrary(player1, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        harness.setLibrary(player2, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        castEarlierThisTurn(gd, player1.getId(), new BrainFreeze());

        castBrainFreeze();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Mills all remaining cards when the target library has fewer than three cards")
    void millsAllRemainingCardsWhenLibraryIsTooSmall() {
        harness.setLibrary(player2, List.of(new BrainFreeze(), new BrainFreeze()));
        castBrainFreeze();

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Brain Freeze can target its controller")
    void canTargetItsController() {
        harness.setLibrary(player1, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        harness.setHand(player1, List.of(new BrainFreeze()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player1.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An empty library is a legal target and milling it does not end the game")
    void canMillAnEmptyLibrary() {
        harness.setLibrary(player2, List.of());
        castBrainFreeze();

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Storm counts an earlier resolved spell but its copies are not cast")
    void countsEarlierResolvedSpellWithoutCountingCopiesAsCasts() {
        harness.setLibrary(player2, List.of(
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(),
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(),
                new BrainFreeze(), new BrainFreeze(), new BrainFreeze(), new BrainFreeze()));
        castBrainFreeze();
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);

        castBrainFreeze();
        harness.passBothPriorities();
        // The storm trigger is still resolving while the copy's new targets are asked (CR 608.2n), and the copies
        // wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stack).extracting(entry -> entry.getEntryType())
                .containsExactly(StackEntryType.INSTANT_SPELL, StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stagedCopies).hasSize(1);
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(2);

        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).extracting(entry -> entry.getEntryType())
                .containsExactly(StackEntryType.INSTANT_SPELL, StackEntryType.INSTANT_SPELL);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(9);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    private void castBrainFreeze() {
        harness.setHand(player1, List.of(new BrainFreeze()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player2.getId());
    }
}
