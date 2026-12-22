package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CaravanEscort;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.h.HyenaUmbra;
import com.github.laxika.magicalvibes.cards.r.Regress;
import com.github.laxika.magicalvibes.cards.v.ValorMadeReal;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArrogantBloodlord.class, CaravanEscort.class, GlorySeeker.class, HyenaUmbra.class, Regress.class,
        ValorMadeReal.class})
class ArrogantBloodlordTest extends BaseCardTest {

    @Test
    @DisplayName("Becoming blocked by a creature with power 1 schedules its destruction at end of combat")
    void becomesBlockedByPowerOneCreatureSchedulesSelfDestruction() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd))
                .anyMatch(action -> action.permanentId().equals(bloodlord.getId()));
    }

    @Test
    @DisplayName("Blocking a creature with power 1 schedules its destruction at end of combat")
    void blocksPowerOneCreatureSchedulesSelfDestruction() {
        Permanent escort = addCreatureReady(player1, new CaravanEscort());
        escort.setAttacking(true);
        Permanent bloodlord = addCreatureReady(player2, new ArrogantBloodlord());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd))
                .anyMatch(action -> action.permanentId().equals(bloodlord.getId()));
    }

    @Test
    @DisplayName("Blocking a creature with power 2 doesn't trigger")
    void doesNotTriggerForPowerTwoCreature() {
        Permanent attacker = addCreatureReady(player1, new GlorySeeker());
        attacker.setAttacking(true);
        addCreatureReady(player2, new ArrogantBloodlord());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("The delayed destruction uses the stack as the end of combat step begins")
    void delayedDestructionTriggersOnStackAsEndOfCombatBegins() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bloodlord);
        assertThat(gd.stack).anyMatch(entry -> bloodlord.getId().equals(entry.getSourcePermanentId()));

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bloodlord);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof ArrogantBloodlord);
    }

    @Test
    @DisplayName("Raising the blocker's power after the ability triggers doesn't prevent the destruction")
    void powerIncreaseAfterBlockingDoesNotPreventDelayedDestruction() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        Permanent escort = addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        PermanentGrants.setPowerBoost(gd, escort, 1);
        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd))
                .anyMatch(action -> action.permanentId().equals(bloodlord.getId()));
    }

    @Test
    @DisplayName("Lowering the blocker's power to 1 after blocks doesn't make the ability trigger")
    void powerDecreaseAfterBlockingDoesNotTrigger() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        Permanent seeker = addCreatureReady(player2, new GlorySeeker());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        PermanentGrants.setPowerBoost(gd, seeker, -1);
        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bloodlord);
    }

    @Test
    @DisplayName("Becoming blocked by a creature with power 2 doesn't trigger")
    void becomesBlockedByPowerTwoCreatureDoesNotTrigger() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        addCreatureReady(player2, new GlorySeeker());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("Triggers once for each blocker with power 1 or less")
    void eachQualifyingBlockerTriggersSeparately() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        addCreatureReady(player2, new CaravanEscort());
        addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(gd.stack).filteredOn(entry -> bloodlord.getId().equals(entry.getSourcePermanentId()))
                .hasSize(2);
    }

    @Test
    @DisplayName("Triggers once for each attacker with power 1 or less that it blocks, ignoring stronger ones")
    void eachQualifyingBlockedAttackerTriggersSeparately() {
        addCreatureReady(player1, new CaravanEscort()).setAttacking(true);
        addCreatureReady(player1, new CaravanEscort()).setAttacking(true);
        addCreatureReady(player1, new GlorySeeker()).setAttacking(true);
        Permanent bloodlord = addCreatureReady(player2, new ArrogantBloodlord());
        harness.setHand(player1, List.of(new ValorMadeReal()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, bloodlord.getId());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(0, 1),
                new BlockerAssignment(0, 2)));

        assertThat(gd.stack).filteredOn(entry -> bloodlord.getId().equals(entry.getSourcePermanentId()))
                .hasSize(2);
    }

    @Test
    @DisplayName("Two triggers destroy it separately, so umbra armor saves it only from the first")
    void umbraArmorReplacesOnlyOneOfTwoDestructions() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        Permanent umbra = harness.addToBattlefieldAndReturn(player1, new HyenaUmbra());
        umbra.setAttachedTo(bloodlord.getId());
        // With no power there is no combat damage to divide between the two blockers.
        PermanentGrants.setPowerBoost(gd, bloodlord, -5);
        addCreatureReady(player2, new CaravanEscort());
        addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bloodlord).doesNotContain(umbra);

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bloodlord);
        harness.assertInGraveyard(player1, "Arrogant Bloodlord");
    }

    @Test
    @DisplayName("A Bloodlord that left and returned before end of combat is a new object and isn't destroyed")
    void returnedBloodlordIsNotDestroyed() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        addCreatureReady(player2, new CaravanEscort());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        assertThat(DelayedPermanentMoves.waiting(gd)).hasSize(1);

        harness.setHand(player1, List.of(new Regress()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, bloodlord.getId());
        harness.assertInHand(player1, "Arrogant Bloodlord");
        harness.setHand(player1, List.of());
        Permanent returned = addCreatureReady(player1, bloodlord.getCard());

        harness.passUntil(TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(returned);
    }

    @Test
    @DisplayName("Becoming blocked by a creature with power 0 also triggers")
    void zeroPowerBlockerAlsoTriggers() {
        Permanent bloodlord = addCreatureReady(player1, new ArrogantBloodlord());
        bloodlord.setAttacking(true);
        Permanent escort = addCreatureReady(player2, new CaravanEscort());
        PermanentGrants.setPowerBoost(gd, escort, -1);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(DelayedPermanentMoves.waiting(gd))
                .anyMatch(action -> action.permanentId().equals(bloodlord.getId()));
    }
}
