package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.g.GustcloakHarrier;
import com.github.laxika.magicalvibes.cards.g.GustcloakRunner;
import com.github.laxika.magicalvibes.cards.i.Imagecrafter;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenBrigadier.class, AvenSoulgazer.class, GustcloakRunner.class,
        GustcloakHarrier.class, ElvishWarrior.class})
class AvenBrigadierTest extends BaseCardTest {
    @Test
    @DisplayName("Bird Soldiers entering later receive both bonuses until the Brigadier leaves")
    void buffsLaterCreaturesOnlyWhileOnBattlefield() {
        Permanent baseline = harness.addToBattlefieldAndReturn(player1, new GustcloakHarrier());
        int basePower = gqs.getEffectivePower(gd, baseline);
        int baseToughness = gqs.getEffectiveToughness(gd, baseline);
        Permanent brigadier = harness.enterBattlefieldAndReturn(player1, new AvenBrigadier());
        Permanent laterCreature = harness.enterBattlefieldAndReturn(player2, new GustcloakHarrier());

        assertThat(gqs.getEffectivePower(gd, laterCreature)).isEqualTo(basePower + 2);
        assertThat(gqs.getEffectiveToughness(gd, laterCreature)).isEqualTo(baseToughness + 2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, brigadier));

        assertThat(gqs.getEffectivePower(gd, baseline)).isEqualTo(basePower);
        assertThat(gqs.getEffectiveToughness(gd, baseline)).isEqualTo(baseToughness);
        assertThat(gqs.getEffectivePower(gd, laterCreature)).isEqualTo(basePower);
        assertThat(gqs.getEffectiveToughness(gd, laterCreature)).isEqualTo(baseToughness);
    }

    @Test
    @DisplayName("Birds and Soldiers get +1/+1, and creatures with both types get +2/+2")
    void buffsBirdsAndSoldiers() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenSoulgazer());
        Permanent soldier = harness.addToBattlefieldAndReturn(player1, new GustcloakRunner());
        Permanent birdAndSoldier = harness.addToBattlefieldAndReturn(player1, new GustcloakHarrier());
        int birdBasePower = gqs.getEffectivePower(gd, bird);
        int birdBaseToughness = gqs.getEffectiveToughness(gd, bird);
        int soldierBasePower = gqs.getEffectivePower(gd, soldier);
        int soldierBaseToughness = gqs.getEffectiveToughness(gd, soldier);
        int birdAndSoldierBasePower = gqs.getEffectivePower(gd, birdAndSoldier);
        int birdAndSoldierBaseToughness = gqs.getEffectiveToughness(gd, birdAndSoldier);
        harness.addToBattlefield(player1, new AvenBrigadier());

        assertThat(gqs.getEffectivePower(gd, bird)).isEqualTo(birdBasePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, bird)).isEqualTo(birdBaseToughness + 1);
        assertThat(gqs.getEffectivePower(gd, soldier)).isEqualTo(soldierBasePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, soldier)).isEqualTo(soldierBaseToughness + 1);
        assertThat(gqs.getEffectivePower(gd, birdAndSoldier)).isEqualTo(birdAndSoldierBasePower + 2);
        assertThat(gqs.getEffectiveToughness(gd, birdAndSoldier)).isEqualTo(birdAndSoldierBaseToughness + 2);
    }

    @Test
    @DisplayName("Aven Brigadier does not buff itself")
    void doesNotBuffItself() {
        AvenBrigadier card = new AvenBrigadier();
        card.setPower(10);
        card.setToughness(10);
        Permanent brigadier = harness.addToBattlefieldAndReturn(player1, card);

        assertThat(gqs.getEffectivePower(gd, brigadier)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, brigadier)).isEqualTo(10);
    }

    @Test
    @DisplayName("Aven Brigadier buffs Birds and Soldiers controlled by an opponent")
    void buffsOpponentsBirdsAndSoldiers() {
        Permanent bird = harness.addToBattlefieldAndReturn(player2, new AvenSoulgazer());
        Permanent soldier = harness.addToBattlefieldAndReturn(player2, new GustcloakRunner());
        int birdBasePower = gqs.getEffectivePower(gd, bird);
        int birdBaseToughness = gqs.getEffectiveToughness(gd, bird);
        int soldierBasePower = gqs.getEffectivePower(gd, soldier);
        int soldierBaseToughness = gqs.getEffectiveToughness(gd, soldier);

        harness.addToBattlefield(player1, new AvenBrigadier());

        assertThat(gqs.getEffectivePower(gd, bird)).isEqualTo(birdBasePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, bird)).isEqualTo(birdBaseToughness + 1);
        assertThat(gqs.getEffectivePower(gd, soldier)).isEqualTo(soldierBasePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, soldier)).isEqualTo(soldierBaseToughness + 1);
    }

    @Test
    @DisplayName("Aven Brigadier does not buff creatures without either type")
    void doesNotBuffOtherCreatureTypes() {
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        int basePower = gqs.getEffectivePower(gd, otherCreature);
        int baseToughness = gqs.getEffectiveToughness(gd, otherCreature);

        harness.addToBattlefield(player1, new AvenBrigadier());

        assertThat(gqs.getEffectivePower(gd, otherCreature)).isEqualTo(basePower);
        assertThat(gqs.getEffectiveToughness(gd, otherCreature)).isEqualTo(baseToughness);
    }

    @Test
    @DisplayName("A creature that becomes a Bird gets +1/+1")
    @CardUsed(Imagecrafter.class)
    void buffsCreatureThatBecomesBird() {
        addCreatureReady(player1, new Imagecrafter());
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        int basePower = gqs.getEffectivePower(gd, warrior);
        int baseToughness = gqs.getEffectiveToughness(gd, warrior);
        harness.addToBattlefield(player1, new AvenBrigadier());

        changeCreatureType(warrior, CardSubtype.BIRD);

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(basePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(baseToughness + 1);
    }

    @Test
    @DisplayName("A Bird Soldier that becomes only a Soldier keeps just one +1/+1 bonus")
    @CardUsed(Imagecrafter.class)
    void losesOneBonusWhenOneTypeIsLost() {
        addCreatureReady(player1, new Imagecrafter());
        Permanent harrier = harness.addToBattlefieldAndReturn(player1, new GustcloakHarrier());
        int basePower = gqs.getEffectivePower(gd, harrier);
        int baseToughness = gqs.getEffectiveToughness(gd, harrier);
        harness.addToBattlefield(player1, new AvenBrigadier());

        changeCreatureType(harrier, CardSubtype.SOLDIER);

        assertThat(gqs.getEffectivePower(gd, harrier)).isEqualTo(basePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, harrier)).isEqualTo(baseToughness + 1);
    }

    /** Activates the Imagecrafter, which must be player1's first permanent. */
    private void changeCreatureType(Permanent target, CardSubtype type) {
        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, type.name());
    }

    @Test
    @DisplayName("Two Aven Brigadiers buff each other for both creature types")
    void twoBrigadiersBuffEachOther() {
        AvenBrigadier firstCard = new AvenBrigadier();
        firstCard.setPower(10);
        firstCard.setToughness(10);
        AvenBrigadier secondCard = new AvenBrigadier();
        secondCard.setPower(10);
        secondCard.setToughness(10);

        Permanent first = harness.addToBattlefieldAndReturn(player1, firstCard);
        Permanent second = harness.addToBattlefieldAndReturn(player1, secondCard);

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(12);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(12);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(12);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(12);
    }
}
