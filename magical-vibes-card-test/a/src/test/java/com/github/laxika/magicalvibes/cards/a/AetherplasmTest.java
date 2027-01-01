package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.c.ClockworkBeast;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.cards.d.DriftOfPhantasms;
import com.github.laxika.magicalvibes.cards.g.GhostWarden;
import com.github.laxika.magicalvibes.cards.i.InfiltrationLens;
import com.github.laxika.magicalvibes.cards.i.IzzetSignet;
import com.github.laxika.magicalvibes.cards.r.Repeal;
import com.github.laxika.magicalvibes.cards.v.ValorMadeReal;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Aetherplasm.class, BenalishCavalry.class, DriftOfPhantasms.class, GhostWarden.class,
        InfiltrationLens.class, IzzetSignet.class, Repeal.class, ValorMadeReal.class})
class AetherplasmTest extends BaseCardTest {

    @Test
    @DisplayName("Declining the first may choice leaves Aetherplasm blocking")
    void decliningReturnKeepsAetherplasmBlocking() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(aetherplasm);
        assertThat(aetherplasm.isBlocking()).isTrue();
        assertThat(aetherplasm.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    @Test
    @DisplayName("Returning Aetherplasm allows declining the replacement creature")
    void returningAetherplasmCanDeclineReplacement() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        Card replacementCard = new GhostWarden();
        harness.setHand(player2, List.of(replacementCard));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);
        harness.handleCardChosen(player2, -1);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aetherplasm);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyInAnyOrder(aetherplasm.getCard(), replacementCard);
        // Combat went on: the attacker stayed blocked, so it dealt no damage (CR 509.1h).
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A creature chosen from hand enters blocking the same attacker")
    void replacementCreatureEntersBlocking() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        Card replacementCard = new GhostWarden();
        harness.setHand(player2, List.of(replacementCard));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        Permanent replacement = findPermanent(player2, "Ghost Warden");
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aetherplasm);
        assertThat(replacement).isNotNull();
        assertThat(replacement.isBlocking()).isTrue();
        assertThat(replacement.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();
    }

    @Test
    @CardUsed(ClockworkBeast.class)
    @DisplayName("A creature that entered blocking never blocked, so Clockwork Beast loses no counter at end of combat")
    void creatureThatEnteredBlockingNeverBlocked() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player2, List.of(new ClockworkBeast()));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        Permanent beast = findPermanent(player2, "Clockwork Beast");
        assertThat(beast.isBlocking()).isTrue();

        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);

        assertThat(beast.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(7);
    }

    @Test
    @DisplayName("Returning Aetherplasm cannot choose a noncreature replacement")
    void noncreatureReplacementIsNotEligible() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        Card noncreatureCard = new IzzetSignet();
        Card replacementCard = new GhostWarden();
        harness.setHand(player2, List.of(noncreatureCard, replacementCard));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);
        PendingInteraction.HandCardPick choice =
                (PendingInteraction.HandCardPick) gd.interaction.activeInteraction();
        assertThat(choice.validIndices()).doesNotContain(0).contains(1);
        harness.handleCardChosen(player2, 1);

        Permanent replacement = findPermanent(player2, "Ghost Warden");
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aetherplasm);
        assertThat(gd.playerHands.get(player2.getId()))
                .containsExactlyInAnyOrder(aetherplasm.getCard(), noncreatureCard);
        assertThat(replacement.isBlocking()).isTrue();
        assertThat(replacement.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();
    }

    @Test
    @DisplayName("Aetherplasm can return itself as the replacement without triggering again")
    void returnedAetherplasmCanEnterBlockingWithoutAnotherTrigger() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player2, List.of());

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        Permanent replacement = findPermanent(player2, "Aetherplasm");
        assertThat(replacement.getId()).isNotEqualTo(aetherplasm.getId());
        assertThat(replacement.isBlocking()).isTrue();
        assertThat(replacement.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({Aetherplasm.class, GhostWarden.class, Repeal.class})
    @DisplayName("Aetherplasm removed in response cannot put a replacement onto the battlefield")
    void cannotReplaceAetherplasmWhenItWasAlreadyReturnedInResponse() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        Card replacementCard = new GhostWarden();
        harness.setHand(player2, List.of(replacementCard));
        harness.setHand(player1, List.of(new Repeal()));
        harness.setLibrary(player1, List.of(new GhostWarden()));

        attackAndBlock(attacker, aetherplasm);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castInstant(player1, 0, 4, aetherplasm.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aetherplasm);
        resolveAllTriggers();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player2, true);
        }

        assertThat(gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId()))
                .containsExactlyInAnyOrder(aetherplasm.getCard(), replacementCard);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A replacement put onto the battlefield after the attacker left combat isn't blocking")
    void replacementIsNotBlockingWhenAttackerIsGone() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player2, List.of(new GhostWarden()));
        harness.setHand(player1, List.of(new Repeal()));
        harness.setLibrary(player1, List.of(new GhostWarden()));

        attackAndBlock(attacker, aetherplasm);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, 2, attacker.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        Permanent replacement = findPermanent(player2, "Ghost Warden");
        assertThat(replacement.isBlocking()).isFalse();
        assertThat(replacement.getBlockingTargetIds()).isEmpty();
    }

    @Test
    @DisplayName("Blocking two creatures triggers for each, but Aetherplasm is replaced only once")
    void blockingTwoCreaturesReplacesAetherplasmOnlyOnce() {
        Permanent firstAttacker = addCreatureReady(player1, new GhostWarden());
        Permanent secondAttacker = addCreatureReady(player1, new GhostWarden());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        Card unusedCard = new GhostWarden();
        harness.setHand(player2, List.of(new GhostWarden(), unusedCard));
        harness.setHand(player1, List.of(new ValorMadeReal()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, aetherplasm.getId());

        declareAttackersAndPrepareBlockers(player1, List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(0, 1)));
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player2, true);
        }

        assertThat(gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId()))
                .containsExactlyInAnyOrder(aetherplasm.getCard(), unusedCard);
        Permanent replacement = findPermanent(player2, "Ghost Warden");
        assertThat(replacement.getBlockingTargetIds()).hasSize(1);
        Permanent stillBlocked = replacement.getBlockingTargetIds().contains(firstAttacker.getId())
                ? secondAttacker : firstAttacker;
        assertThat(stillBlocked.isBlockedWithoutBlockers()).isTrue();
    }

    @Test
    @DisplayName("Flanking of the attacker triggers for the creature put onto the battlefield blocking it")
    void flankingTriggersForReplacement() {
        Permanent attacker = addCreatureReady(player1, new BenalishCavalry());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player2, List.of(new DriftOfPhantasms()));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();

        Permanent replacement = findPermanent(player2, "Drift of Phantasms");
        assertThat(gqs.getEffectiveToughness(gd, replacement)).isEqualTo(4);
    }

    @Test
    @DisplayName("Infiltration Lens triggers again for the creature put onto the battlefield blocking the equipped creature")
    void infiltrationLensTriggersForReplacement() {
        Permanent attacker = addCreatureReady(player1, new GhostWarden());
        Permanent lens = harness.addToBattlefieldAndReturn(player1, new InfiltrationLens());
        lens.setAttachedTo(attacker.getId());
        Permanent aetherplasm = addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GhostWarden(), new GhostWarden(), new GhostWarden(), new GhostWarden(), new GhostWarden()));
        harness.setHand(player2, List.of(new DriftOfPhantasms()));

        attackAndBlock(attacker, aetherplasm);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        // Two cards for Aetherplasm's block and two for its replacement.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    private void attackAndBlock(Permanent attacker, Permanent blocker) {
        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));
    }
}
