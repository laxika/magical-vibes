package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.InstantRamen;
import com.github.laxika.magicalvibes.cards.j.JumboCactuar;
import com.github.laxika.magicalvibes.cards.m.MagicDamper;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AerithRescueMission.class, InstantRamen.class, JumboCactuar.class, MagicDamper.class})
class AerithRescueMissionTest extends BaseCardTest {

    @Test
    @DisplayName("Take the Elevator creates three Hero tokens")
    void takeTheElevatorCreatesHeroTokens() {
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> heroes = findPermanents(player1, "Hero");
        assertThat(heroes).hasSize(3);
        assertThat(heroes).allSatisfy(hero -> {
            assertThat(hero.getCard().isToken()).isTrue();
            assertThat(hero.getCard().getColors()).isEmpty();
            assertThat(hero.getCard().getPower()).isEqualTo(1);
            assertThat(hero.getCard().getToughness()).isEqualTo(1);
            assertThat(hero.getCard().getSubtypes()).contains(CardSubtype.HERO);
        });
    }

    @Test
    @DisplayName("Take 59 Flights of Stairs taps targets and stuns one chosen at resolution")
    void takeFlightsOfStairsTapsAndStunsOneTarget() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalSorcery(player1, 0, 1, List.of(first.getId(), second.getId(), third.getId()));
        harness.passBothPriorities();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(third.isTapped()).isTrue();
        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());

        harness.handlePermanentChosen(player1, second.getId());

        assertThat(first.getCounterCount(CounterType.STUN)).isZero();
        assertThat(second.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(third.getCounterCount(CounterType.STUN)).isZero();
    }

    @Test
    @DisplayName("The stun counter is removed in place of the first untap, and the creature untaps the next time")
    void stunCounterReplacesTheNextUntap() {
        Permanent stunned = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent onlyTapped = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castModalSorcery(player1, 0, 1, List.of(stunned.getId(), onlyTapped.getId()));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, stunned.getId());

        harness.performUntapStep(player2);

        assertThat(stunned.isTapped()).isTrue();
        assertThat(stunned.getCounterCount(CounterType.STUN)).isZero();
        assertThat(onlyTapped.isTapped()).isFalse();

        harness.performUntapStep(player2);

        assertThat(stunned.isTapped()).isFalse();
    }

    @Test
    @CardUsed({AerithRescueMission.class, JumboCactuar.class, MagicDamper.class})
    @DisplayName("A target that gains hexproof in response is neither tapped nor offered for the stun counter")
    void targetThatGainsHexproofIsUnaffected() {
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.setHand(player2, List.of(new MagicDamper()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castModalSorcery(player1, 0, 1, List.of(hexproof.getId(), second.getId(), third.getId()));
        harness.castAndResolveInstant(player2, 0, hexproof.getId());
        harness.passBothPriorities();

        assertThat(hexproof.isTapped()).isFalse();
        assertThat(second.isTapped()).isTrue();
        assertThat(third.isTapped()).isTrue();
        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(second.getId(), third.getId());

        harness.handlePermanentChosen(player1, third.getId());

        assertThat(hexproof.getCounterCount(CounterType.STUN)).isZero();
        assertThat(second.getCounterCount(CounterType.STUN)).isZero();
        assertThat(third.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Take 59 Flights of Stairs can't target more than three creatures")
    void stairsCannotTargetFourCreatures() {
        List<UUID> targets = Stream.generate(() ->
                        harness.addToBattlefieldAndReturn(player2, new JumboCactuar()).getId())
                .limit(4)
                .toList();
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 1, targets))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AerithRescueMission.class, InstantRamen.class})
    @DisplayName("Take 59 Flights of Stairs can't target a noncreature permanent")
    void stairsCannotTargetNoncreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new InstantRamen());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 1, List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Take the Elevator neither taps nor stuns creatures already on the battlefield")
    void elevatorDoesNotTapOrStunExistingCreatures() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hero")).hasSize(3);
        assertThat(creature.isTapped()).isFalse();
        assertThat(creature.getCounterCount(CounterType.STUN)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Take 59 Flights of Stairs can be cast with no targets and then does nothing")
    void stairsCanChooseZeroTargets() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
        assertThat(creature.getCounterCount(CounterType.STUN)).isZero();
        assertThat(findPermanents(player1, "Hero")).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Aerith Rescue Mission");
    }

    @Test
    @DisplayName("Take 59 Flights of Stairs stuns its only target, even an already tapped creature you control")
    void stairsStunsAnAlreadyTappedCreatureYouControl() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new JumboCactuar());
        creature.tap();
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castModalSorcery(player1, 0, 1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Hero")).isEmpty();
    }

    @Test
    @DisplayName("When one of two targets has left the battlefield, the other is tapped and stunned without a choice")
    void stairsTapsAndStunsTheOnlySurvivingTarget() {
        Permanent removed = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        Permanent survivor = harness.addToBattlefieldAndReturn(player2, new JumboCactuar());
        harness.setHand(player1, List.of(new AerithRescueMission()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castModalSorcery(player1, 0, 1, List.of(removed.getId(), survivor.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(removed);
        gd.playerGraveyards.get(player2.getId()).add(removed.getCard());
        harness.passBothPriorities();

        assertThat(survivor.isTapped()).isTrue();
        assertThat(survivor.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(removed.getCounterCount(CounterType.STUN)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
