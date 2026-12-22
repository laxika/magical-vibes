package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.m.MonstrousRage;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.Persuasion;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ATaleForTheAges.class, GrizzlyBears.class, Pacifism.class, Opalescence.class,
        LeoninScimitar.class, MonstrousRage.class, Persuasion.class})
class ATaleForTheAgesTest extends BaseCardTest {

    private Permanent attachPacifism(Permanent creature, UUID controllerId) {
        Permanent aura = harness.addToBattlefieldAndReturn(
                controllerId.equals(player1.getId()) ? player1 : player2, new Pacifism());
        aura.setAttachedTo(creature.getId());
        return aura;
    }

    @Test
    @DisplayName("Enchanted creatures you control get +2/+2")
    void boostsEnchantedCreaturesYouControl() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent enchantedBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent unenchantedBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attachPacifism(enchantedBear, player1.getId());

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, unenchantedBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, unenchantedBear)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature is boosted when enchanted by an Aura controlled by another player")
    void auraControllerDoesNotMatter() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent enchantedBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attachPacifism(enchantedBear, player2.getId());

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(4);
    }

    @Test
    @DisplayName("Enchanted creatures controlled by an opponent are not boosted")
    void doesNotBoostOpponentCreatures() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent enchantedBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        attachPacifism(enchantedBear, player2.getId());

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost ends when the creature is no longer enchanted")
    void boostEndsWhenAuraIsRemoved() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent enchantedBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = attachPacifism(enchantedBear, player1.getId());

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost ends when A Tale for the Ages leaves the battlefield")
    void boostEndsWhenTaleIsRemoved() {
        Permanent tale = harness.addToBattlefieldAndReturn(player1, new ATaleForTheAges());
        Permanent enchantedBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attachPacifism(enchantedBear, player1.getId());

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(tale);

        assertThat(gqs.getEffectivePower(gd, enchantedBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, enchantedBear)).isEqualTo(2);
    }

    @Test
    @DisplayName("Multiple Auras do not multiply the bonus and one remaining Aura preserves it")
    void multipleAurasGiveOneBonus() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent firstAura = attachPacifism(bear, player1.getId());
        attachPacifism(bear, player2.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(firstAura);

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(4);
    }

    @Test
    @DisplayName("Multiple copies each boost an enchanted creature")
    void multipleCopiesStack() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attachPacifism(bear, player1.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(6);
    }

    @Test
    @DisplayName("An animated and enchanted A Tale for the Ages receives its own bonus")
    void animatedEnchantedTaleBoostsItself() {
        harness.addToBattlefield(player1, new Opalescence());
        Permanent tale = harness.addToBattlefieldAndReturn(player1, new ATaleForTheAges());
        attachPacifism(tale, player2.getId());

        assertThat(gqs.getEffectivePower(gd, tale)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, tale)).isEqualTo(4);
    }

    @Test
    @DisplayName("A creature that is only equipped is not enchanted and gets no bonus")
    void equipmentDoesNotCount() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(bear.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(3);
    }

    @Test
    @DisplayName("A Role token makes the creature enchanted")
    void roleTokenCounts() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MonstrousRage()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bear.getId());

        // 2/2, +2/+0 from Monstrous Rage, +1/+1 from the Monster Role, +2/+2 from A Tale for the Ages
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(5);
    }

    @Test
    @DisplayName("An opponent's creature gets the bonus once you gain control of it with an Aura")
    void stolenCreatureIsBoosted() {
        harness.addToBattlefield(player1, new ATaleForTheAges());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Persuasion()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castEnchantment(player1, 0, bear.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bear);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(4);
    }
}
