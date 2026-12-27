package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GideonChampionOfJustice;
import com.github.laxika.magicalvibes.cards.p.PalisadeGiant;
import com.github.laxika.magicalvibes.cards.s.SafePassage;
import com.github.laxika.magicalvibes.cards.s.ShieldedPassage;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AureliasFury.class, GiantGrowth.class, GrizzlyBears.class,
        GideonChampionOfJustice.class, PalisadeGiant.class, SafePassage.class, ShieldedPassage.class,
        Unsummon.class})
class AureliasFuryTest extends BaseCardTest {

    /** Index 0 is a noncreature spell (Giant Growth), index 1 a creature spell (Grizzly Bears). */
    private List<Integer> player2Playable() {
        // Giant Growth needs a legal creature target, or it would be unplayable for the wrong reason.
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setHand(player2, List.of(new GiantGrowth(), new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 3);
        harness.clearPriorityPassed();
        harness.ensurePriority(player2);
        return harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(harness.getGameData(), player2.getId());
    }

    private void castFuryForX(int xValue, Map<UUID, Integer> assignments) {
        harness.setHand(player1, List.of(new AureliasFury()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castInstantForX(player1, 0, xValue, assignments);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Divides X damage among a creature and a player, tapping the damaged creature")
    void dividesDamageAndTapsDamagedCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castFuryForX(2, Map.of(bears.getId(), 1, player2.getId(), 1));

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A player dealt damage this way can't cast noncreature spells, but creature spells are fine")
    void damagedPlayerCantCastNoncreatureSpells() {
        castFuryForX(1, Map.of(player2.getId(), 1));

        List<Integer> playable = player2Playable();
        assertThat(playable).doesNotContain(0);
        assertThat(playable).contains(1);
    }

    @Test
    @DisplayName("A player who wasn't dealt damage isn't locked out of noncreature spells")
    void undamagedPlayerCanStillCastNoncreatureSpells() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        // All the damage goes to the creature, so no player is dealt damage this way.
        castFuryForX(1, Map.of(bears.getId(), 1));

        assertThat(player2Playable()).contains(0);
    }

    @Test
    @DisplayName("The noncreature-spell lock wears off at end of turn")
    void lockWearsOffAtEndOfTurn() {
        castFuryForX(1, Map.of(player2.getId(), 1));
        assertThat(player2Playable()).doesNotContain(0);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(player2Playable()).contains(0);
    }

    @Test
    @DisplayName("A creature that is dealt the damage through redirection is tapped")
    void redirectedDamageTapsTheCreatureActuallyDamaged() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new PalisadeGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castFuryForX(1, Map.of(bears.getId(), 1));

        assertThat(giant.getMarkedDamage()).isEqualTo(1);
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(bears.isTapped()).isFalse();
        assertThat(giant.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A targeted player whose damage is redirected to a creature can still cast noncreature spells")
    void playerWhoseDamageIsRedirectedToCreatureIsNotRestricted() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new PalisadeGiant());

        castFuryForX(1, Map.of(player2.getId(), 1));

        harness.assertLife(player2, 20);
        assertThat(giant.getMarkedDamage()).isEqualTo(1);
        assertThat(player2Playable()).contains(0, 1);
    }

    /** Casts Aurelia's Fury, then player2 returns {@code creature} to hand in response before it resolves. */
    private void castFuryAndUnsummonInResponse(int xValue, Map<UUID, Integer> assignments, Permanent creature) {
        harness.setHand(player1, List.of(new AureliasFury()));
        harness.addMana(player1, ManaColor.RED, 1 + xValue);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstantForX(player1, 0, xValue, assignments);
        harness.castAndResolveInstant(player2, 0, creature.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Remaining legal targets are dealt only their original share when another target becomes illegal")
    void remainingTargetKeepsOriginalDivision() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castFuryAndUnsummonInResponse(3, Map.of(bears.getId(), 2, player2.getId(), 1), bears);

        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertLife(player2, 19);
        assertThat(player2Playable()).doesNotContain(0).contains(1);
    }

    @Test
    @DisplayName("Does nothing when its only target becomes illegal")
    void doesNothingWhenOnlyTargetIsIllegal() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castFuryAndUnsummonInResponse(1, Map.of(bears.getId(), 1), bears);

        harness.assertInGraveyard(player1, "Aurelia's Fury");
        harness.assertLife(player2, 20);
        assertThat(player2Playable()).contains(0);
    }

    @Test
    @DisplayName("A creature whose damage is prevented is not tapped")
    void preventedCreatureDamageDoesNotTapCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new ShieldedPassage()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player2, 0, bears.getId());

        castFuryForX(1, Map.of(bears.getId(), 1));

        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A player whose damage is prevented can still cast noncreature spells")
    void preventedPlayerDamageDoesNotRestrictCasting() {
        harness.setHand(player2, List.of(new SafePassage()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castAndResolveInstant(player2, 0);

        castFuryForX(1, Map.of(player2.getId(), 1));

        harness.assertLife(player2, 20);
        assertThat(player2Playable()).contains(0, 1);
    }

    @Test
    @DisplayName("Damage redirected to another player restricts the player actually dealt damage")
    void redirectedPlayerDamageRestrictsThePlayerActuallyDamaged() {
        AureliasFury fury = new AureliasFury();
        RedirectDamageEffect redirection = RedirectDamageEffect.to(Subjects.player(player2.getId())).next(2);
        gd.addShield("Test", null, player1.getId(), null, redirection.inForceAs(DamageMatch
                .to(null, Subjects.player(player1.getId())).withDealerNamed(fury.getId())), Duration.UNTIL_END_OF_TURN);
        harness.setHand(player1, List.of(fury));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstantForX(player1, 0, 2, Map.of(player1.getId(), 2));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        assertThat(player2Playable()).doesNotContain(0).contains(1);
    }

    @Test
    @DisplayName("A damaged noncreature planeswalker loses loyalty but is not tapped")
    void damagedNoncreaturePlaneswalkerIsNotTapped() {
        Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonChampionOfJustice());
        gideon.setCounterCount(CounterType.LOYALTY, 4);

        castFuryForX(1, Map.of(gideon.getId(), 1));

        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(gideon.isTapped()).isFalse();
        assertThat(player2Playable()).contains(0);
    }

    @Test
    @DisplayName("Can be cast with X = 0 and no targets")
    void zeroXCanBeCastWithoutTargets() {
        castFuryForX(0, Map.of());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Aurelia's Fury");
        assertThat(player2Playable()).contains(0);
    }

    @Test
    @DisplayName("Can't assign 0 damage to a chosen target")
    void eachChosenTargetMustReceivePositiveDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AureliasFury()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstantForX(player1, 0, 1,
                Map.of(bears.getId(), 0, player2.getId(), 1)))
                .isInstanceOf(IllegalStateException.class);
    }
}
