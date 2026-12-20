package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.CircleOfProtectionRed;
import com.github.laxika.magicalvibes.cards.d.DaruLancer;
import com.github.laxika.magicalvibes.cards.d.Deathgrip;
import com.github.laxika.magicalvibes.cards.n.NorthernPaladin;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Gloom.class, SavannahLions.class, GrizzlyBears.class,
        CircleOfProtectionRed.class, Deathgrip.class, NorthernPaladin.class, DaruLancer.class})
class GloomTest extends BaseCardTest {

    @Nested
    @DisplayName("White spells cost {3} more to cast")
    @CardUsed({Gloom.class, SavannahLions.class, GrizzlyBears.class})
    class WhiteSpellTax {

        @Test
        @DisplayName("A {W} white creature can't be cast for one white mana")
        void whiteSpellCostsThreeMore() {
            harness.addToBattlefield(player1, new Gloom());
            harness.setHand(player1, List.of(new SavannahLions()));
            harness.addMana(player1, ManaColor.WHITE, 1);

            assertThatThrownBy(() -> harness.castCreature(player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("A {W} white creature casts with {3} extra generic mana")
        void whiteSpellCastableWithTax() {
            harness.addToBattlefield(player1, new Gloom());
            harness.castFromHand(player1, new SavannahLions(), "{3}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("A white morph card cast face down is a colorless spell, so it isn't taxed")
        @CardUsed({Gloom.class, DaruLancer.class})
        void faceDownWhiteCardNotTaxed() {
            harness.addToBattlefield(player1, new Gloom());
            harness.setHand(player1, List.of(new DaruLancer()));
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            harness.castCreatureWithMorph(player1, 0);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Non-white spells are not taxed")
        void nonWhiteSpellNotAffected() {
            harness.addToBattlefield(player1, new Gloom());
            harness.castFromHand(player1, new GrizzlyBears(), "{G}{G}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("An opponent's white spell also costs {3} more to cast")
        void opponentWhiteSpellAlsoCostsThreeMore() {
            harness.addToBattlefield(player1, new Gloom());
            harness.forceActivePlayer(player2);
            harness.castFromHand(player2, new SavannahLions(), "{3}{W}");

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("Activated abilities of white enchantments cost {3} more")
    @CardUsed({Gloom.class, CircleOfProtectionRed.class, Deathgrip.class,
            NorthernPaladin.class, GrizzlyBears.class})
    class WhiteEnchantmentAbilityTax {

        @Test
        @DisplayName("A white enchantment's {1} ability can't be activated for one mana")
        void whiteEnchantmentAbilityCostsThreeMore() {
            harness.addToBattlefield(player1, new CircleOfProtectionRed());
            harness.addToBattlefield(player2, new Gloom());
            harness.addMana(player1, ManaColor.WHITE, 1);

            assertThatThrownBy(() -> harness.activateAbility(player1, 0, (Integer) null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("A white enchantment's {1} ability activates with {4} mana")
        void whiteEnchantmentAbilityActivatesWithTax() {
            harness.addToBattlefield(player1, new CircleOfProtectionRed());
            harness.addToBattlefield(player2, new Gloom());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            harness.activateAbility(player1, 0, (Integer) null, null);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Without Gloom the same ability costs only {1}")
        void whiteEnchantmentAbilityNotTaxedWithoutGloom() {
            harness.addToBattlefield(player1, new CircleOfProtectionRed());
            harness.addMana(player1, ManaColor.WHITE, 1);

            harness.activateAbility(player1, 0, (Integer) null, null);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("A white creature's ability is not taxed")
        void nonEnchantmentAbilityNotAffected() {
            addCreatureReady(player1, new NorthernPaladin());
            var gloom = harness.addToBattlefieldAndReturn(player2, new Gloom());
            harness.addMana(player1, ManaColor.WHITE, 2);

            harness.activateAbility(player1, 0, (Integer) null, gloom.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("A non-white enchantment's ability is not taxed")
        void nonWhiteEnchantmentAbilityNotAffected() {
            harness.addToBattlefield(player1, new Deathgrip());
            harness.addToBattlefield(player2, new Gloom());
            harness.forceActivePlayer(player2);
            harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
            var greenSpellId = gd.stack.getFirst().getCard().getId();
            harness.passPriority(player2);
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.activateAbility(player1, 0, (Integer) null, greenSpellId);

            assertThat(gd.stack).hasSize(2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }
    }

    @Test
    void multipleGloomsStackTheirSpellTaxes() {
        harness.addToBattlefield(player1, new Gloom());
        harness.addToBattlefield(player2, new Gloom());
        harness.setHand(player1, List.of(new SavannahLions()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void multipleGloomsStackTheirAbilityTaxes() {
        harness.addToBattlefield(player1, new CircleOfProtectionRed());
        harness.addToBattlefield(player1, new Gloom());
        harness.addToBattlefield(player2, new Gloom());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, (Integer) null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, (Integer) null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void gloomTaxesItsControllersWhiteEnchantmentSpell() {
        harness.addToBattlefield(player1, new Gloom());

        harness.castFromHand(player1, new CircleOfProtectionRed(), "{4}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Circle of Protection: Red");
    }

    @Test
    void destroyingGloomEndsBothTaxes() {
        addCreatureReady(player1, new NorthernPaladin());
        harness.addToBattlefield(player1, new CircleOfProtectionRed());
        var gloom = harness.addToBattlefieldAndReturn(player2, new Gloom());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, (Integer) null, gloom.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Gloom");

        harness.castFromHand(player1, new SavannahLions(), "{W}");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Savannah Lions");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, (Integer) null, null);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
