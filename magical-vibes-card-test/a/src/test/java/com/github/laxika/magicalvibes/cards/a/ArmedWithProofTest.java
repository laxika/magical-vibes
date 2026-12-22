package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CaseOfThePilferedProof;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GraniteWitness;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RedHerring;
import com.github.laxika.magicalvibes.cards.v.ValMaroonedSurveyor;
import com.github.laxika.magicalvibes.cards.w.Wrench;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmedWithProof.class, GrizzlyBears.class, ValMaroonedSurveyor.class, CaseOfThePilferedProof.class,
        GraniteWitness.class, Disenchant.class, RedHerring.class, Wrench.class})
class ArmedWithProofTest extends BaseCardTest {

    @Test
    @DisplayName("Investigates twice when it enters the battlefield")
    void investigatesTwiceWhenItEnters() {
        castArmedWithProof();

        assertThat(findPermanents(player1, "Clue")).hasSize(2);
    }

    @Test
    @DisplayName("Clues you control become Equipment and can equip creatures")
    void cluesBecomeEquipmentAndCanEquipCreatures() {
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasEffectiveSubtype(gd, clue, CardSubtype.EQUIPMENT)).isTrue();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clue), 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(clue.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Each investigation is its own token creation, so a solved Case of the Pilfered Proof adds a Clue to each")
    void eachInvestigationGetsTheTokenAddition() {
        harness.addToBattlefield(player1, new CaseOfThePilferedProof());
        harness.addToBattlefield(player1, new GraniteWitness());
        harness.addToBattlefield(player1, new GraniteWitness());
        harness.addToBattlefield(player1, new GraniteWitness());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        resolveAllTriggers();
        assertThat(findPermanent(player1, "Case of the Pilfered Proof").isSolved()).isTrue();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        castArmedWithProof();

        assertThat(findPermanents(player1, "Clue")).hasSize(4);
    }

    private void castArmedWithProof() {
        harness.castFromHand(player1, new ArmedWithProof(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Investigating twice creates Clues in two separate events")
    void investigatesAsTwoSeparateActions() {
        harness.addToBattlefield(player1, new ValMaroonedSurveyor());
        int ownLife = gd.getLife(player1.getId());
        int opponentLife = gd.getLife(player2.getId());

        castArmedWithProof();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).hasSize(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(ownLife + 4);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLife - 4);
    }

    @Test
    @DisplayName("Two Clues attached to the same creature each give it +2/+0")
    void multipleEquippedCluesStackTheirBonuses() {
        castArmedWithProof();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        for (Permanent clue : findPermanents(player1, "Clue")) {
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clue),
                    1, null, creature.getId());
            harness.passBothPriorities();
            assertThat(clue.getAttachedTo()).isEqualTo(creature.getId());
        }

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("An attached Clue can still be sacrificed to draw a card, which ends its bonus")
    void equippedClueRetainsItsSacrificeAndDrawAbility() {
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clue),
                1, null, creature.getId());
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handSize = gd.playerHands.get(player1.getId()).size();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clue),
                0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(clue);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize + 1);
    }

    @Test
    @DisplayName("Only Clues its controller currently controls are Equipment")
    void onlyCluesCurrentlyControlledByTheEnchantmentControllerBecomeEquipment() {
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        gd.playerBattlefields.get(player1.getId()).remove(clue);
        gd.playerBattlefields.get(player2.getId()).add(clue);

        assertThat(gqs.hasEffectiveSubtype(gd, clue, CardSubtype.CLUE)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, clue, CardSubtype.EQUIPMENT)).isFalse();

        gd.playerBattlefields.get(player2.getId()).remove(clue);
        gd.playerBattlefields.get(player1.getId()).add(clue);

        assertThat(gqs.hasEffectiveSubtype(gd, clue, CardSubtype.EQUIPMENT)).isTrue();
    }

    @Test
    @DisplayName("A creature equipped with one Clue gets +2/+0 for each Armed with Proof you control")
    void eachCopyGrantsItsOwnBonusToAClue() {
        harness.addToBattlefield(player1, new ArmedWithProof());
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        activateClueAbility(clue, 1, creature);
        harness.passBothPriorities();

        assertThat(clue.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("An attached Clue becomes unattached when Armed with Proof leaves the battlefield")
    void clueBecomesUnattachedWhenTheEnchantmentLeaves() {
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        activateClueAbility(clue, 1, creature);
        harness.passBothPriorities();
        assertThat(clue.getAttachedTo()).isEqualTo(creature.getId());

        disenchantArmedWithProof();

        assertThat(findPermanents(player1, "Armed with Proof")).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(clue);
        assertThat(clue.isAttached()).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, clue, CardSubtype.EQUIPMENT)).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equip doesn't attach the Clue if Armed with Proof left the battlefield in response")
    void equipDoesNothingWhenTheEnchantmentLeavesInResponse() {
        castArmedWithProof();
        Permanent clue = findPermanents(player1, "Clue").getFirst();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        activateClueAbility(clue, 1, creature);

        disenchantArmedWithProof();
        assertThat(findPermanents(player1, "Armed with Proof")).isEmpty();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(clue.isAttached()).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("A Clue that is also a creature can activate equip but doesn't become attached")
    void creatureClueDoesNotBecomeAttached() {
        harness.addToBattlefield(player1, new ArmedWithProof());
        Permanent herring = harness.addToBattlefieldAndReturn(player1, new RedHerring());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.hasEffectiveSubtype(gd, herring, CardSubtype.EQUIPMENT)).isTrue();

        activateClueAbility(herring, 1, creature);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(herring.isAttached()).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, herring)).isEqualTo(2);
    }

    @Test
    @DisplayName("A nontoken Clue Equipment keeps its own bonus and gains +2/+0 and a second equip ability")
    void nontokenClueEquipmentGainsTheBonusAndEquip() {
        harness.addToBattlefield(player1, new ArmedWithProof());
        Permanent wrench = harness.addToBattlefieldAndReturn(player1, new Wrench());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        // Wrench's own abilities are its draw ability and its equip; the granted equip comes after them.
        activateClueAbility(wrench, 2, creature);
        harness.passBothPriorities();

        assertThat(wrench.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    private void activateClueAbility(Permanent clue, int abilityIndex, Permanent target) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clue),
                abilityIndex, null, target.getId());
    }

    private void disenchantArmedWithProof() {
        Permanent enchantment = findPermanent(player1, "Armed with Proof");
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, enchantment.getId());
    }
}
