package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StaticSnare.class, DarksteelRelic.class, Forest.class, GrizzlyBears.class, Naturalize.class})
class StaticSnareTest extends BaseCardTest {

    @Test
    @DisplayName("Costs {1} less for each attacking creature and exiles an opposing artifact")
    void costReductionAndArtifactExile() {
        Permanent attacker1 = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker2 = addCreatureReady(player2, new GrizzlyBears());
        attacker1.setAttacking(true);
        attacker2.setAttacking(true);
        Permanent relic = harness.addToBattlefieldAndReturn(player2, new DarksteelRelic());

        prepareCast(2);
        harness.castEnchantment(player1, 0, relic.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Darksteel Relic");
    }

    @Test
    @DisplayName("Exiled permanent returns when Static Snare leaves the battlefield")
    void exiledPermanentReturnsWhenSourceLeaves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAndResolve(target);

        Permanent snare = findPermanent(player1, "Static Snare");
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, snare.getId());

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void doesNotReduceCostWithoutAttackingCreatures() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareCast(3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    void cannotTargetOwnPermanentOrLand() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        prepareCast(4);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact or creature an opponent controls");

        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        prepareCast(4);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact or creature an opponent controls");
    }

    @Test
    void canBeCastDuringOpponentsCombatWithAttackerDiscount() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareCast(3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passPriority(player2);

        harness.castEnchantment(player1, 0, attacker.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Static Snare");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(attacker.getCard().getId())).isNotNull();
    }

    @Test
    void ownAttackersCanReduceCostToOneWhiteMana() {
        for (int i = 0; i < 5; i++) {
            Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
            attacker.setAttacking(true);
        }
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarksteelRelic());
        prepareCast(0);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        harness.castEnchantment(player1, 0, target.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        resolveAllTriggers();

        assertThat(gd.findExiledCard(target.getCard().getId())).isNotNull();
    }

    @Test
    void sourceLeavingBeforeEnterTriggerResolvesDoesNotExileTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareCast(4);
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();

        Permanent snare = findPermanent(player1, "Static Snare");
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, snare.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Static Snare");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(target.getCard().getId())).isNull();
    }

    private void castAndResolve(Permanent target) {
        prepareCast(4);
        harness.castEnchantment(player1, 0, target.getId());
        resolveAllTriggers();
    }

    private void prepareCast(int genericMana) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new StaticSnare()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, genericMana);
    }
}
