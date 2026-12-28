package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.d.DivingGriffin;
import com.github.laxika.magicalvibes.cards.w.WintermoonMesa;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Excise.class, DivingGriffin.class, WintermoonMesa.class})
class ExciseTest extends BaseCardTest {

    @Test
    @DisplayName("The attacking creature's controller declines and the creature is exiled")
    void controllerDeclinesAndCreatureIsExiled() {
        Permanent attacker = addAttacker(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castExcise(2, attacker.getId());

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Diving Griffin");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .contains("Diving Griffin");
    }

    @Test
    @DisplayName("The attacking creature is exiled automatically when its controller cannot pay")
    void cannotPayAutomaticallyExilesCreature() {
        addAttacker(player1);
        castExcise(2, harness.getPermanentId(player1, "Diving Griffin"));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Diving Griffin");
    }

    @Test
    @DisplayName("The attacking creature's controller can pay the announced X")
    void controllerPaysXAndCreatureStays() {
        Permanent attacker = addAttacker(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castExcise(2, attacker.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .doesNotContain("Diving Griffin");
    }

    @Test
    @DisplayName("With X equal to zero, paying zero keeps the target")
    void zeroXCanBePaidToKeepTarget() {
        Permanent attacker = addAttacker(player1);
        castExcise(0, attacker.getId());

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A target that stops attacking before resolution is no longer legal")
    void targetThatStopsAttackingBeforeResolutionIsNoLongerLegal() {
        Permanent attacker = addAttacker(player1);
        castExcise(2, attacker.getId());
        attacker.setAttacking(false);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .doesNotContain("Diving Griffin");
    }

    @Test
    @DisplayName("Excise cannot target a non-attacking creature")
    void cannotTargetNonAttackingCreature() {
        addAttacker(player1);
        Permanent nonAttacker = addCreatureReady(player1, new DivingGriffin());
        harness.setHand(player2, List.of(new Excise()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.castInstantForX(player2, 0, 2, List.of(nonAttacker.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacking creature");
    }

    @Test
    @DisplayName("With X equal to zero, the controller can decline and exile the target")
    void zeroXCanBeDeclined() {
        Permanent attacker = addAttacker(player1);
        castExcise(0, attacker.getId());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Diving Griffin");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName).contains("Diving Griffin");
    }

    @Test
    @DisplayName("The controller may activate mana abilities during resolution to pay")
    void controllerCanGenerateManaDuringResolution() {
        Permanent attacker = addAttacker(player1);
        Permanent land = harness.addToBattlefieldAndReturn(player1, new WintermoonMesa());
        land.untap();
        castExcise(1, attacker.getId());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        int landIndex = gd.playerBattlefields.get(player1.getId()).indexOf(land);
        gs.activateAbility(gd, player1, landIndex, null, 0, null, null, null, null, null, null);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.t.TaxTaker.class)
    @DisplayName("Paying {X} for the caster's Excise is a tax the caster's Tax Taker sees")
    void paymentIsATaxPaidToTheCaster() {
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.t.TaxTaker());
        Permanent attacker = addAttacker(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castExcise(2, attacker.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(2);
    }

    private void castExcise(int x, java.util.UUID targetId) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player2, List.of(new Excise()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        if (x > 0) {
            harness.addMana(player2, ManaColor.COLORLESS, x);
        }
        harness.castInstantForX(player2, 0, x, List.of(targetId));
    }

    private Permanent addAttacker(Player owner) {
        Permanent attacker = addCreatureReady(owner, new DivingGriffin());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(owner, List.of(gd.playerBattlefields.get(owner.getId()).indexOf(attacker))));
        return attacker;
    }
}
