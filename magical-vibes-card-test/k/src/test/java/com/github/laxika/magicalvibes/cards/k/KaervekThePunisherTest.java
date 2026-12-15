package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BogRats;
import com.github.laxika.magicalvibes.cards.d.DrainLife;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TragicSlip;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@CardUsed({KaervekThePunisher.class, BogRats.class, DrainLife.class, GrizzlyBears.class, Shock.class, TragicSlip.class})
class KaervekThePunisherTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a copy with X allows choosing X instead of fixing it at zero")
    void copiedSpellAllowsChoosingX() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new DrainLife();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
    }

    @Test
    @CardUsed(ValentinDeanOfTheVein.class)
    @DisplayName("A copy of a modal double-faced card may be cast as its back face, and casting it costs 2 life")
    void copyOfModalDoubleFacedCardMayBeCastAsItsBackFace() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card valentin = new ValentinDeanOfTheVein();
        harness.setGraveyard(player1, List.of(valentin));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(valentin.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Cast Lisette, Dean of the Root");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Lisette, Dean of the Root").getCard().isToken()).isTrue();
        harness.assertNotOnBattlefield(player1, "Valentin, Dean of the Vein");
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("May choose no graveyard target even when a black card is available")
    void mayChooseNoTarget() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new BogRats();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Targeting yourself does not commit a crime")
    void targetingSelfDoesNotTrigger() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new BogRats();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("An unaffordable copy causes no life loss and ceases to exist")
    void unaffordableCopyDoesNotLoseLife() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new BogRats();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 20);
        harness.assertNotOnBattlefield(player1, "Bog Rats");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(graveyardCard);
    }

    @Test
    @DisplayName("A nonblack card in your graveyard cannot be copied")
    void doesNotCopyNonblackCard() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyardCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exiles and copies a targeted black card, then casts the copy for its normal cost")
    void copiesAndCastsBlackCard() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new TragicSlip();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        int lifeBeforeCopy = gd.getLife(player1.getId());
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.ExileCastSpellTarget.class);
        harness.handlePermanentChosen(player1, creature.getId());

        // Casting the copy at an opponent's creature is itself a crime (CR 700.13): Kaervek triggers again, and
        // that trigger goes on the stack above the copy (CR 603.3), with no black card left to target.
        assertThat(gd.stack).extracting(entry -> entry.getEntryType(), entry -> entry.getCard().getName())
                .containsExactly(
                        tuple(StackEntryType.INSTANT_SPELL, "Shock"),
                        tuple(StackEntryType.INSTANT_SPELL, "Tragic Slip"),
                        tuple(StackEntryType.TRIGGERED_ABILITY, "Kaervek, the Punisher"));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBeforeCopy - 2);
        assertThat(PermanentGrants.powerBoostOf(gd, creature)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, creature)).isEqualTo(-1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(graveyardCard.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("A graveyard target that leaves before resolution is not copied")
    void targetLeavesGraveyardBeforeResolution() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new BogRats();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(graveyardCard));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(graveyardCard);
        harness.assertLife(player1, 20);
        harness.assertNotOnBattlefield(player1, "Bog Rats");
    }

    @Test
    @DisplayName("Declining the copy leaves the exiled card alone and causes no life loss")
    void declinesCopy() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new TragicSlip();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        int lifeBefore = gd.getLife(player1.getId());
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(graveyardCard.getId()));
    }

    @Test
    @DisplayName("A copied permanent spell enters as a token")
    void copiedPermanentBecomesToken() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card graveyardCard = new BogRats();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Can target only a black card in the controller's graveyard")
    void targetsOnlyOwnBlackCards() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card opponentCard = new TragicSlip();
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("A copy with graveyard targets has them chosen before its mana is paid and its life lost")
    void copyChoosesGraveyardTargetsBeforePaying() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card plunder = new MorbidPlunder();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(plunder, bears));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(plunder.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h), and nothing follows the cast yet.
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        harness.assertLife(player1, 20);

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.stack).anySatisfy(entry -> assertThat(entry.getCard().getName()).isEqualTo("Morbid Plunder"));
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("A copy with graveyard targets that can't be paid once they are chosen ceases to exist without life loss")
    void copyWithGraveyardTargetsThatCannotBePaidCausesNoLifeLoss() {
        harness.addToBattlefield(player1, new KaervekThePunisher());
        Card plunder = new MorbidPlunder();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(plunder, bears));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(plunder.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(plunder);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
