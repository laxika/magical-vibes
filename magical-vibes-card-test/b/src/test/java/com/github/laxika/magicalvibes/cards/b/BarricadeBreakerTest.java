package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AetherChaser;
import com.github.laxika.magicalvibes.cards.c.CaughtInTheBrights;
import com.github.laxika.magicalvibes.cards.w.WindbornMuse;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarricadeBreaker.class, AetherChaser.class, CaughtInTheBrights.class, WindbornMuse.class})
class BarricadeBreakerTest extends BaseCardTest {

    @Test
    @DisplayName("Barricade Breaker must attack each combat if able")
    void mustAttackWhenAble() {
        Permanent breaker = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        breaker.setSummoningSick(false);

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("A tapped Barricade Breaker doesn't have to attack")
    void mayOmitTappedBreakerFromAttack() {
        Permanent breaker = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        breaker.setSummoningSick(false);
        breaker.tap();

        declareAttackers(List.of());

        assertThat(breaker.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("A summoning-sick Barricade Breaker doesn't have to attack")
    void mayOmitSummoningSickBreakerFromAttack() {
        Permanent breaker = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        breaker.setSummoningSick(true);

        declareAttackers(List.of());

        assertThat(breaker.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("Barricade Breaker doesn't have to attack while an Aura says it can't attack")
    void mayOmitBreakerThatCantAttack() {
        Permanent breaker = addCreatureReady(player1, new BarricadeBreaker());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new CaughtInTheBrights());
        aura.setAttachedTo(breaker.getId());

        declareAttackers(List.of());

        assertThat(breaker.isTapped()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Barricade Breaker's controller isn't forced to pay a cost to attack, even with the mana available")
    void mayDeclineToPayAttackCost() {
        Permanent breaker = addCreatureReady(player1, new BarricadeBreaker());
        harness.addToBattlefield(player2, new WindbornMuse());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of());

        assertThat(breaker.isTapped()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Attacking with Barricade Breaker alone is legal and deals its combat damage")
    void canDeclareBreakerAsAttacker() {
        Permanent breaker = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        breaker.setSummoningSick(false);

        declareAttackers(List.of(0));

        harness.assertLife(player2, 13);
    }

    @Test
    @DisplayName("Improvise can tap a summoning-sick artifact creature")
    void improviseCanTapSummoningSickArtifactCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        artifact.setSummoningSick(true);
        harness.setHand(player1, List.of(new BarricadeBreaker()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);
        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(artifact.getId()))
                .build());

        assertThat(artifact.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        harness.assertNotInHand(player1, "Barricade Breaker");
    }

    @Test
    @DisplayName("Seven artifacts can pay the entire cost through improvise")
    void improviseCanPayEntireCost() {
        List<Permanent> artifacts = addBreakers(7);
        harness.setHand(player1, List.of(new BarricadeBreaker()));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(artifacts.stream().map(Permanent::getId).toList()).build());

        assertThat(artifacts).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(8);
    }

    @Test
    @DisplayName("Improvise cannot tap more artifacts than the spell's generic cost")
    void improviseCannotTapExcessArtifacts() {
        List<Permanent> artifacts = addBreakers(8);
        harness.setHand(player1, List.of(new BarricadeBreaker()));

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(artifacts.stream().map(Permanent::getId).toList()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifacts).noneMatch(Permanent::isTapped);
        harness.assertInHand(player1, "Barricade Breaker");
    }

    @Test
    @DisplayName("Improvise is optional when the full mana cost is paid")
    void canCastWithoutImprovise() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());

        harness.castFromHand(player1, new BarricadeBreaker(), "{7}");
        harness.passBothPriorities();

        assertThat(artifact.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Improvise cannot tap an artifact that is already tapped")
    void improviseCannotTapAlreadyTappedArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        artifact.tap();
        harness.setHand(player1, List.of(new BarricadeBreaker()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(artifact.getId())).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        harness.assertInHand(player1, "Barricade Breaker");
    }

    @Test
    @DisplayName("Improvise cannot tap a nonartifact creature")
    void improviseCannotTapNonartifactCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AetherChaser());
        harness.setHand(player1, List.of(new BarricadeBreaker()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId())).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("is not an artifact");
        assertThat(creature.isTapped()).isFalse();
        harness.assertInHand(player1, "Barricade Breaker");
    }

    @Test
    @DisplayName("Improvise cannot tap an opponent's artifact")
    void improviseCannotTapOpponentsArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new BarricadeBreaker());
        harness.setHand(player1, List.of(new BarricadeBreaker()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(artifact.getId())).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not found on your battlefield");
        assertThat(artifact.isTapped()).isFalse();
        harness.assertInHand(player1, "Barricade Breaker");
    }

    private List<Permanent> addBreakers(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker()))
                .toList();
    }
}
