package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MindlockOrb;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EcologicalAppreciation.class, GrizzlyBears.class, LlanowarElves.class,
        Ornithopter.class, RagingGoblin.class, Shock.class, AvenMindcensor.class, OppositionAgent.class,
        MindlockOrb.class})
class EcologicalAppreciationTest extends BaseCardTest {

    @Test
    @DisplayName("Controller searches library and graveyard, then opponent divides four revealed creatures")
    void searchesBothZonesAndOpponentChoosesTwo() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card goblin = new RagingGoblin();
        Card ornithopter = new Ornithopter();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 2, List.of(bears, elves, goblin), List.of(ornithopter));

        PendingInteraction.CardPick search =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(search.cards()).containsExactly(bears, elves, goblin, ornithopter);

        harness.handleMultipleCardsChosen(player1,
                List.of(bears.getId(), elves.getId(), goblin.getId(), ornithopter.getId()));
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);

        harness.handleMultipleCardsChosen(player2, List.of(bears.getId(), goblin.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(bears.getId(), goblin.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(elves.getId(), ornithopter.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after the reveal which opponent chooses two cards")
    void casterChoosesTheOpponentAfterTheReveal() {
        Player player3 = harness.addOpponent("Charlie");
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card goblin = new RagingGoblin();
        Card ornithopter = new Ornithopter();
        setUpAndCast(new EcologicalAppreciation(), 2, List.of(bears, elves, goblin), List.of(ornithopter));

        harness.handleMultipleCardsChosen(player1,
                List.of(bears.getId(), elves.getId(), goblin.getId(), ornithopter.getId()));

        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player3.getId());
        harness.handleMultipleCardsChosen(player3, List.of(bears.getId(), goblin.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(elves.getId(), ornithopter.getId());
    }

    @Test
    @DisplayName("One or two found cards are all shuffled into the library")
    void oneOrTwoFoundCardsDoNotEnterBattlefield() {
        Card goblin = new RagingGoblin();
        Card elves = new LlanowarElves();
        Card shock = new Shock();
        setUpAndCast(new EcologicalAppreciation(), 1, List.of(goblin, shock), List.of(elves));

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).cards())
                .containsExactly(goblin, elves);

        harness.handleMultipleCardsChosen(player1, List.of(goblin.getId(), elves.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(goblin.getId(), elves.getId(), shock.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The controller cannot choose two creatures with the same name")
    void selectedNamesMustBeDifferent() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        setUpAndCast(new EcologicalAppreciation(), 2, List.of(first, second), List.of());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(first.getId(), second.getId())))
                .hasMessageContaining("different names");
    }

    @Test
    @DisplayName("Finding three creatures puts only the creature not chosen by the opponent onto the battlefield")
    void threeFoundCardsPutOneOntoBattlefield() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card goblin = new RagingGoblin();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 2, List.of(bears, elves), List.of(goblin));

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId(), goblin.getId()));
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId(), elves.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(bears, elves);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId()).containsExactly(goblin.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("The controller may choose zero cards even when qualifying creatures exist")
    void mayChooseZeroCards() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 2, List.of(bears), List.of(elves));

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(elves);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("X zero allows a zero-mana creature but excludes positive-mana creatures in both zones")
    void zeroXFindsOnlyZeroManaCreatures() {
        Card ornithopter = new Ornithopter();
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 0, List.of(ornithopter, bears), List.of(elves));

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).cards())
                .containsExactly(ornithopter);
        harness.handleMultipleCardsChosen(player1, List.of(ornithopter.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(ornithopter, bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(elves);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("A search with no qualifying creatures still exiles the spell")
    void noQualifyingCreaturesStillExilesSpell() {
        Card bears = new GrizzlyBears();
        Card shock = new Shock();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 0, List.of(shock), List.of(bears));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("An opposing Aven Mindcensor limits only the library portion of the search to its top four cards")
    void mindcensorLimitsLibrarySearchButNotGraveyard() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card topCreature = new LlanowarElves();
        Card fifthCard = new GrizzlyBears();
        Card graveyardCreature = new Ornithopter();
        setUpAndCast(new EcologicalAppreciation(), 2,
                List.of(topCreature, new Shock(), new Shock(), new Shock(), fifthCard),
                List.of(graveyardCreature));

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).cards())
                .containsExactly(topCreature, graveyardCreature);
    }

    @Test
    @DisplayName("Opposition Agent controls the library search and exiles found cards instead of shuffling them")
    void oppositionAgentControlsSearchAndExilesFoundCards() {
        harness.addToBattlefield(player2, new OppositionAgent());
        Card bears = new GrizzlyBears();
        Card spell = new EcologicalAppreciation();
        setUpAndCast(spell, 2, List.of(bears), List.of());

        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears, spell);
        assertThat(ExilePlayPermissions.holder(gd, bears.getId())).isEqualTo(player2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A chosen graveyard card is shuffled into the library and an unchosen library card enters")
    void chosenGraveyardCardIsShuffledIntoLibrary() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card goblin = new RagingGoblin();
        setUpAndCast(new EcologicalAppreciation(), 2, List.of(bears), List.of(elves, goblin));

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId(), goblin.getId()));
        harness.handleMultipleCardsChosen(player2, List.of(elves.getId(), goblin.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(elves, goblin);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("When the library can't be searched, the graveyard is still searched")
    void graveyardIsSearchedWhenLibrarySearchIsPrevented() {
        harness.addToBattlefield(player2, new MindlockOrb());
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        setUpAndCast(new EcologicalAppreciation(), 2, List.of(bears), List.of(elves));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).cards())
                .containsExactly(elves);
    }

    @Test
    @DisplayName("Opposition Agent also exiles the cards found in the graveyard")
    void oppositionAgentExilesGraveyardCardsFoundToo() {
        harness.addToBattlefield(player2, new OppositionAgent());
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        setUpAndCast(new EcologicalAppreciation(), 2, List.of(bears), List.of(elves));

        harness.handleMultipleCardsChosen(player2, List.of(bears.getId(), elves.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(elves);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears, elves);
        assertThat(ExilePlayPermissions.holder(gd, elves.getId())).isEqualTo(player2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    private void setUpAndCast(Card spell, int xValue, List<Card> library, List<Card> graveyard) {
        harness.setLibrary(player1, library);
        harness.setGraveyard(player1, graveyard);
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.COLORLESS, xValue + 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveSorcery(player1, 0, xValue);
    }
}
