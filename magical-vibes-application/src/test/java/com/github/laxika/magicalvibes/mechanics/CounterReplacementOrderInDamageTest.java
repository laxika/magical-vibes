package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.c.Colossapede;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GlistenerElf;
import com.github.laxika.magicalvibes.cards.p.PhyrexianUnlife;
import com.github.laxika.magicalvibes.cards.p.PirImaginativeRascal;
import com.github.laxika.magicalvibes.cards.p.PunctureBlast;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulScarMage;
import com.github.laxika.magicalvibes.cards.s.StackOfPaperwork;
import com.github.laxika.magicalvibes.cards.v.VizierOfRemedies;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.cards.w.WindingConstrictor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The -1/-1 and poison counters damage results in (CR 120.3b, 120.3d, 120.4c) wait for the affected player to order the
 * counter replacements (CR 616.1) before state-based actions are checked, and one player's sources that deal damage at
 * once put them as one placement.
 */
@CardUsed({Colossapede.class, DoublingSeason.class, GlistenerElf.class,
        PhyrexianUnlife.class, PirImaginativeRascal.class, PunctureBlast.class, Shock.class, SoulScarMage.class, StackOfPaperwork.class,
        VizierOfRemedies.class, VorinclexMonstrousRaider.class, WindingConstrictor.class})
class CounterReplacementOrderInDamageTest extends BaseCardTest {

    /** Which of "twice that many" (Vorinclex) and "that many plus one" is applied first. */
    enum Order {
        DOUBLED_FIRST, PLUS_ONE_FIRST;

        /** How many counters {@code count} become. */
        int of(int count) {
            return this == DOUBLED_FIRST ? 2 * count + 1 : 2 * (count + 1);
        }

        String source(String plusOne) {
            return this == DOUBLED_FIRST ? "Vorinclex" : plusOne;
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The -1/-1 counters of a wither spell are ordered by the damaged creature's controller")
    void witherSpell(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player2, new PirImaginativeRascal());
        Permanent target = sturdy(player2);
        harness.setHand(player1, List.of(new PunctureBlast()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, target.getId());
        choose(player2, order.source("Pir"));

        assertThat(countersPut(target)).isEqualTo(order.of(3));
        harness.assertInGraveyard(player1, "Puncture Blast");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.damageInProgress.takeCounters()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Counters put instead of damage (Soul-Scar Mage) are ordered")
    void countersInsteadOfDamage(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player1, new SoulScarMage());
        harness.addToBattlefield(player2, new PirImaginativeRascal());
        Permanent target = sturdy(player2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        choose(player2, order.source("Pir"));

        assertThat(countersPut(target)).isEqualTo(order.of(2));
        assertThat(target.getMarkedDamage()).isZero();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The poison counters of a spell's damage are ordered by the damaged player")
    void poisonOfASpell(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player2, new WindingConstrictor());
        harness.addToBattlefield(player2, new PhyrexianUnlife());
        harness.setLife(player2, 0);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        choose(player2, order.source("Winding Constrictor"));

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(order.of(2));
        harness.assertLife(player2, 0);
        harness.assertInGraveyard(player1, "Shock");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The -1/-1 counters of infect combat damage are ordered before combat casualties are checked")
    void infectCombatDamageToACreature(Order order) {
        Permanent elf = addCreatureReady(player1, new GlistenerElf());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent blocker = sturdy(player2);
        harness.addToBattlefield(player2, new PirImaginativeRascal());

        attackIntoBlock();
        harness.assertOnBattlefield(player1, "Glistener Elf");
        choose(player2, order.source("Pir"));

        assertThat(countersPut(blocker)).isEqualTo(order.of(1));
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(elf);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.combatRecords.waitingDamage).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The poison counters of infect combat damage are ordered by the damaged player")
    void infectCombatDamageToAPlayer(Order order) {
        addCreatureReady(player1, new GlistenerElf());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefieldAndReturn(player2, new WindingConstrictor()).tap();

        declareAttackers(List.of(0));
        resolveCombat();
        choose(player2, order.source("Winding Constrictor"));

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(order.of(1));
        harness.assertLife(player2, 20);
        assertThat(gd.combatRecords.waitingDamage).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Regular combat damage is dealt after the counters of first-strike damage are ordered")
    void firstStrikeDamage(Order order) {
        Permanent elf = addCreatureReady(player1, new GlistenerElf());
        elf.setCounterCount(CounterType.FIRST_STRIKE, 1);
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent blocker = sturdy(player2);
        harness.addToBattlefield(player2, new PirImaginativeRascal());

        attackIntoBlock();
        choose(player2, order.source("Pir"));
        assertThat(countersPut(blocker)).isEqualTo(order.of(1));
        harness.passBothPriorities();

        assertThat(countersPut(blocker)).isEqualTo(order.of(1));
        harness.assertInGraveyard(player1, "Glistener Elf");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Combat damage that uses the stack waits for the order too, then finishes resolving")
    void combatDamageOnTheStack(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player1, new StackOfPaperwork());
        Permanent elf = addCreatureReady(player1, new GlistenerElf());
        Permanent blocker = sturdy(player2);
        harness.addToBattlefield(player2, new PirImaginativeRascal());

        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(elf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0,
                gd.playerBattlefields.get(player1.getId()).indexOf(elf))));
        resolveCombat();
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        choose(player2, order.source("Pir"));

        assertThat(countersPut(blocker)).isEqualTo(order.of(1));
        harness.assertInGraveyard(player1, "Glistener Elf");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.combatRecords.waitingDamage).isNull();
    }

    @Test
    @DisplayName("Vizier of Remedies removes one counter from all that several infect creatures deal at once")
    void severalSourcesAreOnePlacement() {
        addCreatureReady(player1, new GlistenerElf());
        addCreatureReady(player1, new GlistenerElf());
        Permanent attacker = sturdy(player2);
        harness.addToBattlefield(player2, new VizierOfRemedies());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveCombat(player2);
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.CombatDamageAssignment) {
            harness.handleCombatDamageAssigned(player2, 0,
                    Map.of(gd.playerBattlefields.get(player1.getId()).getFirst().getId(), 14));
        }

        assertThat(countersPut(attacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doubling Season doesn't double the counters of combat damage, so there is no order to choose")
    void doublingSeasonIgnoresCombatDamage() {
        addCreatureReady(player1, new GlistenerElf());
        Permanent blocker = sturdy(player2);
        harness.addToBattlefield(player2, new DoublingSeason());
        harness.addToBattlefield(player2, new PirImaginativeRascal());

        attackIntoBlock();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(countersPut(blocker)).isEqualTo(2);
    }

    private void attackIntoBlock() {
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
    }

    /** A 14/14 creature: its nine +1/+1 counters show how many -1/-1 counters it got. */
    private Permanent sturdy(Player player) {
        Permanent permanent = addCreatureReady(player, new Colossapede());
        permanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        return permanent;
    }

    /** How many -1/-1 counters a {@link #sturdy} creature got; they and its +1/+1 counters cancel out (CR 704.5q). */
    private static int countersPut(Permanent permanent) {
        return 9 - permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)
                + permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
    }

    private void choose(Player player, String source) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(source)).findFirst().orElseThrow());
    }
}
