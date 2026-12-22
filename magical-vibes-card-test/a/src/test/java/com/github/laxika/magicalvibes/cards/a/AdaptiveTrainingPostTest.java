package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ConeOfFlame;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdaptiveTrainingPost.class, GrizzlyBears.class, LightningBolt.class, ConeOfFlame.class, Divination.class,
        Shatter.class})
class AdaptiveTrainingPostTest extends BaseCardTest {

    @Test
    @DisplayName("Instant and sorcery spells add charge counters up to three")
    void addsChargeCountersUpToThree() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());

        castLightningBolt();
        castLightningBolt();
        castLightningBolt();
        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(3);

        castLightningBolt();
        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Creature spells do not add charge counters")
    void creatureSpellDoesNotAddChargeCounter() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(post.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Removing three charge counters copies the next instant or sorcery spell")
    void copiesNextInstantOrSorcery() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(post.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(pendingNextAbilityCount(player1))
                .isEqualTo(1);

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).anyMatch(entry -> copiesSpell(entry, "Lightning Bolt"));
        assertThat(pendingNextAbilityCount(player1)).isZero();
    }

    @Test
    @DisplayName("Removing three charge counters requires three charge counters")
    void copyAbilityNeedsThreeChargeCounters() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The charge counter condition is checked again as the ability resolves")
    void chargeConditionIsCheckedAgainOnResolution() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 2);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        post.setCounterCount(CounterType.CHARGE, 3);
        harness.passBothPriorities();

        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's instant does not add a charge counter")
    void opponentsSpellDoesNotAddCounters() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(post.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Two activations each copy the next instant or sorcery spell")
    void separateActivationsCreateSeparateDelayedTriggers() {
        gd.orderedPlayerIds.forEach(id -> gd.playerAutoStopSteps.put(id, java.util.Set.of(
                com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN)));
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 6);
        harness.activateAbility(player1, 0, null, null);
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
        harness.activateAbility(player1, 0, null, null);
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(harness.getGameData().stack.stream()
                .filter(entry -> copiesSpell(entry, "Lightning Bolt")))
                .hasSize(2);
    }

    @Test
    @DisplayName("The copy of a sorcery with several targets offers new targets and keeps the old ones when declined")
    void sorceryCopyWithMultipleTargetsAllowsChoosingNewTargets() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ConeOfFlame()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, List.of(player1.getId(), player2.getId(), bear.getId()));
        for (int i = 0; i < 2 && !harness.getGameData().stack.isEmpty()
                && harness.getGameData().stack.getLast().getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && !harness.getGameData().interaction.isAwaitingInput(); i++) {
            harness.passBothPriorities();
        }

        assertThat(harness.getGameData().interaction.isAwaitingInput()).isTrue();
        while (gd.interaction.activeInteraction(com.github.laxika.magicalvibes.model.PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, false);
        }
        harness.passBothPriorities();
        resolveAllTriggers();
        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 16);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The copy can be given a new target while the original keeps its own")
    void copyCanChooseNewTarget() {
        activatePostWithThreeCounters();
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Only the next instant or sorcery spell is copied, and the copy adds no charge counter")
    void copiesOnlyOneSpellAndCopyIsNotCast() {
        Permanent post = activatePostWithThreeCounters();
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.assertLife(player2, 14);
        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 11);
        assertThat(post.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature spell does not use up the copy, and a spell without targets is copied")
    void creatureSpellDoesNotConsumeCopyAndUntargetedSpellIsCopied() {
        activatePostWithThreeCounters();
        harness.setHand(player1, List.of(new GrizzlyBears(), new Divination()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(pendingNextAbilityCount(player1)).isEqualTo(1);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("The next spell is still copied after Adaptive Training Post leaves the battlefield")
    void copiesAfterPostLeavesBattlefield() {
        Permanent post = activatePostWithThreeCounters();
        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, post.getId());
        harness.assertInGraveyard(player1, "Adaptive Training Post");
        assertThat(pendingNextAbilityCount(player1)).isEqualTo(1);

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("An unused copy expires at the end of the turn")
    void unusedCopyExpires() {
        activatePostWithThreeCounters();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 17);
    }

    private Permanent activatePostWithThreeCounters() {
        Permanent post = harness.addToBattlefieldAndReturn(player1, new AdaptiveTrainingPost());
        post.setCounterCount(CounterType.CHARGE, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        return post;
    }

    private void castLightningBolt() {
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
    }
}
