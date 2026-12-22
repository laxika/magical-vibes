package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AzulaRuthlessFirebender.class, GrizzlyBears.class, LightningBolt.class, MindRot.class})
class AzulaRuthlessFirebenderTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking puts firebending and the discard ability on the stack separately")
    void attackCreatesTwoIndependentTriggeredAbilities() {
        addReadyAzula();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(List.of(0)));

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Declining the discard gives no experience when nobody discarded this turn")
    void decliningDiscardWithNoPriorDiscardersAwardsNoExperience() {
        addReadyAzula();
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerExperienceCounters.getOrDefault(player1.getId(), 0)).isZero();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The activated ability grants menace even with no experience counters")
    void activatedAbilityWithZeroExperienceStillGrantsMenace() {
        Permanent azula = addReadyAzula();
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isTrue();
    }

    @Test
    @DisplayName("Discarding to the attack trigger counts Azula's controller as a player who discarded")
    void discardingOnAttackCountsTheControllerWithoutPriorDiscarders() {
        addReadyAzula();
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerExperienceCounters.getOrDefault(player1.getId(), 0)).isEqualTo(1);
        assertThat(gd.playerExperienceCounters.getOrDefault(player2.getId(), 0)).isZero();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The activated ability counts experience as it resolves and its bonus doesn't change later")
    void activatedAbilityCountsExperienceOnResolutionAndLocksItsBonus() {
        Permanent azula = addReadyAzula();
        gd.playerExperienceCounters.put(player1.getId(), 1);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateAbility(player1, 0, null, null);
        gd.playerExperienceCounters.put(player1.getId(), 2);

        harness.passBothPriorities();
        gd.playerExperienceCounters.put(player1.getId(), 3);

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isTrue();
    }

    @Test
    @DisplayName("Firebending adds one red mana that lasts until end of combat")
    void firebendingAddsRedManaUntilEndOfCombat() {
        addReadyAzula();

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> {
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, false);
            harness.passUntil(TurnStep.END_OF_COMBAT);
        });

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);

        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Each player who discarded this turn gives one experience counter, however many cards they discarded")
    void attackDiscardAwardsExperienceForEachPlayerWhoDiscardedThisTurn() {
        discardTwoCardsFromPlayer2();
        Permanent azula = addReadyAzula();
        Card discarded = new GrizzlyBears();
        harness.setHand(player1, new ArrayList<>(List.of(discarded)));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isTrue();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining the discard still gives experience for an opponent who discarded this turn")
    void decliningDiscardStillAwardsExistingDiscardersExperience() {
        discardTwoCardsFromPlayer2();
        Permanent azula = addReadyAzula();
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isTrue();
    }

    @Test
    @DisplayName("The power and toughness bonus and menace wear off at end of turn")
    void activatedAbilityWearsOffAtEndOfTurn() {
        Permanent azula = addReadyAzula();
        gd.playerExperienceCounters.put(player1.getId(), 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, azula, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("With an empty hand no discard is offered but earlier discarders still give experience")
    void emptyHandStillAwardsExperienceForEarlierDiscarders() {
        discardTwoCardsFromPlayer2();
        addReadyAzula();
        harness.setHand(player1, List.of());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerExperienceCounters.getOrDefault(player1.getId(), 0)).isEqualTo(1);
        assertThat(gd.playerExperienceCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("A discard from the previous turn gives no experience")
    void discardFromPreviousTurnIsNotCounted() {
        discardTwoCardsFromPlayer2();
        harness.passUntil(player2, TurnStep.UPKEEP);
        addReadyAzula();
        harness.setHand(player1, List.of());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerExperienceCounters.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("The attack trigger still gives experience after Azula dies in response")
    void attackTriggerResolvesAfterAzulaDies() {
        Permanent azula = addReadyAzula();
        harness.setHand(player1, List.of(new LightningBolt(), new GrizzlyBears()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castAndResolveInstant(player1, 0, azula.getId());
            harness.assertInGraveyard(player1, "Azula, Ruthless Firebender");

            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            harness.handleCardChosen(player1, 0);
            resolveAllTriggers();
        });

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerExperienceCounters.getOrDefault(player1.getId(), 0)).isEqualTo(1);
    }

    @Test
    @DisplayName("The activated ability counts only its controller's experience counters")
    void activatedAbilityIgnoresOpponentsExperience() {
        Permanent azula = addReadyAzula();
        gd.playerExperienceCounters.put(player1.getId(), 1);
        gd.playerExperienceCounters.put(player2.getId(), 5);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, azula)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, azula)).isEqualTo(4);
    }

    private Permanent addReadyAzula() {
        return addCreatureReady(player1, new AzulaRuthlessFirebender());
    }

    private void discardTwoCardsFromPlayer2() {
        harness.setHand(player1, List.of(new MindRot()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);
    }
}
