package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.SpellstutterSprite;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThievingSprite.class, SpellstutterSprite.class, GrizzlyBears.class, HillGiant.class,
        Tarfire.class, WoodlandChangeling.class})
class ThievingSpriteTest extends BaseCardTest {

    private PendingInteraction.MultiGraveyardChoice activeChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private void castThievingSprite(java.util.UUID targetPlayerId) {
        harness.setHand(player1, new ArrayList<>(List.of(new ThievingSprite())));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castCreature(player1, 0, 0, targetPlayerId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Target reveals one card of their choice, then controller picks it to discard")
    void revealsOneThenControllerDiscards() {
        GrizzlyBears bears = new GrizzlyBears();
        HillGiant giant = new HillGiant();
        harness.setHand(player2, new ArrayList<>(List.of(bears, giant)));

        castThievingSprite(player2.getId());

        PendingInteraction.MultiGraveyardChoice reveal = activeChoice();
        assertThat(reveal.playerId()).isEqualTo(player2.getId());
        assertThat(reveal.maxCount()).isEqualTo(1);
        assertThat(reveal.minCount()).isEqualTo(1);
        harness.handleMultipleCardsChosen(player2, List.of(giant.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("When the hand is not larger than X, the whole hand is revealed without a choice")
    void wholeHandRevealedWhenSmall() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));

        castThievingSprite(player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("With two Faeries, the target reveals two cards and only the chosen one is discarded")
    void twoFaeriesRevealTwo() {
        harness.addToBattlefield(player1, new SpellstutterSprite());
        GrizzlyBears firstBears = new GrizzlyBears();
        HillGiant giant = new HillGiant();
        GrizzlyBears secondBears = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(firstBears, giant, secondBears)));

        castThievingSprite(player2.getId());

        assertThat(activeChoice().maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player2, List.of(firstBears.getId(), giant.getId()));

        PendingInteraction.MultiGraveyardChoice discard = activeChoice();
        assertThat(discard.playerId()).isEqualTo(player1.getId());
        assertThat(discard.cards()).extracting(Card::getId).containsExactly(firstBears.getId(), giant.getId());
        harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(firstBears, secondBears);
    }

    @Test
    @DisplayName("Target with an empty hand reveals nothing and no choice is prompted")
    void emptyHandDoesNothing() {
        harness.setHand(player2, new ArrayList<>());

        castThievingSprite(player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The controller cannot choose which cards the target reveals")
    void controllerCannotChooseTheReveal() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(bears, new HillGiant())));

        castThievingSprite(player2.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The target cannot make the controller's discard pick")
    void targetCannotMakeTheDiscardPick() {
        harness.addToBattlefield(player1, new SpellstutterSprite());
        GrizzlyBears bears = new GrizzlyBears();
        HillGiant giant = new HillGiant();
        harness.setHand(player2, new ArrayList<>(List.of(bears, giant)));

        castThievingSprite(player2.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The controller can target themselves and chooses both the reveal and discard")
    void canTargetSelf() {
        harness.addToBattlefield(player1, new SpellstutterSprite());
        SpellstutterSprite keptSprite = new SpellstutterSprite();
        Tarfire tarfire = new Tarfire();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ThievingSprite(), keptSprite, tarfire, bears));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castCreature(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(activeChoice().playerId()).isEqualTo(player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(keptSprite.getId(), tarfire.getId()));
        assertThat(activeChoice().playerId()).isEqualTo(player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(tarfire.getId()));

        harness.assertInGraveyard(player1, "Tarfire");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(keptSprite, bears);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Opposing Faeries and friendly non-Faeries do not increase the reveal count")
    void countsOnlyControlledFaeries() {
        harness.addToBattlefield(player2, new SpellstutterSprite());
        harness.addToBattlefield(player1, new GrizzlyBears());
        SpellstutterSprite sprite = new SpellstutterSprite();
        Tarfire tarfire = new Tarfire();
        harness.setHand(player2, List.of(sprite, tarfire));

        castThievingSprite(player2.getId());

        assertThat(activeChoice().maxCount()).isEqualTo(1);
        harness.handleMultipleCardsChosen(player2, List.of(sprite.getId()));
        harness.assertInGraveyard(player2, "Spellstutter Sprite");
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(tarfire);
    }

    @Test
    @DisplayName("With more Faeries than cards in hand, all cards are revealed and only one is discarded")
    void revealCountLargerThanHand() {
        harness.addToBattlefield(player1, new SpellstutterSprite());
        harness.addToBattlefield(player1, new SpellstutterSprite());
        SpellstutterSprite sprite = new SpellstutterSprite();
        Tarfire tarfire = new Tarfire();
        harness.setHand(player2, List.of(sprite, tarfire));

        castThievingSprite(player2.getId());

        PendingInteraction.MultiGraveyardChoice discard = activeChoice();
        assertThat(discard.playerId()).isEqualTo(player1.getId());
        assertThat(discard.cards()).extracting(Card::getId).containsExactly(sprite.getId(), tarfire.getId());
        harness.handleMultipleCardsChosen(player1, List.of(tarfire.getId()));
        harness.assertInGraveyard(player2, "Tarfire");
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(sprite);
    }

    @Test
    @DisplayName("Changeling contributes to the Faerie count")
    void countsChangelingAsFaerie() {
        harness.addToBattlefield(player1, new WoodlandChangeling());
        SpellstutterSprite sprite = new SpellstutterSprite();
        WoodlandChangeling changeling = new WoodlandChangeling();
        harness.setHand(player2, List.of(sprite, new Tarfire(), changeling));

        castThievingSprite(player2.getId());

        assertThat(activeChoice().maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player2, List.of(changeling.getId(), sprite.getId()));
        assertThat(activeChoice().cards()).hasSize(2);
        harness.handleMultipleCardsChosen(player1, List.of(changeling.getId()));
        harness.assertInGraveyard(player2, "Woodland Changeling");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("If the only Faerie dies before resolution, the trigger reveals and discards nothing")
    void noFaeriesAtResolution() {
        harness.setHand(player2, List.of(new SpellstutterSprite(), new Tarfire()));
        harness.setHand(player1, List.of(new ThievingSprite(), new Tarfire()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castCreature(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, gd.playerBattlefields.get(player1.getId()).getFirst().getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Thieving Sprite");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
