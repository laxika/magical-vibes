package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MindSpring;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Demilich.class, CounselOfTheSoratami.class, GrizzlyBears.class, Shock.class, MindSpring.class})
class DemilichTest extends BaseCardTest {

    @Test
    @DisplayName("Costs one less blue for each instant or sorcery cast this turn")
    void costsOneLessBlueForEachInstantOrSorceryCastThisTurn() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.getSpellsCastThisTurn(player1.getId())).hasSize(1);

        harness.setHand(player1, List.of(new Demilich()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Demilich")).hasSize(1);
    }

    @Test
    @DisplayName("Creature spells do not reduce its cost")
    void creatureSpellsDoNotReduceItsCost() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Demilich()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Attacking exiles an instant or sorcery and offers its copy for its normal cost")
    void attackingOffersNormalCostCopy() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(counsel.getId());
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(counsel.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(counsel.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An attack with no eligible graveyard card still creates a resolving trigger")
    void noEligibleGraveyardCardStillCreatesTrigger() {
        addCreatureReady(player1, new Demilich());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can be cast from the graveyard by exiling four instants or sorceries")
    void castsFromGraveyardByExilingFourInstantsOrSorceries() {
        Demilich demilich = new Demilich();
        List<Card> exiledForCost = List.of(new Shock(), new Shock(), new Shock(), new Shock());
        harness.setGraveyard(player1, List.of(demilich,
                exiledForCost.get(0), exiledForCost.get(1), exiledForCost.get(2), exiledForCost.get(3)));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castFromGraveyard(player1, 0, List.of(0, 1, 2, 3));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Demilich")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(exiledForCost);
    }

    @Test
    void mayDeclineToTargetAnEligibleCard() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shock);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void decliningCopyLeavesOriginalExiled() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(counsel);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotPayGraveyardCostWithCreatureCards() {
        Demilich demilich = new Demilich();
        harness.setGraveyard(player1, List.of(demilich,
                new Shock(), new Shock(), new Shock(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0, List.of(0, 1, 2, 3)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(5);
    }

    @Test
    void fourInstantsAllowCastingFromGraveyardWithoutMana() {
        for (int i = 0; i < 4; i++) {
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castInstant(player1, 0, player2.getId());
            harness.passBothPriorities();
        }
        Demilich demilich = new Demilich();
        gd.playerGraveyards.get(player1.getId()).addFirst(demilich);

        harness.castFromGraveyard(player1, 0, List.of(0, 1, 2, 3));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Demilich");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(4);
    }

    @Test
    void canChoosePositiveXWhenCastingPaidCopy() {
        MindSpring mindSpring = new MindSpring();
        harness.setGraveyard(player1, List.of(mindSpring));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(mindSpring.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(mindSpring);
    }

    @Test
    void opponentGraveyardCardsAreNotEligibleAttackTargets() {
        Shock ownCard = new Shock();
        Shock opponentCard = new Shock();
        harness.setGraveyard(player1, List.of(ownCard, new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(opponentCard));
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(ownCard.getId());
    }

    @Test
    void cannotCastCopyWithoutPayingItsManaCost() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(counsel);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A split card's copy is cast as the chosen half, paying only that half's mana cost")
    void splitCardCopyIsCastAsTheChosenHalf() {
        WearTear wearTear = new WearTear();
        harness.setGraveyard(player1, List.of(wearTear));
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(wearTear.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        // Only Wear's cost can be paid with this mana, so only Wear is offered (CR 601.2h).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Wear — Destroy target artifact");
        harness.handleListChoice(player1, "Wear — Destroy target artifact");
        // Demilich's trigger is still resolving while the copy is cast (CR 608.2g, 608.2n).
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Demilich");
        harness.handlePermanentChosen(player1, fountainId);

        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Wear");
        assertThat(gd.stack.getLast().isCopy()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertOnBattlefield(player2, "Angelic Chorus");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(wearTear);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class})
    @DisplayName("A split card's copy with no half whose cost can be paid ceases to exist")
    void unpayableSplitCardCopyCeasesToExist() {
        WearTear wearTear = new WearTear();
        harness.setGraveyard(player1, List.of(wearTear));
        harness.addToBattlefield(player2, new FountainOfYouth());
        addCreatureReady(player1, new Demilich());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(wearTear.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(wearTear);
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }
}
