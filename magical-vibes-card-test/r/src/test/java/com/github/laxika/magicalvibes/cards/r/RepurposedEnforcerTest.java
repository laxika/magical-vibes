package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RepurposedEnforcer.class, GrizzlyBears.class})
class RepurposedEnforcerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking creates a Jace token with loyalty equal to the number of creatures you control")
    void attackCreatesJaceWithCreatureCount() {
        addCreatureReady(player1, new RepurposedEnforcer());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        List<Permanent> jaces = jaceTokens();
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Opponent's creatures are not counted")
    void opponentCreaturesNotCounted() {
        addCreatureReady(player1, new RepurposedEnforcer());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(jaceTokens()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(1));
    }

    @Test
    @DisplayName("Attacking again empowers the existing Jace token instead of creating another")
    void empowersExistingJace() {
        addCreatureReady(player1, new RepurposedEnforcer());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);

        Permanent enforcer = gd.playerBattlefields.get(player1.getId()).getFirst();
        enforcer.untap();
        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(jaceTokens()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(4));
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
