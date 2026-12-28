package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LastingFayth;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.t.TheGitrogMonster;
import com.github.laxika.magicalvibes.cards.t.ThrillOfPossibility;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbstractPerformance.class, GrizzlyBears.class, LlanowarElves.class, AltarsReap.class})
class AbstractPerformanceTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent chooses between the fixed face-down pile and the face-up pile")
    void opponentChoosesBetweenFixedFaceDownAndFaceUpPiles() {
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(new LlanowarElves(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves());
        cast(faceDown, faceUp);

        PendingPileSeparation pending = gd.peekPendingInteraction(PendingPileSeparation.class);
        assertThat(pending.pile1Ids()).containsExactlyElementsOf(faceDown.stream().map(Card::getId).toList());
        assertThat(pending.pile2Ids()).containsExactlyElementsOf(faceUp.stream().map(Card::getId).toList());

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.description().renderPublic()).contains("face-down", faceUp.getFirst().getName())
                .doesNotContain(faceDown.getFirst().getName());
    }

    @Test
    @DisplayName("The chosen pile goes to the graveyard and the other pile offers one free cast")
    void chosenPileGoesToGraveyardAndOtherPileOffersOneFreeSpell() {
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(new LlanowarElves(), new GrizzlyBears(), new LlanowarElves(), new GrizzlyBears());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, true);
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactlyElementsOf(faceUp);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(faceDown)
                .anyMatch(card -> card instanceof AbstractPerformance);
        assertThat(gd.playerHands.get(player1.getId())).contains(faceUp.get(1), faceUp.get(2), faceUp.get(3));
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(faceUp.getFirst().getId()));

        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(faceUp.getFirst().getId()));
    }

    @Test
    @DisplayName("Declining the free cast puts the other pile into hand")
    void decliningFreeCastPutsTheOtherPileIntoHand() {
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(new LlanowarElves(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(faceUp)
                .anyMatch(card -> card instanceof AbstractPerformance);
        assertThat(gd.playerHands.get(player1.getId())).containsAll(faceDown);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after the exile which opponent chooses the pile")
    void casterChoosesTheOpponentAfterTheExile() {
        Player player3 = harness.addOpponent("Charlie");
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(new LlanowarElves(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves());
        cast(faceDown, faceUp);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMayAbilityChosen(player3, true);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(faceDown);
        assertThat(gd.playerHands.get(player1.getId())).containsAll(faceUp);
    }

    @Test
    @CardUsed({ThrillOfPossibility.class})
    @DisplayName("The rest of the pile reaches the hand only after the cast, so it can't pay the spell's discard cost")
    void restOfThePileCantPayTheCastSpellsDiscardCost() {
        ThrillOfPossibility thrill = new ThrillOfPossibility();
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(thrill, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        harness.setHand(player1, List.of());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(3).doesNotContain(thrill);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(thrill.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContainAnyElementsOf(faceUp);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrderElementsOf(faceUp);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void cast(List<Card> faceDown, List<Card> faceUp) {
        harness.setLibrary(player1, java.util.stream.Stream.concat(faceDown.stream(), faceUp.stream()).toList());
        harness.castFromHand(player1, new AbstractPerformance(), "{5}{U}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A short library still lets the opponent choose an empty face-up pile")
    void shortLibraryStillAllowsOpponentToChooseEmptyFaceUpPile() {
        List<Card> cards = List.of(new GrizzlyBears(), new LlanowarElves());
        cast(cards, List.of());

        harness.handleMayAbilityChosen(player2, false);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(cards);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Choosing the only nonempty pile leaves no free cast choice")
    void choosingOnlyNonemptyPileLeavesNoFreeCastChoice() {
        List<Card> cards = List.of(new GrizzlyBears(), new LlanowarElves());
        cast(cards, List.of());

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(cards);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An empty library finishes without a choice")
    void emptyLibraryFinishesWithoutAChoice() {
        cast(List.of(), List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof AbstractPerformance);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell whose mandatory sacrifice cannot be paid cannot be cast")
    void cannotCastSpellWhoseMandatorySacrificeCannotBePaid() {
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        Card reap = new AltarsReap();
        List<Card> faceUp = List.of(reap, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(3).doesNotContain(reap);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(reap.getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsAll(faceUp);
    }

    @Test
    @DisplayName("A face-down card that can't be cast isn't named in the log as its pile goes to hand (CR 406.3)")
    void uncastableFaceDownCardIsNotNamed() {
        Card reap = new AltarsReap();
        List<Card> faceDown = List.of(reap, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        cast(faceDown, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(3).doesNotContain(reap);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(reap.getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsAll(faceDown);
        assertThat(gameLogContains("Altar's Reap")).isFalse();
    }

    @Test
    @CardUsed({Forest.class})
    @DisplayName("A pile of only lands goes to hand without a free cast choice")
    void pileOfOnlyLandsGoesToHand() {
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(new Forest(), new Forest(), new Forest(), new Forest());
        harness.setHand(player1, List.of());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrderElementsOf(faceUp);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(faceDown);
    }

    @Test
    @CardUsed({ZanarkandAncientMetropolis.class, LastingFayth.class, Forest.class})
    @DisplayName("A land card with an Adventure in the other pile may be cast as its Adventure (CR 716.3a)")
    void landWithAdventureMayBeCastAsItsAdventure() {
        Card zanarkand = new ZanarkandAncientMetropolis();
        List<Card> faceDown = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        List<Card> faceUp = List.of(zanarkand, new Forest(), new Forest(), new Forest());
        harness.setHand(player1, List.of());
        cast(faceDown, faceUp);

        harness.handleMayAbilityChosen(player2, true);
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(zanarkand);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .singleElement()
                .satisfies(hero -> assertThat(hero.getCard().isToken()).isTrue());
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(zanarkand);
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(faceUp.subList(1, 4));
    }

    @Test
    @CardUsed({TheGitrogMonster.class, Forest.class})
    @DisplayName("The chosen pile is put into the graveyard as one event, triggering a \"one or more\" ability once (CR 603.2c)")
    void chosenPileEntersGraveyardAsOneEvent() {
        harness.addToBattlefield(player1, new TheGitrogMonster());
        List<Card> faceDown = List.of(new Forest(), new Forest(), new Forest(), new Forest());
        List<Card> faceUpThenLibrary = List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new LlanowarElves(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves());
        harness.setHand(player1, List.of());
        cast(faceDown, faceUpThenLibrary);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);

        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player1, -1);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(faceDown);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(5);
    }

    @Test
    @DisplayName("The caster sees which cards of a face-down pile they may cast, and only those are offered")
    void faceDownPileOffersOnlyTheCastableCards() {
        Card reap = new AltarsReap();
        Card bears = new GrizzlyBears();
        cast(List.of(reap, bears, new Forest(), new Forest()),
                List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        harness.handleMayAbilityChosen(player2, false);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(bears);
    }

    @Test
    @DisplayName("The only card of a face-down pile isn't named in the log when it can't be cast (CR 406.3)")
    void onlyFaceDownCardIsNotNamed() {
        Card reap = new AltarsReap();
        cast(List.of(reap), List.of());

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(reap);
        assertThat(gameLogContains("A face-down card can't be cast now.")).isTrue();
        assertThat(gameLogContains("Altar's Reap")).isFalse();
    }
}
