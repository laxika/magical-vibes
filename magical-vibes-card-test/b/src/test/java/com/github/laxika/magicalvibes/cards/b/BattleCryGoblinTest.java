package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LolthSpiderQueen;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BattleCryGoblin.class, FirdochCore.class, GrizzlyBears.class, LolthSpiderQueen.class, Shock.class})
class BattleCryGoblinTest extends BaseCardTest {

    @Test
    @DisplayName("The activated ability boosts and grants haste to all controlled Goblins")
    void activatedAbilityAffectsAllControlledGoblins() {
        Permanent source = addCreatureReady(player1, new BattleCryGoblin());
        Permanent otherGoblin = addCreatureReady(player1, new BattleCryGoblin());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, source)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, otherGoblin)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherGoblin, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bear, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Pack tactics creates a tapped and attacking Goblin at total power six")
    void packTacticsCreatesTokenAtThreshold() {
        addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1, 2));
            resolveAllTriggers();
        });

        Permanent token = findPermanent(player1, "Goblin");
        assertThat(token.isTapped()).isTrue();
        assertThat(token.isAttacking()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), token.getId())).isFalse();
    }

    @Test
    @DisplayName("Pack tactics does not trigger when the Battle Cry Goblin does not attack")
    void packTacticsRequiresSourceToAttack() {
        addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1, 2, 3));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).isEmpty();
    }

    @Test
    @DisplayName("Pack tactics uses the attacking power when the trigger is created")
    void packTacticsDoesNotRecheckPowerOnResolution() {
        addCreatureReady(player1, new BattleCryGoblin());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1, 2));
        PermanentGrants.setPowerBoost(gd, bear, -2);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
    }

    @Test
    @DisplayName("Pack tactics does not trigger below six power, even if power increases afterward")
    void packTacticsDoesNotTriggerBelowThreshold() {
        Permanent source = addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new BattleCryGoblin());

        declareAttackers(List.of(0, 1));
        PermanentGrants.setPowerBoost(gd, source, 2);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).isEmpty();
    }

    @Test
    @DisplayName("Repeated activations stack and do not affect opposing Goblins")
    void repeatedActivationsOnlyBoostControlledGoblins() {
        Permanent source = addCreatureReady(player1, new BattleCryGoblin());
        Permanent opponent = addCreatureReady(player2, new BattleCryGoblin());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, source)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, source)).isZero();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, opponent)).isZero();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A Goblin created after the activated ability resolves does not inherit the boost or haste")
    void newTokenDoesNotInheritEarlierActivation() {
        addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new BattleCryGoblin());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Goblin")).hasSize(2);
        for (Permanent token : findPermanents(player1, "Goblin")) {
            assertThat(PermanentGrants.powerBoostOf(gd, token)).isZero();
            assertThat(PermanentGrants.toughnessBoostOf(gd, token)).isZero();
            assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isFalse();
            assertThat(token.isTapped()).isTrue();
            assertThat(token.isAttacking()).isTrue();
        }
    }

    @Test
    @DisplayName("The controller chooses whether the new Goblin attacks the defending player or their planeswalker")
    void tokenAttackDestinationRequiresChoice() {
        addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new LolthSpiderQueen());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);

        declareAttackers(List.of(0, 1, 2));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("The new Goblin attacks the planeswalker its controller chose")
    void tokenAttacksChosenPlaneswalker() {
        addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new LolthSpiderQueen());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1, 2));
            resolveAllTriggers();
            harness.handlePermanentChosen(player1, planeswalker.getId());
        });

        Permanent token = findPermanent(player1, "Goblin");
        assertThat(token.isAttacking()).isTrue();
        assertThat(token.getAttackTarget()).isEqualTo(planeswalker.getId());
    }

    @Test
    @DisplayName("Pack tactics still creates the Goblin if Battle Cry Goblin dies in response")
    void packTacticsResolvesAfterSourceDies() {
        Permanent source = addCreatureReady(player1, new BattleCryGoblin());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1, 2));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castAndResolveInstant(player1, 0, source.getId());
            harness.assertInGraveyard(player1, "Battle Cry Goblin");
            assertThat(findPermanents(player1, "Goblin")).isEmpty();
            resolveAllTriggers();
        });

        Permanent token = findPermanent(player1, "Goblin");
        assertThat(token.isTapped()).isTrue();
        assertThat(token.isAttacking()).isTrue();
    }

    @Test
    @CardUsed({BattleCryGoblin.class, FirdochCore.class})
    @DisplayName("A noncreature Goblin gains haste and keeps it when it becomes a creature")
    void noncreatureGoblinGainsHaste() {
        addCreatureReady(player1, new BattleCryGoblin());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 1, 1, null, null);
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, core)).isTrue();
        assertThat(gqs.hasKeyword(gd, core, Keyword.HASTE)).isTrue();
    }
}
