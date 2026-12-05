package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mortivore;
import com.github.laxika.magicalvibes.cards.t.Tarmogoyf;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ReunionOfTheHouse.class, GrizzlyBears.class, HillGiant.class, Mortivore.class, Tarmogoyf.class})
class ReunionOfTheHouseTest extends BaseCardTest {

    @Test
    @DisplayName("Returns targeted creature cards with total power 10 or less and exiles itself")
    void returnsCreatureCardsWithinTotalPowerLimit() {
        Card bear = new GrizzlyBears();
        Card hillGiant = new HillGiant();
        Card secondBear = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bear, hillGiant, secondBear));
        prepareSpell();

        harness.castSorcery(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bear.getId(), hillGiant.getId(), secondBear.getId());
        assertThat(choice.maxTotalPower()).isEqualTo(10);

        harness.handleMultipleCardsChosen(player1, List.of(bear.getId(), hillGiant.getId(), secondBear.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(bear.getId(), hillGiant.getId(), secondBear.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card instanceof ReunionOfTheHouse);
    }

    @Test
    @DisplayName("Rejects a target selection whose total power exceeds 10")
    void rejectsSelectionAboveTotalPowerLimit() {
        List<Card> hillGiants = List.of(new HillGiant(), new HillGiant(), new HillGiant(), new HillGiant());
        harness.setGraveyard(player1, hillGiants);
        prepareSpell();

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                hillGiants.stream().map(Card::getId).toList()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("total power 10");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Returns creature cards whose powers add up to exactly 10")
    void returnsCreaturesWithExactlyTenTotalPower() {
        List<Card> bears = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears());
        harness.setGraveyard(player1, bears);
        prepareSpell();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, bears.stream().map(Card::getId).toList());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrderElementsOf(bears.stream().map(Card::getId).toList());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Resolves with no targets chosen and exiles itself")
    void canResolveWithoutTargetsAndExilesItself() {
        Card bear = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bear));
        prepareSpell();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bear);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card instanceof ReunionOfTheHouse);
    }

    @Test
    @DisplayName("Still returns the targets that remain legal when one leaves the graveyard")
    void returnsRemainingLegalTargetsWhenOneTargetLeavesGraveyard() {
        Card bear = new GrizzlyBears();
        Card giant = new HillGiant();
        harness.setGraveyard(player1, List.of(bear, giant));
        prepareSpell();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(bear.getId(), giant.getId()));
        harness.setGraveyard(player1, List.of(bear));
        harness.setExile(player1, List.of(giant));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card instanceof ReunionOfTheHouse);
    }

    @Test
    @DisplayName("Goes to the graveyard instead of exile when every target has left the graveyard")
    void goesToGraveyardInsteadOfExileWhenAllTargetsBecomeIllegal() {
        Card bear = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bear));
        prepareSpell();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(bear.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(bear));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Reunion of the House");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card instanceof ReunionOfTheHouse);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Doesn't resolve, and goes to the graveyard, when the targets' total power grows above 10")
    void doesNotResolveWhenTotalPowerGrowsAboveLimit() {
        Card mortivore = new Mortivore();
        Card giant = new HillGiant();
        harness.setGraveyard(player1, List.of(mortivore, giant));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        prepareSpell();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(mortivore.getId(), giant.getId()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Mortivore");
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player1, "Reunion of the House");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card instanceof ReunionOfTheHouse);
    }

    @Test
    @DisplayName("Offers only creature cards in its controller's graveyard")
    void offersOnlyOwnCreatureCards() {
        Card ownBear = new GrizzlyBears();
        Card sorcery = new ReunionOfTheHouse();
        Card opponentBear = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownBear, sorcery));
        harness.setGraveyard(player2, List.of(opponentBear));
        prepareSpell();

        harness.castSorcery(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(ownBear.getId());
    }

    @Test
    @DisplayName("Counts characteristic-defined power in the graveyard when choosing targets")
    void countsCharacteristicDefinedPowerInGraveyardWhenChoosingTargets() {
        List<Card> creatures = IntStream.range(0, 11).mapToObj(index -> (Card) new Tarmogoyf()).toList();
        harness.setGraveyard(player1, creatures);
        harness.setGraveyard(player2, List.of());
        prepareSpell();

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                creatures.stream().map(Card::getId).toList()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("total power 10");
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new ReunionOfTheHouse()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }
}
