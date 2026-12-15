package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.CivicWayfinder;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MoldervineCloak.class, Forest.class, CivicWayfinder.class})
class MoldervineCloakTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +3/+3 while Moldervine Cloak is attached")
    void boostsEnchantedCreature() {
        Permanent creature = addCreatureReady(player1, new CivicWayfinder());
        Permanent cloak = harness.addToBattlefieldAndReturn(player1, new MoldervineCloak());
        cloak.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(5);

        gd.playerBattlefields.get(player1.getId()).remove(cloak);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Moldervine Cloak can dredge two cards into its owner's hand")
    void dredgesInsteadOfDrawing() {
        MoldervineCloak cloak = new MoldervineCloak();
        List<Card> milled = List.of(new Forest(), new CivicWayfinder());
        harness.setGraveyard(player1, List.of(cloak));
        harness.setLibrary(player1, milled);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(cloak);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(milled);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Dredge is not offered when the library has fewer than two cards")
    void cannotDredgeWithTooFewLibraryCards() {
        MoldervineCloak cloak = new MoldervineCloak();
        Card topCard = new Forest();
        harness.setGraveyard(player1, List.of(cloak));
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of());

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(cloak);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining Moldervine Cloak's dredge draws normally")
    void declinesDredge() {
        MoldervineCloak cloak = new MoldervineCloak();
        Card topCard = new Forest();
        harness.setGraveyard(player1, List.of(cloak));
        harness.setLibrary(player1, List.of(topCard, new CivicWayfinder()));

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(cloak);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Moldervine Cloak can target only a creature")
    void cannotTargetNonCreature() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new MoldervineCloak()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Casting Moldervine Cloak on an opponent's creature boosts only that creature")
    void enchantsOpponentsCreature() {
        Permanent ownCreature = addCreatureReady(player1, new CivicWayfinder());
        Permanent opposingCreature = addCreatureReady(player2, new CivicWayfinder());
        harness.setHand(player1, List.of(new MoldervineCloak()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0, opposingCreature.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Moldervine Cloak").getAttachedTo())
                .isEqualTo(opposingCreature.getId());
        assertThat(gqs.getEffectivePower(gd, opposingCreature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, opposingCreature)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Dredge mills exactly two cards and returns only the chosen Cloak")
    void dredgeLeavesRemainingLibraryAndNewlyMilledCloak() {
        MoldervineCloak chosenCloak = new MoldervineCloak();
        MoldervineCloak milledCloak = new MoldervineCloak();
        Card secondCard = new Forest();
        Card remainingCard = new CivicWayfinder();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(chosenCloak));
        harness.setLibrary(player1, List.of(milledCloak, secondCard, remainingCard));

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosenCloak);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(milledCloak, secondCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remainingCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A Cloak milled by dredge can replace the next draw of a multiple-card draw")
    void newlyMilledCloakCanReplaceNextDraw() {
        MoldervineCloak firstCloak = new MoldervineCloak();
        MoldervineCloak secondCloak = new MoldervineCloak();
        Card firstForest = new Forest();
        Card secondForest = new Forest();
        Card wayfinder = new CivicWayfinder();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(firstCloak));
        harness.setLibrary(player1, List.of(secondCloak, firstForest, secondForest, wayfinder));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstCloak);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstCloak, secondCloak);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firstForest, secondForest, wayfinder);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void resolveDraw() {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
    }
}
