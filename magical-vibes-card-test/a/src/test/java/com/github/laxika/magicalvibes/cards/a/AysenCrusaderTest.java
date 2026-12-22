package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BeastWalkers;
import com.github.laxika.magicalvibes.cards.g.GoblinDeathraiders;
import com.github.laxika.magicalvibes.cards.g.GuanYuSaintedWarrior;
import com.github.laxika.magicalvibes.cards.f.FolkOfAnHavva;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AysenCrusader.class, BeastWalkers.class, GoblinDeathraiders.class, FolkOfAnHavva.class,
        GuanYuSaintedWarrior.class})
class AysenCrusaderTest extends BaseCardTest {

    @Test
    @DisplayName("With no Soldiers or Warriors, it is 2/2")
    void baseIsTwoTwo() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(2);
    }

    @Test
    @DisplayName("Each Soldier and Warrior you control adds 1")
    void countsSoldiersAndWarriors() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        addCreatureReady(player1, new BeastWalkers());
        addCreatureReady(player1, new GoblinDeathraiders());

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(4);
    }

    @Test
    @DisplayName("Creatures that are neither Soldiers nor Warriors are ignored")
    void ignoresOtherCreatureTypes() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        addCreatureReady(player1, new FolkOfAnHavva());
        addCreatureReady(player1, new FolkOfAnHavva());

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(2);
    }

    @Test
    @DisplayName("Opponents' Soldiers and Warriors do not count")
    void ignoresOpponentSoldiers() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        addCreatureReady(player2, new BeastWalkers());
        addCreatureReady(player2, new GoblinDeathraiders());
        addCreatureReady(player1, new BeastWalkers());

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(3);
    }

    @Test
    @DisplayName("Counts a creature another effect has made a Warrior")
    void countsCreatureThatBecameWarrior() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        Permanent folk = addCreatureReady(player1, new FolkOfAnHavva());
        PermanentGrants.subtype(gd, folk, CardSubtype.WARRIOR);

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(3);
    }

    @Test
    @DisplayName("Without its ability it is 2/2, however many Soldiers and Warriors you control")
    void losingItsAbilityStopsCounting() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        addCreatureReady(player1, new BeastWalkers());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, crusader);

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(2);
    }

    @Test
    @DisplayName("A permanent that is both a Soldier and a Warrior is counted only once")
    void countsDualSubtypePermanentOnce() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        addCreatureReady(player1, new GuanYuSaintedWarrior());
        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(3);
    }

    @Test
    @DisplayName("It shrinks when a Soldier you control leaves the battlefield")
    void updatesWhenMatchingPermanentLeaves() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        Permanent soldier = addCreatureReady(player1, new BeastWalkers());
        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(3);
        gd.playerBattlefields.get(player1.getId()).remove(soldier);
        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(2);
    }

    @Test
    @DisplayName("It counts itself once when it becomes both a Soldier and a Warrior")
    void countsItselfOnceWhenItGainsBothRelevantTypes() {
        Permanent crusader = addCreatureReady(player1, new AysenCrusader());
        PermanentGrants.subtype(gd, crusader, CardSubtype.SOLDIER); PermanentGrants.subtype(gd, crusader, CardSubtype.WARRIOR);

        assertThat(gqs.getEffectivePower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, crusader)).isEqualTo(3);
    }

    @Test
    @DisplayName("In hand, its power and toughness count its owner's Soldiers and Warriors")
    void characteristicDefiningAbilityWorksInHand() {
        AysenCrusader crusader = new AysenCrusader();
        harness.setHand(player1, List.of(crusader));
        addCreatureReady(player1, new BeastWalkers());
        addCreatureReady(player2, new BeastWalkers());

        assertThat(gqs.getEffectiveCardPower(gd, crusader)).isEqualTo(3);
        assertThat(gqs.getEffectiveCardToughness(gd, crusader)).isEqualTo(3);
    }

    @Test
    @DisplayName("In the graveyard, its power and toughness count its owner's Soldiers and Warriors")
    void characteristicDefiningAbilityWorksInGraveyard() {
        AysenCrusader crusader = new AysenCrusader();
        harness.setGraveyard(player1, List.of(crusader));
        addCreatureReady(player1, new BeastWalkers());
        addCreatureReady(player1, new BeastWalkers());

        assertThat(gqs.getEffectiveCardPower(gd, crusader)).isEqualTo(4);
        assertThat(gqs.getEffectiveCardToughness(gd, crusader)).isEqualTo(4);
    }
}
