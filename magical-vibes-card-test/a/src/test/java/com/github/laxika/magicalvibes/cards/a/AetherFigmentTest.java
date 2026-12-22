package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LithoformEngine;
import com.github.laxika.magicalvibes.cards.r.RiteOfReplication;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherFigment.class, GrizzlyBears.class, LithoformEngine.class, RiteOfReplication.class})
class AetherFigmentTest extends BaseCardTest {

    @Test
    @DisplayName("Enters without counters when it was not kicked")
    void entersWithoutCountersWhenNotKicked() {
        harness.setHand(player1, List.of(new AetherFigment()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent figment = findPermanent(player1, "Aether Figment");
        assertThat(figment).isNotNull();
        assertThat(figment.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters with two +1/+1 counters when it was kicked")
    void entersWithTwoCountersWhenKicked() {
        harness.setHand(player1, List.of(new AetherFigment()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent figment = findPermanent(player1, "Aether Figment");
        assertThat(figment).isNotNull();
        assertThat(figment.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can't be blocked")
    void cannotBeBlocked() {
        Permanent attacker = addCreatureReady(player1, new AetherFigment());
        attacker.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Can't be kicked without paying the additional {3}")
    void cannotKickWithoutPayingTheAdditionalCost() {
        harness.setHand(player1, List.of(new AetherFigment()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castKickedCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enters without counters when put onto the battlefield without being cast")
    void entersWithoutCountersWhenPutOntoBattlefieldWithoutCasting() {
        Permanent figment = harness.enterBattlefieldAndReturn(player1, new AetherFigment());

        assertThat(figment.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A copy of the kicked spell is also kicked and its token enters with two +1/+1 counters")
    void copyOfKickedSpellEntersWithTwoCounters() {
        harness.addToBattlefield(player1, new LithoformEngine());
        AetherFigment figment = new AetherFigment();
        harness.setHand(player1, List.of(figment));
        harness.addMana(player1, ManaColor.BLUE, 9);

        harness.castKickedCreature(player1, 0);
        harness.activateAbility(player1, 0, 2, null, figment.getId());
        resolveAllTriggers();

        List<Permanent> figments = findPermanents(player1, "Aether Figment");
        assertThat(figments).hasSize(2);
        assertThat(figments).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(figments).allSatisfy(permanent ->
                assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2));
    }

    @Test
    @DisplayName("A token copy of a kicked Aether Figment permanent isn't kicked and enters without counters")
    void tokenCopyOfKickedPermanentEntersWithoutCounters() {
        harness.setHand(player1, List.of(new AetherFigment(), new RiteOfReplication()));
        harness.addMana(player1, ManaColor.BLUE, 9);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        Permanent original = findPermanent(player1, "Aether Figment");
        harness.castAndResolveSorcery(player1, 0, original.getId());

        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        List<Permanent> tokens = findPermanents(player1, "Aether Figment").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).singleElement().satisfies(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }
}
