package com.github.laxika.magicalvibes.cards.m;

import org.mockito.MockedStatic;
import java.util.concurrent.ThreadLocalRandom;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.w.WarElemental;
import com.github.laxika.magicalvibes.cards.u.UrzasArmor;
import com.github.laxika.magicalvibes.cards.f.FurnaceOfRath;
import com.github.laxika.magicalvibes.cards.c.ChanceEncounter;
import com.github.laxika.magicalvibes.cards.h.HealingSalve;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ManaClash.class, ChanceEncounter.class, HealingSalve.class, FurnaceOfRath.class, UrzasArmor.class, WarElemental.class})
class ManaClashTest extends BaseCardTest {

    @Test
    @DisplayName("Coin-flip loop terminates and each player loses life equal to their tails")
    void dealsDamagePerTails() {
        int startLife = gd.playerLifeTotals.get(player1.getId());

        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        // The loop resolved fully — nothing left on the stack (no infinite loop).
        assertThat(gd.stack).isEmpty();

        // Each "Mana Clash:" log line is one round: "<controller> flips X, <opponent> flips Y."
        // Damage is tied precisely to tails: life lost == number of that player's tails.
        List<String> rounds = gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(line -> line.startsWith("Mana Clash:"))
                .toList();
        assertThat(rounds).isNotEmpty();

        long controllerTails = rounds.stream()
                .filter(line -> line.split(", ")[0].contains("flips tails"))
                .count();
        long opponentTails = rounds.stream()
                .filter(line -> line.split(", ")[1].contains("flips tails"))
                .count();

        // The last round is always both-heads (loop terminator), so it deals no damage.
        assertThat(rounds.get(rounds.size() - 1)).contains("flips heads, ").endsWith("flips heads.");

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startLife - (int) controllerTails);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(startLife - (int) opponentTails);
    }

    @Test
    void doesNotTriggerCoinFlipWinAbilities() {
        Permanent chanceEncounter = harness.enterBattlefieldAndReturn(player1, new ChanceEncounter());
        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(chanceEncounter.getCounterCount(CounterType.LUCK)).isZero();
    }

    @Test
    void doesNotTriggerCoinFlipWinAbilitiesForTargetOpponent() {
        Permanent chanceEncounter = harness.enterBattlefieldAndReturn(player2, new ChanceEncounter());
        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(chanceEncounter.getCounterCount(CounterType.LUCK)).isZero();
    }

    @Test
    void preventionIsConsumedAcrossSuccessiveRounds() {
        harness.setLife(player1, 1000);
        harness.setLife(player2, 1000);
        harness.setHand(player1, List.of(new HealingSalve(), new ManaClash()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        List<String> rounds = gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(line -> line.startsWith("Mana Clash:"))
                .toList();
        long controllerTails = rounds.stream()
                .filter(line -> line.split(", ")[0].contains("flips tails"))
                .count();
        long opponentTails = rounds.stream()
                .filter(line -> line.split(", ")[1].contains("flips tails"))
                .count();

        assertThat(rounds).isNotEmpty();
        harness.assertLife(player1, 1000 - (int) controllerTails);
        harness.assertLife(player2, 1000 - Math.max(0, (int) opponentTails - 3));
        assertThat(Prevention.nextToPlayers(gd).getOrDefault(player2.getId(), 0))
                .isEqualTo(Math.max(0, 3 - (int) opponentTails));
    }

    @Test
    void eitherPlayerCanBeTheCaster() {
        harness.forceActivePlayer(player2);
        harness.setLife(player1, 1000);
        harness.setLife(player2, 1000);
        harness.setHand(player2, List.of(new ManaClash()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player2, 0, player1.getId());

        List<String> rounds = gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(line -> line.startsWith("Mana Clash:"))
                .toList();
        long controllerTails = rounds.stream()
                .filter(line -> line.split(", ")[0].contains("flips tails"))
                .count();
        long opponentTails = rounds.stream()
                .filter(line -> line.split(", ")[1].contains("flips tails"))
                .count();

        assertThat(rounds).isNotEmpty();
        assertThat(rounds.getLast()).contains("flips heads, ").endsWith("flips heads.");
        harness.assertLife(player2, 1000 - (int) controllerTails);
        harness.assertLife(player1, 1000 - (int) opponentTails);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target self — must target an opponent")
    void cannotTargetSelf() {
        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Each round's damage is dealt separately, so a player dealt damage in two rounds is dealt damage twice")
    void damageOfTwoRoundsTriggersTwice() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        try (var ignored = mockFlips(true, false, true, false, true, true)) {
            harness.castAndResolveSorcery(player1, 0, player2.getId());
        }

        harness.assertLife(player2, 18);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player who orders two effects that change one round's damage isn't made to flip that round again")
    void orderingDamageChangesFlipsNoCoinAgain() {
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.addToBattlefield(player2, new UrzasArmor());
        harness.setHand(player1, List.of(new ManaClash()));
        harness.addMana(player1, ManaColor.RED, 1);

        try (var ignored = mockFlips(true, false, true, true, false, false, true, true)) {
            harness.castAndResolveSorcery(player1, 0, player2.getId());
            PendingInteraction.ColorChoice order =
                    gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(order.playerId()).isEqualTo(player2.getId());
            String doubling = order.options().stream().filter(option -> option.contains("Furnace of Rath"))
                    .findFirst().orElseThrow();
            harness.handleListChoice(player2, doubling);
        }

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(line -> line.startsWith("Mana Clash:"))).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    private MockedStatic<ThreadLocalRandom> mockFlips(Boolean first, Boolean... rest) {
        ThreadLocalRandom random = mock(ThreadLocalRandom.class);
        when(random.nextBoolean()).thenReturn(first, rest);
        MockedStatic<ThreadLocalRandom> coins = mockStatic(ThreadLocalRandom.class);
        coins.when(ThreadLocalRandom::current).thenReturn(random);
        return coins;
    }
}
