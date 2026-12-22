package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgivianWelcome.class, AirElemental.class, GrizzlyBears.class, Plains.class, Unsummon.class})
class ArgivianWelcomeTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys the large creature, and the chosen nonland card can be cast on an opponent's turn and has flash on the battlefield")
    void destroysLargeCreatureAndPerpetuallyGrantsFlashToChosenNonlandCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArgivianWelcome(), bears));
        addManaForWelcome();

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Air Elemental");
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
        harness.handleCardChosen(player1, 0);

        moveToOpponentsMainPhase();
        addManaForBears();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(
                permanent -> permanent.getCard().getId().equals(bears.getId())
                        && gqs.hasKeyword(gd, permanent, Keyword.FLASH));
    }

    @Test
    @DisplayName("Can be cast without a target and still lets its controller choose a card")
    void canResolveWithoutChoosingADestructionTarget() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArgivianWelcome(), bears));
        addManaForWelcome();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can't target a creature with power less than 4")
    void cannotTargetCreatureWithPowerLessThanFour() {
        var target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ArgivianWelcome(), new GrizzlyBears()));
        addManaForWelcome();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("power 4 or greater");
    }

    @Test
    @DisplayName("A land card in hand can't be chosen")
    void landCardCannotBeChosen() {
        harness.setHand(player1, List.of(new ArgivianWelcome(), new Plains(), new GrizzlyBears()));
        addManaForWelcome();

        harness.castAndResolveInstant(player1, 0);

        var choice = gd.interaction.activeInteraction(PendingInteraction.PerpetualPowerToughnessChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIndices()).containsExactly(1);
    }

    @Test
    @DisplayName("With only land cards in hand, the target is destroyed and no card is chosen")
    void destroysTargetWithoutANonlandCardInHand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new ArgivianWelcome(), new Plains()));
        addManaForWelcome();

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInGraveyard(player2, "Air Elemental");
        harness.assertInGraveyard(player1, "Argivian Welcome");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Only the chosen card gains flash, not another card with the same name")
    void onlyTheChosenCardGainsFlash() {
        GrizzlyBears notChosen = new GrizzlyBears();
        GrizzlyBears chosen = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArgivianWelcome(), notChosen, chosen));
        addManaForWelcome();
        harness.castAndResolveInstant(player1, 0);
        harness.handleCardChosen(player1, 1);

        moveToOpponentsMainPhase();
        addManaForBears();

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.castCreature(player1, 1);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(chosen.getId()));
    }

    @Test
    @DisplayName("The card keeps flash after it returns from the battlefield to its owner's hand")
    void flashPersistsAcrossZoneChanges() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArgivianWelcome(), bears, new Unsummon()));
        addManaForWelcome();
        harness.castAndResolveInstant(player1, 0);
        harness.handleCardChosen(player1, 0);

        moveToOpponentsMainPhase();
        addManaForBears();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        harness.assertInHand(player1, "Grizzly Bears");

        moveToOpponentsMainPhase();
        addManaForBears();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Doesn't resolve, so no card is chosen, when its only target is gone (CR 608.2b)")
    void doesNotResolveWhenItsTargetIsGone() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new ArgivianWelcome(), new Unsummon(), new GrizzlyBears()));
        addManaForWelcome();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, target.getId());
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertInHand(player2, "Air Elemental");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Argivian Welcome");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    private void moveToOpponentsMainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void addManaForBears() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private void addManaForWelcome() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
    }
}
