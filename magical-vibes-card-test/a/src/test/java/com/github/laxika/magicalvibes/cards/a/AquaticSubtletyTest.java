package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.z.ZephyrSprite;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AphettoAlchemist.class, AquaticSubtlety.class, GrizzlyBears.class, Mulldrifter.class, Unsummon.class, ZephyrSprite.class})
class AquaticSubtletyTest extends BaseCardTest {

    @Test
    @DisplayName("Draws two, bottoms two, and perpetually grants Evoke to blue creature cards left in hand")
    void drawsBottomsAndGrantsEvoke() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        GrizzlyBears remainingNonblue = new GrizzlyBears();
        ZephyrSprite firstBlue = new ZephyrSprite();
        ZephyrSprite secondBlue = new ZephyrSprite();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, remainingNonblue));
        harness.setLibrary(player1, List.of(firstBlue, secondBlue));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstBottom, secondBottom, remainingNonblue, firstBlue, secondBlue);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PutCardsFromHandOnLibraryCardChoice.class);

        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(remainingNonblue, firstBlue, secondBlue);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(firstBottom, secondBottom);

        assertThatThrownBy(() -> casts.playCardWithAlternateCost(player1, 0, 0, null, null, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The grant to the cards in hand is one line that names no card")
    void grantIsLoggedWithoutNamingHandCards() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom));
        harness.setLibrary(player1, List.of(new ZephyrSprite(), new ZephyrSprite()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                "Each affected card in " + player1.getUsername() + "'s hand perpetually gains an ability."));
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Zephyr Sprite"));
    }

    @Test
    @DisplayName("A blue creature can be cast for granted Evoke by exiling another blue card")
    void castsBlueCreatureWithGrantedEvoke() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        GrizzlyBears remainingNonblue = new GrizzlyBears();
        ZephyrSprite evoked = new ZephyrSprite();
        ZephyrSprite payment = new ZephyrSprite();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, remainingNonblue));
        harness.setLibrary(player1, List.of(evoked, payment));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));

        harness.addMana(player1, ManaColor.BLUE, 3);
        castForEvoke(1, 2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Zephyr Sprite");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(payment);
    }

    @Test
    @DisplayName("Granted Evoke makes a creature playable without mana when another blue card can be exiled")
    void grantedEvokeIsPlayableWithoutManaWhenBluePaymentIsAvailable() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        ZephyrSprite evoked = new ZephyrSprite();
        AquaticSubtlety payment = new AquaticSubtlety();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, evoked, payment));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.ensurePriority(player1);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .contains(0);
    }

    @Test
    @DisplayName("A creature with its own Evoke can be cast for the granted one instead")
    void grantedEvokeCanBeChosenInsteadOfNativeEvoke() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        Mulldrifter evoked = new Mulldrifter();
        AquaticSubtlety payment = new AquaticSubtlety();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, evoked, payment));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.ensurePriority(player1);
        harness.castNaming(HandAlternativeCost.Source.PERPETUAL.id() + "-0",
                () -> castForEvoke(0, 1));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(payment);
        harness.assertInGraveyard(player1, "Mulldrifter");
        harness.assertNotOnBattlefield(player1, "Mulldrifter");
    }

    @Test
    @DisplayName("A blue noncreature card can be exiled for Evoke but doesn't gain Evoke itself")
    void blueNoncreatureCanPayForEvokeButDoesNotGainIt() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        AquaticSubtlety payment = new AquaticSubtlety();
        ZephyrSprite evoked = new ZephyrSprite();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, payment, evoked));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.ensurePriority(player1);
        assertThatThrownBy(() -> castForEvoke(0, 1))
                .isInstanceOf(IllegalStateException.class);
        castForEvoke(1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(payment);
        harness.assertInGraveyard(player1, "Zephyr Sprite");
    }

    @Test
    @DisplayName("A creature with granted Evoke that is cast for its mana cost isn't sacrificed")
    void normalCastingDoesNotSacrificeCreatureWithGrantedEvoke() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        ZephyrSprite creature = new ZephyrSprite();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, creature));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Zephyr Sprite");
        harness.assertNotInGraveyard(player1, "Zephyr Sprite");
    }

    @Test
    @DisplayName("A blue creature card put on the bottom of the library doesn't gain Evoke")
    void bottomedBlueCreatureDoesNotGainEvoke() {
        ZephyrSprite bottomed = new ZephyrSprite();
        GrizzlyBears otherBottom = new GrizzlyBears();
        AquaticSubtlety payment = new AquaticSubtlety();
        harness.setHand(player1, List.of(new AquaticSubtlety(), bottomed, otherBottom, payment));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(otherBottom.getId(), bottomed.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(otherBottom, bottomed);
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        harness.ensurePriority(player1);
        assertThatThrownBy(() -> castForEvoke(4, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Granted Evoke can't be paid by exiling the creature itself or a nonblue card")
    void evokeCannotExileItselfOrANonblueCard() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        GrizzlyBears nonblue = new GrizzlyBears();
        ZephyrSprite evoked = new ZephyrSprite();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, evoked, nonblue));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.ensurePriority(player1);
        assertThatThrownBy(() -> castForEvoke(0, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> castForEvoke(0, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).contains(evoked, nonblue);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A blue morph creature cast face up for granted Evoke is sacrificed when it enters")
    void morphCreatureCastForGrantedEvokeIsSacrificed() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        AphettoAlchemist evoked = new AphettoAlchemist();
        AquaticSubtlety payment = new AquaticSubtlety();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom, evoked, payment));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.ensurePriority(player1);
        harness.castNaming(HandAlternativeCost.Source.PERPETUAL.id() + "-0",
                () -> castForEvoke(0, 1));
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(payment);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aphetto Alchemist");
        harness.assertInGraveyard(player1, "Aphetto Alchemist");
    }

    @Test
    @DisplayName("With no other cards in hand, both drawn cards go to the bottom in the chosen order")
    void bothDrawnCardsAreBottomedWhenHandIsOtherwiseEmpty() {
        ZephyrSprite firstDrawn = new ZephyrSprite();
        ZephyrSprite secondDrawn = new ZephyrSprite();
        GrizzlyBears undrawn = new GrizzlyBears();
        harness.setHand(player1, List.of(new AquaticSubtlety()));
        harness.setLibrary(player1, List.of(firstDrawn, secondDrawn, undrawn));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(secondDrawn.getId(), firstDrawn.getId()));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(undrawn, secondDrawn, firstDrawn);
        harness.assertInGraveyard(player1, "Aquatic Subtlety");
    }

    @Test
    @DisplayName("Granted Evoke stays with the card after it was on the battlefield and returned to hand")
    void grantedEvokePersistsAfterBattlefieldAndReturnToHand() {
        GrizzlyBears firstBottom = new GrizzlyBears();
        GrizzlyBears secondBottom = new GrizzlyBears();
        ZephyrSprite creature = new ZephyrSprite();
        AquaticSubtlety payment = new AquaticSubtlety();
        harness.setHand(player1, List.of(new AquaticSubtlety(), firstBottom, secondBottom,
                creature, new Unsummon(), payment));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(firstBottom.getId(), secondBottom.getId()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Zephyr Sprite"));
        harness.assertInHand(player1, "Zephyr Sprite");
        harness.ensurePriority(player1);
        castForEvoke(3, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(payment);
        harness.assertInGraveyard(player1, "Zephyr Sprite");
        harness.assertNotOnBattlefield(player1, "Zephyr Sprite");
    }

    /**
     * Casts the hand card at {@code cardIndex} for its only alternative cost, the granted evoke, exiling the hand
     * card at {@code exiledHandCardIndex} for it.
     */
    private void castForEvoke(int cardIndex, int exiledHandCardIndex) {
        harness.inMutationScope(() -> harness.getSpellCastingService().playCard(gd, player1,
                CastRequest.forCard(cardIndex).xValue(0).forceAlternateCost(true)
                        .pay(CostPayment.handCard(CostKey.alternativeCost(0), exiledHandCardIndex)).build()));
    }
}
