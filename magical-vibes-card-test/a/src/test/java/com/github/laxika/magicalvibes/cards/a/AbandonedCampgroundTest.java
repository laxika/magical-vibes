package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BashfulBeastie;
import com.github.laxika.magicalvibes.cards.m.ManifestDread;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbandonedCampground.class})
class AbandonedCampgroundTest extends BaseCardTest {

    @Test
    @DisplayName("Enters untapped when its controller has exactly 13 life")
    void entersUntappedWhenControllerHas13Life() {
        harness.setLife(player1, 13);
        playCampground();

        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters untapped when an opponent has exactly 13 life")
    void entersUntappedWhenOpponentHas13Life() {
        harness.setLife(player2, 13);
        playCampground();

        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters untapped when its controller has less than 13 life")
    void entersUntappedWhenControllerHasLessThan13Life() {
        harness.setLife(player1, 12);
        playCampground();

        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters untapped when an opponent has less than 13 life")
    void entersUntappedWhenOpponentHasLessThan13Life() {
        harness.setLife(player2, 12);
        playCampground();

        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Stays tapped when a player drops to 13 life after it entered")
    void remainsTappedWhenLifeDropsAfterEntering() {
        playCampground();
        assertThat(campground().isTapped()).isTrue();

        harness.setLife(player2, 13);

        assertThat(campground().isTapped()).isTrue();
    }

    @Test
    @DisplayName("Stays untapped when the only player at 13 life goes above it after it entered")
    void remainsUntappedWhenLifeRisesAfterEntering() {
        harness.setLife(player1, 13);
        playCampground();
        assertThat(campground().isTapped()).isFalse();

        harness.setLife(player1, 14);

        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters tapped when every player has 14 life")
    void entersTappedWhenNoPlayerHas13OrLessLife() {
        harness.setLife(player1, 14);
        harness.setLife(player2, 14);
        playCampground();

        assertThat(campground().isTapped()).isTrue();
    }

    @Test
    @CardUsed({ManifestDread.class, BashfulBeastie.class})
    @DisplayName("Enters untapped when manifested face down, even if no player has 13 or less life")
    void manifestedFaceDownEntersUntapped() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Card campgroundCard = new AbandonedCampground();
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(campgroundCard, new BashfulBeastie()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(campgroundCard.getId()));

        assertThat(campground().getCard()).isSameAs(campgroundCard);
        assertThat(campground().isFaceDown()).isTrue();
        assertThat(campground().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Its first ability taps it for one white mana")
    void tappingProducesWhiteMana() {
        Permanent campground = addReadyCampground();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(campground.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its second ability taps it for one blue mana")
    void tappingProducesBlueMana() {
        Permanent campground = addReadyCampground();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(campground.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    private void playCampground() {
        harness.setHand(player1, List.of(new AbandonedCampground()));
        harness.playLand(player1, 0);
    }

    private Permanent addReadyCampground() {
        Permanent campground = harness.addToBattlefieldAndReturn(player1, new AbandonedCampground());
        campground.setSummoningSick(false);
        return campground;
    }

    private Permanent campground() {
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }
}
