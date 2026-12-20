package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.s.SphinxOfTheFinalWord;
import com.github.laxika.magicalvibes.cards.b.BullseyeDeathDealer;
import com.github.laxika.magicalvibes.cards.c.CaptainAmericasShield;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView.Kind;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@CardUsed({TitaniaRuggedRumbler.class, Forest.class, Shock.class,
        BullseyeDeathDealer.class, CaptainAmericasShield.class, SphinxOfTheFinalWord.class})
class TitaniaRuggedRumblerTest extends BaseCardTest {

    @Test
    @DisplayName("Discards a card for the additional cost and enters the battlefield")
    void discardsForAdditionalCost() {
        harness.setHand(player1, List.of(new TitaniaRuggedRumbler(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        castTitania(1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Titania, Rugged Rumbler");
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Pays {2} for the additional cost and enters the battlefield")
    void paysForAdditionalCost() {
        harness.setHand(player1, List.of(new TitaniaRuggedRumbler()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        castTitania(null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Titania, Rugged Rumbler");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Cannot cast without discarding a card or paying the additional cost")
    void requiresAdditionalCostPayment() {
        harness.setHand(player1, List.of(new TitaniaRuggedRumbler()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> castTitania(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard a card or pay {2} to cast Titania, Rugged Rumbler");
    }

    @Test
    @DisplayName("Ward can be paid with mana when discarding is also available")
    void wardCanBePaidWithMana() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.setHand(player2, List.of(new Shock(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        // Oracle order: the discard is offered first, then the {2}.
        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(titania.getMarkedDamage()).isEqualTo(2);
        harness.assertNotInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Ward can be paid by discarding when its mana cost cannot be paid")
    void wardCanBePaidByDiscarding() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.setHand(player2, List.of(new Shock(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();

        assertThat(titania.getMarkedDamage()).isEqualTo(2);
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Ward counters the spell when its controller pays neither option")
    void wardCountersWhenNeitherOptionIsPaid() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        assertThat(titania.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Ward offers its mana payment when the mana can still be made, though the pool is empty (CR 118.3, 605.3a)")
    void wardOffersManaThePayerCanStillMake() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player2, List.of(new Shock(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).manaCost())
                .isEqualTo("{2}");
        harness.tapPermanent(player2, 0);
        harness.tapPermanent(player2, 1);
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(titania.getMarkedDamage()).isEqualTo(2);
        harness.assertInHand(player2, "Forest");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
    }

    @Nested
    @DisplayName("Cast from the command zone")
    class CommanderCast {

        @Test
        @DisplayName("Offers discarding a card or paying {2}, with the hand cards that can be discarded")
        void offersDiscardOrMana() {
            makeCommander();
            harness.setHand(player1, List.of(new Forest(), new Shock()));

            List<AdditionalCostAlternativeView> alternatives = commandZoneView(player1, player1)
                    .additionalCostAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::label)
                    .containsExactly(tuple(Kind.DISCARD, "Discard a card"), tuple(Kind.PAY_MANA, "Pay {2}"));
            assertThat(alternatives.getFirst().handCardIndices()).containsExactly(0, 1);
            assertThat(alternatives.getFirst().payable()).isTrue();
        }

        @Test
        @DisplayName("Doesn't show an opponent the ways to pay its additional cost")
        void opponentSeesNoAlternatives() {
            makeCommander();
            harness.setHand(player1, List.of(new Forest()));

            assertThat(commandZoneView(player2, player1).additionalCostAlternatives()).isNullOrEmpty();
        }

        @Test
        @DisplayName("Discards the hand card named by its index in the hand, which the spell never was in")
        void discardsNamedHandCard() {
            Card titania = makeCommander();
            harness.setHand(player1, List.of(new Forest(), new Shock()));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.ensurePriority(player1);
            gs.castCommander(gd, player1, titania.getId(), () -> harness.castSorceryWithDiscard(player1, 0, 1));
            harness.passBothPriorities();

            harness.assertOnBattlefield(player1, "Titania, Rugged Rumbler");
            harness.assertInGraveyard(player1, "Shock");
            harness.assertInHand(player1, "Forest");
        }

        private Card makeCommander() {
            Card titania = new TitaniaRuggedRumbler();
            titania.setOwnerId(player1.getId());
            titania.freeze();
            gd.format = DeckFormat.COMMANDER;
            gd.makeCommander(player1.getId(), titania);
            gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(titania)));
            return titania;
        }

        private CardView commandZoneView(Player viewer, Player owner) {
            return harness.publishedGameState(viewer).commander().commandZones().get(owner.getId()).getFirst();
        }
    }

    private void castTitania(Integer discardHandCardIndex) {
        if (discardHandCardIndex == null) {
            harness.castCreature(player1, 0);
        } else {
            harness.castSorceryWithDiscard(player1, 0, discardHandCardIndex);
        }
    }

    private Permanent addReadyTitania() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new TitaniaRuggedRumbler());
        permanent.setSummoningSick(false);
        return permanent;
    }

    private void beginOpponentTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Ward allows discarding instead of paying when both options are available")
    void wardCanDiscardInsteadOfPayingMana() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.setHand(player2, List.of(new Shock(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isEqualTo(2);
        assertThat(titania.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Ward counters an activated ability when both available payments are declined")
    void wardCountersActivatedAbilityWhenBothPaymentsAreDeclined() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        Permanent bullseye = harness.addToBattlefieldAndReturn(player2, new BullseyeDeathDealer());
        bullseye.setSummoningSick(false);
        harness.addToBattlefield(player2, new CaptainAmericasShield());
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        harness.activateAbility(player2, 0, 0, null, titania.getId());
        harness.assertInGraveyard(player2, "Captain America's Shield");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(titania.getMarkedDamage()).isZero();
        harness.assertInHand(player2, "Forest");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("Ward does not trigger for its controller's spell")
    void ownSpellDoesNotTriggerWard() {
        Permanent titania = addReadyTitania();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, titania.getId());

        assertThat(titania.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Paying ward for an activated ability actually spends the mana")
    void wardManaPaymentForActivatedAbilitySpendsMana() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        Permanent bullseye = harness.addToBattlefieldAndReturn(player2, new BullseyeDeathDealer());
        bullseye.setSummoningSick(false);
        harness.addToBattlefield(player2, new CaptainAmericasShield());
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        harness.activateAbility(player2, 0, 0, null, titania.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        assertThat(titania.getMarkedDamage()).isEqualTo(2);
        harness.assertInHand(player2, "Forest");
    }

    @Test
    @DisplayName("Ward asks for its ransom even when the spell can't be countered, and paying it discards the card (owner's decision, CR 118.12a)")
    void wardAsksWhenTheSpellCantBeCountered() {
        Permanent titania = addReadyTitania();
        beginOpponentTurn();
        harness.addToBattlefield(player2, new SphinxOfTheFinalWord());
        harness.setHand(player2, List.of(new Shock(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, titania.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Forest");
        assertThat(titania.getMarkedDamage()).isEqualTo(2);
    }
}
