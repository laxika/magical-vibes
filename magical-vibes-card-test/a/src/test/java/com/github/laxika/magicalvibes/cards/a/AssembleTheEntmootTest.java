package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.z.ZuranOrb;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AssembleTheEntmoot.class, Forest.class, GrizzlyBears.class, Opalescence.class, ZuranOrb.class})
class AssembleTheEntmootTest extends BaseCardTest {

    @Test
    @DisplayName("Gives reach to creatures you control but not to an opponent's creatures")
    void givesReachToCreaturesYouControl() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.REACH)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.REACH)).isFalse();
    }

    @Test
    @DisplayName("An animated Assemble the Entmoot has reach itself")
    @CardUsed({AssembleTheEntmoot.class, Opalescence.class})
    void animatedEntmootHasReach() {
        Permanent entmoot = harness.addToBattlefieldAndReturn(player1, new AssembleTheEntmoot());
        assertThat(gqs.hasKeyword(gd, entmoot, Keyword.REACH)).isFalse();

        harness.addToBattlefield(player1, new Opalescence());

        assertThat(gqs.isCreature(gd, entmoot)).isTrue();
        assertThat(gqs.hasKeyword(gd, entmoot, Keyword.REACH)).isTrue();
    }

    @Test
    @DisplayName("Sacrificing it creates three tapped Treefolk sized by the life gained, each with a reach counter")
    void sacrificesToCreateTappedTreefolkSizedByLifeGainedWithReachCounters() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        harness.addToBattlefield(player1, new ZuranOrb());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Assemble the Entmoot");
        List<Permanent> treefolk = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Treefolk"))
                .toList();
        assertThat(treefolk).hasSize(3);
        assertThat(treefolk).allSatisfy(token -> {
            assertThat(token.isTapped()).isTrue();
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
            assertThat(token.getCounterCount(CounterType.REACH)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, token, Keyword.REACH)).isTrue();
        });
    }

    @Test
    @DisplayName("Counts life gained in response and doesn't resize the tokens after resolution")
    void usesLifeGainedInResponseAndDoesNotResizeTokensAfterResolution() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        harness.addToBattlefield(player1, new ZuranOrb());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.assertInGraveyard(player1, "Assemble the Entmoot");
        harness.assertNotOnBattlefield(player1, "Treefolk");
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> treefolk = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Treefolk"))
                .toList();
        assertThat(treefolk).hasSize(3);
        assertThat(treefolk).allSatisfy(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
            assertThat(token.getCounterCount(CounterType.REACH)).isEqualTo(1);
        });

        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(treefolk).allSatisfy(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("Adds up separate life gains and ignores life an opponent gained")
    void sumsSeparateLifeGainsAndIgnoresOpponentsLifeGain() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        harness.addToBattlefield(player1, new ZuranOrb());
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        harness.addToBattlefield(player2, new ZuranOrb());
        harness.addToBattlefield(player2, new Forest());
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        List<Permanent> treefolk = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Treefolk"))
                .toList();
        assertThat(treefolk).hasSize(3);
        assertThat(treefolk).allSatisfy(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        });
        harness.assertNotOnBattlefield(player2, "Treefolk");
    }

    @Test
    @DisplayName("Creates 0/0 tokens that die if no life was gained, and the sacrifice ends the reach grant at once")
    void zeroLifeGainProducesTokensThatDieAndSacrificeEndsReachGrantImmediately() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, creature, Keyword.REACH)).isTrue();

        harness.activateAbility(player1, 0, 0, null, null);

        harness.assertInGraveyard(player1, "Assemble the Entmoot");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.REACH)).isFalse();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Treefolk");
        assertThat(gd.gameLog.stream()
                .filter(log -> log.plainText().contains("0/0")
                        && log.plainText().contains("Treefolk creature token enters")))
                .hasSize(3);
    }

    @Test
    @DisplayName("Ignores life gained on previous turns")
    void ignoresLifeGainedOnPreviousTurns() {
        harness.addToBattlefield(player1, new AssembleTheEntmoot());
        harness.addToBattlefield(player1, new ZuranOrb());
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Assemble the Entmoot");
        harness.assertNotOnBattlefield(player1, "Treefolk");
    }
}
