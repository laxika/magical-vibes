package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.g.GaeasCradle;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MoxAmber;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LaraCroftTombRaider.class, GaeasCradle.class, MoxAmber.class, GrizzlyBears.class})
class LaraCroftTombRaiderTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking exiles a legendary artifact or land card from a graveyard with a discovery counter, playable this turn")
    void attackingExilesOptionalLegendaryArtifactOrLandWithDiscoveryCounter() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card validLand = new GaeasCradle();
        Card validArtifact = new MoxAmber();
        Card invalid = new GrizzlyBears();
        harness.setGraveyard(player1, new ArrayList<>(List.of(invalid)));
        harness.setGraveyard(player2, new ArrayList<>(List.of(validLand, validArtifact)));

        declareAttackers(List.of(0));

        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).contains(validLand.getId(), validArtifact.getId());
        assertThat(choice.validCardIds()).doesNotContain(invalid.getId());

        harness.handleMultipleCardsChosen(player1, List.of(validLand.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(validLand);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(validLand);
        assertThat(ExiledCards.withCounter(gd, CounterType.DISCOVERY).keySet()).contains(validLand.getId());
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(validLand.getId(), player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(validLand.getId());
    }

    @Test
    @DisplayName("Raid creates a Treasure at end of combat after Lara attacked")
    void raidCreatesTreasureAtEndOfCombat() {
        addCreatureReady(player1, new LaraCroftTombRaider());

        declareAttackers(List.of(0));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("With no graveyard target, a card already in exile with a discovery counter may be played")
    void attackWithoutGraveyardTargetsAllowsPlayingPreviouslyDiscoveredCard() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card discovered = new MoxAmber();
        exileWithDiscoveryCounter(discovered);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castFromExile(player1, discovered.getId());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Mox Amber")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(discovered);
    }

    @Test
    @DisplayName("Choosing no target still lets a card already in exile with a discovery counter be played")
    void decliningExileStillAllowsPlayingPreviouslyDiscoveredCard() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card discovered = new MoxAmber();
        Card target = new GaeasCradle();
        exileWithDiscoveryCounter(discovered);
        harness.setGraveyard(player2, List.of(target));

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of()));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castFromExile(player1, discovered.getId());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Mox Amber")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Only one card with a discovery counter may be played, an older one or the newly exiled one")
    void mayPlayOlderDiscoveryInsteadOfNewlyExiledCardButOnlyOneCard() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card discovered = new MoxAmber();
        Card target = new GaeasCradle();
        exileWithDiscoveryCounter(discovered);
        harness.setGraveyard(player2, List.of(target));

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(target.getId())));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castFromExile(player1, discovered.getId());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Mox Amber")).hasSize(1);
        assertThatThrownBy(() -> harness.castFromExile(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No permission to play this exiled card");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("The newly exiled artifact can be cast in the postcombat main phase")
    void newlyExiledArtifactCanBeCastDuringPostcombatMain() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card target = new MoxAmber();
        harness.setGraveyard(player2, List.of(target));

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(target.getId())));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castFromExile(player1, target.getId());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Mox Amber")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Raid creates a Treasure when another creature attacked and Lara did not")
    void raidCreatesTreasureWhenAnotherCreatureAttacksAndLaraDoesNot() {
        harness.addToBattlefield(player1, new LaraCroftTombRaider());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(1)));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("Raid creates no Treasure without an attack")
    void raidDoesNotCreateTreasureWithoutAnAttack() {
        addCreatureReady(player1, new LaraCroftTombRaider());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of()));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("If its one target left the graveyard, the ability doesn't resolve and grants no play (CR 608.2b)")
    void illegalTargetGrantsNoPermission() {
        addCreatureReady(player1, new LaraCroftTombRaider());
        Card discovered = new MoxAmber();
        Card target = new GaeasCradle();
        exileWithDiscoveryCounter(discovered);
        harness.setGraveyard(player2, new ArrayList<>(List.of(target)));

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(target.getId())));
        harness.setGraveyard(player2, new ArrayList<>());
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player1, discovered.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void exileWithDiscoveryCounter(Card card) {
        gd.addToExile(player2.getId(), card);
        gd.addExiledCardCounters(card.getId(), CounterType.DISCOVERY, 1);
    }
}
