package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BalduvianWarlord;
import com.github.laxika.magicalvibes.cards.n.NightscapeFamiliar;
import com.github.laxika.magicalvibes.cards.s.SeaSnidd;
import com.github.laxika.magicalvibes.cards.t.ThornscapeFamiliar;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmphibiousKavu.class, BalduvianWarlord.class,SeaSnidd.class, NightscapeFamiliar.class, ThornscapeFamiliar.class, Terminate.class})
class AmphibiousKavuTest extends BaseCardTest {

    @Test
    @DisplayName("Amphibious Kavu gets +3/+3 when blocked by a blue creature")
    void becomesBlockedByBlueCreatureBoosts() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new SeaSnidd());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Amphibious Kavu gets +3/+3 when blocking a black creature")
    void blocksBlackCreatureBoosts() {
        addCreatureReady(player1, new NightscapeFamiliar());
        Permanent kavu = addKavu(player2);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Amphibious Kavu does not get a boost from a creature of another color")
    void doesNotBoostForOtherColor() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new ThornscapeFamiliar());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isZero();
    }

    @Test
    @DisplayName("Amphibious Kavu gets only one boost when blocked by multiple matching creatures")
    void multipleMatchingBlockersBoostOnce() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new SeaSnidd());
        addCreatureReady(player2, new NightscapeFamiliar());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Amphibious Kavu gets only one boost when blocking multiple matching creatures")
    void multipleMatchingAttackersBoostOnce() {
        AmphibiousKavu card = new AmphibiousKavu();
        card.addStaticEffect(new CanBlockAnyNumberOfCreaturesEffect());
        Permanent kavu = addCreatureReady(player2, card);
        Permanent seaSnidd = addCreatureReady(player1, new SeaSnidd());
        Permanent nightscapeFamiliar = addCreatureReady(player1, new NightscapeFamiliar());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(0, 1)));
        harness.passUntil(TurnStep.COMBAT_DAMAGE);

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);

        harness.handleCombatDamageAssigned(player2, 0, Map.of(
                seaSnidd.getId(), 3,
                nightscapeFamiliar.getId(), 2));
    }

    @Test
    @DisplayName("Amphibious Kavu's boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new SeaSnidd());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isZero();
    }

    @Test
    @DisplayName("A matching blocker among nonmatching blockers gives exactly one boost")
    void mixedColorBlockersBoostOnce() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new ThornscapeFamiliar());
        addCreatureReady(player2, new NightscapeFamiliar());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("The boost still resolves after the matching blocker is destroyed")
    void matchingBlockerLeavingDoesNotPreventBoost() {
        Permanent kavu = addKavu(player1);
        Permanent blocker = addCreatureReady(player2, new SeaSnidd());
        harness.setHand(player1, List.of(new Terminate()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player1, 0, blocker.getId());
        harness.assertNotOnBattlefield(player2, "Sea Snidd");
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Blocked by a green creature, Amphibious Kavu gets the boost when an effect adds a blue blocker")
    void matchingBlockerAddedByEffectBoosts() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new ThornscapeFamiliar());

        moveSeaSniddToBlockKavu(kavu);

        // It's now blocked by one or more blue creatures for the first time this combat (CR 509.3e).
        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    @Test
    @DisplayName("Blocked by a black creature, Amphibious Kavu gets no second boost when an effect adds a blue blocker")
    void secondMatchingBlockerAddedByEffectDoesNotBoostAgain() {
        Permanent kavu = addKavu(player1);
        addCreatureReady(player2, new NightscapeFamiliar());

        moveSeaSniddToBlockKavu(kavu);

        assertThat(PermanentGrants.powerBoostOf(gd, kavu)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, kavu)).isEqualTo(3);
    }

    /**
     * The Kavu and another creature attack. Player 2's first creature blocks the Kavu and Sea Snidd the other attacker,
     * then Balduvian Warlord makes Sea Snidd block the Kavu instead and all triggers resolve.
     */
    private void moveSeaSniddToBlockKavu(Permanent kavu) {
        addCreatureReady(player1, new ThornscapeFamiliar());
        Permanent seaSnidd = addCreatureReady(player2, new SeaSnidd());
        addCreatureReady(player2, new BalduvianWarlord());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)));
        harness.clearPriorityPassed();
        harness.activateAbility(player2, 2, null, seaSnidd.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, kavu.getId());
        assertThat(seaSnidd.getBlockingTargetIds()).containsExactly(kavu.getId());
        resolveAllTriggers();
    }

    private Permanent addKavu(Player player) {
        return addCreatureReady(player, new AmphibiousKavu());
    }
}
