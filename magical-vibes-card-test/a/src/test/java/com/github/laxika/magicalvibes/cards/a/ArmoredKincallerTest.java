package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.MineshaftSpider;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmoredKincaller.class, MineshaftSpider.class, AncientBrontodon.class})
class ArmoredKincallerTest extends BaseCardTest {

    @Test
    void gainsLifeWhenDinosaurIsRevealed() {
        castWithHand(new ArmoredKincaller());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    void doesNotGainLifeWhenRevealIsDeclinedWithoutAnotherDinosaur() {
        castWithHand(new ArmoredKincaller());

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void gainsLifeWithAnotherDinosaurEvenWithoutReveal() {
        harness.addToBattlefield(player1, new ArmoredKincaller());
        castWithHand(new MineshaftSpider());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    void gainsLifeOnlyOnceWhenRevealingWithAnotherDinosaur() {
        harness.addToBattlefield(player1, new ArmoredKincaller());
        castWithHand(new ArmoredKincaller());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    void doesNotGainLifeWithoutRevealOrAnotherDinosaur() {
        castWithHand(new MineshaftSpider());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void acceptingRevealMakesTheDinosaurPublicAndLeavesItInHand() {
        ArmoredKincaller dinosaur = new ArmoredKincaller();
        castWithHand(dinosaur);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(dinosaur);
        assertThat(gameLogContains("reveals")).isTrue();
    }

    @Test
    void gainsLifeWhenRevealIsDeclinedWithAnotherDinosaur() {
        harness.addToBattlefield(player1, new ArmoredKincaller());
        castWithHand(new ArmoredKincaller());

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    void opponentsDinosaurDoesNotEnableLifeGain() {
        harness.addToBattlefield(player2, new ArmoredKincaller());
        castWithHand(new MineshaftSpider());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void emptyHandDoesNotEnableLifeGain() {
        harness.setHand(player1, List.of(new ArmoredKincaller()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void controllerChoosesWhichDinosaurToRevealWithoutExposingTheOther() {
        ArmoredKincaller first = new ArmoredKincaller();
        AncientBrontodon second = new AncientBrontodon();
        harness.setHand(player1, List.of(new ArmoredKincaller(), first, second));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.clearMessages();

        harness.withAutoStop(gd.currentStep, () -> {
            harness.clearPriorityPassed();
            harness.handleMayAbilityChosen(player1, true);
        });
        harness.publishState();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.assertLife(player1, 20);
        assertThat(harness.getConn2().getSentMessages()).allSatisfy(message ->
                assertThat(message).doesNotContain(first.getId().toString(), second.getId().toString()));

        harness.withAutoStop(gd.currentStep, () -> {
            harness.clearPriorityPassed();
            harness.handleMultipleCardsChosen(player1, List.of(second.getId()));
        });

        harness.assertLife(player1, 23);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains(second.getId().toString()))
                .allSatisfy(message -> assertThat(message).doesNotContain(first.getId().toString()));
    }

    @Test
    void gainsLifeWhenAnotherDinosaurArrivesBeforeTheAbilityResolves() {
        putAbilityOnStackWithHand(new MineshaftSpider());
        harness.addToBattlefield(player1, new AncientBrontodon());

        resolveAllTriggers();

        harness.assertLife(player1, 23);
    }

    @Test
    void doesNotGainLifeWhenTheOtherDinosaurLeavesBeforeTheAbilityResolves() {
        Permanent otherDinosaur = harness.addToBattlefieldAndReturn(player1, new AncientBrontodon());
        putAbilityOnStackWithHand(new MineshaftSpider());
        gd.playerBattlefields.get(player1.getId()).remove(otherDinosaur);

        resolveAllTriggers();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Gains life for another Dinosaur even when Armored Kincaller left before its ability resolves")
    void gainsLifeForAnotherDinosaurAfterKincallerLeaves() {
        harness.addToBattlefield(player1, new AncientBrontodon());
        putAbilityOnStackWithHand(new MineshaftSpider());
        gd.playerBattlefields.get(player1.getId()).remove(findPermanent(player1, "Armored Kincaller"));

        resolveAllTriggers();

        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Can still reveal a Dinosaur card to gain life after Armored Kincaller left the battlefield")
    void canRevealAfterKincallerLeaves() {
        putAbilityOnStackWithHand(new AncientBrontodon());
        gd.playerBattlefields.get(player1.getId()).remove(findPermanent(player1, "Armored Kincaller"));

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 23);
    }

    @Test
    @CardUsed(ArtificialEvolution.class)
    @DisplayName("Changing Dinosaur to Spider in its text lets its controller reveal a Spider card to gain life")
    void changedCreatureTypeAppliesToTheRevealedCard() {
        harness.setHand(player1, List.of(new ArmoredKincaller(), new ArtificialEvolution(), new MineshaftSpider()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.castInstant(player1, 0, gd.stack.getFirst().getCard().getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "DINOSAUR");
        harness.handleListChoice(player1, "SPIDER");
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 23);
    }

    private void putAbilityOnStackWithHand(com.github.laxika.magicalvibes.model.Card cardInHand) {
        harness.setHand(player1, List.of(new ArmoredKincaller(), cardInHand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }

    private void castWithHand(com.github.laxika.magicalvibes.model.Card cardInHand) {
        harness.setHand(player1, List.of(new ArmoredKincaller(), cardInHand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }
}
