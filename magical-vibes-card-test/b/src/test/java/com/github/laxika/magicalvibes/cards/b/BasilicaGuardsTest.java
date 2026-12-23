package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BasilicaGuards.class, GrizzlyBears.class})
class BasilicaGuardsTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell offers Extort and paying with white drains the opponent")
    void payingExtortWithWhiteDrainsOpponent() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Declining an affordable Extort payment keeps the mana and does not change life totals")
    void decliningExtortDoesNothing() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, false));

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Basilica Guards triggers separately and offers its own payment")
    void multipleGuardsTriggerSeparately() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThat(gd.stack).hasSize(3);

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            harness.assertLife(player1, 21);
            harness.assertLife(player2, 19);

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
        });

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Extort still resolves after Basilica Guards leaves the battlefield")
    void extortResolvesAfterSourceLeaves() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);
        gd.playerBattlefields.get(player1.getId()).clear();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }

    @Test
    @CardUsed({PlatinumEmperion.class})
    @DisplayName("Extort gains no life when the opponent's life total can't change")
    void gainsNothingWhenOpponentLosesNoLife() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.addToBattlefield(player2, new PlatinumEmperion());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Extort offers no payment when its controller cannot produce the mana")
    void unaffordableExtortDoesNothing() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Basilica Guards does not trigger for an opponent's spell")
    void opponentSpellDoesNotTriggerExtort() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Extort waits on the stack before offering payment")
    void extortPaymentIsChosenOnlyDuringResolution() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, true));

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Extort can be paid with one black mana")
    void payingExtortWithBlackDrainsOpponent() {
        harness.addToBattlefield(player1, new BasilicaGuards());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Casting Basilica Guards does not trigger its own extort")
    void castingGuardsDoesNotTriggerItsOwnExtort() {
        harness.setHand(player1, List.of(new BasilicaGuards()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Basilica Guards");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Defender prevents Basilica Guards from attacking")
    void defenderPreventsAttacking() {
        var guards = addCreatureReady(player1, new BasilicaGuards());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(guards.isAttacking()).isFalse();
    }
}
