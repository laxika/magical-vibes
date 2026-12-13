package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.CylianElf;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.r.ResoundingWave;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Skullmulcher.class, CylianElf.class, ResoundingWave.class})
class SkullmulcherTest extends BaseCardTest {

    private void castSkullmulcher() {
        harness.castFromHand(player1, new Skullmulcher(), "{4}{G}");
    }

    private Permanent skullmulcher() {
        return findPermanent(player1, "Skullmulcher");
    }

    @Test
    @DisplayName("Devouring two creatures enters with two counters and draws two cards")
    void devourTwoAddsCountersAndDrawsTwo() {
        Permanent fodderA = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        Permanent fodderB = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        castSkullmulcher();
        harness.passBothPriorities(); // resolve creature spell -> devour choice

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(fodderA.getId(), fodderB.getId()));

        Permanent skullmulcher = skullmulcher();
        assertThat(skullmulcher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);

        harness.passBothPriorities(); // resolve draw trigger

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Logs its entry after its devour choice is made")
    void logsEntryAfterDevourChoice() {
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        castSkullmulcher();
        harness.passBothPriorities();

        assertThat(gameLogContains("Skullmulcher enters the battlefield")).isFalse();
        harness.handleMultiplePermanentsChosen(player1, List.of(fodder.getId()));

        assertThat(gameLogContains("Skullmulcher enters the battlefield under")).isTrue();
    }

    @Test
    @DisplayName("Devouring nothing enters with no counters and draws nothing")
    void devourNoneNoCountersNoDraw() {
        harness.addToBattlefieldAndReturn(player1, new CylianElf());
        castSkullmulcher();
        harness.passBothPriorities(); // resolve creature spell -> devour choice

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of());

        Permanent skullmulcher = skullmulcher();
        assertThat(skullmulcher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.passBothPriorities(); // resolve draw trigger (draws 0)

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With no creatures to devour, entry needs no choice and draws nothing")
    void noCreaturesNeedsNoChoice() {
        harness.addToBattlefield(player2, new CylianElf());
        castSkullmulcher();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(skullmulcher().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player2, "Cylian Elf");
    }

    @Test
    @DisplayName("Devour can sacrifice only a subset and the draw waits for its trigger")
    void devourSubsetLeavesOtherCreatures() {
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        Permanent unchosen = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        castSkullmulcher();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(chosen.getId()));

        assertThat(skullmulcher().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(unchosen).doesNotContain(chosen);
        harness.assertInGraveyard(player1, "Cylian Elf");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The draw uses the devoured count even after Skullmulcher leaves")
    void drawAfterSourceLeavesBattlefield() {
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new CylianElf());
        harness.setLibrary(player1, List.of(new CylianElf()));
        castSkullmulcher();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(fodder.getId()));

        harness.setHand(player1, List.of(new ResoundingWave()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, skullmulcher().getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Skullmulcher");
        harness.assertInHand(player1, "Skullmulcher");

        harness.passBothPriorities();
        harness.assertInHand(player1, "Cylian Elf");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, Island.class})
    @FailOnLegacyDepartureFallback
    @DisplayName("The devoured creature's death replacement is asked before it is sacrificed, and it is devoured once")
    void asksTheDeathReplacementBeforeTheDevourSacrifice() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        harness.setLibrary(player1, List.of(new Island(), new Island()));
        castSkullmulcher();
        harness.passBothPriorities();

        harness.handleMultiplePermanentsChosen(player1, List.of(zombie.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);

        harness.handleListChoice(player1, "Put it into its owner's library");

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(zombie);
        harness.assertNotOnBattlefield(player2, "Zombie");
        assertThat(skullmulcher().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.passBothPriorities(); // resolve draw trigger

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card.getId().equals(zombie.getCard().getId()));
    }
}
