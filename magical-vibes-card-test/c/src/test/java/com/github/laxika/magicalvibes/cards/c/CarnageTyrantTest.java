package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SpiketailHatchling;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CarnageTyrant.class, Cancel.class, SpiketailHatchling.class, Shock.class,
        GiantGrowth.class, GrizzlyBears.class})
class CarnageTyrantTest extends BaseCardTest {

    @Test
    @DisplayName("Carnage Tyrant cannot be countered by Cancel")
    void cannotBeCounteredByCancel() {
        CarnageTyrant tyrant = new CarnageTyrant();
        harness.setHand(player1, List.of(tyrant));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, tyrant.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Carnage Tyrant");
        harness.assertNotInGraveyard(player1, "Carnage Tyrant");
        harness.assertInGraveyard(player2, "Cancel");
    }

    @Test
    @DisplayName("Carnage Tyrant cannot be countered by counter-unless-pays abilities")
    void cannotBeCounteredByCounterUnlessPays() {
        harness.addToBattlefield(player2, new SpiketailHatchling());

        CarnageTyrant tyrant = new CarnageTyrant();
        harness.setHand(player1, List.of(tyrant));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.activateAbility(player2, 0, null, tyrant.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Carnage Tyrant");
    }

    @Test
    @DisplayName("Opponent cannot target Carnage Tyrant with spells")
    void opponentCannotTargetWithSpells() {
        Permanent tyrantPerm = addTyrantReady(player1);

        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.passPriority(player1);

        assertThatThrownBy(() -> gs.playCard(gd, player2, CastRequest.forCard(0).xValue(0).targetId(tyrantPerm.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
    }

    @Test
    @DisplayName("Controller can target own Carnage Tyrant with spells")
    void controllerCanTargetOwnTyrant() {
        Permanent tyrantPerm = addTyrantReady(player1);

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, tyrantPerm.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Giant Growth");
    }

    @Test
    @DisplayName("Controller's spell resolves on Carnage Tyrant despite hexproof")
    void controllerSpellResolvesOnTyrant() {
        Permanent tyrant = addTyrantReady(player1);
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, tyrant.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, tyrant)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, tyrant)).isEqualTo(9);
        harness.assertInGraveyard(player1, "Giant Growth");
    }

    @Test
    @DisplayName("Carnage Tyrant deals excess combat damage to defending player via trample")
    void trampleDealExcessDamageToPlayer() {
        harness.setLife(player2, 20);

        Permanent tyrantPerm = addTyrantReady(player1);
        tyrantPerm.setAttacking(true);

        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        // Carnage Tyrant is 7/6, blocker is 2/2 → assign lethal (2) to blocker, excess (5) to player
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 2,
                player2.getId(), 5
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Trample requires lethal damage to the blocker before damage to the player")
    void cannotTrampleWithoutAssigningLethalToBlocker() {
        Permanent tyrant = addTyrantReady(player1);
        tyrant.setAttacking(true);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(player1, 0, Map.of(
                harness.getPermanentId(player2, "Grizzly Bears"), 1,
                player2.getId(), 6
        ))).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Trample");
        harness.assertLife(player2, 20);
    }

    private Permanent addTyrantReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new CarnageTyrant());
        perm.setSummoningSick(false);
        return perm;
    }
}
