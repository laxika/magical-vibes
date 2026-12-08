package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.t.Taiga;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SongOfSeasons.class, Mountain.class, Forest.class, Plains.class, Taiga.class})
class SongOfSeasonsTest extends BaseCardTest {

    @Test
    @DisplayName("Seeks each land kind, puts the chosen one onto the battlefield and another chosen one into the graveyard")
    void seeksEachLandKindAndLetsTheControllerChooseBattlefieldAndGraveyardCards() {
        Card mountain = new Mountain();
        Card forest = new Forest();
        Card plains = new Plains();
        Card taiga = new Taiga();
        harness.setLibrary(player1, List.of(mountain, taiga, forest, plains));
        castSongOfSeasons();

        PendingInteraction.MultiGraveyardChoice battlefieldChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(harness.promptText(player1)).isEqualTo("Choose one of those cards to put onto the battlefield.");
        assertThat(battlefieldChoice.cards()).hasSize(3).contains(plains);
        Card soughtMountain = battlefieldChoice.cards().stream()
                .filter(card -> card.getSubtypes().contains(CardSubtype.MOUNTAIN))
                .findFirst().orElseThrow();
        harness.handleMultipleCardsChosen(player1, List.of(soughtMountain.getId()));

        PendingInteraction.MultiGraveyardChoice graveyardChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(harness.promptText(player1)).isEqualTo("Choose one of the other cards to put into your graveyard.");
        assertThat(graveyardChoice.cards()).hasSize(2).contains(plains).doesNotContain(soughtMountain);
        harness.handleMultipleCardsChosen(player1, List.of(plains.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(soughtMountain);
        Card soughtForest = graveyardChoice.cards().stream().filter(card -> card != plains).findFirst().orElseThrow();
        assertThat(soughtForest.getSubtypes()).contains(CardSubtype.FOREST);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(soughtForest);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(plains);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1)
                .doesNotContain(soughtMountain, soughtForest, plains);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A lone sought card goes onto the battlefield unasked and nothing goes to the graveyard")
    void loneSoughtCardEntersTheBattlefield() {
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(plains));
        castSongOfSeasons();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(plains);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Song of Seasons");
    }

    @Test
    @DisplayName("The card put into the graveyard is not discarded and is put there from the hand")
    void secondCardIsPutIntoTheGraveyardFromTheHand() {
        Card mountain = new Mountain();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(mountain, forest));
        castSongOfSeasons();

        harness.handleMultipleCardsChosen(player1, List.of(mountain.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(mountain);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
    }

    private void castSongOfSeasons() {
        harness.setHand(player1, List.of(new SongOfSeasons()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
    }
}
