package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JaceRealitySculptor.class, GrizzlyBears.class, Island.class, Shock.class})
class JaceRealitySculptorTest extends BaseCardTest {

    @Test
    @DisplayName("+1: creates a Jace token with a loyalty counter for each Island you control")
    void plusOneEmpowersByIslandCount() {
        addReadyJace(player1, 5);
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new Island());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        List<Permanent> tokens = jaceTokens();
        assertThat(tokens).hasSize(1);
        assertThat(tokens.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("−3: a creature attacking you gets -5/-0")
    void minusThreeShrinksCreatureAttackingYou() {
        addReadyJace(player1, 5);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(-3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("−3: a creature attacking a planeswalker you control gets -5/-0")
    void minusThreeShrinksCreatureAttackingYourPlaneswalker() {
        Permanent jace = addReadyJace(player1, 5);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player2, List.of(0), Map.of(0, jace.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(-3);
    }

    @Test
    @DisplayName("0: can't be activated with fewer than twenty-five loyalty counters among your Jaces")
    void zeroNeedsTwentyFiveLoyalty() {
        addReadyJace(player1, 24);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("0: exiles all but the bottom card of each opponent's library, counting loyalty among all your Jaces")
    void zeroExilesAllButBottomCardOfOpponentsLibrary() {
        Permanent jace = addReadyJace(player1, 20);
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        // +1 empowers a Jace token with 5 loyalty: 21 + 5 = 26 among Jaces.
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Card top = new Shock();
        Card middle = new GrizzlyBears();
        Card bottom = new Shock();
        harness.setLibrary(player2, List.of(top, middle, bottom));
        Card own = new Shock();
        harness.setLibrary(player1, List.of(own));
        // A new turn so the loyalty ability can be activated again.
        LastTurnFixtures.endTurn(gd);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bottom);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(own);
        assertThat(gd.findExiledCard(top.getId())).isNotNull();
        assertThat(gd.findExiledCard(middle.getId())).isNotNull();
    }

    private Permanent addReadyJace(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new JaceRealitySculptor());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
