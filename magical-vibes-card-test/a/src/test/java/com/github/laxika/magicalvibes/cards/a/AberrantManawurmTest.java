package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DuelTactics;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Hurricane;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StokeTheFlames;
import com.github.laxika.magicalvibes.cards.s.StudiousFirstYearRampantGrowth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AberrantManawurm.class, Shock.class, Divination.class, Hurricane.class,
        GrizzlyBears.class, LightningBolt.class, Counterspell.class, DuelTactics.class,
        StokeTheFlames.class, StudiousFirstYearRampantGrowth.class})
class AberrantManawurmTest extends BaseCardTest {

    private Permanent addManawurm(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new AberrantManawurm());
        perm.setSummoningSick(false);
        return perm;
    }

    private void setUpMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    

    @Test
    @DisplayName("Casting a one-mana instant gives +1/+0 until end of turn")
    void castingOneManaInstantGivesPlusOne() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Shock()));
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Mana spent from a creature source counts once, not double")
    void castingWithCreatureManaCountsOnce() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addCreatureMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Shock()));
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Casting a three-mana sorcery gives +3/+0 until end of turn")
    void castingThreeManaSorceryGivesPlusThree() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setHand(player1, List.of(new Divination()));
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Casting an X spell gives boost equal to total mana spent, not just X")
    void castingXSpellUsesTotalManaSpent() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.setHand(player1, List.of(new Hurricane()));
        harness.castAndResolveSorcery(player1, 0, 3);

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Casting a creature spell does not boost Aberrant Manawurm")
    void castingCreatureDoesNotBoost() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Multiple instant casts stack the power boost")
    void multipleCastsStackBoost() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Shock()));
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(1);

        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isEqualTo(0);
    }

    @Test
    @DisplayName("Opponent's instant does not boost Aberrant Manawurm")
    void opponentInstantDoesNotBoost() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player2);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Shock()));

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("Power boost expires at end of turn")
    void powerBoostExpiresAtEndOfTurn() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Shock()));
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(1);

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("An X spell cast with X zero still counts its colored mana cost")
    void zeroXStillCountsColoredMana() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new Hurricane()));

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("A spell cast with flashback boosts by the flashback cost paid, not its mana value")
    void flashbackBoostsByFlashbackCostPaid() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);
        harness.setGraveyard(player1, List.of(new DuelTactics()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveFlashback(player1, 0, manawurm.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("Creatures tapped for convoke don't count as mana spent")
    void convokeDoesNotCountAsManaSpent() {
        Permanent manawurm = addManawurm(player1);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        setUpMainPhase(player1);
        harness.setHand(player1, List.of(new StokeTheFlames()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstantWithConvoke(player1, 0, List.of(player2.getId()),
                List.of(manawurm.getId(), bears.getId()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("Casting a prepared creature's sorcery copy boosts by the mana spent on that copy")
    void preparedSpellCopyBoostsByManaSpent() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);
        harness.castFromHand(player1, new StudiousFirstYearRampantGrowth(), "{G}");
        harness.passBothPriorities();
        Permanent student = findPermanent(player1, "Studious First-Year");
        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isZero();

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, student.getPreparedSpellCardId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }

    @Test
    @DisplayName("A spell countered before the ability resolves still boosts by the mana spent to cast it")
    void counteredSpellStillBoostsByTheManaSpentToCastIt() {
        Permanent manawurm = addManawurm(player1);
        setUpMainPhase(player1);
        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castSorcery(player1, 0, 0);
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, divination.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Divination");
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, manawurm)).isZero();
    }
}
