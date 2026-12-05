package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AnointedProcession;
import com.github.laxika.magicalvibes.cards.d.DwarvenHammer;
import com.github.laxika.magicalvibes.cards.e.EnormousEnergyBlade;
import com.github.laxika.magicalvibes.cards.g.GoldveinPick;
import com.github.laxika.magicalvibes.cards.t.TheOmenkeel;
import com.github.laxika.magicalvibes.cards.t.TippyToeTerrificPartner;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({RecklessCrew.class, DwarvenHammer.class, GoldveinPick.class, TheOmenkeel.class,
        AnointedProcession.class, TippyToeTerrificPartner.class})
class RecklessCrewTest extends BaseCardTest {

    @Test
    @DisplayName("After the caster orders a doubler and an addition, an Equipment is offered for the tokens")
    void offersEquipmentAfterTheReplacementOrder() {
        harness.addToBattlefield(player1, new AnointedProcession());
        harness.addToBattlefield(player1, new TippyToeTerrificPartner());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());

        castRecklessCrew();
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Anointed Procession")).findFirst().orElseThrow());

        assertThat(findPermanents(player1, "Dwarf Berserker")).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        assertThat(findPermanents(player1, "Dwarf Berserker"))
                .anyMatch(token -> token.getId().equals(hammer.getAttachedTo()));
    }

    @Test
    @DisplayName("With no Equipment, creates the tokens without asking for an attachment")
    void createsTokensWithoutEquipmentWithoutOpeningAnAttachmentChoice() {
        harness.addToBattlefield(player1, new TheOmenkeel());

        castRecklessCrew();

        assertThat(findPermanents(player1, "Dwarf Berserker")).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Creates one token per Vehicle and Equipment and attaches a chosen Equipment to each token")
    void createsOneTokenPerVehicleOrEquipmentAndAttachesDistinctEquipment() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        Permanent pick = harness.addToBattlefieldAndReturn(player1, new GoldveinPick());
        harness.addToBattlefield(player1, new TheOmenkeel());

        castRecklessCrew();
        List<Permanent> tokens = findPermanents(player1, "Dwarf Berserker");

        assertThat(tokens).hasSize(3);
        assertThat(tokens).allSatisfy(token -> {
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.RED);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.DWARF, CardSubtype.BERSERKER);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        });
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);

        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(pick.getId()));

        assertThat(hammer.getAttachedTo()).isEqualTo(tokens.get(0).getId());
        assertThat(pick.getAttachedTo()).isEqualTo(tokens.get(1).getId());
    }

    @Test
    @DisplayName("May choose no Equipment for a token and attach it to a later one")
    void maySkipAPlacementAndAttachTheEquipmentToALaterToken() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        harness.addToBattlefield(player1, new TheOmenkeel());

        castRecklessCrew();
        List<Permanent> tokens = findPermanents(player1, "Dwarf Berserker");
        assertThat(tokens).hasSize(2);

        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        assertThat(hammer.getAttachedTo()).isEqualTo(tokens.get(1).getId());
    }

    @Test
    @DisplayName("Creates no tokens when only the opponent controls Vehicles and Equipment")
    void createsNoTokensWhenOnlyOpponentControlsVehiclesAndEquipment() {
        harness.addToBattlefield(player2, new TheOmenkeel());
        harness.addToBattlefield(player2, new DwarvenHammer());

        castRecklessCrew();

        assertThat(findPermanents(player1, "Dwarf Berserker")).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Reckless Crew");
    }

    @Test
    @DisplayName("May choose no Equipment for every token")
    void mayDeclineEveryAttachment() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        harness.addToBattlefield(player1, new TheOmenkeel());

        castRecklessCrew();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(findPermanents(player1, "Dwarf Berserker")).hasSize(2);
        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Attaches nothing until an Equipment was chosen for every token")
    void attachmentsWaitUntilAllChoicesAreMade() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        Permanent pick = harness.addToBattlefieldAndReturn(player1, new GoldveinPick());

        castRecklessCrew();
        List<Permanent> tokens = findPermanents(player1, "Dwarf Berserker");
        assertThat(tokens).hasSize(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(pick.getAttachedTo()).isNull();

        harness.handleMultiplePermanentsChosen(player1, List.of(pick.getId()));

        assertThat(hammer.getAttachedTo()).isEqualTo(tokens.get(0).getId());
        assertThat(pick.getAttachedTo()).isEqualTo(tokens.get(1).getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Moves an Equipment already attached elsewhere to a token without paying its equip cost")
    void movesAlreadyAttachedEquipmentToANewTokenWithoutPayingEquipCost() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        Permanent oldHost = harness.addToBattlefieldAndReturn(player1, new TheOmenkeel());
        animateUntilEndOfTurn(oldHost, 3, 3);
        hammer.setAttachedTo(oldHost.getId());

        castRecklessCrew();
        List<Permanent> tokens = findPermanents(player1, "Dwarf Berserker");
        assertThat(tokens).hasSize(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        assertThat(hammer.getAttachedTo()).isEqualTo(tokens.get(0).getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({EnormousEnergyBlade.class})
    @DisplayName("Attaching an Equipment triggers its becomes-attached ability")
    void attachingEquipmentTriggersItsBecomesAttachedAbility() {
        Permanent blade = harness.addToBattlefieldAndReturn(player1, new EnormousEnergyBlade());

        castRecklessCrew();
        Permanent token = findPermanent(player1, "Dwarf Berserker");
        harness.handleMultiplePermanentsChosen(player1, List.of(blade.getId()));

        assertThat(blade.getAttachedTo()).isEqualTo(token.getId());
        harness.passBothPriorities();

        assertThat(token.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An Equipment chosen for one token isn't offered for the next")
    void anEquipmentChosenForOneTokenIsNotOfferedAgain() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        Permanent pick = harness.addToBattlefieldAndReturn(player1, new GoldveinPick());

        castRecklessCrew();
        PendingInteraction.MultiPermanentChoice first =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(first.validIds()).containsExactlyInAnyOrder(hammer.getId(), pick.getId());
        assertThat(first.maxCount()).isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        PendingInteraction.MultiPermanentChoice second =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(second.validIds()).containsExactly(pick.getId());
    }

    @Test
    @DisplayName("Once the only Equipment is chosen, no later token is asked about")
    void noLaterTokenIsAskedAboutOnceTheOnlyEquipmentIsChosen() {
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new DwarvenHammer());
        harness.addToBattlefield(player1, new TheOmenkeel());

        castRecklessCrew();
        List<Permanent> tokens = findPermanents(player1, "Dwarf Berserker");
        harness.handleMultiplePermanentsChosen(player1, List.of(hammer.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(hammer.getAttachedTo()).isEqualTo(tokens.get(0).getId());
    }

    private void castRecklessCrew() {
        harness.setHand(player1, List.of(new RecklessCrew()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
    }
}
