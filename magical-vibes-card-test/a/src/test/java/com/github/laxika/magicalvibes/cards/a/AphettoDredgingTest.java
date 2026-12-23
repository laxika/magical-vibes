package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GoblinPiledriver;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AphettoDredging.class, GoblinPiledriver.class, AirdropCondor.class,
        Shock.class, WoodlandChangeling.class, GroundSeal.class})
class AphettoDredgingTest extends BaseCardTest {

    @Test
    @DisplayName("Offers and returns only creature cards of the chosen type, changelings included")
    void choosesUpToThreeCreaturesOfTheChosenType() {
        Card goblin = new GoblinPiledriver();
        Card bird = new AirdropCondor();
        Card changeling = new WoodlandChangeling();
        Card nonCreature = new Shock();
        harness.setGraveyard(player1, List.of(goblin, bird, changeling, nonCreature));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(goblin.getId(), changeling.getId());
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(goblin.getId(), changeling.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Goblin Piledriver");
        harness.assertInHand(player1, "Woodland Changeling");
        harness.assertInGraveyard(player1, "Airdrop Condor");
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    @DisplayName("Is cast with no targets when no creature card of the chosen type is in the graveyard")
    void noMatchingCardsPutsTheSpellOnTheStackWithoutAPrompt() {
        harness.setGraveyard(player1, List.of(new AirdropCondor()));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Airdrop Condor");
    }

    @Test
    @DisplayName("Can target at most three matching creature cards")
    void doesNotReturnMoreThanThreeMatchingCreatures() {
        List<Card> goblins = List.of(
                new GoblinPiledriver(), new GoblinPiledriver(),
                new GoblinPiledriver(), new GoblinPiledriver());
        Card dredging = new AphettoDredging();
        harness.setGraveyard(player1, goblins);
        harness.setHand(player1, List.of(dredging));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrderElementsOf(
                goblins.stream().map(Card::getId).toList());
        assertThat(choice.maxCount()).isEqualTo(3);

        List<Card> returned = goblins.subList(0, 3);
        harness.handleMultipleCardsChosen(player1, returned.stream().map(Card::getId).toList());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrderElementsOf(returned.stream().map(Card::getId).toList());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(goblins.get(3).getId(), dredging.getId());
    }

    @Test
    @DisplayName("Can target only cards in its controller's graveyard")
    void onlyOffersCardsFromTheCastersGraveyard() {
        Card ownGoblin = new GoblinPiledriver();
        Card opponentGoblin = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(ownGoblin));
        harness.setGraveyard(player2, List.of(opponentGoblin));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(ownGoblin.getId());

        harness.handleMultipleCardsChosen(player1, List.of(ownGoblin.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Goblin Piledriver");
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getId)
                .containsExactly(opponentGoblin.getId());
    }

    @Test
    @DisplayName("May be cast with no targets even when matching creature cards exist")
    void mayChooseZeroTargetsEvenWhenMatchingCreaturesExist() {
        Card goblin = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(goblin));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.assertInGraveyard(player1, "Aphetto Dredging");
    }

    @Test
    @DisplayName("May target just one of several matching creature cards")
    void mayReturnOnlyOneOfSeveralMatchingCreatures() {
        Card selected = new GoblinPiledriver();
        Card unselected = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(selected, unselected));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(selected.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(unselected.getId()).doesNotContain(selected.getId());
        harness.assertInGraveyard(player1, "Aphetto Dredging");
    }

    @Test
    @DisplayName("Still returns the remaining target when another target left the graveyard")
    void returnsRemainingLegalTargetWhenAnotherTargetLeavesTheGraveyard() {
        Card remaining = new GoblinPiledriver();
        Card removed = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(remaining, removed));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(remaining.getId(), removed.getId()));
        harness.setGraveyard(player1, List.of(remaining));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(remaining.getId());
        harness.assertNotInGraveyard(player1, "Goblin Piledriver");
        harness.assertInGraveyard(player1, "Aphetto Dredging");
    }

    @Test
    @DisplayName("Doesn't return its target if cards in graveyards can't be targeted as it resolves")
    void doesNotReturnTargetsOnceGraveyardCardsCannotBeTargeted() {
        Card goblin = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(goblin));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(goblin.getId()));
        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.assertInGraveyard(player1, "Aphetto Dredging");
    }

    @Test
    @DisplayName("Can be cast with no targets while cards in graveyards can't be targeted")
    void canBeCastWithNoTargetsUnderGroundSeal() {
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setGraveyard(player1, List.of(new GoblinPiledriver()));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorceryWithChosenCreatureType(player1, 0, 0, CardSubtype.GOBLIN, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.assertInGraveyard(player1, "Aphetto Dredging");
    }

    @Test
    @DisplayName("Cast step by step, it asks for the creature type before the targets")
    void stepwiseCastAsksForCreatureTypeBeforeTargets() {
        Card goblin = new GoblinPiledriver();
        Card bird = new AirdropCondor();
        harness.setGraveyard(player1, List.of(goblin, bird));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(PendingInteraction.ColorChoice.class,
                choice -> assertThat(choice.keys()).contains("GOBLIN", "BIRD"));
        harness.handleListChoice(player1, "GOBLIN");

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(
                PendingInteraction.MultiGraveyardChoice.class,
                choice -> assertThat(choice.validCardIds()).containsExactly(goblin.getId()));
    }

    @Test
    @DisplayName("Cast step by step with a creature type no graveyard card has, it is cast with no targets")
    void stepwiseCastWithATypeInNoGraveyardHasNoTargets() {
        Card goblin = new GoblinPiledriver();
        harness.setGraveyard(player1, List.of(goblin));
        harness.setHand(player1, List.of(new AphettoDredging()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.allOf(CastStep.class)).build());
        harness.handleListChoice(player1, "BIRD");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement().satisfies(spell -> assertThat(spell.getTargetIds()).isEmpty());
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(goblin);
    }
}
