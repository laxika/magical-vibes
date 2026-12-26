package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.CosisTrickster;
import com.github.laxika.magicalvibes.cards.e.ElfhameWurm;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.s.Snarespinner;
import com.github.laxika.magicalvibes.cards.u.UrborgLhurgoyf;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ThreatsUndetected.class, AirElemental.class, Forest.class, GrizzlyBears.class,
        HillGiant.class, LlanowarElves.class, CosisTrickster.class, ElfhameWurm.class,
        Snarespinner.class, UrborgLhurgoyf.class, ObNixilisUnshackled.class,
        OppositionAgent.class})
class ThreatsUndetectedTest extends BaseCardTest {

    @Test
    @DisplayName("Searches for creatures with different powers and shuffles the chosen cards back")
    void searchesCreaturesWithDifferentPowersAndShufflesChosenCardsBack() {
        Card onePower = new LlanowarElves();
        Card duplicatePower = new LlanowarElves();
        Card twoPower = new GrizzlyBears();
        Card threePower = new HillGiant();
        Card fourPower = new AirElemental();
        Card nonCreature = new Forest();
        harness.setLibrary(player1, List.of(onePower, duplicatePower, twoPower, threePower, fourPower, nonCreature));
        harness.setHand(player1, List.of(new ThreatsUndetected()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        assertThat(offeredCards()).containsExactlyInAnyOrder(onePower, duplicatePower, twoPower,
                threePower, fourPower);
        pick(onePower);
        assertThat(offeredCards()).doesNotContain(duplicatePower);

        pick(twoPower);
        pick(threePower);
        pick(fourPower);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.minCount()).isEqualTo(2);
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player2, List.of(onePower.getId(), threePower.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(twoPower, fourPower);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(duplicatePower, nonCreature, onePower, threePower);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Threats Undetected");
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after the reveal which opponent chooses two cards")
    void casterChoosesTheOpponentAfterTheReveal() {
        Player player3 = harness.addOpponent("Charlie");
        Card onePower = new LlanowarElves();
        Card twoPower = new GrizzlyBears();
        Card threePower = new HillGiant();
        Card fourPower = new AirElemental();
        harness.setLibrary(player1, List.of(onePower, twoPower, threePower, fourPower));
        harness.setHand(player1, List.of(new ThreatsUndetected()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        pick(onePower);
        pick(twoPower);
        pick(threePower);
        pick(fourPower);

        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMultipleCardsChosen(player3, List.of(onePower.getId(), threePower.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(twoPower, fourPower);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(onePower, threePower);
    }

    private List<Card> offeredCards() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards();
    }

    private void pick(Card card) {
        int index = offeredCards().indexOf(card);
        assertThat(index).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, index);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    @DisplayName("The search may stop before four cards")
    void mayStopSearchingBeforeFourCards(int count) {
        Card one = new LlanowarElves();
        Card two = new GrizzlyBears();
        Card three = new HillGiant();
        Card four = new AirElemental();
        List<Card> creatures = List.of(one, two, three, four);
        harness.setLibrary(player1, creatures);
        castThreats();
        for (int i = 0; i < count; i++) {
            pick(creatures.get(i));
        }
        harness.handleCardChosen(player1, -1);
        if (count > 0) {
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(choice.minCount()).isEqualTo(Math.min(2, count));
            assertThat(choice.maxCount()).isEqualTo(Math.min(2, count));
            harness.handleMultipleCardsChosen(player2,
                    creatures.subList(0, Math.min(2, count)).stream().map(Card::getId).toList());
        }
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyElementsOf(creatures.subList(Math.min(2, count), count));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(
                creatures.stream().filter(c -> count <= 2 || c != three).toList());
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Threats Undetected");
    }

    @Test
    @DisplayName("A library without creatures finishes without a choice")
    void libraryWithoutCreaturesFinishesWithoutAChoice() {
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        castThreats();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Threats Undetected");
    }

    @Test
    @DisplayName("Characteristic-defined power in the library is compared")
    void comparesCharacteristicDefinedPowerInTheLibrary() {
        Card lhurgoyf = new UrborgLhurgoyf();
        Card spider = new Snarespinner();
        Card wurm = new ElfhameWurm();
        harness.setGraveyard(player1, List.of(new ElfhameWurm()));
        harness.setLibrary(player1, List.of(lhurgoyf, spider, wurm));
        castThreats();
        pick(spider);
        assertThat(offeredCards()).containsExactly(wurm);
    }

    @Test
    @DisplayName("The library is shuffled only once after the opponent chooses")
    void shufflesOnlyOnceAfterTheOpponentChooses() {
        harness.addToBattlefield(player2, new CosisTrickster());
        Card one = new LlanowarElves();
        Card two = new GrizzlyBears();
        Card three = new HillGiant();
        harness.setLibrary(player1, List.of(one, two, three));
        castThreats();
        pick(one);
        pick(two);
        pick(three);
        harness.handleMultipleCardsChosen(player2, List.of(one.getId(), two.getId()));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(CosisTrickster.class);
    }

    @Test
    @DisplayName("The opponent prompt describes shuffling the chosen cards into the library")
    void opponentPromptDescribesShufflingChosenCardsIntoTheLibrary() {
        Card one = new LlanowarElves();
        Card two = new GrizzlyBears();
        harness.setLibrary(player1, List.of(one, two));
        castThreats();
        pick(one);
        pick(two);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(harness.promptText(player2)).containsIgnoringCase("library").doesNotContain("graveyard");
    }

    @Test
    @DisplayName("A search finding no creature is still a search: an opponent's Ob Nixilis triggers once")
    void searchFindingNoCreatureIsRecorded() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 30);
        harness.setLibrary(player1, List.of(new Forest()));

        castThreats();
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 20);
    }

    private void castThreats() {
        harness.setHand(player1, List.of(new ThreatsUndetected()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    @DisplayName("Opposition Agent's player can't find two creatures with the same power")
    void oppositionAgentsPlayerKeepsToDifferentPowers() {
        Card hillGiant = new HillGiant();
        harness.addToBattlefield(player1, new OppositionAgent());
        harness.setLibrary(player2, List.of(new LlanowarElves(), new LlanowarElves(), hillGiant));
        harness.setHand(player2, List.of(new ThreatsUndetected()));
        harness.addMana(player2, ManaColor.GREEN, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castSorcery(player2, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(hillGiant);
    }
}
