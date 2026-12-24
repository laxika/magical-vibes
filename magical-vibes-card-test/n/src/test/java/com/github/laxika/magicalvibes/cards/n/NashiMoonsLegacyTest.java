package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.b.BogRats;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.cards.v.ValkiGodOfLies;
import com.github.laxika.magicalvibes.cards.y.YomijiWhoBarsTheWay;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NashiMoonsLegacy.class, BogRats.class, GrizzlyBears.class, YomijiWhoBarsTheWay.class})
class NashiMoonsLegacyTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking offers only a legendary or Rat card from your graveyard")
    void attackFiltersGraveyardTargets() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        BogRats rat = new BogRats();
        YomijiWhoBarsTheWay legendary = new YomijiWhoBarsTheWay();
        GrizzlyBears invalid = new GrizzlyBears();
        BogRats opponentRat = new BogRats();
        harness.setGraveyard(player1, List.of(rat, legendary, invalid));
        harness.setGraveyard(player2, List.of(opponentRat));

        declareAttackers(List.of(0));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(rat.getId(), legendary.getId());
    }

    @Test
    @DisplayName("Casts a copied Rat for its normal cost and makes a permanent copy a token")
    void castsRatCopyForNormalCost() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        BogRats rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));
        harness.addMana(player1, ManaColor.BLACK, 1);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(rat.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Bog Rats").getCard().isToken()).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(rat.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @CardUsed(ValentinDeanOfTheVein.class)
    @DisplayName("A copy of a modal double-faced card may be cast as its back face by paying that face's cost")
    void copyOfModalDoubleFacedCardMayBeCastAsItsBackFace() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        ValentinDeanOfTheVein valentin = new ValentinDeanOfTheVein();
        harness.setGraveyard(player1, List.of(valentin));
        harness.addMana(player1, ManaColor.GREEN, 4);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(valentin.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Cast Valentin, Dean of the Vein", "Cast Lisette, Dean of the Root");
        harness.handleListChoice(player1, "Cast Lisette, Dean of the Root");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Lisette, Dean of the Root").getCard().isToken()).isTrue();
        harness.assertNotOnBattlefield(player1, "Valentin, Dean of the Vein");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @CardUsed(ValentinDeanOfTheVein.class)
    @DisplayName("A copy of a modal double-faced card may still be cast as its front face")
    void copyOfModalDoubleFacedCardMayBeCastAsItsFrontFace() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        ValentinDeanOfTheVein valentin = new ValentinDeanOfTheVein();
        harness.setGraveyard(player1, List.of(valentin));
        harness.addMana(player1, ManaColor.BLACK, 1);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(valentin.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Cast Valentin, Dean of the Vein");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Valentin, Dean of the Vein").getCard().isToken()).isTrue();
        harness.assertNotOnBattlefield(player1, "Lisette, Dean of the Root");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @CardUsed(ValkiGodOfLies.class)
    @DisplayName("A copy of a modal double-faced card whose faces are modes may be cast as its back face")
    void copyOfFaceModeModalDoubleFacedCardMayBeCastAsItsBackFace() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        ValkiGodOfLies valki = new ValkiGodOfLies();
        harness.setGraveyard(player1, List.of(valki));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 5);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(valki.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Cast Valki, God of Lies", "Cast Tibalt, Cosmic Impostor");
        harness.handleListChoice(player1, "Cast Tibalt, Cosmic Impostor");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Tibalt, Cosmic Impostor").getCard().isToken()).isTrue();
        harness.assertNotOnBattlefield(player1, "Valki, God of Lies");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("A copied Rat cannot be cast without the mana to pay its cost")
    void cannotCastRatCopyWithoutMana() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        BogRats rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(rat.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Bog Rats")).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(rat);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining to cast still exiles the original legendary card")
    void decliningCopyStillExilesLegendaryCard() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        YomijiWhoBarsTheWay legendary = new YomijiWhoBarsTheWay();
        harness.setGraveyard(player1, List.of(legendary));

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(legendary.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(countPermanents(player1, "Yomiji, Who Bars the Way")).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(legendary);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The attack trigger permits choosing no target")
    void mayChooseNoTarget() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        BogRats rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(rat);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(countPermanents(player1, "Bog Rats")).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A target that leaves the graveyard before resolution is not copied")
    void removedTargetIsNotCopied() {
        addCreatureReady(player1, new NashiMoonsLegacy());
        BogRats rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(rat.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(rat));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(rat);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(countPermanents(player1, "Bog Rats")).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({NashiMoonsLegacy.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {1}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new NashiMoonsLegacy());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
