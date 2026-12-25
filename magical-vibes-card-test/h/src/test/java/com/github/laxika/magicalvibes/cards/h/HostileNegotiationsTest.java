package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.t.TheGitrogMonster;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HostileNegotiations.class, Forest.class, GrizzlyBears.class, Swamp.class, Island.class, Plains.class,
        LlanowarElves.class, LeylineOfTheVoid.class, TheGitrogMonster.class})
class HostileNegotiationsTest extends BaseCardTest {

    @Test
    @DisplayName("The other pile is put into the graveyard as one event, triggering a \"one or more\" ability once (CR 603.2c)")
    void otherPileEntersGraveyardAsOneEvent() {
        harness.addToBattlefield(player1, new TheGitrogMonster());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new LlanowarElves(), new LlanowarElves(), new LlanowarElves()));
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("An opponent chooses between one face-up and one face-down pile")
    void opponentChoosesBetweenOneFaceUpAndOneFaceDownPile() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card swamp = new Swamp();
        Card island = new Island();
        Card plains = new Plains();
        Card elves = new LlanowarElves();
        Card hostileNegotiations = new HostileNegotiations();
        harness.setLibrary(player1, List.of(forest, bears, swamp, island, plains, elves));
        harness.castFromHand(player1, hostileNegotiations, "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(6)
                .allMatch(ExiledCardEntry::faceDown);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.YesNoPick.class).context())
                .isInstanceOf(YesNoContext.TurnPileFaceUp.class);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.YesNoPick opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.YesNoPick.class);
        assertThat(opponentChoice).isNotNull();
        assertThat(opponentChoice.prompt().renderPublic()).contains("No = Pile 2 (face down, 3 cards)");

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(island.getId(), plains.getId(), elves.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> !card.getId().equals(hostileNegotiations.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(forest.getId(), bears.getId(), swamp.getId());
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after turning a pile face up which opponent chooses")
    void casterChoosesTheOpponentAfterTurningAPileFaceUp() {
        Player player3 = harness.addOpponent("Charlie");
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card swamp = new Swamp();
        Card island = new Island();
        Card plains = new Plains();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(forest, bears, swamp, island, plains, elves));
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.YesNoPick.class).context())
                .isInstanceOf(YesNoContext.TurnPileFaceUp.class);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.YesNoPick.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMayAbilityChosen(player3, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(forest, bears, swamp);
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("An empty pile may be turned face up")
    void anEmptyPileMayBeTurnedFaceUp() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(forest, bears, swamp));
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(forest.getId(), bears.getId(), swamp.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(forest.getId()))
                .noneMatch(card -> card.getId().equals(bears.getId()))
                .noneMatch(card -> card.getId().equals(swamp.getId()));
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2, 4, 7})
    @DisplayName("The opponent can choose the first pile with any library size")
    void opponentCanChooseFirstPileWithAnyLibrarySize(int librarySize) {
        List<Card> cards = java.util.stream.IntStream.range(0, librarySize)
                .mapToObj(i -> (Card) new Forest()).toList();
        harness.setLibrary(player1, cards);
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        int firstEnd = Math.min(3, librarySize);
        int secondEnd = Math.min(6, librarySize);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrderElementsOf(cards.subList(0, firstEnd).stream().map(Card::getId).toList());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> !(card instanceof HostileNegotiations)).extracting(Card::getId)
                .containsExactlyInAnyOrderElementsOf(cards.subList(firstEnd, secondEnd).stream().map(Card::getId).toList());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(cards.subList(secondEnd, librarySize));
        assertThat(gd.exiledCards).isEmpty();
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("The opponent can choose an empty pile")
    void opponentCanChooseEmptyPile() {
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).contains(forest.getId());
        assertThat(gd.exiledCards).isEmpty();
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("The graveyard pile respects Leyline of the Void")
    void graveyardPileRespectsLeylineOfTheVoid() {
        Card forest = new Forest();
        Card swamp = new Swamp();
        Card island = new Island();
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        harness.setLibrary(player1, List.of(forest, swamp, island));
        harness.castFromHand(player1, new HostileNegotiations(), "{3}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .contains(forest.getId(), swamp.getId(), island.getId());
        harness.assertLife(player1, 17);
    }
}
