package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElephantGuide;
import com.github.laxika.magicalvibes.cards.g.GiantWarthog;
import com.github.laxika.magicalvibes.cards.i.IronshellBeetle;
import com.github.laxika.magicalvibes.cards.t.ToxicStench;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnuridBrushhopper.class, ElephantGuide.class, GiantWarthog.class, IronshellBeetle.class,
        ToxicStench.class})
class AnuridBrushhopperTest extends BaseCardTest {

    @Test
    @DisplayName("The ability can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent brushhopper = harness.addToBattlefieldAndReturn(player1, new AnuridBrushhopper());
        brushhopper.setSummoningSick(true);
        brushhopper.tap();
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Anurid Brushhopper");
        assertThat(returned.getId()).isNotEqualTo(brushhopper.getId());
        assertThat(returned.isTapped()).isFalse();
        assertThat(returned.isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("Repeated activations pay both costs but return the creature only once")
    void repeatedActivationsReturnOnlyOnce() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog(),
                new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Anurid Brushhopper"))
                .hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Discarding two cards exiles Anurid Brushhopper")
    void discardingTwoCardsExilesIt() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new IronshellBeetle(), new IronshellBeetle()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Anurid Brushhopper"));
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Ironshell Beetle", "Ironshell Beetle");
    }

    @Test
    @DisplayName("Anurid Brushhopper returns at the beginning of the next end step")
    void returnsAtNextEndStep() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new IronshellBeetle(), new IronshellBeetle()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getName().equals("Anurid Brushhopper"));
    }

    @Test
    @DisplayName("The ability cannot be activated without two cards to discard")
    void requiresTwoCardsToDiscard() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new IronshellBeetle()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("Returns under its owner's control when an opponent controls it")
    void returnsUnderOwnersControlWhenControlledByOpponent() {
        AnuridBrushhopper brushhopper = new AnuridBrushhopper();
        brushhopper.setOwnerId(player1.getId());
        Permanent stolenBrushhopper = addCreatureReady(player2, brushhopper);
        gd.stolenCreatures.put(stolenBrushhopper.getId(), player1.getId());
        harness.setHand(player2, List.of(new IronshellBeetle(), new IronshellBeetle()));

        harness.activateAbility(player2, 0, null, null);
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Anurid Brushhopper");

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
        harness.assertNotOnBattlefield(player2, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("Anurid Brushhopper returns under its owner's control")
    void returnsUnderOwnersControl() {
        AnuridBrushhopper brushhopper = new AnuridBrushhopper();
        brushhopper.setOwnerId(player2.getId());
        addCreatureReady(player1, brushhopper);
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        harness.assertOnBattlefield(player2, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("The two cards are discarded as a cost before the exile ability resolves")
    void discardsArePaidBeforeResolution() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new IronshellBeetle(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);

        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Ironshell Beetle");
        harness.assertInGraveyard(player1, "Giant Warthog");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("The delayed return uses the stack and permits responses")
    void delayedReturnUsesStack() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();
        harness.passUntil(player1, TurnStep.END_STEP);

        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("Activation during an end step waits for the following turn's end step")
    void activationDuringEndStepWaitsForNextTurn() {
        addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));
        declareAttackers(List.of());
        harness.passUntil(player1, TurnStep.END_STEP);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
        harness.passUntil(player2, TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Anurid Brushhopper");
        assertThat(findPermanent(player1, "Anurid Brushhopper").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Destroyed in response, Anurid Brushhopper stays in the graveyard and doesn't return")
    void destroyedInResponseDoesNotReturn() {
        Permanent brushhopper = addCreatureReady(player1, new AnuridBrushhopper());
        harness.setGraveyard(player1, List.of(new GiantWarthog(), new GiantWarthog(), new GiantWarthog(),
                new GiantWarthog(), new GiantWarthog()));
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.setHand(player1, List.of(new ToxicStench()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castInstant(player1, 0, brushhopper.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Anurid Brushhopper");

        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Anurid Brushhopper");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();

        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Anurid Brushhopper");
        harness.assertNotOnBattlefield(player1, "Anurid Brushhopper");
    }

    @Test
    @DisplayName("Exiling it puts its Aura into the graveyard without a dies trigger, and it returns without the Aura")
    void exileDropsAttachedAuraWithoutDying() {
        Permanent brushhopper = addCreatureReady(player1, new AnuridBrushhopper());
        harness.setHand(player1, List.of(new ElephantGuide()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0, brushhopper.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, brushhopper)).isEqualTo(6);
        harness.setHand(player1, List.of(new GiantWarthog(), new GiantWarthog()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Elephant Guide");
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Elephant");

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Anurid Brushhopper");
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(4);
        harness.assertInGraveyard(player1, "Elephant Guide");
    }
}
