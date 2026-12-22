package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CircleOfProtectionWhite;
import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Auratog.class, CircleOfProtectionWhite.class, EnchantedEvening.class, LotusPetal.class, Pacifism.class})
class AuratogTest extends BaseCardTest {

    @Test
    @DisplayName("The enchantment is sacrificed as a cost before the boost resolves")
    void sacrificeIsPaidBeforeResolution() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        Permanent otherAuratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        harness.addToBattlefield(player1, new CircleOfProtectionWhite());

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Circle of Protection: White");
        harness.assertInGraveyard(player1, "Circle of Protection: White");
        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isZero();

        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, otherAuratog)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, otherAuratog)).isZero();
    }

    @Test
    @DisplayName("A tapped Auratog with summoning sickness can activate its ability")
    void tappedAuratogWithSummoningSicknessCanActivate() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        auratog.tap();
        auratog.setSummoningSick(true);
        harness.addToBattlefield(player1, new CircleOfProtectionWhite());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Circle of Protection: White");
        assertThat(auratog.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(2);
    }

    @Test
    @DisplayName("Sacrificing an enchantment gives Auratog +2/+2 until end of turn")
    void sacrificeBoostsAuratog() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        harness.addToBattlefield(player1, new CircleOfProtectionWhite());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Circle of Protection: White");
        harness.assertInGraveyard(player1, "Circle of Protection: White");
        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boost wears off at cleanup step")
    void boostWearsOffAtCleanup() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        harness.addToBattlefield(player1, new CircleOfProtectionWhite());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot activate ability without an enchantment to sacrifice")
    void cannotActivateWithoutEnchantment() {
        harness.addToBattlefield(player1, new Auratog());
        harness.addToBattlefield(player1, new LotusPetal());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permanent to sacrifice matching: Sacrifice an enchantment");
        harness.assertOnBattlefield(player1, "Lotus Petal");
    }

    @Test
    @DisplayName("Repeated activations sacrifice one enchantment each and stack the boosts")
    void repeatedActivationsStack() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        Permanent firstEnchantment = harness.addToBattlefieldAndReturn(player1, new CircleOfProtectionWhite());
        harness.addToBattlefield(player1, new CircleOfProtectionWhite());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, firstEnchantment.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Circle of Protection: White");
        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(4);
    }

    @Test
    @DisplayName("Cannot sacrifice an enchantment controlled by an opponent")
    void cannotSacrificeOpponentsEnchantment() {
        harness.addToBattlefield(player1, new Auratog());
        harness.addToBattlefield(player2, new CircleOfProtectionWhite());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permanent to sacrifice matching: Sacrifice an enchantment");
        harness.assertOnBattlefield(player2, "Circle of Protection: White");
    }

    @Test
    @DisplayName("Can sacrifice an Aura you control that is attached to an opponent's creature")
    void canSacrificeAuraAttachedToOpponentsCreature() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        Permanent opponentsAuratog = harness.addToBattlefieldAndReturn(player2, new Auratog());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        pacifism.setAttachedTo(opponentsAuratog.getId());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Pacifism");
        harness.assertOnBattlefield(player2, "Auratog");
        assertThat(PermanentGrants.powerBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, auratog)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, opponentsAuratog)).isZero();
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's Aura attached to Auratog")
    void cannotSacrificeOpponentsAuraAttachedToAuratog() {
        Permanent auratog = harness.addToBattlefieldAndReturn(player1, new Auratog());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        pacifism.setAttachedTo(auratog.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permanent to sacrifice matching: Sacrifice an enchantment");
        harness.assertOnBattlefield(player2, "Pacifism");
    }

    @Test
    @CardUsed({Auratog.class, EnchantedEvening.class})
    @DisplayName("Auratog can sacrifice itself while it is an enchantment, and its ability then does nothing")
    void canSacrificeItselfWhileItIsAnEnchantment() {
        harness.addToBattlefield(player1, new Auratog());
        Permanent opponentsAuratog = harness.addToBattlefieldAndReturn(player2, new Auratog());
        harness.addToBattlefield(player2, new EnchantedEvening());

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Auratog");
        harness.assertInGraveyard(player1, "Auratog");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Auratog");
        assertThat(PermanentGrants.powerBoostOf(gd, opponentsAuratog)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, opponentsAuratog)).isZero();
    }
}
