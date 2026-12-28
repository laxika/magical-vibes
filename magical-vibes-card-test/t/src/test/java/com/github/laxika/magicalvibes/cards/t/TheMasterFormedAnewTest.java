package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.d.DalekDrone;
import com.github.laxika.magicalvibes.cards.j.JudoonEnforcers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TheMasterFormedAnew.class, JudoonEnforcers.class, DalekDrone.class})
class TheMasterFormedAnewTest extends BaseCardTest {

    @Test
    void bodyThiefExilesAndMarksAControlledCreature() {
        Card creature = new JudoonEnforcers();
        addCreatureReady(player1, creature);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .contains(creature.getId());
        assertThat(ExiledCards.withCounter(gd, CounterType.TAKEOVER).keySet()).contains(creature.getId());
    }

    @Test
    void entersAsACopyOfATakeoverMarkedCreatureInExile() {
        Card exiledCreature = new JudoonEnforcers();
        harness.setExile(player1, List.of(exiledCreature));
        gd.addExiledCardCounters(exiledCreature.getId(), CounterType.TAKEOVER, 1);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, exiledCreature.getName());
    }

    @Test
    void decliningBodyThiefLeavesTheCreatureOnTheBattlefield() {
        Card creature = new JudoonEnforcers();
        addCreatureReady(player1, creature);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, creature.getName());
        harness.assertOnBattlefield(player1, "The Master, Formed Anew");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(ExiledCards.withCounter(gd, CounterType.TAKEOVER).keySet()).isEmpty();
    }

    @Test
    void bodyThiefChoosesOneControlledCreatureAndCopiesIt() {
        Card chosen = new JudoonEnforcers();
        Card other = new JudoonEnforcers();
        var chosenPermanent = addCreatureReady(player1, chosen);
        var otherPermanent = addCreatureReady(player1, other);
        var opposingPermanent = addCreatureReady(player2, new JudoonEnforcers());
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, chosenPermanent.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(otherPermanent).doesNotContain(chosenPermanent);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingPermanent);
        assertThat(ExiledCards.withCounter(gd, CounterType.TAKEOVER).keySet()).contains(chosen.getId()).doesNotContain(other.getId());

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(countPermanents(player1, chosen.getName())).isEqualTo(2);
        harness.assertNotOnBattlefield(player1, "The Master, Formed Anew");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(chosen);
    }

    @Test
    void canDeclineCopyingAMarkedCreature() {
        Card marked = new JudoonEnforcers();
        harness.setExile(player1, List.of(marked));
        gd.addExiledCardCounters(marked.getId(), CounterType.TAKEOVER, 1);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "The Master, Formed Anew");
        harness.assertNotOnBattlefield(player1, marked.getName());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(marked);
    }

    @Test
    void choosesAmongMarkedCardsIncludingAnOpponentsCard() {
        Card ownMarked = new TheMasterFormedAnew();
        Card opponentMarked = new JudoonEnforcers();
        Card unmarked = new JudoonEnforcers();
        harness.setExile(player1, List.of(ownMarked, unmarked));
        harness.setExile(player2, List.of(opponentMarked));
        gd.addExiledCardCounters(ownMarked.getId(), CounterType.TAKEOVER, 1);
        gd.addExiledCardCounters(opponentMarked.getId(), CounterType.TAKEOVER, 1);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        var choice = (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(ownMarked.getId(), opponentMarked.getId());
        harness.handleMultipleCardsChosen(player1, List.of(opponentMarked.getId()));

        harness.assertOnBattlefield(player1, opponentMarked.getName());
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opponentMarked);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownMarked, unmarked);
    }

    @Test
    @DisplayName("Another player can't answer which marked card it enters as a copy of, and the choice stays awaited")
    void otherPlayerCannotAnswerWhichMarkedCardToCopy() {
        Card ownMarked = new TheMasterFormedAnew();
        Card opponentMarked = new JudoonEnforcers();
        harness.setExile(player1, List.of(ownMarked));
        harness.setExile(player2, List.of(opponentMarked));
        gd.addExiledCardCounters(ownMarked.getId(), CounterType.TAKEOVER, 1);
        gd.addExiledCardCounters(opponentMarked.getId(), CounterType.TAKEOVER, 1);
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        var choice = (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        UUID decisionId = gd.interaction.activeDecisionId();
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(opponentMarked.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Not your turn to choose");

        assertThat(gd.interaction.activeInteraction()).isSameAs(choice);
        assertThat(gd.interaction.activeDecisionId()).isEqualTo(decisionId);
        harness.assertNotOnBattlefield(player1, opponentMarked.getName());
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opponentMarked);
    }

    @Test
    void bodyThiefMarksThePhysicalCardWhenExilingACopy() {
        Card marked = new JudoonEnforcers();
        Card firstMaster = new TheMasterFormedAnew();
        harness.setExile(player1, List.of(marked));
        gd.addExiledCardCounters(marked.getId(), CounterType.TAKEOVER, 1);
        harness.castFromHand(player1, firstMaster, "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertOnBattlefield(player1, marked.getName());

        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(firstMaster);
        assertThat(ExiledCards.withCounter(gd, CounterType.TAKEOVER).keySet()).contains(firstMaster.getId());
    }

    @Test
    void acceptingBodyThiefWithNoControlledCreatureDoesNothing() {
        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "The Master, Formed Anew");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(ExiledCards.withCounter(gd, CounterType.TAKEOVER).keySet()).isEmpty();
    }

    @Test
    void copiedCreaturesEnterAbilityTriggers() {
        Card marked = new DalekDrone();
        harness.setExile(player1, List.of(marked));
        gd.addExiledCardCounters(marked.getId(), CounterType.TAKEOVER, 1);
        var target = addCreatureReady(player2, new JudoonEnforcers());
        harness.setLife(player2, 20);

        harness.castFromHand(player1, new TheMasterFormedAnew(), "{U}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Dalek Drone");
        harness.assertInGraveyard(player2, "Judoon Enforcers");
        harness.assertLife(player2, 17);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(marked);
    }
}
