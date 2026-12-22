package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GoldenArgosy;
import com.github.laxika.magicalvibes.cards.h.HerosHeirloom;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.StrixhavenSkycoach;
import com.github.laxika.magicalvibes.cards.s.SalvagedManaworker;
import com.github.laxika.magicalvibes.cards.w.WarlordsAxe;
import com.github.laxika.magicalvibes.cards.y.YavimayaIconoclast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AstorBearerOfBlades.class, GrizzlyBears.class, Plains.class,
        StrixhavenSkycoach.class, WarlordsAxe.class, GoldenArgosy.class, HerosHeirloom.class,
        YavimayaIconoclast.class, SalvagedManaworker.class})
class AstorBearerOfBladesTest extends BaseCardTest {

    @Test
    @DisplayName("ETB offers one Equipment or Vehicle from the top seven")
    void etbOffersEquipmentOrVehicle() {
        Card equipment = new WarlordsAxe();
        Card vehicle = new StrixhavenSkycoach();
        List<Card> topCards = List.of(
                new GrizzlyBears(), equipment, new Plains(), vehicle,
                new GrizzlyBears(), new Plains(), new GrizzlyBears());
        harness.setLibrary(player1, topCards);
        castAstorAndResolveTrigger();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.allCards()).hasSize(7);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(equipment.getId(), vehicle.getId());
        assertThat(choice.maxCount()).isEqualTo(1);
        assertThat(choice.randomRemainingToBottom()).isTrue();

        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(equipment);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(topCards.stream()
                        .filter(card -> card != equipment)
                        .toList());
    }

    @Test
    @DisplayName("Equipment you control gains an equip {1} ability")
    void equipmentGainsEquipOneAbility() {
        addReady(player1, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new WarlordsAxe());
        Permanent creature = addReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Vehicles you control gain a crew 1 ability")
    void vehicleGainsCrewOneAbility() {
        addReady(player1, new AstorBearerOfBlades());
        Permanent vehicle = addReady(player1, new StrixhavenSkycoach());
        Permanent creature = addReady(player1, new GrizzlyBears());

        harness.withAutoStop(gd.currentStep, () -> {
            harness.activateAbility(player1, 1, 1, null, null);
            harness.handlePermanentChosen(player1, creature.getId());
            harness.handlePermanentChosen(player1, player1.getId());
            harness.passBothPriorities();
        });

        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The only eligible card in a library of fewer than seven cards may be declined")
    void mayDeclineTheOnlyEligibleCardInAShortLibrary() {
        Card equipment = new HerosHeirloom();
        List<Card> library = List.of(new Plains(), equipment, new Plains());
        harness.setLibrary(player1, library);

        castAstorAndResolveTrigger();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(library);
    }

    @Test
    @DisplayName("May take no card even when several eligible cards are found")
    void mayDeclineWhenSeveralEligibleCardsAreFound() {
        List<Card> library = List.of(new HerosHeirloom(), new GoldenArgosy(), new Plains());
        harness.setLibrary(player1, library);

        castAstorAndResolveTrigger();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(library);
    }

    @Test
    @DisplayName("May take a Vehicle, and the rest go below the cards that weren't looked at")
    void mayChooseVehicleAndLeavesUnlookedCardsAboveTheRest() {
        Card vehicle = new GoldenArgosy();
        Card eighthCard = new Plains();
        List<Card> topSeven = List.of(new HerosHeirloom(), vehicle, new Plains(), new Plains(),
                new Plains(), new Plains(), new Plains());
        harness.setLibrary(player1, List.of(topSeven.get(0), topSeven.get(1), topSeven.get(2),
                topSeven.get(3), topSeven.get(4), topSeven.get(5), topSeven.get(6), eighthCard));

        castAstorAndResolveTrigger();
        harness.handleMultipleCardsChosen(player1, List.of(vehicle.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(vehicle);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(eighthCard);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 7))
                .containsExactlyInAnyOrderElementsOf(topSeven.stream().filter(card -> card != vehicle).toList());
    }

    @Test
    @DisplayName("With no Equipment or Vehicle among them, all looked-at cards return to the library")
    void noEligibleCardsReturnsAllLookedCardsToTheLibrary() {
        List<Card> library = List.of(new Plains(), new Plains(), new Plains());
        harness.setLibrary(player1, library);

        castAstorAndResolveTrigger();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(library);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNull();
    }

    @Test
    @DisplayName("The enters ability does nothing with an empty library")
    void emptyLibraryDoesNotPreventAstorFromEntering() {
        harness.setLibrary(player1, List.of());

        castAstorAndResolveTrigger();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNull();
    }

    @Test
    @DisplayName("An Equipment's own equip ability can still be activated after Astor leaves")
    void originalEquipAbilityRemainsAvailableAfterAstorLeaves() {
        Permanent astor = addReady(player1, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new HerosHeirloom());
        Permanent target = addReady(player1, new YavimayaIconoclast());
        gd.playerBattlefields.get(player1.getId()).remove(astor);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Equipment controlled by an opponent of Astor's controller doesn't gain equip {1}")
    void opponentEquipmentDoesNotGainEquipOne() {
        addReady(player2, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new HerosHeirloom());
        Permanent creature = addReady(player1, new YavimayaIconoclast());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("A summoning-sick creature with power 1 can pay for the granted crew 1")
    void grantedCrewAbilityAcceptsOnePowerAndSummoningSickCreatures() {
        addReady(player1, new AstorBearerOfBlades());
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new GoldenArgosy());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SalvagedManaworker());
        creature.setSummoningSick(true);

        harness.withAutoStop(gd.currentStep, () -> {
            harness.activateAbility(player1, 1, 1, null, null);
            harness.handlePermanentChosen(player1, creature.getId());
            harness.handlePermanentChosen(player1, player1.getId());
            harness.passBothPriorities();
        });

        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertThat(creature.isTapped()).isTrue();
        assertThat(vehicle.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The granted equip {1} can be activated only at sorcery speed")
    void grantedEquipIsSorcerySpeed() {
        addReady(player1, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new HerosHeirloom());
        Permanent creature = addReady(player1, new YavimayaIconoclast());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 1, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An activated equip {1} still resolves after Astor leaves the battlefield")
    void grantedEquipResolvesAfterAstorLeaves() {
        Permanent astor = addReady(player1, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new HerosHeirloom());
        Permanent creature = addReady(player1, new YavimayaIconoclast());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 1, null, creature.getId());
        harness.sacrifice(astor);
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("An activated crew 1 still resolves after Astor leaves the battlefield")
    void grantedCrewResolvesAfterAstorLeaves() {
        Permanent astor = addReady(player1, new AstorBearerOfBlades());
        Permanent vehicle = addReady(player1, new StrixhavenSkycoach());
        Permanent creature = addReady(player1, new SalvagedManaworker());

        harness.withAutoStop(gd.currentStep, () -> {
            harness.activateAbility(player1, 1, 1, null, null);
            harness.handlePermanentChosen(player1, creature.getId());
            harness.handlePermanentChosen(player1, player1.getId());
            harness.sacrifice(astor);
            harness.passBothPriorities();
        });

        assertThat(creature.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
    }

    @Test
    @DisplayName("An Equipment has only its own, more expensive equip ability after Astor leaves")
    void equipmentLosesTheCheaperEquipCostWhenAstorLeaves() {
        Permanent astor = addReady(player1, new AstorBearerOfBlades());
        Permanent equipment = addReady(player1, new HerosHeirloom());
        Permanent creature = addReady(player1, new YavimayaIconoclast());
        gd.playerBattlefields.get(player1.getId()).remove(astor);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    private void castAstorAndResolveTrigger() {
        harness.setHand(player1, List.of(new AstorBearerOfBlades()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private Permanent addReady(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }
}
