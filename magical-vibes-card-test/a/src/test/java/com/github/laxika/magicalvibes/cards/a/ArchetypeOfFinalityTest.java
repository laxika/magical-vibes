package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BalefulEidolon;
import com.github.laxika.magicalvibes.cards.f.FetidImp;
import com.github.laxika.magicalvibes.cards.h.HedronBlade;
import com.github.laxika.magicalvibes.cards.p.PerilousMyr;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({ArchetypeOfFinality.class, FetidImp.class, BalefulEidolon.class, HedronBlade.class, PerilousMyr.class})
class ArchetypeOfFinalityTest extends BaseCardTest {

    @Test
    @DisplayName("Gives your creatures deathtouch and removes it from opposing creatures")
    void givesDeathtouchToOwnCreaturesAndRemovesItFromOpponents() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent ownCreature = addCreatureReady(player1, new FetidImp());
        Permanent opposingCreature = addCreatureReady(player2, new BalefulEidolon());

        assertThat(gqs.hasKeyword(gd, archetype, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Prevents an opposing creature from gaining deathtouch")
    void preventsOpposingCreatureFromGainingDeathtouch() {
        addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent opposingImp = addCreatureReady(player2, new FetidImp());
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("A prevented one-shot deathtouch grant does not appear after the restriction leaves")
    void preventedGrantDoesNotAppearAfterRestrictionLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent opposingImp = addCreatureReady(player2, new FetidImp());
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("A deathtouch counter gives an opposing creature deathtouch only once Archetype has left")
    void deathtouchCounterWorksOnlyAfterRestrictionLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent opposingImp = addCreatureReady(player2, new FetidImp());
        opposingImp.setCounterCount(CounterType.DEATHTOUCH, 1);

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Hedron Blade's prevented deathtouch does not appear after the restriction leaves")
    void preventedHedronBladeGrantDoesNotAppearAfterRestrictionLeaves() {
        Permanent attacker = addCreatureReady(player1, new PerilousMyr());
        Permanent blade = harness.addToBattlefieldAndReturn(player1, new HedronBlade());
        blade.setAttachedTo(attacker.getId());
        Permanent archetype = addCreatureReady(player2, new ArchetypeOfFinality());
        addCreatureReady(player2, new PerilousMyr());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DEATHTOUCH)).isFalse();

        gd.playerBattlefields.get(player2.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("An opposing creature with a deathtouch counter that died deals damage without deathtouch")
    void deadCreatureWithDeathtouchCounterDealsDamageWithoutDeathtouch() {
        Permanent myr = addCreatureReady(player1, new PerilousMyr());
        myr.setCounterCount(CounterType.DEATHTOUCH, 1);
        Permanent archetype = addCreatureReady(player2, new ArchetypeOfFinality());
        addCreatureReady(player2, new FetidImp());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        resolveCombat();
        harness.assertInGraveyard(player1, "Perilous Myr");

        harness.handlePermanentChosen(player1, archetype.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Archetype of Finality");
        assertThat(archetype.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("A temporary grant created before Archetype enters resumes when it leaves")
    void existingTemporaryGrantResumesAfterRestrictionLeaves() {
        Permanent opposingImp = addCreatureReady(player2, new FetidImp());
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isTrue();

        Permanent archetype = addCreatureReady(player1, new ArchetypeOfFinality());
        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingImp, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Opposing Archetypes prevent deathtouch on both sides regardless of entry order")
    void opposingArchetypesPreventDeathtouchOnBothSides() {
        Permanent first = addCreatureReady(player1, new ArchetypeOfFinality());
        assertThat(gqs.hasKeyword(gd, first, Keyword.DEATHTOUCH)).isTrue();

        Permanent second = addCreatureReady(player2, new ArchetypeOfFinality());
        Permanent laterOwnCreature = addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent laterOpposingCreature = addCreatureReady(player2, new ArchetypeOfFinality());

        assertThat(gqs.hasKeyword(gd, first, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, second, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, laterOwnCreature, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, laterOpposingCreature, Keyword.DEATHTOUCH)).isFalse();

        gd.playerBattlefields.get(player1.getId()).clear();

        assertThat(gqs.hasKeyword(gd, second, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, laterOpposingCreature, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Printed deathtouch returns and your granted deathtouch ends when Archetype leaves")
    void leavingRestoresPrintedDeathtouchAndEndsOwnGrant() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfFinality());
        Permanent ownCreature = addCreatureReady(player1, new FetidImp());
        Permanent opposingCreature = addCreatureReady(player2, new BalefulEidolon());

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.DEATHTOUCH)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.DEATHTOUCH)).isTrue();
    }
}
