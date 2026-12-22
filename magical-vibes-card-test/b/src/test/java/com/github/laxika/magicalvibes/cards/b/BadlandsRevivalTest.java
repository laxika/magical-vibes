package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DroverGrizzly;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.s.SilentGravestone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BadlandsRevival.class, Forest.class, DroverGrizzly.class, GrafdiggersCage.class, SilentGravestone.class})
class BadlandsRevivalTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a creature card to the battlefield and a permanent card to hand")
    void returnsACreatureToTheBattlefieldAndAPermanentToHand() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drover Grizzly");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Can decline the battlefield target and still return a creature card to hand")
    void targetGroupsCanBeDeclinedIndependently() {
        Card creature = new DroverGrizzly();
        prepareSpell(List.of(creature));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of());
        PendingInteraction.MultiGraveyardChoice handChoice = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(handChoice.validCardIds()).containsExactly(creature.getId());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Drover Grizzly");
        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
    }

    @Test
    @DisplayName("A creature card chosen for both targets is returned to the battlefield only")
    void choosingTheSameCardForBothGroupsOnlyReturnsItToTheBattlefield() {
        Card creature = new DroverGrizzly();
        prepareSpell(List.of(creature));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drover Grizzly");
        assertThat(gd.playerHands.get(player1.getId())).noneMatch(card -> card.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Can return only a creature card, which enters untapped")
    void canReturnOnlyTheCreatureToTheBattlefield() {
        Card creature = new DroverGrizzly();
        prepareSpell(List.of(creature));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drover Grizzly");
        harness.assertNotInHand(player1, "Drover Grizzly");
        harness.assertNotInGraveyard(player1, "Drover Grizzly");
        assertThat(findPermanent(player1, "Drover Grizzly").isTapped()).isFalse();
        assertThat(findPermanent(player1, "Drover Grizzly").isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("Can decline both targets even when legal cards exist")
    void canDeclineBothTargetsEvenWhenLegalCardsExist() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Drover Grizzly");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Badlands Revival");
        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertNotInHand(player1, "Forest");
    }

    @Test
    @DisplayName("A land card can be returned to hand when there is no creature card to target")
    void skipsTheCreatureGroupWhenOnlyALandIsAvailable() {
        Card land = new Forest();
        prepareSpell(List.of(land));

        castAndBeginTargeting();
        PendingInteraction.MultiGraveyardChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(land.getId());
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Can't target cards in an opponent's graveyard or nonpermanent cards")
    void targetGroupsExcludeOpponentsCardsAndNonpermanents() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        Card nonpermanent = new BadlandsRevival();
        Card opposingCreature = new DroverGrizzly();
        Card opposingLand = new Forest();
        prepareSpell(List.of(creature, land, nonpermanent));
        harness.setGraveyard(player2, List.of(opposingCreature, opposingLand));

        castAndBeginTargeting();
        PendingInteraction.MultiGraveyardChoice creatureChoice = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(creatureChoice.validCardIds()).containsExactly(creature.getId());
        harness.handleMultipleCardsChosen(player1, List.of());
        PendingInteraction.MultiGraveyardChoice permanentChoice = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(permanentChoice.validCardIds()).containsExactlyInAnyOrder(creature.getId(), land.getId());
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Drover Grizzly");
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Can be cast and resolve with an empty graveyard")
    void canResolveWithoutAnyCardsInTheGraveyard() {
        prepareSpell(List.of());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Badlands Revival");
    }

    @Test
    @DisplayName("Still returns the permanent card to hand when the creature target leaves the graveyard")
    void returnsThePermanentWhenTheCreatureTargetLeavesTheGraveyard() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.setGraveyard(player1, List.of(land));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertInHand(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Still returns the creature card to the battlefield when the permanent target leaves the graveyard")
    void returnsTheCreatureWhenThePermanentTargetLeavesTheGraveyard() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.setGraveyard(player1, List.of(creature));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drover Grizzly");
        harness.assertNotInHand(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Drover Grizzly");
    }

    @Test
    @DisplayName("Returns two different creature cards to the destination each was chosen for")
    void returnsTwoDifferentCreaturesToTheirRespectiveDestinations() {
        Card battlefieldCreature = new DroverGrizzly();
        Card handCreature = new DroverGrizzly();
        prepareSpell(List.of(battlefieldCreature, handCreature));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(battlefieldCreature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(handCreature.getId()));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Drover Grizzly").getCard().getId())
                .isEqualTo(battlefieldCreature.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(handCreature.getId()).doesNotContain(battlefieldCreature.getId());
        harness.assertNotInGraveyard(player1, "Drover Grizzly");
    }

    @Test
    @DisplayName("Returns nothing when both targets leave the graveyard")
    void returnsNothingWhenBothTargetsLeaveTheGraveyard() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertNotInHand(player1, "Forest");
        harness.assertInGraveyard(player1, "Badlands Revival");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With Grafdigger's Cage on the battlefield, a creature card chosen for both targets is returned to hand")
    void returnsTheSharedTargetToHandWhenItCannotEnterTheBattlefield() {
        Card creature = new DroverGrizzly();
        harness.addToBattlefield(player2, new GrafdiggersCage());
        prepareSpell(List.of(creature));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertInHand(player1, "Drover Grizzly");
        harness.assertNotInGraveyard(player1, "Drover Grizzly");
    }

    @Test
    @DisplayName("Doesn't return a creature card that left the graveyard and came back, but still returns the other target")
    void doesNotReturnATargetThatLeftTheGraveyardAndCameBack() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        gd.markGraveyardExit(creature.getId());
        gd.markGraveyardEntry(creature);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertInGraveyard(player1, "Drover Grizzly");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Returns nothing if cards in graveyards can't be targeted anymore as it resolves")
    void returnsNothingWhenGraveyardCardsCanNoLongerBeTargeted() {
        Card creature = new DroverGrizzly();
        Card land = new Forest();
        prepareSpell(List.of(creature, land));

        castAndBeginTargeting();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.enterBattlefieldAndReturn(player2, new SilentGravestone());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Drover Grizzly");
        harness.assertNotInHand(player1, "Forest");
        harness.assertInGraveyard(player1, "Drover Grizzly");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Badlands Revival");
    }

    private void prepareSpell(List<Card> graveyard) {
        harness.setGraveyard(player1, graveyard);
        harness.setHand(player1, List.of(new BadlandsRevival()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private void castAndBeginTargeting() {
        harness.castAndResolveSorcery(player1, 0, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();
    }
}
