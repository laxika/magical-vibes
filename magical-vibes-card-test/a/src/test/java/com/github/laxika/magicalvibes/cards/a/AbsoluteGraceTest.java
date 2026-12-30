package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Expunge;
import com.github.laxika.magicalvibes.cards.g.GorillaWarrior;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.p.Pestilence;
import com.github.laxika.magicalvibes.cards.s.Sicken;
import com.github.laxika.magicalvibes.cards.u.UnworthyDead;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbsoluteGrace.class, GorillaWarrior.class, Opalescence.class, Pestilence.class, Expunge.class,
        Sicken.class, UnworthyDead.class})
class AbsoluteGraceTest extends BaseCardTest {

    @Test
    @DisplayName("All creatures have protection from black")
    void grantsProtectionFromBlackToAllCreatures() {
        harness.addToBattlefield(player1, new AbsoluteGrace());
        Permanent ownGorilla = harness.addToBattlefieldAndReturn(player1, new GorillaWarrior());
        Permanent opponentGorilla = harness.addToBattlefieldAndReturn(player2, new GorillaWarrior());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownGorilla, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, opponentGorilla, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownGorilla, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("Protection from black ends when Absolute Grace leaves the battlefield")
    void protectionEndsWhenAbsoluteGraceLeaves() {
        harness.addToBattlefield(player1, new AbsoluteGrace());
        Permanent gorilla = harness.addToBattlefieldAndReturn(player1, new GorillaWarrior());
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, gorilla, CardColor.BLACK)).isTrue();

        gd.playerBattlefields.get(player1.getId()).removeIf(
                permanent -> permanent.getCard().getName().equals("Absolute Grace"));

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, gorilla, CardColor.BLACK)).isFalse();
    }

    @Test
    @CardUsed(Opalescence.class)
    @DisplayName("Absolute Grace has protection from black when it becomes a creature")
    void animatedAbsoluteGraceHasProtectionFromBlack() {
        harness.addToBattlefield(player1, new Opalescence());
        Permanent grace = harness.addToBattlefieldAndReturn(player1, new AbsoluteGrace());

        assertThat(gqs.isCreature(gd, grace)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, grace, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("Noncreature enchantments do not gain protection from black")
    void noncreatureEnchantmentsDoNotGainProtection() {
        Permanent grace = harness.addToBattlefieldAndReturn(player1, new AbsoluteGrace());
        Permanent pestilence = harness.addToBattlefieldAndReturn(player2, new Pestilence());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, grace, CardColor.BLACK)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, pestilence, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Creatures entering later gain protection immediately")
    void laterCreaturesGainProtection() {
        harness.addToBattlefield(player1, new AbsoluteGrace());
        harness.runStateBasedActions();

        Permanent gorilla = harness.enterBattlefieldAndReturn(player2, new GorillaWarrior());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, gorilla, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("Black damage is prevented for both players' creatures but not players")
    void preventsBlackDamageToAllCreatures() {
        harness.addToBattlefield(player1, new Pestilence());
        harness.addToBattlefield(player1, new AbsoluteGrace());
        Permanent ownGorilla = harness.addToBattlefieldAndReturn(player1, new GorillaWarrior());
        Permanent opponentGorilla = harness.addToBattlefieldAndReturn(player2, new GorillaWarrior());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(ownGorilla.getMarkedDamage()).isZero();
        assertThat(opponentGorilla.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Gorilla Warrior");
        harness.assertOnBattlefield(player2, "Gorilla Warrior");
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Black spells cannot target creatures while Absolute Grace is on the battlefield")
    void preventsBlackSpellFromTargetingCreature() {
        harness.addToBattlefield(player1, new AbsoluteGrace());
        Permanent gorilla = harness.addToBattlefieldAndReturn(player2, new GorillaWarrior());
        harness.setHand(player1, List.of(new Expunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, gorilla.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from black");
    }

    @Test
    @DisplayName("A black spell does nothing if Absolute Grace enters before it resolves")
    void blackSpellTargetBecomesIllegal() {
        Permanent gorilla = harness.addToBattlefieldAndReturn(player2, new GorillaWarrior());
        harness.setHand(player1, List.of(new Expunge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, gorilla.getId());
        harness.addToBattlefield(player2, new AbsoluteGrace());

        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Gorilla Warrior");
        harness.assertInGraveyard(player1, "Expunge");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Black creatures cannot block creatures protected by Absolute Grace")
    void preventsBlackBlockers() {
        harness.addToBattlefield(player1, new AbsoluteGrace());
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player2, new UnworthyDead());
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("An attached black Aura is put into the graveyard when Absolute Grace resolves")
    void removesAttachedBlackAura() {
        Permanent gorilla = harness.addToBattlefieldAndReturn(player2, new GorillaWarrior());
        harness.setHand(player1, List.of(new Sicken(), new AbsoluteGrace()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castEnchantment(player1, 0, gorilla.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Sicken");
        assertThat(gqs.getEffectiveToughness(gd, gorilla)).isEqualTo(1);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Absolute Grace");
        harness.assertNotOnBattlefield(player1, "Sicken");
        harness.assertInGraveyard(player1, "Sicken");
        assertThat(gqs.getEffectiveToughness(gd, gorilla)).isEqualTo(2);
    }
}
