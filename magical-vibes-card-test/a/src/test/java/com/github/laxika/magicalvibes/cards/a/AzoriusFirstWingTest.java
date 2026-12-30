package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Dovescape;
import com.github.laxika.magicalvibes.cards.n.NimbusNaiad;
import com.github.laxika.magicalvibes.cards.o.OcularHalo;
import com.github.laxika.magicalvibes.cards.p.PsychoticFury;
import com.github.laxika.magicalvibes.cards.s.SealOfFire;
import com.github.laxika.magicalvibes.cards.s.SimicGuildmage;
import com.github.laxika.magicalvibes.cards.w.WritOfPassage;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzoriusFirstWing.class, Dovescape.class, AzoriusHerald.class,
        WritOfPassage.class, SealOfFire.class, PsychoticFury.class, NimbusNaiad.class,
        AssaultZeppelid.class, OcularHalo.class, AetherFlash.class, SimicGuildmage.class})
class AzoriusFirstWingTest extends BaseCardTest {

    @Test
    @DisplayName("Azorius First-Wing has protection from enchantments")
    void hasProtectionFromEnchantments() {
        Permanent firstWing = harness.addToBattlefieldAndReturn(player1, new AzoriusFirstWing());
        Permanent enchantment = new Permanent(new Dovescape());
        Permanent creature = new Permanent(new AzoriusHerald());

        assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, firstWing, enchantment)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, firstWing, creature)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Neither player's Aura can target Azorius First-Wing")
    void auraCannotTargetFirstWing(boolean sameController) {
        Permanent firstWing = harness.addToBattlefieldAndReturn(
                sameController ? player1 : player2, new AzoriusFirstWing());
        harness.setHand(player1, List.of(new WritOfPassage()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, firstWing.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Writ of Passage");
    }

    @Test
    @DisplayName("An illegally attached Aura is put into its owner's graveyard")
    void protectionRemovesAnAttachedAura() {
        Permanent firstWing = harness.addToBattlefieldAndReturn(player1, new AzoriusFirstWing());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new WritOfPassage());
        aura.setAttachedTo(firstWing.getId());

        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player2, "Writ of Passage");
        harness.assertInGraveyard(player2, "Writ of Passage");
        harness.assertOnBattlefield(player1, "Azorius First-Wing");
    }

    @Test
    @DisplayName("An enchantment's activated ability cannot target Azorius First-Wing")
    void enchantmentAbilityCannotTargetFirstWing() {
        harness.addToBattlefield(player1, new SealOfFire());
        Permanent firstWing = harness.addToBattlefieldAndReturn(player2, new AzoriusFirstWing());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, firstWing.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");

        harness.assertOnBattlefield(player1, "Seal of Fire");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Protection from enchantments does not stop a targeted instant")
    void instantCanTargetFirstWing() {
        Permanent firstWing = harness.addToBattlefieldAndReturn(player2, new AzoriusFirstWing());
        harness.setHand(player1, List.of(new PsychoticFury()));
        harness.setLibrary(player1, List.of(new AzoriusFirstWing()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, firstWing.getId());

        assertThat(gqs.hasKeyword(gd, firstWing, Keyword.DOUBLE_STRIKE)).isTrue();
        harness.assertInHand(player1, "Azorius First-Wing");
    }

    @Test
    @DisplayName("An enchantment creature with flying can't block Azorius First-Wing")
    void enchantmentCreatureCannotBlock() {
        addCreatureReady(player1, new AzoriusFirstWing()).setAttacking(true);
        addCreatureReady(player2, new NimbusNaiad());
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("A creature that is merely enchanted can block and deal damage to Azorius First-Wing")
    void enchantedCreatureCanBlockAndDealDamage() {
        addCreatureReady(player1, new AzoriusFirstWing()).setAttacking(true);
        Permanent zeppelid = addCreatureReady(player2, new AssaultZeppelid());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new OcularHalo());
        aura.setAttachedTo(zeppelid.getId());
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Azorius First-Wing");
        harness.assertOnBattlefield(player2, "Assault Zeppelid");
    }

    @Test
    @DisplayName("Azorius First-Wing can block an enchantment creature and takes no combat damage from it")
    void preventsCombatDamageFromEnchantmentCreature() {
        addCreatureReady(player1, new NimbusNaiad()).setAttacking(true);
        addCreatureReady(player2, new AzoriusFirstWing());
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Nimbus Naiad");
        harness.assertOnBattlefield(player2, "Azorius First-Wing");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Damage from an enchantment's ability that doesn't target is prevented")
    void preventsNoncombatDamageFromEnchantment() {
        harness.addToBattlefield(player2, new AetherFlash());

        Permanent firstWing = harness.enterBattlefieldAndReturn(player1, new AzoriusFirstWing());
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Azorius First-Wing");
        assertThat(firstWing.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("An Aura stays where it was when an effect could move it only onto Azorius First-Wing")
    void auraCannotBeMovedOntoFirstWing() {
        addCreatureReady(player1, new SimicGuildmage());
        Permanent host = addCreatureReady(player2, new AssaultZeppelid());
        addCreatureReady(player2, new AzoriusFirstWing());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new OcularHalo());
        aura.setAttachedTo(host.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 1, null, aura.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(aura.getAttachedTo()).isEqualTo(host.getId());
        harness.assertOnBattlefield(player1, "Ocular Halo");
    }
}
