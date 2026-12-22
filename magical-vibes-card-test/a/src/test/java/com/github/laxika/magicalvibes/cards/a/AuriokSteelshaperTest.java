package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.f.Frogmite;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LeoninSkyhunter;
import com.github.laxika.magicalvibes.cards.n.NeurokHoversail;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.s.SunDroplet;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuriokSteelshaper.class, BludgeonBrawl.class, Frogmite.class, LeoninScimitar.class,
        LeoninSkyhunter.class, NeurokHoversail.class, Shatter.class, SunDroplet.class})
class AuriokSteelshaperTest extends BaseCardTest {

    @Test
    @DisplayName("Soldiers and Knights you control get +1/+1 only while Auriok Steelshaper is equipped")
    void buffsControlledSoldiersAndKnightsWhileEquipped() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new Frogmite());
        Permanent opponentKnight = harness.addToBattlefieldAndReturn(player2, new LeoninSkyhunter());

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);

        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(steelshaper.getId());

        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponentKnight)).isEqualTo(2);
    }

    @Test
    @DisplayName("The equipped Steelshaper itself gets +1/+1 when it is a Soldier")
    void buffsItselfWhileEquipped() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());

        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(1);

        hoversail.setAttachedTo(steelshaper.getId());

        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equip abilities of Equipment you control cost {1} less")
    void reducesEquipCost() {
        harness.addToBattlefield(player1, new AuriokSteelshaper());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Frogmite());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(scimitar), null, creature.getId());
        harness.passBothPriorities();

        assertThat(scimitar.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("An equip cost of {2} is paid with one mana")
    void reducesTwoManaEquipCostToOne() {
        harness.addToBattlefield(player1, new AuriokSteelshaper());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Frogmite());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, null, creature.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        harness.passBothPriorities();
        assertThat(hoversail.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("Two Steelshapers together reduce an equip cost of {2} to zero")
    void multipleSteelshapersReduceEquipCostToZero() {
        harness.addToBattlefield(player1, new AuriokSteelshaper());
        harness.addToBattlefield(player1, new AuriokSteelshaper());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Frogmite());

        harness.activateAbility(player1, 2, null, creature.getId());
        harness.passBothPriorities();

        assertThat(hoversail.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("An opponent's Steelshaper doesn't reduce the equip costs you pay")
    void opponentSteelshaperDoesNotReduceEquipCost() {
        harness.addToBattlefield(player2, new AuriokSteelshaper());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Frogmite());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, creature.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(hoversail.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("Moving the only Equipment from Steelshaper to another creature ends the bonus")
    void movingEquipmentAwayRemovesSoldierAndKnightBonus() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        hoversail.setAttachedTo(steelshaper.getId());
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 2, null, knight.getId());
        harness.passBothPriorities();

        assertThat(hoversail.getAttachedTo()).isEqualTo(knight.getId());
        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(2);
    }

    @Test
    @DisplayName("An Equipment controlled by an opponent still makes Steelshaper equipped")
    void equipmentControlledByOpponentStillEnablesBonus() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player2, new NeurokHoversail());
        hoversail.setAttachedTo(steelshaper.getId());

        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(3);
    }

    @Test
    @DisplayName("Bonuses of two equipped Steelshapers add up, but a second Equipment on one adds nothing")
    void equippedSteelshapersBonusesStackButMultipleEquipmentDoesNotMultiplyBonus() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent firstHoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        Permanent secondHoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        Permanent extraHoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        firstHoversail.setAttachedTo(first.getId());
        secondHoversail.setAttachedTo(second.getId());
        extraHoversail.setAttachedTo(first.getId());

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(4);
    }

    @Test
    @CardUsed({AuriokSteelshaper.class, LeoninSkyhunter.class, NeurokHoversail.class, Shatter.class})
    @DisplayName("Destroying the only Equipment attached to Steelshaper ends the bonus")
    void destroyingEquipmentEndsBonus() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent hoversail = harness.addToBattlefieldAndReturn(player1, new NeurokHoversail());
        hoversail.setAttachedTo(steelshaper.getId());
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, hoversail.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(hoversail);
        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(2);
    }

    @Test
    @CardUsed({AuriokSteelshaper.class, BludgeonBrawl.class, LeoninSkyhunter.class, SunDroplet.class})
    @DisplayName("An artifact that Bludgeon Brawl made an Equipment equips for {1} less and enables the bonus")
    void artifactMadeEquipmentIsReducedAndEnablesBonus() {
        Permanent steelshaper = harness.addToBattlefieldAndReturn(player1, new AuriokSteelshaper());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent droplet = harness.addToBattlefieldAndReturn(player1, new SunDroplet());
        harness.addToBattlefield(player1, new BludgeonBrawl());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 2, null, steelshaper.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        harness.passBothPriorities();

        assertThat(droplet.getAttachedTo()).isEqualTo(steelshaper.getId());
        assertThat(gqs.getEffectivePower(gd, steelshaper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, steelshaper)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(3);
    }
}
