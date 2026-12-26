package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.d.DelverOfSecrets;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.i.InsectileAberration;
import com.github.laxika.magicalvibes.cards.o.OtherworldlyJourney;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Werewhat.class, GrizzlyBears.class, HillGiant.class,
        DelverOfSecrets.class, InsectileAberration.class, ElvishVisionary.class,
        Cloudshift.class, OtherworldlyJourney.class})
class WerewhatTest extends BaseCardTest {

    @Test
    void mayExileCreatureFromGraveyardAndUseItAsDynamicBackFace() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(werewhat.getOriginalCard().getBackFaceCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gd.findExiledCard(bears.getId())).isNull();
        assertThat(werewhat.isTransformed()).isFalse();
    }

    @Test
    void exilingFromHandDrawsAndNightTransformsToTheChosenCreature() {
        gd.dayNight = DayNight.NIGHT;
        GrizzlyBears bears = new GrizzlyBears();
        HillGiant drawn = new HillGiant();
        harness.setHand(player1, List.of(new Werewhat(), bears));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(werewhat.isTransformed()).isTrue();
        assertThat(werewhat.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.findExiledCard(bears.getId())).isNull();
    }

    @Test
    void linkedCreatureReturnsToItsOwnersGraveyardWhenWerewhatLeaves() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, werewhat));

        assertThat(gd.findExiledCard(bears.getId())).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
    }

    @Test
    void entersWithoutAChoiceWhenNoCreatureCardIsAvailable() {
        harness.setGraveyard(player1, List.of());
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Werewhat");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTransformed()).isFalse();
        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    @Test
    void mayDeclineExilingWithoutDrawingOrRemovingTheCreature() {
        GrizzlyBears bears = new GrizzlyBears();
        HillGiant drawn = new HillGiant();
        harness.setHand(player1, List.of(new Werewhat(), bears));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.findExiledCard(bears.getId())).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTransformed()).isFalse();
    }

    @Test
    void exilingFromGraveyardDoesNotDraw() {
        GrizzlyBears bears = new GrizzlyBears();
        HillGiant drawn = new HillGiant();
        harness.setGraveyard(player1, List.of(bears));
        harness.setLibrary(player1, List.of(drawn));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    void returningAndRecastingWithoutExilingDoesNotRetainTheOldBackFace() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, werewhat));
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.findExiledCard(bears.getId())).isNull();
        var returnedWerewhat = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Werewhat")).findFirst().orElseThrow();
        gd.dayNight = DayNight.NIGHT;
        harness.castFromHand(player1, returnedWerewhat, "{3}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Werewhat");
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTransformed()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Delver of Secrets", "Insectile Aberration"})
    @DisplayName("Either face of an exiled double-faced card can become the back face, and exiling it from hand still draws")
    void eitherFaceOfADoubleFacedCardBecomesTheBackFace(String face) {
        DelverOfSecrets delver = new DelverOfSecrets();
        HillGiant drawn = new HillGiant();
        harness.setHand(player1, List.of(new Werewhat(), delver));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(delver.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Delver of Secrets", "Insectile Aberration");
        harness.handleListChoice(player1, face);

        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(werewhat.getOriginalCard().getBackFaceCard().getName()).isEqualTo(face);
        assertThat(gd.findExiledCard(delver.getId())).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void enteringAtNightTriggersTheChosenBackFacesEntersAbility() {
        gd.dayNight = DayNight.NIGHT;
        ElvishVisionary visionary = new ElvishVisionary();
        HillGiant drawn = new HillGiant();
        harness.setGraveyard(player1, List.of(visionary));
        harness.setLibrary(player1, List.of(drawn));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(visionary.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Elvish Visionary");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @DisplayName("The opponent is not told which creature cards in hand could be exiled")
    void offeredCardInHandStaysHidden() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new Werewhat(), bears));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).validCardIds())
                .containsExactly(bears.getId());
        assertHiddenFrom(player2, bears);
        harness.handleMultipleCardsChosen(player1, List.of());
        assertHiddenFrom(player2, bears);
    }

    @Test
    @DisplayName("The card that became the back face is part of Werewhat and isn't in exile, and both cards die together")
    void backFaceCardIsInNoOtherZoneUntilBothCardsDie() {
        GrizzlyBears bears = new GrizzlyBears();
        Permanent werewhat = enterExiling(bears);

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, werewhat));

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Werewhat", "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).allMatch(card -> card.getBackFaceCard() == null);
    }

    @Test
    @DisplayName("Exiling Werewhat and returning it at once returns both cards separately, Werewhat without its back face")
    void blinkingReturnsBothCards() {
        Permanent werewhat = enterExiling(new GrizzlyBears());

        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, werewhat.getId());
        harness.passBothPriorities();

        assertBothReturnedSeparately();
    }

    @Test
    @DisplayName("Exiling Werewhat until the next end step returns both cards separately")
    void delayedReturnReturnsBothCards() {
        Permanent werewhat = enterExiling(new GrizzlyBears());

        harness.setHand(player1, List.of(new OtherworldlyJourney()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, werewhat.getId());
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Werewhat", "Grizzly Bears");

        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertBothReturnedSeparately();
    }

    private Permanent enterExiling(Card companion) {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(companion));
        harness.castFromHand(player1, new Werewhat(), "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(companion.getId()));
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    private void assertBothReturnedSeparately() {
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(p -> p.getCard().getName())
                .containsExactlyInAnyOrder("Werewhat", "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(p -> p.getOriginalCard().getBackFaceCard() == null);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }
}
