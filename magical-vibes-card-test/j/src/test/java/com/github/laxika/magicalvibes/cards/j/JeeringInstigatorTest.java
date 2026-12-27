package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.r.ReturnTheFavor;
import com.github.laxika.magicalvibes.cards.a.AlpineGrizzly;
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

@CardUsed({JeeringInstigator.class, AlpineGrizzly.class,
        ReturnTheFavor.class})
class JeeringInstigatorTest extends BaseCardTest {

    @Test
    void turningFaceUpStealsAnotherCreatureUntapsItAndGrantsHaste() {
        Permanent target = addCreatureReady(player2, new AlpineGrizzly());
        target.tap();
        harness.setHand(player1, List.of(new JeeringInstigator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent instigator = findPermanent(player1, "Jeering Instigator");
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(instigator));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(target.getId())
                .doesNotContain(instigator.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.isStolenUntilEndOfTurn(target.getId())).isTrue();
    }

    @Test
    void controlAndHasteExpireAtCleanup() {
        Permanent target = addCreatureReady(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new JeeringInstigator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent instigator = findPermanent(player1, "Jeering Instigator");
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(instigator));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.isStolenUntilEndOfTurn(target.getId())).isFalse();
    }

    @Test
    void abilityDoesNotTriggerDuringAnotherPlayersTurn() {
        Permanent target = addCreatureReady(player2, new AlpineGrizzly());
        target.tap();
        harness.setHand(player1, List.of(new JeeringInstigator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent instigator = findPermanent(player1, "Jeering Instigator");
        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(instigator));

        assertThat(instigator.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(target.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(target.getId()));
    }

    @Test
    void canTargetYourOwnCreature() {
        Permanent target = addCreatureReady(player1, new AlpineGrizzly());
        target.tap();
        Permanent instigator = castFaceDown();
        turnFaceUp(instigator);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(target.getId()).doesNotContain(instigator.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(target.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
    }

    @Test
    void turnsFaceUpWithoutAnotherCreatureToTarget() {
        Permanent instigator = castFaceDown();
        turnFaceUp(instigator);
        assertThat(instigator.isFaceDown()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, instigator, Keyword.HASTE)).isFalse();
    }

    @Test
    void castingFaceUpDoesNotStealOrUntapAnotherCreature() {
        Permanent target = addCreatureReady(player2, new AlpineGrizzly());
        target.tap();
        harness.castFromHand(player1, new JeeringInstigator(), "{1}{R}");
        harness.passBothPriorities();
        assertThat(findPermanent(player1, "Jeering Instigator").isFaceDown()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(target.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new JeeringInstigator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findPermanent(player1, "Jeering Instigator");
    }

    private void turnFaceUp(Permanent instigator) {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(instigator));
    }

    @Test
    @DisplayName("An opponent's copy does nothing: \"if it's your turn\" is checked again for the copy's controller")
    void opponentsCopyDoesNothing() {
        Permanent target = addCreatureReady(player2, new AlpineGrizzly());
        target.tap();
        turnFaceUp(castFaceDown());
        harness.handlePermanentChosen(player1, target.getId());

        harness.setHand(player2, List.of(new ReturnTheFavor()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castModalInstantWithModes(player2, 0, 1, 2, new int[]{0},
                List.of(gd.stack.getLast().getTargetableId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(target.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(target.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
    }
}
