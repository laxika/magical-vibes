package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PrairieStream;
import com.github.laxika.magicalvibes.cards.t.TheWanderingEmperor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AerialSurveyor.class, Forest.class, GrizzlyBears.class, LlanowarElves.class, Plains.class,
        PrairieStream.class, TheWanderingEmperor.class})
class AerialSurveyorTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking a player with more lands searches for a basic Plains and puts it onto the battlefield tapped")
    void attackingDefendingPlayerWithMoreLandsSearchesForTappedPlains() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new Plains()));

        crew(surveyor);
        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanents(player1, "Plains")).singleElement()
                .satisfies(plains -> assertThat(plains.isTapped()).isTrue());
    }

    @Test
    @DisplayName("Doesn't search when the defending player controls as many lands as you")
    void doesNotSearchWhenDefendingPlayerDoesNotHaveMoreLands() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Plains()));

        crew(surveyor);
        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Plains")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).anyMatch(card -> card instanceof Plains);
    }

    @Test
    @DisplayName("Does nothing if you control as many lands as the defending player when the trigger resolves")
    void conditionIsRecheckedWhenTriggerResolves() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new Plains()));
        crew(surveyor);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(gd.stack).hasSize(1);
        harness.addToBattlefield(player1, new Plains());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(countPermanents(player1, "Plains")).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).singleElement().isInstanceOf(Plains.class);
    }

    @Test
    @DisplayName("Doesn't trigger if the defending player gets more lands only after the attack")
    void gainingALandAdvantageAfterAttackingDoesNotCreateATrigger() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Plains()));
        crew(surveyor);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(gd.stack).isEmpty();
        harness.addToBattlefield(player2, new Forest());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Plains")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).singleElement().isInstanceOf(Plains.class);
    }

    @Test
    @DisplayName("A basic land that isn't a Plains can't be found")
    void basicLandWithoutPlainsSubtypeCannotBeFound() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new Forest()));
        crew(surveyor);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Forest")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).singleElement().isInstanceOf(Forest.class);
    }

    @Test
    @DisplayName("You may fail to find even with a basic Plains in your library")
    void canFailToFindEvenWithAPlainsInLibrary() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new Plains()));
        crew(surveyor);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Plains")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).singleElement().isInstanceOf(Plains.class);
    }

    @Test
    @DisplayName("A nonbasic Plains can't be found")
    void nonbasicPlainsCannotBeFound() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new PrairieStream()));
        crew(surveyor);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Prairie Stream")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).singleElement().isInstanceOf(PrairieStream.class);
    }

    @Test
    @DisplayName("The trigger still searches after Aerial Surveyor leaves the battlefield")
    void removingSurveyorDoesNotStopItsSearchTrigger() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player1, List.of(new Plains()));
        crew(surveyor);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(surveyor);
        gd.playerGraveyards.get(player1.getId()).add(surveyor.getCard());
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanents(player1, "Plains")).singleElement()
                .satisfies(plains -> assertThat(plains.isTapped()).isTrue());
    }

    @Test
    @DisplayName("A summoning-sick creature can crew, and crewing doesn't tap the Vehicle")
    void summoningSickCreatureCanCrewAndCrewDoesNotTapVehicle() {
        Permanent surveyor = addReadySurveyor();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        crew(surveyor);

        assertThat(creature.isTapped()).isTrue();
        assertThat(surveyor.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, surveyor)).isTrue();
    }

    @Test
    @DisplayName("A single creature with power 1 can't pay crew 2")
    void insufficientPowerCannotCrew() {
        Permanent surveyor = addReadySurveyor();
        Permanent elves = addCreatureReady(player1, new LlanowarElves());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");

        assertThat(elves.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, surveyor)).isFalse();
    }

    @Test
    @DisplayName("Attacking a planeswalker compares lands with that planeswalker's controller")
    void attackingPlaneswalkerUsesItsController() {
        attackPlaneswalkerOfPlayerWithMoreLands();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanents(player1, "Plains")).singleElement()
                .satisfies(plains -> assertThat(plains.isTapped()).isTrue());
    }

    @Test
    @DisplayName("The trigger still searches after the attacked planeswalker leaves the battlefield")
    void attackedPlaneswalkerLeavingDoesNotStopTheSearch() {
        Permanent planeswalker = attackPlaneswalkerOfPlayerWithMoreLands();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, planeswalker));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanents(player1, "Plains")).singleElement()
                .satisfies(plains -> assertThat(plains.isTapped()).isTrue());
    }

    /** Attacks a planeswalker of player2, who controls one land more than player1, leaving the trigger on the stack. */
    private Permanent attackPlaneswalkerOfPlayerWithMoreLands() {
        Permanent surveyor = addReadySurveyor();
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new TheWanderingEmperor());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        harness.setLibrary(player1, List.of(new Plains()));
        crew(surveyor);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> gs.declareAttackers(gd, player1, List.of(0), Map.of(0, planeswalker.getId())));
        assertThat(gd.stack).hasSize(1);
        return planeswalker;
    }

    private Permanent addReadySurveyor() {
        return addCreatureReady(player1, new AerialSurveyor());
    }

    private void crew(Permanent surveyor) {
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(surveyor), null, null);
        harness.passBothPriorities();
    }
}
