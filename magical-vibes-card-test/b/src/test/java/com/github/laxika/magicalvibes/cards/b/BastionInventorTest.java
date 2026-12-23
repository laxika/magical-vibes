package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AetherChaser;
import com.github.laxika.magicalvibes.cards.p.PacificationArray;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BastionInventor.class, BarricadeBreaker.class, AetherChaser.class, PacificationArray.class, Shock.class})
class BastionInventorTest extends BaseCardTest {

    @Test
    @DisplayName("Improvise taps an artifact to pay generic mana")
    void improviseTapsArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);

        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(artifact.getId()))
                .build());

        assertThat(artifact.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bastion Inventor");
    }

    @Test
    @DisplayName("Improvise cannot tap a nonartifact permanent")
    void improviseRejectsNonartifact() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AetherChaser());
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId())).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("is not an artifact");
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Improvise can tap a summoning-sick artifact creature")
    void improviseCanTapSummoningSickArtifactCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        artifact.setSummoningSick(true);
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(artifact.getId()))
                .build());
        harness.passBothPriorities();

        assertThat(artifact.isTapped()).isTrue();
        harness.assertOnBattlefield(player1, "Bastion Inventor");
    }

    @Test
    @DisplayName("Improvise cannot use an artifact that is already tapped")
    void improviseRejectsTappedArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        artifact.tap();
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(artifact.getId())).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        harness.assertInHand(player1, "Bastion Inventor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Improvise cannot pay the blue mana in the cost")
    void improviseCannotPayBlueMana() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(artifact.getId())).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifact.isTapped()).isFalse();
        harness.assertInHand(player1, "Bastion Inventor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Improvise cannot tap the same artifact twice")
    void improviseRejectsRepeatedArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new BarricadeBreaker());
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(artifact.getId(), artifact.getId())).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifact.isTapped()).isFalse();
        harness.assertInHand(player1, "Bastion Inventor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Improvise can pay the whole generic cost with noncreature artifacts")
    void improvisePaysWholeGenericCost() {
        List<Permanent> artifacts = addPacificationArrays(5);
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);

        harness.castCreatureWithConvoke(player1, 0, artifacts.stream().map(Permanent::getId).toList());

        assertThat(artifacts).allMatch(Permanent::isTapped);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bastion Inventor");
    }

    @Test
    @DisplayName("Improvise cannot tap more artifacts than the generic mana in the cost")
    void improviseRejectsMoreArtifactsThanGenericCost() {
        List<Permanent> artifacts = addPacificationArrays(6);
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0,
                artifacts.stream().map(Permanent::getId).toList()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifacts).noneMatch(Permanent::isTapped);
        harness.assertInHand(player1, "Bastion Inventor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Improvise cannot tap an opponent's artifact")
    void improviseRejectsOpponentsArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new PacificationArray());
        harness.setHand(player1, List.of(new BastionInventor()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).doesNotContain(0);
        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifact.isTapped()).isFalse();
        harness.assertInHand(player1, "Bastion Inventor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hexproof stops an opponent's activated ability from targeting it")
    void hexproofRejectsOpponentsAbility() {
        Permanent inventor = harness.addToBattlefieldAndReturn(player2, new BastionInventor());
        Permanent array = harness.addToBattlefieldAndReturn(player1, new PacificationArray());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, inventor.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
        assertThat(array.isTapped()).isFalse();
        assertThat(inventor.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hexproof stops an opponent's spell from targeting it")
    void hexproofRejectsOpponentsSpell() {
        Permanent inventor = harness.addToBattlefieldAndReturn(player1, new BastionInventor());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, inventor.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
        harness.assertInHand(player2, "Shock");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hexproof lets its controller's spell target it")
    void hexproofAllowsControllersSpell() {
        Permanent inventor = harness.addToBattlefieldAndReturn(player1, new BastionInventor());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, inventor.getId());
        harness.passBothPriorities();

        assertThat(inventor.getMarkedDamage()).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Bastion Inventor");
        harness.assertInGraveyard(player1, "Shock");
    }

    private List<Permanent> addPacificationArrays(int count) {
        return Stream.generate(() -> harness.addToBattlefieldAndReturn(player1, new PacificationArray()))
                .limit(count)
                .toList();
    }
}
