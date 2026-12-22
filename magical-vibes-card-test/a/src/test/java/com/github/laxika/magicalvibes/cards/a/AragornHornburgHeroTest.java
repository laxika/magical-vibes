package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FencingAce;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AragornHornburgHero.class, FencingAce.class, GrizzlyBears.class})
class AragornHornburgHeroTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking creatures gain first strike and renown 1")
    void attackingCreaturesGainFirstStrikeAndRenown() {
        addCreatureReady(player1, new AragornHornburgHero());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bear, Keyword.FIRST_STRIKE)).isFalse();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(1)));

        assertThat(gqs.hasKeyword(gd, bear, Keyword.FIRST_STRIKE)).isTrue();

        resolveAllTriggers();
        resolveCombat();
        resolveAllTriggers();

        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bear.isRenowned()).isTrue();
    }

    @Test
    @DisplayName("Combat damage from a renowned creature doubles its +1/+1 counters")
    void renownedCreatureDoublesCounters() {
        addCreatureReady(player1, new AragornHornburgHero());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        bear.setRenowned(true);

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();
        resolveCombat();
        resolveAllTriggers();

        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Attacking Aragorn has first strike and renown 1 itself, and becoming renowned doesn't double its counter")
    void attackingAragornAffectsItself() {
        Permanent aragorn = addCreatureReady(player1, new AragornHornburgHero());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player1, List.of(0)));
        assertThat(gqs.hasKeyword(gd, aragorn, Keyword.FIRST_STRIKE)).isTrue();

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 16);
        assertThat(aragorn.isRenowned()).isTrue();
        assertThat(aragorn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A double striker becomes renowned from first-strike damage and doubles its counters from regular damage")
    @CardUsed({AragornHornburgHero.class, FencingAce.class})
    void doubleStrikerBecomesRenownedThenDoubles() {
        addCreatureReady(player1, new AragornHornburgHero());
        Permanent ace = addCreatureReady(player1, new FencingAce());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player1, List.of(1)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        // 1 first-strike damage, then 2 regular damage with the renown counter.
        harness.assertLife(player2, 17);
        assertThat(ace.isRenowned()).isTrue();
        assertThat(ace.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A renowned creature without +1/+1 counters gets none from doubling")
    void renownedCreatureWithoutCountersStaysWithoutCounters() {
        addCreatureReady(player1, new AragornHornburgHero());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        bear.setRenowned(true);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player1, List.of(1)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 18);
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A blocked attacker kills its blocker with first strike but doesn't become renowned")
    void damageToBlockerDoesNotCauseRenown() {
        addCreatureReady(player1, new AragornHornburgHero());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bear.isRenowned()).isFalse();
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An opponent's attacking creature gains neither first strike nor renown")
    void opponentsAttackerIsNotAffected() {
        addCreatureReady(player1, new AragornHornburgHero()).tap();
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player2, List.of(0)));
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FIRST_STRIKE)).isFalse();

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player1, 18);
        assertThat(bear.isRenowned()).isFalse();
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Renown still triggers when Aragorn dies from combat damage dealt at the same time")
    @CardUsed({AragornHornburgHero.class, FencingAce.class})
    void renownTriggersWhenAragornDiesSimultaneously() {
        Permanent ace = attackWithAceWhileAragornDies(false);

        harness.assertInGraveyard(player1, "Aragorn, Hornburg Hero");
        assertThat(ace.isRenowned()).isTrue();
        // Aragorn is gone when the regular combat damage is dealt, so nothing doubles the counter.
        assertThat(ace.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counters are still doubled when Aragorn dies from combat damage dealt at the same time")
    @CardUsed({AragornHornburgHero.class, FencingAce.class})
    void doublingTriggersWhenAragornDiesSimultaneously() {
        Permanent ace = attackWithAceWhileAragornDies(true);

        harness.assertInGraveyard(player1, "Aragorn, Hornburg Hero");
        assertThat(ace.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    /**
     * Attacks with a damaged Aragorn and an unblocked Fencing Ace, and has another Fencing Ace block Aragorn and kill
     * it in the first combat damage step. A renowned attacking Ace starts with two +1/+1 counters.
     */
    private Permanent attackWithAceWhileAragornDies(boolean renowned) {
        Permanent aragorn = addCreatureReady(player1, new AragornHornburgHero());
        aragorn.setMarkedDamage(3);
        Permanent ace = addCreatureReady(player1, new FencingAce());
        if (renowned) {
            ace.setRenowned(true);
            ace.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        }
        addCreatureReady(player2, new FencingAce());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        return ace;
    }
}
