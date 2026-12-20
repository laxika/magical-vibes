package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThaliaGuardianOfThraben.class, LightningBolt.class, GrizzlyBears.class})
class ThaliaGuardianOfThrabenTest extends BaseCardTest {

    @Nested
    @DisplayName("Noncreature spell cost increase")
    @CardUsed({ThaliaGuardianOfThraben.class, LightningBolt.class})
    class NoncreatureSpellCostIncrease {

        @Test
        @DisplayName("Opponent's instant costs {1} more")
        void opponentInstantCostsMore() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());

            harness.forceActivePlayer(player2);
            harness.forceStep(gd.currentStep);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new LightningBolt()));
            harness.addMana(player2, ManaColor.RED, 1);

            // {R} is not enough — needs {1}{R} with Thalia
            assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Opponent can cast instant with enough mana to cover the increase")
        void opponentCanCastInstantWithEnoughMana() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());

            harness.forceActivePlayer(player2);
            harness.forceStep(gd.currentStep);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new LightningBolt()));
            harness.addMana(player2, ManaColor.RED, 2);

            harness.castInstant(player2, 0, player1.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Controller's own noncreature spells also cost {1} more")
        void controllerOwnInstantCostsMore() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
            harness.setHand(player1, List.of(new LightningBolt()));
            harness.addMana(player1, ManaColor.RED, 1);

            // {R} is not enough — Thalia's effect is symmetric
            assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Controller can cast own instant with enough mana")
        void controllerCanCastOwnInstantWithEnoughMana() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
            harness.setHand(player1, List.of(new LightningBolt()));
            harness.addMana(player1, ManaColor.RED, 2);

            harness.castInstant(player1, 0, player2.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Two Thalias stack the cost increase to {2}")
        void twoThaliasStackCostIncrease() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());

            harness.setHand(player1, List.of(new LightningBolt()));
            harness.addMana(player1, ManaColor.RED, 2);

            // {1}{R} is not enough — needs {2}{R} with two Thalias
            assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }
    }

    @Test
    @DisplayName("First strike kills a blocker before it can deal damage to Thalia")
    void firstStrikeKillsBlockerBeforeRegularDamage() {
        var thalia = addCreatureReady(player1, new ThaliaGuardianOfThraben());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(thalia);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The additional generic cost can be paid with another mana color")
    void taxCanBePaidWithAnotherColor() {
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Both players' Thalias add to the total cost paid")
    void twoThaliasRequireAndConsumeTwoAdditionalMana() {
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The tax ends when Thalia dies, including for the next spell that turn")
    void taxEndsWhenThaliaDies() {
        var thalia = harness.addToBattlefieldAndReturn(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, thalia.getId());

        harness.assertNotOnBattlefield(player2, "Thalia, Guardian of Thraben");
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Nested
    @DisplayName("Creature spells not affected")
    @CardUsed({ThaliaGuardianOfThraben.class, GrizzlyBears.class})
    class CreatureSpellsNotAffected {

        @Test
        @DisplayName("Opponent's creature spell costs normal amount")
        void opponentCreatureNotAffected() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());

            harness.forceActivePlayer(player2);
            harness.forceStep(gd.currentStep);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new GrizzlyBears()));
            harness.addMana(player2, ManaColor.GREEN, 2);

            // {1}{G} is enough — creatures are not taxed
            harness.castCreature(player2, 0);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        }

        @Test
        @DisplayName("Controller's own creature spell costs normal amount")
        void controllerCreatureNotAffected() {
            harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
            harness.setHand(player1, List.of(new GrizzlyBears()));
            harness.addMana(player1, ManaColor.GREEN, 2);

            harness.castCreature(player1, 0);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        }
    }
}
