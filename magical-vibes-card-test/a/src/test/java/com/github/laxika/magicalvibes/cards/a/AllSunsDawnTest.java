package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CelestialDawn;
import com.github.laxika.magicalvibes.cards.e.EngineeredExplosives;
import com.github.laxika.magicalvibes.cards.f.FeedbackBolt;
import com.github.laxika.magicalvibes.cards.m.MycosynthLattice;
import com.github.laxika.magicalvibes.cards.n.NayaCharm;
import com.github.laxika.magicalvibes.cards.n.NightsWhisper;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerumVisions;
import com.github.laxika.magicalvibes.cards.s.SilentGravestone;
import com.github.laxika.magicalvibes.cards.t.TelJiladJustice;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AllSunsDawn.class, AuriokChampion.class, SerumVisions.class, NightsWhisper.class,
        FeedbackBolt.class, TelJiladJustice.class, NayaCharm.class, EngineeredExplosives.class,
        MycosynthLattice.class, CelestialDawn.class, SilentGravestone.class, Twincast.class})
class AllSunsDawnTest extends BaseCardTest {

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    @Test
    void returnsUpToOneCardOfEachColorAndExilesItself() {
        List<Card> cards = List.of(
                new AuriokChampion(), new SerumVisions(), new NightsWhisper(), new FeedbackBolt(),
                new TelJiladJustice());
        harness.setGraveyard(player1, cards);
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, cards.stream().map(Card::getId).toList());

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()).stream().map(Card::getId))
                .containsExactlyInAnyOrderElementsOf(cards.stream().map(Card::getId).toList());
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(card -> card.getName()))
                .contains("All Suns' Dawn");
    }

    @Test
    void multicoloredCardsCanFillDifferentColorGroups() {
        Card firstNayaCharm = new NayaCharm();
        Card secondNayaCharm = new NayaCharm();
        Card blueCard = new SerumVisions();
        harness.setGraveyard(player1, List.of(firstNayaCharm, secondNayaCharm, blueCard));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        harness.castSorcery(player1, 0,
                List.of(blueCard.getId(), firstNayaCharm.getId(), secondNayaCharm.getId()));
        harness.handleListChoice(player1, "Red");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).keys())
                .containsExactly("White", "Green");
        harness.handleListChoice(player1, "White");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()).stream().map(Card::getId))
                .containsExactlyInAnyOrder(blueCard.getId(), firstNayaCharm.getId(), secondNayaCharm.getId());
    }

    @Test
    void rejectsTwoCardsThatCanOnlyBeAssignedToTheSameColor() {
        Card firstWhiteCard = new AuriokChampion();
        Card secondWhiteCard = new AuriokChampion();
        harness.setGraveyard(player1, List.of(firstWhiteCard, secondWhiteCard));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(firstWhiteCard.getId(), secondWhiteCard.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one card for each color");
    }

    @Test
    void colorlessCardsAreNotLegalTargets() {
        Card colorlessCard = new EngineeredExplosives();
        harness.setGraveyard(player1, List.of(colorlessCard));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(colorlessCard.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mayResolveWithNoTargetsAndLeaveOtherGraveyardCardsAlone() {
        Card unselectedCard = new AuriokChampion();
        harness.setGraveyard(player1, List.of(unselectedCard));
        harness.castFromHand(player1, new AllSunsDawn(), "{4}{G}");
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(unselectedCard);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getName))
                .contains("All Suns' Dawn");
    }

    @Test
    void returnsOnlySelectedColors() {
        Card whiteCard = new AuriokChampion();
        Card blackCard = new NightsWhisper();
        harness.setGraveyard(player1, List.of(whiteCard, blackCard));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, List.of(whiteCard.getId()));

        assertThat(gd.playerHands.get(player1.getId()).stream().map(Card::getId))
                .contains(whiteCard.getId())
                .doesNotContain(blackCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(blackCard);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getName))
                .contains("All Suns' Dawn");
    }

    @Test
    void isCounteredIfAllTargetsBecomeColorlessBeforeResolution() {
        Card whiteCard = new AuriokChampion();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId()));
        harness.enterBattlefieldAndReturn(player1, new MycosynthLattice());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()).stream().map(Card::getId))
                .doesNotContain(whiteCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()).stream().map(Card::getId))
                .containsExactlyInAnyOrder(whiteCard.getId(), allSunsDawn.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getName))
                .doesNotContain("All Suns' Dawn");
    }

    @Test
    void cannotTargetCardsInAnOpponentsGraveyard() {
        Card whiteCard = new AuriokChampion();
        harness.setGraveyard(player2, List.of(whiteCard));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(whiteCard.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void returnsRemainingLegalTargetWhenAnotherLeavesTheGraveyard() {
        Card whiteCard = new AuriokChampion();
        Card blueCard = new SerumVisions();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard, blueCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId(), blueCard.getId()));
        harness.setGraveyard(player1, List.of(blueCard));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(blueCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getId))
                .contains(allSunsDawn.getId());
    }

    @Test
    void goesToGraveyardWithoutExilingItselfWhenItsOnlyTargetLeaves() {
        Card whiteCard = new AuriokChampion();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId()));
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(allSunsDawn);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getId))
                .doesNotContain(allSunsDawn.getId());
    }

    @Test
    @DisplayName("A card targeted as the blue card isn't returned if it has become white, but the white card is")
    void doesNotReturnATargetThatIsNoLongerTheColorItWasChosenAs() {
        Card whiteCard = new AuriokChampion();
        Card blueCard = new SerumVisions();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard, blueCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId(), blueCard.getId()));
        harness.enterBattlefieldAndReturn(player1, new CelestialDawn());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(whiteCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(blueCard);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getId))
                .contains(allSunsDawn.getId());
    }

    @Test
    @DisplayName("Doesn't resolve or exile itself if its only target left the graveyard and came back")
    void doesNotResolveWhenItsOnlyTargetLeftTheGraveyardAndCameBack() {
        Card whiteCard = new AuriokChampion();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId()));
        gd.markGraveyardExit(whiteCard.getId());
        gd.markGraveyardEntry(whiteCard);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(whiteCard, allSunsDawn);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getId))
                .doesNotContain(allSunsDawn.getId());
    }

    @Test
    @DisplayName("Doesn't resolve if cards in graveyards can't be targeted anymore")
    void doesNotResolveWhenGraveyardCardsCanNoLongerBeTargeted() {
        Card whiteCard = new AuriokChampion();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId()));
        harness.enterBattlefieldAndReturn(player2, new SilentGravestone());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(whiteCard, allSunsDawn);
        assertThat(gd.getPlayerExiledCards(player1.getId()).stream().map(Card::getId))
                .doesNotContain(allSunsDawn.getId());
    }

    @Test
    @DisplayName("A copy's white target can be changed only to another white card")
    void copyCanOnlyChooseANewTargetOfTheSameColor() {
        Card whiteCard = new AuriokChampion();
        Card otherWhiteCard = new AuriokChampion();
        Card blueCard = new SerumVisions();
        Card colorlessCard = new EngineeredExplosives();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard, otherWhiteCard, blueCard, colorlessCard));
        harness.setHand(player1, List.of(allSunsDawn, new Twincast()));
        addMana();

        harness.castSorcery(player1, 0, List.of(whiteCard.getId()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, allSunsDawn.getId());
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds())
                .contains(otherWhiteCard.getId())
                .doesNotContain(blueCard.getId(), colorlessCard.getId());
    }

    @Test
    @CardUsed(Twincast.class)
    @DisplayName("Each of a copy's targets can be changed only to a card of its own color")
    void copyWithTwoTargetsKeepsEachColor() {
        Card whiteCard = new AuriokChampion();
        Card otherWhiteCard = new AuriokChampion();
        Card blueCard = new SerumVisions();
        Card otherBlueCard = new SerumVisions();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(whiteCard, otherWhiteCard, blueCard, otherBlueCard));
        harness.setHand(player1, List.of(allSunsDawn, new Twincast()));
        addMana();
        harness.castSorcery(player1, 0, List.of(whiteCard.getId(), blueCard.getId()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, allSunsDawn.getId());

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(otherWhiteCard.getId());
        harness.handlePermanentChosen(player1, otherWhiteCard.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(otherBlueCard.getId());
        harness.handlePermanentChosen(player1, otherBlueCard.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(otherWhiteCard, otherBlueCard)
                .doesNotContain(whiteCard, blueCard);
    }

    @Test
    @DisplayName("The caster chooses which color a multicolored card is targeted as")
    void casterChoosesTheColorOfAMulticoloredTarget() {
        Card nayaCharm = new NayaCharm();
        harness.setGraveyard(player1, List.of(nayaCharm));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        harness.castSorcery(player1, 0, List.of(nayaCharm.getId()));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).keys())
                .containsExactly("White", "Red", "Green");
        assertThat(StoppedCastQuestion.of(gd).step()).isEqualTo(StoppedCastQuestion.TARGET_GROUP);

        harness.handleListChoice(player1, "Green");

        assertThat(gd.stack).singleElement().satisfies(spell -> {
            assertThat(spell.getTargetGroupSizes()).containsExactly(0, 0, 0, 0, 1);
            assertThat(spell.getTargetIds()).containsExactly(nayaCharm.getId());
        });
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).contains(nayaCharm);
    }

    @Test
    @DisplayName("A card targeted as the red card is an illegal target once it is only white")
    void targetOfTheChosenColorBecomesIllegalWithoutThatColor() {
        Card nayaCharm = new NayaCharm();
        harness.setGraveyard(player1, List.of(nayaCharm));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();
        harness.castSorcery(player1, 0, List.of(nayaCharm.getId()));
        harness.handleListChoice(player1, "Red");

        harness.enterBattlefieldAndReturn(player1, new CelestialDawn());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(nayaCharm);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nayaCharm);
    }

    @Test
    @DisplayName("Nothing is asked when a multicolored card has only one color left to be targeted as")
    void asksNothingWithOnePossibleAssignment() {
        Card nayaCharm = new NayaCharm();
        Card white = new AuriokChampion();
        Card red = new FeedbackBolt();
        harness.setGraveyard(player1, List.of(nayaCharm, white, red));
        harness.setHand(player1, List.of(new AllSunsDawn()));
        addMana();

        harness.castSorcery(player1, 0, List.of(nayaCharm.getId(), white.getId(), red.getId()));

        assertThat(gd.stack).singleElement().satisfies(spell -> {
            assertThat(spell.getTargetGroupSizes()).containsExactly(1, 0, 0, 1, 1);
            assertThat(spell.getTargetIds()).containsExactly(white.getId(), red.getId(), nayaCharm.getId());
        });
    }

    @Test
    @CardUsed(Plains.class)
    @DisplayName("Each color's choice offers only the cards of that color not chosen yet, and never a colorless card")
    void eachColorOffersOnlyItsOwnCards() {
        Card land = new Plains();
        Card firstWhite = new AuriokChampion();
        Card secondWhite = new AuriokChampion();
        Card black = new NightsWhisper();
        Card nayaCharm = new NayaCharm();
        Card allSunsDawn = new AllSunsDawn();
        harness.setGraveyard(player1, List.of(land, firstWhite, secondWhite, black, nayaCharm));
        harness.setHand(player1, List.of(allSunsDawn));
        addMana();

        harness.beginCast(player1, PlayCardRequest.forCard(0).build());

        assertThat(offeredCards()).containsExactlyInAnyOrder(
                firstWhite.getId(), secondWhite.getId(), nayaCharm.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(firstWhite.getId()));
        assertThat(offeredCards()).containsExactly(black.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(black.getId()));
        assertThat(offeredCards()).containsExactly(nayaCharm.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(nayaCharm.getId()));
        harness.handleListChoice(player1, "Red");

        assertThat(gd.stack).singleElement().satisfies(spell -> {
            assertThat(spell.getTargetGroupSizes()).containsExactly(1, 0, 1, 1, 0);
            assertThat(spell.getTargetIds()).containsExactly(firstWhite.getId(), black.getId(), nayaCharm.getId());
        });
    }

    private List<UUID> offeredCards() {
        return List.copyOf(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)
                .validCardIds());
    }
}
