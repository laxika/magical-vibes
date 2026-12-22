package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.r.Reconnaissance;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicGuardian.class, GrizzlyBears.class, Murder.class, Reconnaissance.class})
class AngelicGuardianTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking creatures you control gain indestructible")
    void attackingCreaturesYouControlGainIndestructible() {
        Permanent guardian = addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, guardian, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonAttacker, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Indestructible wears off at end of turn")
    void indestructibleWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Triggers once for several attackers, even when Angelic Guardian doesn't attack")
    void triggersOnceForMultipleAttackersWithoutGuardianAttacking() {
        Permanent guardian = addCreatureReady(player1, new AngelicGuardian());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1, 2));
            assertThat(gd.stack).hasSize(1);
            assertThat(gqs.hasKeyword(gd, first, Keyword.INDESTRUCTIBLE)).isFalse();
            resolveAllTriggers();
        });

        assertThat(gqs.hasKeyword(gd, first, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, guardian, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent's creature attacks")
    void opponentsAttackDoesNotTriggerGuardian() {
        addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player2, List.of(0));
            assertThat(gd.stack).isEmpty();
        });

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("An attacker survives lethal combat damage after the ability resolves")
    void attackerSurvivesLethalCombatDamage() {
        addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new AngelicGuardian());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();

        assertThat(attacker.getMarkedDamage()).isEqualTo(5);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @CardUsed({Murder.class})
    @DisplayName("A destroy effect doesn't destroy an attacker after the ability resolves")
    void attackerSurvivesDestroyEffect() {
        addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
            castMurder(attacker);
        });

        harness.assertInGraveyard(player1, "Murder");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @CardUsed({Murder.class})
    @DisplayName("The ability still resolves if Angelic Guardian is destroyed in response")
    void abilityResolvesAfterGuardianIsDestroyedInResponse() {
        Permanent guardian = addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            castMurder(guardian);
            harness.assertInGraveyard(player1, "Angelic Guardian");
            assertThat(gd.stack).hasSize(1);
            resolveAllTriggers();
        });

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    private void castMurder(Permanent target) {
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    @Test
    @CardUsed({Reconnaissance.class})
    @DisplayName("An attacker removed from combat in response still gains indestructible")
    void creatureRemovedFromCombatInResponseStillGainsIndestructible() {
        addCreatureReady(player1, new AngelicGuardian());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Reconnaissance());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            assertThat(gd.stack).hasSize(1);
            harness.activateAbility(player1, 2, null, attacker.getId());
            resolveAllTriggers();
        });

        assertThat(attacker.isAttacking()).isFalse();
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.INDESTRUCTIBLE)).isTrue();
    }
}
