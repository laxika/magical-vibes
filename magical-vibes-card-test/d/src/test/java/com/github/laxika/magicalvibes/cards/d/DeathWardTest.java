package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DeathWard.class, FountainOfYouth.class, GrizzlyBears.class, HillGiant.class})
class DeathWardTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Death Ward grants a regeneration shield to target creature")
    void resolvingGrantsRegenerationShield() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, bearId);

        Permanent bear = harness.getGameData().playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.regenerationShieldCount(bear.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield from Death Ward saves creature from lethal combat damage")
    void regenerationShieldSavesFromLethalCombatDamage() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, bearId);

        Permanent bear = harness.getGameData().playerBattlefields.get(player1.getId()).getFirst();
        bear.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new HillGiant());
        attacker.setAttacking(true);
        blockAttackerAt(bear, 0);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        Permanent survivedBear = findPermanent(player1, "Grizzly Bears");
        assertThat(survivedBear.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivedBear.getId())).isEqualTo(0);
        assertThat(survivedBear.getMarkedDamage()).isZero();
        assertThat(survivedBear.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("Death Ward can target an opponent's creature")
    void canTargetOpponentsCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID bearId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, bearId);

        Permanent bear = harness.getGameData().playerBattlefields.get(player2.getId()).getFirst();
        assertThat(gd.regenerationShieldCount(bear.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Death Ward fizzles if the target creature is removed")
    void fizzlesIfTargetRemoved() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, bearId);
        harness.getGameData().playerBattlefields.get(player1.getId()).clear();

        harness.passBothPriorities();

        assertThat(harness.getGameData().gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    @Test
    @DisplayName("Death Ward cannot replace putting a creature with 0 toughness into its owner's graveyard")
    void doesNotRegenerateZeroToughnessCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, bearId);

        Permanent bear = findPermanent(player1, "Grizzly Bears");
        assertThat(gd.regenerationShieldCount(bear.getId())).isEqualTo(1);
        PermanentGrants.setToughnessBoost(gd, bear, -2);

        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creating a regeneration shield does not tap, heal, or remove the creature from combat")
    void resolvingDoesNotImmediatelyRegenerate() {
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        bear.setMarkedDamage(1);
        bear.setAttacking(true);
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, bear.getId());

        assertThat(bear.isTapped()).isFalse();
        assertThat(bear.getMarkedDamage()).isEqualTo(1);
        assertThat(bear.isAttacking()).isTrue();
        assertThat(PermanentStatusHistory.timesRegenerated(gd.turnHistory(), bear.getId())).isZero();
        assertThat(gd.regenerationShieldCount(bear.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Two Death Wards prevent two destructions, then the creature dies to a third")
    void eachShieldReplacesOnlyOneDestruction() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bear = findPermanent(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new DeathWard(), new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.castAndResolveInstant(player1, 0, bear.getId());

        for (int shieldsRemaining = 1; shieldsRemaining >= 0; shieldsRemaining--) {
            bear.setMarkedDamage(2);
            harness.runStateBasedActions();

            harness.assertOnBattlefield(player1, "Grizzly Bears");
            assertThat(bear.isTapped()).isTrue();
            assertThat(bear.getMarkedDamage()).isZero();
            assertThat(gd.regenerationShieldCount(bear.getId())).isEqualTo(shieldsRemaining);
        }

        bear.setMarkedDamage(2);
        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent with Death Ward")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new DeathWard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        UUID targetId = harness.getPermanentId(player1, "Fountain of Youth");
        assertThatThrownBy(() -> harness.castInstant(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }
}
