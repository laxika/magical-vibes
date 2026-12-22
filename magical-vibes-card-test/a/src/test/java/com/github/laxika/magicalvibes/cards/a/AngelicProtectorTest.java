package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Fireslinger;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RollingThunder;
import com.github.laxika.magicalvibes.cards.s.SearingTouch;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicProtector.class, Fireslinger.class, Pacifism.class, RollingThunder.class, SearingTouch.class})
class AngelicProtectorTest extends BaseCardTest {

    @Test
    @DisplayName("Targeting trigger resolves before the spell deals damage")
    void triggerResolvesBeforeTargetingSpell() {
        Permanent protector = harness.addToBattlefieldAndReturn(player1, new AngelicProtector());
        harness.setHand(player2, List.of(new SearingTouch()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, protector.getId());

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isZero();
        assertThat(protector.getMarkedDamage()).isZero();

        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);
        assertThat(protector.getMarkedDamage()).isZero();

        harness.passBothPriorities();

        assertThat(protector.getMarkedDamage()).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(protector);
    }

    @Test
    @DisplayName("Targeting one Protector does not boost another Protector")
    void onlyTargetedProtectorGetsBoost() {
        Permanent targeted = harness.addToBattlefieldAndReturn(player1, new AngelicProtector());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AngelicProtector());
        harness.setHand(player1, List.of(new SearingTouch()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, targeted.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, targeted)).isEqualTo(3);
        assertThat(targeted.getMarkedDamage()).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isZero();
        assertThat(other.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Gets +0/+3 until end of turn when it becomes the target of a spell")
    void gainsBoostWhenTargetedBySpell() {
        Permanent protector = harness.addToBattlefieldAndReturn(player1, new AngelicProtector());
        harness.setHand(player2, List.of(new SearingTouch()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, protector.getId());

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, protector)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(protector.getId()));
    }

    @Test
    @DisplayName("Gets +0/+3 for each time it becomes a target in the same turn")
    void gainsBoostEachTimeTargeted() {
        Permanent protector = harness.addToBattlefieldAndReturn(player1, new AngelicProtector());
        harness.setHand(player2, List.of(new SearingTouch(), new SearingTouch()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, protector.getId());
        harness.castAndResolveInstant(player2, 0, protector.getId());

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, protector)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(8);
    }

    @Test
    @DisplayName("Gets +0/+3 until end of turn when it becomes the target of an ability")
    void gainsBoostWhenTargetedByAbility() {
        Permanent protector = addCreatureReady(player1, new AngelicProtector());
        addCreatureReady(player2, new Fireslinger());

        harness.activateAbility(player2, 0, null, protector.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(protector.getId()));
    }

    @Test
    @DisplayName("Gets +0/+3 when targeted by an ability it controls")
    void gainsBoostWhenTargetedByOwnAbility() {
        addCreatureReady(player1, new Fireslinger());
        Permanent protector = addCreatureReady(player1, new AngelicProtector());

        harness.activateAbility(player1, 0, null, protector.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, protector)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
    }

    @Test
    @DisplayName("Triggers once when it is one of several targets of a divided damage spell and survives the damage")
    void triggersOnceAsOneTargetOfDividedDamage() {
        Permanent protector = harness.addToBattlefieldAndReturn(player2, new AngelicProtector());
        harness.setHand(player1, List.of(new RollingThunder()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castSorceryForX(player1, 0, 5, Map.of(protector.getId(), 4, player2.getId(), 1));

        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
        assertThat(protector.getMarkedDamage()).isZero();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(protector.getMarkedDamage()).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(protector);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Gets +0/+3 only once when an Aura spell targets it, not again when the Aura becomes attached")
    void gainsBoostOnceWhenTargetedByAuraSpell() {
        Permanent protector = harness.addToBattlefieldAndReturn(player2, new AngelicProtector());
        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0, protector.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
        harness.assertNotOnBattlefield(player1, "Pacifism");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Pacifism");
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, protector)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(5);
    }

    @Test
    @DisplayName("Boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent protector = addCreatureReady(player1, new AngelicProtector());
        addCreatureReady(player2, new Fireslinger());

        harness.activateAbility(player2, 0, null, protector.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, protector)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, protector)).isEqualTo(2);
    }
}
