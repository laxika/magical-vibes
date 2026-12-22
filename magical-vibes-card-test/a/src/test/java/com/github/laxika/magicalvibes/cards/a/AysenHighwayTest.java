package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrimsonWisps;
import com.github.laxika.magicalvibes.cards.m.MindBend;
import com.github.laxika.magicalvibes.cards.n.NiveousWisps;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.r.Roterothopter;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AysenHighway.class, AysenCrusader.class, AnHavvaTownship.class, Roterothopter.class,
        Plains.class, Opalescence.class, NiveousWisps.class, CrimsonWisps.class, MindBend.class})
class AysenHighwayTest extends BaseCardTest {

    @Test
    @DisplayName("White creatures gain plainswalk, including the opponent's")
    void grantsPlainswalkToWhiteCreatures() {
        harness.addToBattlefield(player1, new AysenHighway());
        harness.addToBattlefield(player1, new AysenCrusader());
        harness.addToBattlefield(player2, new AysenCrusader());

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Aysen Crusader"), Keyword.PLAINSWALK)).isTrue();
        assertThat(gqs.hasKeyword(gd, findPermanent(player2, "Aysen Crusader"), Keyword.PLAINSWALK)).isTrue();
    }

    @Test
    @DisplayName("Non-white creatures do not gain plainswalk")
    void doesNotGrantToNonWhiteCreatures() {
        harness.addToBattlefield(player1, new AysenHighway());
        harness.addToBattlefield(player1, new Roterothopter());

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Roterothopter"), Keyword.PLAINSWALK)).isFalse();
    }

    @Test
    @DisplayName("Aysen Highway does not grant plainswalk to itself while it is only an enchantment")
    void doesNotGrantToNonCreatureEnchantment() {
        Permanent highway = harness.addToBattlefieldAndReturn(player1, new AysenHighway());

        assertThat(gqs.hasKeyword(gd, highway, Keyword.PLAINSWALK)).isFalse();
    }

    @Test
    @CardUsed(Opalescence.class)
    @DisplayName("Aysen Highway grants plainswalk to itself when Opalescence makes it a white creature")
    void grantsPlainswalkToAnimatedHighway() {
        Permanent highway = harness.addToBattlefieldAndReturn(player1, new AysenHighway());
        harness.addToBattlefield(player2, new Opalescence());

        assertThat(gqs.isCreature(gd, highway)).isTrue();
        assertThat(gqs.hasKeyword(gd, highway, Keyword.PLAINSWALK)).isTrue();
    }

    @Test
    @DisplayName("White creatures entering after Aysen Highway immediately have plainswalk")
    void grantsPlainswalkToLaterCreature() {
        harness.addToBattlefield(player1, new AysenHighway());

        Permanent crusader = harness.addToBattlefieldAndReturn(player2, new AysenCrusader());

        assertThat(gqs.hasKeyword(gd, crusader, Keyword.PLAINSWALK)).isTrue();
    }

    @Test
    @DisplayName("Grant is removed when Aysen Highway leaves the battlefield")
    void grantRemovedWhenSourceLeaves() {
        Permanent highway = harness.addToBattlefieldAndReturn(player1, new AysenHighway());
        harness.addToBattlefield(player1, new AysenCrusader());

        Permanent crusader = findPermanent(player1, "Aysen Crusader");
        assertThat(gqs.hasKeyword(gd, crusader, Keyword.PLAINSWALK)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(highway);

        assertThat(gqs.hasKeyword(gd, crusader, Keyword.PLAINSWALK)).isFalse();
    }

    @Test
    @CardUsed(Plains.class)
    @DisplayName("White creature can't be blocked when defender controls a Plains")
    void plainswalkPreventsBlockingWithPlains() {
        harness.addToBattlefield(player1, new AysenHighway());
        harness.addToBattlefield(player2, new Plains());

        Permanent blocker = declareCombat();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(blockAssignment(blocker))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("White creature can be blocked when defender controls no Plains, even with another land")
    void plainswalkAllowsBlockingWithoutPlains() {
        harness.addToBattlefield(player1, new AysenHighway());
        harness.addToBattlefield(player2, new AnHavvaTownship());

        Permanent blocker = declareCombat();

        gs.declareBlockers(gd, player2, List.of(blockAssignment(blocker)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("White creature can be blocked when only its own controller controls a Plains")
    void attackersOwnPlainsDoesNotMatter() {
        harness.addToBattlefield(player1, new AysenHighway());
        harness.addToBattlefield(player1, new Plains());

        Permanent blocker = declareCombat();

        gs.declareBlockers(gd, player2, List.of(blockAssignment(blocker)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Aysen Highway's controller can't block an opponent's white creature while controlling a Plains")
    void plainswalkAppliesAgainstHighwaysController() {
        harness.addToBattlefield(player2, new AysenHighway());
        harness.addToBattlefield(player2, new Plains());

        Permanent blocker = declareCombat();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(blockAssignment(blocker))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("A nonwhite creature has plainswalk while an effect makes it white")
    void grantsPlainswalkToCreatureThatBecomesWhite() {
        harness.addToBattlefield(player1, new AysenHighway());
        Permanent roterothopter = harness.addToBattlefieldAndReturn(player1, new Roterothopter());
        harness.setHand(player1, List.of(new NiveousWisps()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, roterothopter.getId());

        assertThat(gqs.hasKeyword(gd, roterothopter, Keyword.PLAINSWALK)).isTrue();
    }

    @Test
    @DisplayName("A white creature loses plainswalk while an effect makes it another color")
    void whiteCreatureThatBecomesRedLosesPlainswalk() {
        harness.addToBattlefield(player1, new AysenHighway());
        Permanent crusader = harness.addToBattlefieldAndReturn(player1, new AysenCrusader());
        harness.setHand(player1, List.of(new CrimsonWisps()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, crusader.getId());

        assertThat(gqs.hasKeyword(gd, crusader, Keyword.PLAINSWALK)).isFalse();
    }

    @Test
    @DisplayName("Changing Plains to Island in Aysen Highway's text makes it grant islandwalk instead")
    void textChangeReplacesGrantedLandwalk() {
        Permanent highway = harness.addToBattlefieldAndReturn(player1, new AysenHighway());
        Permanent crusader = harness.addToBattlefieldAndReturn(player1, new AysenCrusader());
        harness.setHand(player1, List.of(new MindBend()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, highway.getId());
        harness.handleListChoice(player1, "PLAINS");
        harness.handleListChoice(player1, "ISLAND");

        assertThat(gqs.hasKeyword(gd, crusader, Keyword.PLAINSWALK)).isFalse();
        assertThat(gqs.hasKeyword(gd, crusader, Keyword.ISLANDWALK)).isTrue();
    }

    private Permanent declareCombat() {
        Permanent attacker = addCreatureReady(player1, new AysenCrusader());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new Roterothopter());
        prepareDeclareBlockers();

        return blocker;
    }

    private BlockerAssignment blockAssignment(Permanent blocker) {
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId())
                .indexOf(findPermanent(player1, "Aysen Crusader"));
        return new BlockerAssignment(blockerIdx, attackerIdx);
    }
}
