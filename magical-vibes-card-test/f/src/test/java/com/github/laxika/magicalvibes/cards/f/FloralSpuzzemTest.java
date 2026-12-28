package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.b.BronzeHorse;
import com.github.laxika.magicalvibes.cards.d.DurkwoodBoars;
import com.github.laxika.magicalvibes.cards.e.EverlastingTorment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FloralSpuzzem.class, BronzeHorse.class, DurkwoodBoars.class,
        EverlastingTorment.class, ForethoughtAmulet.class})
class FloralSpuzzemTest extends BaseCardTest {

    private Permanent addAttacker() {
        Permanent attacker = addCreatureReady(player1, new FloralSpuzzem());
        attacker.setAttacking(true);
        return attacker;
    }

    private Permanent addDefenderArtifact() {
        return addCreatureReady(player2, new BronzeHorse());
    }

    private void advanceToUnblockedMay(Permanent target) {
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Accepting destroys the chosen artifact and prevents combat damage")
    void acceptDestroysArtifactAndPreventsDamage() {
        Permanent artifact = addDefenderArtifact();
        Permanent attacker = addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(artifact);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore);
    }

    @Test
    @DisplayName("Declining leaves the artifact alone and does not prevent combat damage")
    void declineDoesNothing() {
        Permanent artifact = addDefenderArtifact();
        Permanent attacker = addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore - 2);
    }

    @Test
    @DisplayName("An indestructible artifact survives and does not prevent combat damage")
    void indestructibleArtifactDoesNotSatisfyDestroyClause() {
        Permanent artifact = addDefenderArtifact();
        PermanentGrants.keywordUntilEndOfTurn(gd, artifact, Keyword.INDESTRUCTIBLE);
        Permanent attacker = addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore - 2);
    }

    @Test
    @CardUsed(ForethoughtAmulet.class)
    @DisplayName("A noncreature artifact can be destroyed by the unblocked ability")
    void destroysNoncreatureArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ForethoughtAmulet());
        addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(artifact);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore);
    }

    @Test
    @DisplayName("A blocked attacker does not offer artifact destruction even with an eligible artifact")
    void blockedWithArtifactDoesNotTrigger() {
        addAttacker();
        Permanent artifact = addDefenderArtifact();

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
    }

    @Test
    @DisplayName("Regeneration replaces destruction but the accepted choice still stops combat damage")
    void regeneratedArtifactStillStopsCombatDamage() {
        Permanent artifact = addDefenderArtifact();
        WaitingEffects.addRegenerationShields(gd, artifact.getId(), 1);
        addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(gd.regenerationShieldCount(artifact.getId())).isZero();
        assertThat(artifact.isTapped()).isTrue();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore);
    }

    @Test
    @CardUsed(EverlastingTorment.class)
    @DisplayName("Assigning no combat damage still applies when damage cannot be prevented")
    void noCombatDamageEvenWhenDamageCannotBePrevented() {
        harness.addToBattlefield(player1, new EverlastingTorment());
        Permanent artifact = addDefenderArtifact();
        addAttacker();
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUnblockedMay(artifact);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(artifact);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore);
    }

    @Test
    @DisplayName("Only artifacts controlled by the defending player are eligible")
    void onlyDefendingPlayerArtifactsAreEligible() {
        Permanent attacker = addAttacker();
        Permanent ownArtifact = addCreatureReady(player1, new BronzeHorse());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownArtifact);
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
    }

    @Test
    @DisplayName("A non-artifact permanent controlled by the defending player is not eligible")
    void nonArtifactIsNotEligible() {
        Permanent attacker = addAttacker();
        Permanent defenderCreature = addCreatureReady(player2, new DurkwoodBoars());
        int defenderLifeBefore = gd.playerLifeTotals.get(player2.getId());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(defenderCreature);
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(defenderLifeBefore - 2);
    }

    @Test
    @DisplayName("A blocked attacker does not trigger the ability")
    void blockedDoesNotTrigger() {
        Permanent attacker = addAttacker();
        addCreatureReady(player2, new DurkwoodBoars());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
    }
}
