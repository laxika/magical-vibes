package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FuriousForebear;
import com.github.laxika.magicalvibes.cards.r.RebelliousStrike;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmblingStormshell.class, FuriousForebear.class, RebelliousStrike.class, Unsummon.class,
        WoodlandChangeling.class})
class AmblingStormshellTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking puts three stun counters on Ambling Stormshell and draws three cards")
    void attackPutsStunCountersAndDrawsCards() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FuriousForebear(), new FuriousForebear(), new FuriousForebear()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(shell.getCounterCount(CounterType.STUN)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Casting a Turtle spell untaps Ambling Stormshell")
    void turtleSpellUntapsShell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        harness.castFromHand(player1, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Casting a non-Turtle spell does not untap Ambling Stormshell")
    void nonTurtleSpellDoesNotUntapShell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        harness.castFromHand(player1, new FuriousForebear(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Casting a changeling spell untaps Ambling Stormshell because it is a Turtle spell")
    void changelingSpellUntapsShell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        harness.castFromHand(player1, new WoodlandChangeling(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The attack ability still draws three cards when Ambling Stormshell leaves in response")
    void attackAbilityDrawsWhenShellLeavesInResponse() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.setLibrary(player1, List.of(new FuriousForebear(), new FuriousForebear(), new FuriousForebear()));

        declareAttackers(List.of(0));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, shell.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ambling Stormshell");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Ward does not trigger for a spell cast by Ambling Stormshell's controller")
    void wardDoesNotTriggerForControllersSpell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        harness.setHand(player1, List.of(new RebelliousStrike()));
        harness.setLibrary(player1, List.of(new FuriousForebear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, shell.getId());

        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, shell)).isEqualTo(8);
    }

    @Test
    @DisplayName("Casting a Turtle spell removes only one stun counter, before the spell resolves")
    void turtleCastRemovesOnlyOneStunCounterBeforeSpellResolves() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        shell.setCounterCount(CounterType.STUN, 3);

        harness.castFromHand(player1, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isTrue();
        assertThat(shell.getCounterCount(CounterType.STUN)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Removing the last stun counter leaves Ambling Stormshell tapped until it would untap again")
    void removingLastStunCounterDoesNotUntapUntilAnotherUntapAttempt() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        shell.setCounterCount(CounterType.STUN, 1);

        harness.castFromHand(player1, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isTrue();
        assertThat(shell.getCounterCount(CounterType.STUN)).isZero();

        harness.passBothPriorities();
        harness.castFromHand(player1, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An untapped Ambling Stormshell keeps its stun counters when a Turtle spell is cast")
    void untappedShellKeepsStunCountersWhenTurtleIsCast() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.setCounterCount(CounterType.STUN, 3);

        harness.castFromHand(player1, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isFalse();
        assertThat(shell.getCounterCount(CounterType.STUN)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's Turtle spell does not untap Ambling Stormshell")
    void opponentsTurtleSpellDoesNotUntapShell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new AmblingStormshell(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A Turtle entering without being cast does not untap Ambling Stormshell")
    void turtleEnteringWithoutBeingCastDoesNotUntapShell() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();

        harness.enterBattlefieldAndReturn(player1, new AmblingStormshell());
        harness.passBothPriorities();

        assertThat(shell.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Three stun counters keep Ambling Stormshell tapped through three untap steps")
    void stunCountersReplaceThreeUntapStepsBeforeShellUntaps() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        shell.tap();
        shell.setCounterCount(CounterType.STUN, 3);

        for (int remaining = 2; remaining >= 0; remaining--) {
            harness.performUntapStep(player1);
            assertThat(shell.isTapped()).isTrue();
            assertThat(shell.getCounterCount(CounterType.STUN)).isEqualTo(remaining);
        }
        harness.performUntapStep(player1);

        assertThat(shell.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when they can't pay two mana")
    void wardCountersOpponentsSpellWhenTwoManaCannotBePaid() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        harness.setHand(player2, List.of(new RebelliousStrike()));
        harness.setLibrary(player2, List.of(new AmblingStormshell()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, shell.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Rebellious Strike");
        assertThat(gqs.getEffectivePower(gd, shell)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Paying two mana for ward lets an opponent's spell resolve")
    void payingTwoManaForWardAllowsOpponentsSpellToResolve() {
        Permanent shell = addCreatureReady(player1, new AmblingStormshell());
        harness.setHand(player2, List.of(new RebelliousStrike()));
        harness.setLibrary(player2, List.of(new AmblingStormshell()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castInstant(player2, 0, shell.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, shell)).isEqualTo(8);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }
}
