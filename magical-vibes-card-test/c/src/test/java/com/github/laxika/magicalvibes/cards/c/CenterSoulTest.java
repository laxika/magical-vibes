package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.d.DragonScarredBear;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CenterSoul.class, DragonScarredBear.class})
class CenterSoulTest extends BaseCardTest {

    @Test
    void protectsTargetCreatureAndExilesForRebound() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        CenterSoul card = new CenterSoul();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.handleListChoice(player1, "RED");

        assertThat(PermanentGrants.protectionColorsOf(gd, bear)).contains(CardColor.RED);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();
    }

    @Test
    void reboundOffersAFreeCastAtNextUpkeep() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        CenterSoul card = new CenterSoul();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.handleListChoice(player1, "RED");
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.CastStepTargets.class);
        harness.handlePermanentChosen(player1, bear.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(PermanentGrants.protectionColorsOf(gd, bear)).contains(CardColor.BLUE);
        harness.assertInGraveyard(player1, "Center Soul");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void cannotTargetAnOpponentsCreature() {
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new DragonScarredBear());
        harness.setHand(player1, List.of(new CenterSoul()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, opponentBear.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decliningReboundLeavesTheCardInExileWithoutAnotherOpportunity() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        CenterSoul card = new CenterSoul();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.handleListChoice(player1, "GREEN");
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotInGraveyard(player1, "Center Soul");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        advanceToUpkeep(player1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    void illegalTargetPreventsResolutionAndRebound() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        CenterSoul card = new CenterSoul();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, bear.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, bear));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Center Soul");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void choosingWhiteDoesNotPreventTheSpellFromFinishingResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        CenterSoul card = new CenterSoul();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.handleListChoice(player1, "WHITE");

        assertThat(PermanentGrants.protectionColorsOf(gd, bear)).containsExactly(CardColor.WHITE);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotInGraveyard(player1, "Center Soul");
    }

    @Test
    void protectionExpiresAtEndOfTurn() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DragonScarredBear());
        harness.setHand(player1, List.of(new CenterSoul()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.handleListChoice(player1, "BLACK");
        assertThat(gqs.hasProtectionFrom(gd, bear, CardColor.BLACK)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasProtectionFrom(gd, bear, CardColor.BLACK)).isFalse();
        assertThat(PermanentGrants.protectionColorsOf(gd, bear)).isEmpty();
    }
}
