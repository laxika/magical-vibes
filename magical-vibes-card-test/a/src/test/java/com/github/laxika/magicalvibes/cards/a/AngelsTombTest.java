package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Imagecrafter;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.n.NeurokTransmuter;
import com.github.laxika.magicalvibes.cards.t.ThrabenValiant;
import com.github.laxika.magicalvibes.cards.t.TitanicGrowth;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelsTomb.class, ThrabenValiant.class, MarchOfTheMachines.class, TitanicGrowth.class,
        Imagecrafter.class, NeurokTransmuter.class})
class AngelsTombTest extends BaseCardTest {

    @Test
    @DisplayName("A Tomb that enters as a creature triggers its own ability")
    void tombEnteringAsACreatureTriggersItsOwnAbility() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        Permanent tomb = harness.enterBattlefieldAndReturn(player1, new AngelsTomb());
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, tomb)).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertAnimated(tomb);
    }

    @Test
    @DisplayName("Accepting when a creature you control enters animates only the Tomb")
    void acceptingCreatureEntryAnimatesOnlyTheTomb() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        Permanent creature = harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        assertThat(gqs.isCreature(gd, tomb)).isFalse();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertAnimated(tomb);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Declining leaves the Tomb a noncreature artifact")
    void decliningCreatureEntryLeavesTombAnArtifact() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, tomb)).isFalse();
        assertThat(gqs.isArtifact(gd, tomb)).isTrue();
    }

    @Test
    @DisplayName("The animation ends at end of turn")
    void animationExpiresAtEndOfTurn() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        assertAnimated(tomb);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, tomb)).isFalse();
        assertThat(gqs.isArtifact(gd, tomb)).isTrue();
        assertThat(gqs.hasKeyword(gd, tomb, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, tomb, CardSubtype.ANGEL)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, tomb)).isEmpty();
    }

    @Test
    @DisplayName("A creature entering under an opponent's control doesn't trigger the Tomb")
    void opponentCreatureDoesNotTriggerTomb() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player2, new ThrabenValiant());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.isCreature(gd, tomb)).isFalse();
    }

    @Test
    @DisplayName("A noncreature permanent entering doesn't trigger the Tomb")
    void noncreatureEntryDoesNotTriggerTomb() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player1, new AngelsTomb());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.isCreature(gd, tomb)).isFalse();
    }

    @Test
    @DisplayName("Another creature entering triggers a Tomb that is already animated, and declining keeps it animated")
    void laterCreatureEntryStillTriggersAnAnimatedTomb() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertAnimated(tomb);
    }

    @Test
    @DisplayName("A Tomb that left and returned isn't animated by the old Tomb's ability")
    void leavingAndReturningDoesNotAnimateTheNewTomb() {
        Permanent oldTomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        gd.playerBattlefields.get(player1.getId()).remove(oldTomb);
        Permanent newTomb = harness.enterBattlefieldAndReturn(player1, oldTomb.getCard());
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, newTomb)).isFalse();
        assertThat(gqs.isArtifact(gd, newTomb)).isTrue();
    }

    @Test
    @DisplayName("Animating the Tomb again overrides its base power and toughness but keeps Titanic Growth's bonus")
    void reanimatingKeepsPowerAndToughnessBonus() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        animateWithEnteringCreature();
        harness.setHand(player1, List.of(new TitanicGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, tomb.getId());
        assertThat(gqs.getEffectivePower(gd, tomb)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, tomb)).isEqualTo(7);

        animateWithEnteringCreature();

        assertThat(gqs.getEffectivePower(gd, tomb)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, tomb)).isEqualTo(7);
    }

    @Test
    @DisplayName("Becoming an Angel artifact creature replaces a creature type set by an earlier effect")
    void animationReplacesEarlierCreatureType() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        addCreatureReady(player1, new Imagecrafter());
        animateWithEnteringCreature();
        harness.activateAbility(player1, 1, null, tomb.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());
        assertThat(gqs.effectiveCreatureSubtypes(gd, tomb)).containsExactly(CardSubtype.GOBLIN);

        animateWithEnteringCreature();

        assertThat(gqs.effectiveCreatureSubtypes(gd, tomb)).containsExactly(CardSubtype.ANGEL);
    }

    @Test
    @DisplayName("Becoming an Angel artifact creature makes a Tomb that lost the artifact type an artifact again")
    void animationRestoresArtifactType() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AngelsTomb());
        addCreatureReady(player1, new NeurokTransmuter());
        animateWithEnteringCreature();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 1, 1, null, tomb.getId());
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, tomb)).isTrue();
        assertThat(gqs.isArtifact(gd, tomb)).isFalse();

        animateWithEnteringCreature();

        assertAnimated(tomb);
    }

    private void animateWithEnteringCreature() {
        harness.enterBattlefieldAndReturn(player1, new ThrabenValiant());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
    }

    private void assertAnimated(Permanent tomb) {
        assertThat(gqs.isCreature(gd, tomb)).isTrue();
        assertThat(gqs.isArtifact(gd, tomb)).isTrue();
        assertThat(gqs.getEffectivePower(gd, tomb)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, tomb)).isEqualTo(3);
        assertThat(gqs.getEffectiveColors(gd, tomb)).containsExactly(CardColor.WHITE);
        assertThat(gqs.hasEffectiveSubtype(gd, tomb, CardSubtype.ANGEL)).isTrue();
        assertThat(gqs.hasKeyword(gd, tomb, Keyword.FLYING)).isTrue();
    }
}
