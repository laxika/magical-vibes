package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Chill.class, GrizzlyBears.class, RagingGoblin.class, Shock.class})
class ChillTest extends BaseCardTest {

    @Nested
    @CardUsed({Chill.class, Shock.class, RagingGoblin.class})
    @DisplayName("Red spell cost increase")
    class RedSpellCostIncrease {

        @Test
        @DisplayName("Red spell costs {2} more")
        void redSpellCostsMore() {
            harness.addToBattlefield(player1, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);

            // {R} plus {2} = {2}{R}; a single red is not enough
            assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Red spell castable with enough mana to cover the increase")
        void redSpellCastableWithEnoughMana() {
            harness.addToBattlefield(player1, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 3);

            harness.castInstant(player1, 0, player2.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Red creature spell also costs {2} more")
        void redCreatureSpellCostsMore() {
            harness.addToBattlefield(player1, new Chill());

            assertThatThrownBy(() -> harness.castFromHand(player1, new RagingGoblin(), "{R}"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("The increase is generic and can be paid with colorless mana")
        void increaseCanBePaidWithColorlessMana() {
            harness.addToBattlefield(player1, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.castAndResolveInstant(player1, 0, player2.getId());

            harness.assertLife(player2, 18);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("Paying the generic increase does not replace the spell's red mana requirement")
        void redManaIsStillRequired() {
            harness.addToBattlefield(player1, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Chills controlled by different players both increase the cost")
        void chillsAcrossControllersStack() {
            harness.addToBattlefield(player1, new Chill());
            harness.addToBattlefield(player2, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 4);

            harness.castAndResolveInstant(player1, 0, player2.getId());

            harness.assertLife(player2, 18);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("Chill in hand does not increase spell costs")
        void chillInHandDoesNotTaxSpells() {
            harness.setHand(player1, List.of(new Shock(), new Chill()));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castAndResolveInstant(player1, 0, player2.getId());

            harness.assertLife(player2, 18);
            harness.assertInHand(player1, "Chill");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("Multiple Chills increase a red spell's cost cumulatively")
        void multipleChillsStack() {
            harness.addToBattlefield(player1, new Chill());
            harness.addToBattlefield(player1, new Chill());
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 4);

            assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Opponent's red spell also costs {2} more")
        void opponentRedSpellCostsMore() {
            harness.addToBattlefield(player1, new Chill());

            harness.forceActivePlayer(player2);
            harness.forceStep(gd.currentStep);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new Shock()));
            harness.addMana(player2, ManaColor.RED, 1);

            assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }
    }

    @Nested
    @CardUsed({Chill.class, GrizzlyBears.class})
    @DisplayName("Non-red spells not affected")
    class NonRedSpellsNotAffected {

        @Test
        @DisplayName("Green creature costs normal amount")
        void greenCreatureNotAffected() {
            harness.addToBattlefield(player1, new Chill());
            harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");

            // {1}{G} is enough — non-red spells are not taxed
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }
    }
}
