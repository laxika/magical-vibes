package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Stifle;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnzragsRampage.class, AnzragTheQuakeMole.class, GrizzlyBears.class, Ornithopter.class, Shock.class,
        Stifle.class})
class AnzragsRampageTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys opposing artifacts, counts artifacts put into graveyards this turn, and returns the chosen creature")
    void destroysOpposingArtifactsAndReturnsChosenCreature() {
        Permanent earlierArtifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, earlierArtifact));
        harness.addToBattlefield(player2, new Ornithopter());
        harness.addToBattlefield(player1, new Ornithopter());

        Card creature = new GrizzlyBears();
        Card noncreature = new Shock();
        setLibrary(creature, noncreature);
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertOnBattlefield(player1, "Ornithopter");
        harness.handleCardChosen(player1, 0);

        Permanent entered = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, entered, Keyword.HASTE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(noncreature);


        advanceToNextEndStep();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not exile cards when no artifact was put into a graveyard this turn")
    void doesNothingToTheLibraryWhenNoArtifactsWerePutIntoGraveyards() {
        Card creature = new GrizzlyBears();
        Card noncreature = new Shock();
        setLibrary(creature, noncreature);
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature, noncreature);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exiles all revealed cards before choosing a creature")
    void exilesCardsBeforeCreatureChoice() {
        harness.addToBattlefield(player2, new Ornithopter());
        harness.addToBattlefield(player2, new Ornithopter());
        Card creature = new GrizzlyBears();
        Card noncreature = new Shock();
        setLibrary(creature, noncreature);
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(creature, noncreature);
        harness.handleCardChosen(player1, 0);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(noncreature);
    }

    @Test
    @DisplayName("May decline the creature and leave all revealed cards in exile")
    void mayDeclineCreature() {
        harness.addToBattlefield(player2, new Ornithopter());
        Card creature = new GrizzlyBears();
        Card untouched = new Shock();
        setLibrary(creature, untouched);
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(creature);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Exiles the available library when X exceeds its size and no creatures are found")
    void exilesShortLibraryWithoutCreature() {
        harness.addToBattlefield(player2, new Ornithopter());
        harness.addToBattlefield(player2, new Ornithopter());
        Card noncreature = new Shock();
        setLibrary(noncreature);
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(noncreature);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Returns the chosen creature at the next end step even on an opponent's turn")
    void returnsCreatureAtOpponentsEndStep() {
        harness.addToBattlefield(player2, new Ornithopter());
        setLibrary(new GrizzlyBears());
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.forceActivePlayer(player2);
        advanceToNextEndStep();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The rest stay in exile when the legend rule applies to the creature put onto the battlefield")
    void restStayExiledWhenLegendRuleApplies() {
        Permanent existing = harness.addToBattlefieldAndReturn(player1, new AnzragTheQuakeMole());
        harness.addToBattlefield(player2, new Ornithopter());
        harness.addToBattlefield(player2, new Ornithopter());
        Card legend = new AnzragTheQuakeMole();
        Card noncreature = new Shock();
        setLibrary(legend, noncreature);
        castRampageChoosingFirstCreature();

        harness.handlePermanentChosen(player1, existing.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(existing);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(legend);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(noncreature);
    }

    @Test
    @DisplayName("The creature keeps haste on later turns if the return ability is countered (CR 611.2a)")
    void hasteLastsBeyondTheTurn() {
        harness.addToBattlefield(player2, new Ornithopter());
        setLibrary(new GrizzlyBears());
        castRampageChoosingFirstCreature();
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new Stifle()));

        advanceToNextEndStep();
        assertThat(gd.stack).hasSize(1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, gd.stack.getLast().getTargetableId());
        assertThat(gd.stack).isEmpty();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("The source of the delayed return ability is Anzrag's Rampage, not the creature (CR 603.7d)")
    void returnAbilityHasTheSpellAsItsSource() {
        harness.addToBattlefield(player2, new Ornithopter());
        setLibrary(new GrizzlyBears());
        castRampageChoosingFirstCreature();

        advanceToNextEndStep();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getLast().getCard()).isInstanceOf(AnzragsRampage.class);
    }

    private void castRampageChoosingFirstCreature() {
        harness.setHand(player1, List.of(new AnzragsRampage()));
        addRampageMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleCardChosen(player1, 0);
    }

    private void addRampageMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
    }

    private void setLibrary(Card... cards) {
        harness.setLibrary(player1, List.of(cards));
    }

    private void advanceToNextEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.withAutoStop(TurnStep.END_STEP, () -> harness.passUntil(
                gd.activePlayerId.equals(player1.getId()) ? player1 : player2, TurnStep.END_STEP));
    }
}
