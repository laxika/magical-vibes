package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.f.FieryTemper;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SlateOfAncestry.class, ElvishWarrior.class, FieryTemper.class, ScroungingSkyray.class})
class SlateOfAncestryTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card for each creature you control and discards your hand as a cost")
    void drawsForEachCreatureAndDiscardsHand() {
        addReadySlate(player1);
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior(), new ElvishWarrior(), new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior(), new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);

        // Discarding the hand is a cost, so it happens immediately on activation.
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);

        harness.passBothPriorities(); // resolve ability

        // Two creatures controlled -> draw two cards.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Counts creatures controlled when the ability resolves")
    void countsCreaturesAtResolution() {
        addReadySlate(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With no creatures, discards hand but draws no cards")
    void noCreaturesDrawsNothing() {
        addReadySlate(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Can activate with an empty hand")
    void activatesWithEmptyHand() {
        addReadySlate(player1);
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        // One creature controlled -> draw one card.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Counts only creatures controlled by the ability's controller")
    void countsOnlyControlledCreatures() {
        addReadySlate(player1);
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Cannot activate without paying the mana cost")
    void requiresManaCost() {
        addReadySlate(player1);
        harness.setHand(player1, List.of(new ElvishWarrior()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate while tapped")
    void requiresTap() {
        Permanent slate = addReadySlate(player1);
        slate.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addReadySlate(Player player) {
        return addCreatureReady(player, new SlateOfAncestry());
    }

    @Test
    @DisplayName("A noncreature Slate can activate the turn it enters")
    void activatesTheTurnItEnters() {
        Permanent slate = harness.enterBattlefieldAndReturn(player1, new SlateOfAncestry());
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);

        assertThat(slate.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The ability still draws after Slate leaves the battlefield")
    void resolvesAfterSlateLeavesBattlefield() {
        Permanent slate = addReadySlate(player1);
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(slate);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A madness card discarded with the hand for the cost is exiled and its madness ability triggers")
    void discardHandCostAppliesMadness() {
        addReadySlate(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        FieryTemper temper = new FieryTemper();
        harness.setHand(player1, List.of(temper, new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getId().equals(temper.getId()));
        harness.assertNotInGraveyard(player1, "Fiery Temper");
        harness.assertInGraveyard(player1, "Elvish Warrior");
        assertThat(gd.stack).anyMatch(entry -> entry.getDescription().contains("madness"));
    }

    @Test
    @DisplayName("Discarding the hand for the cost is one discard of all its cards, so a \"one or more cards\" ability triggers once")
    void discardHandCostIsOneDiscardEvent() {
        addReadySlate(player1);
        Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new ElvishWarrior(), new ElvishWarrior(), new ElvishWarrior()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).filteredOn(entry -> skyray.getId().equals(entry.getSourcePermanentId())).hasSize(1);
        resolveAllTriggers();
        assertThat(skyray.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }
}
