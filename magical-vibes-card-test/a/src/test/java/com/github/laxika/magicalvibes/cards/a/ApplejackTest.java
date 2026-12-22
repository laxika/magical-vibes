package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FriendlyTeddy;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Applejack.class, ArabellaAbandonedDoll.class, Forest.class, FriendlyTeddy.class})
class ApplejackTest extends BaseCardTest {

    @Test
    @DisplayName("A toy with wings becomes a 2/2 flying token and makes no Food")
    void wingsPutFlyingToyTokenOntoBattlefield() {
        Card toy = toy("Winged Toy", CardColor.BLUE,
                List.of(CardSubtype.TOY, CardSubtype.PEGASUS), Set.of(Keyword.FLYING));
        beginGathering(toy);

        answerToy(toy);

        Permanent token = findPermanent(player1, "Winged Toy");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        assertThat(token.getCard().getColors()).containsExactly(CardColor.BLUE);
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
        assertThat(findPermanents(player1, "Food")).isEmpty();
        assertThat(gd.playerSideboards.get(player1.getId())).doesNotContain(toy);
    }

    @Test
    @DisplayName("A toy with a horn becomes a token without flying, scries 2 and makes no Food")
    void hornScriesAfterPuttingToyTokenOntoBattlefield() {
        Card toy = toy("Horned Toy", CardColor.WHITE,
                List.of(CardSubtype.TOY, CardSubtype.UNICORN), Set.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        beginGathering(toy);

        answerToy(toy);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Horned Toy"), Keyword.FLYING)).isFalse();
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    @Test
    @DisplayName("A toy with neither wings nor a horn also creates a Food token")
    void toyWithoutWingsOrHornCreatesFood() {
        Card toy = toy("Plain Toy", CardColor.GREEN,
                List.of(CardSubtype.TOY), Set.of());
        beginGathering(toy);

        answerToy(toy);

        assertThat(findPermanent(player1, "Plain Toy")).isNotNull();
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    @DisplayName("A toy with both wings and a horn gets flying and scries 2 without making Food")
    void wingsAndHornGrantFlyingAndScryWithoutFood() {
        Card toy = toy("Winged Horned Toy", CardColor.WHITE,
                List.of(CardSubtype.TOY, CardSubtype.UNICORN, CardSubtype.PEGASUS), Set.of());
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        beginGathering(toy);

        answerToy(toy);

        Permanent token = findPermanent(player1, "Winged Horned Toy");
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
        assertThat(token.getCard().getSubtypes())
                .containsExactly(CardSubtype.TOY, CardSubtype.UNICORN, CardSubtype.PEGASUS);
        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).containsExactly(first, second);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(1), List.of(0)));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second, first);
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    @Test
    @DisplayName("A colorless artifact toy becomes a colorless token that is a creature but not an artifact")
    void colorlessArtifactToyBecomesColorlessNonartifactCreature() {
        FriendlyTeddy teddy = new FriendlyTeddy();
        beginGathering(teddy);

        answerToy(teddy);

        Permanent token = findPermanent(player1, "Friendly Teddy");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(gqs.isCreature(gd, token)).isTrue();
        assertThat(gqs.isArtifact(gd, token)).isFalse();
        assertThat(token.getCard().getColors()).isNullOrEmpty();
        assertThat(token.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.BEAR, CardSubtype.TOY);
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    @DisplayName("A multicolored toy's token has both colors and is 2/2 whatever the toy's own size")
    void multicoloredToyKeepsBothColorsAndIsTwoTwo() {
        ArabellaAbandonedDoll arabella = new ArabellaAbandonedDoll();
        beginGathering(arabella);

        answerToy(arabella);

        Permanent token = findPermanent(player1, "Arabella, Abandoned Doll");
        assertThat(token.getCard().getColors())
                .containsExactlyInAnyOrder(CardColor.RED, CardColor.WHITE);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("Only the chosen toy is put onto the battlefield when several are owned")
    void onlyChosenToyIsPutOntoBattlefield() {
        FriendlyTeddy teddy = new FriendlyTeddy();
        ArabellaAbandonedDoll arabella = new ArabellaAbandonedDoll();
        beginGathering(teddy, arabella);

        answerToy(arabella);

        harness.assertOnBattlefield(player1, "Arabella, Abandoned Doll");
        harness.assertNotOnBattlefield(player1, "Friendly Teddy");
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(teddy);
    }

    @Test
    @DisplayName("The Food token can be sacrificed for {2} to gain 3 life")
    void foodTokenGainsThreeLife() {
        FriendlyTeddy teddy = new FriendlyTeddy();
        beginGathering(teddy);
        answerToy(teddy);
        Permanent food = findPermanent(player1, "Food");
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(food), null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        harness.assertNotOnBattlefield(player1, "Food");
    }

    @Test
    @DisplayName("A card that is not a toy cannot be chosen")
    void ordinarySideboardCardIsNotAnOwnedToy() {
        gatherWith(new Forest());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ApplejackToyChoice.class)).isNull();
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    @Test
    @DisplayName("Family Gathering does not trigger at the beginning of an opponent's end step")
    void gatheringDoesNotTriggerDuringOpponentsEndStep() {
        Card toy = toy("Plain Toy", CardColor.GREEN, List.of(CardSubtype.TOY), Set.of());
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(toy)));
        harness.addToBattlefield(player1, new Applejack());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ApplejackToyChoice.class)).isNull();
        assertThat(findPermanents(player1, "Plain Toy")).isEmpty();
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    @Test
    @DisplayName("With no toy to put onto the battlefield, no Food is created")
    void noOwnedToyDoesNotCreateFood() {
        gatherWith();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ApplejackToyChoice.class)).isNull();
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    @Test
    @DisplayName("A toy owned by an opponent cannot be chosen")
    void opponentsToyCannotBeChosen() {
        gd.playerSideboards.put(player2.getId(), new ArrayList<>(List.of(new FriendlyTeddy())));

        gatherWith();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ApplejackToyChoice.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Friendly Teddy");
        assertThat(findPermanents(player1, "Food")).isEmpty();
    }

    private void beginGathering(Card... toys) {
        gatherWith(toys);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ApplejackToyChoice.class))
                .isNotNull();
    }

    private void gatherWith(Card... sideboard) {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(sideboard)));
        harness.addToBattlefield(player1, new Applejack());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
    }

    private void answerToy(Card toy) {
        harness.handleMultipleCardsChosen(player1, List.of(toy.getId()));
    }

    private Card toy(String name, CardColor color, List<CardSubtype> subtypes, Set<Keyword> keywords) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(color);
        card.setColors(List.of(color));
        card.setSubtypes(subtypes);
        card.setKeywords(Set.copyOf(keywords));
        card.setPower(1);
        card.setToughness(1);
        return card;
    }
}
