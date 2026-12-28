package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArekFalseGoldwarden.class, GrizzlyBears.class})
class ArekFalseGoldwardenTest extends BaseCardTest {

    @Test
    void anotherCreatureYouControlIntensifiesArek() {
        Permanent arek = addCreatureReady(player1, new ArekFalseGoldwarden());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(arek.getCard().getId(), 0)).isEqualTo(1);
    }

    @Test
    void enteringArekDoesNotIntensifyItself() {
        ArekFalseGoldwarden arek = new ArekFalseGoldwarden();
        harness.castFromHand(player1, arek, "{W}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Arek, False Goldwarden");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.cardIntensities.getOrDefault(arek.getId(), 0)).isZero();
    }

    @Test
    void opponentsCreatureDoesNotIntensifyArek() {
        Permanent arek = addCreatureReady(player2, new ArekFalseGoldwarden());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.cardIntensities.getOrDefault(arek.getCard().getId(), 0)).isZero();
    }

    @Test
    void triggerIntensifiesOwnedCopiesInOtherZonesButNotOpponentsCopies() {
        Permanent arek = addCreatureReady(player1, new ArekFalseGoldwarden());
        ArekFalseGoldwarden inHand = new ArekFalseGoldwarden();
        ArekFalseGoldwarden inLibrary = new ArekFalseGoldwarden();
        ArekFalseGoldwarden inGraveyard = new ArekFalseGoldwarden();
        ArekFalseGoldwarden opponentsCopy = new ArekFalseGoldwarden();
        harness.setLibrary(player1, List.of(inLibrary));
        harness.setGraveyard(player1, List.of(inGraveyard));
        harness.setHand(player2, List.of(opponentsCopy));
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.setHand(player1, List.of(inHand));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(arek.getCard().getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(inHand.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(inLibrary.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(inGraveyard.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(opponentsCopy.getId(), 0)).isZero();
    }

    @Test
    void zeroIntensityStillPaysSacrificeCostWithoutChangingLife() {
        addCreatureReady(player1, new ArekFalseGoldwarden());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.assertNotOnBattlefield(player1, "Arek, False Goldwarden");
        harness.assertInGraveyard(player1, "Arek, False Goldwarden");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    void sacrificeAbilityDrainsOpponentByArekIntensity() {
        Permanent arek = addCreatureReady(player1, new ArekFalseGoldwarden());
        gd.intensifyCard(arek.getCard(), 3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 17);
        harness.assertInGraveyard(player1, "Arek, False Goldwarden");
    }

    @Test
    void sacrificeAbilityCannotTargetItsController() {
        addCreatureReady(player1, new ArekFalseGoldwarden());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("A trigger still on the stack intensifies Arek in the graveyard after the drain has used the old intensity")
    void pendingTriggerIntensifiesArekAfterItIsSacrificed() {
        Permanent arek = addCreatureReady(player1, new ArekFalseGoldwarden());
        gd.intensifyCard(arek.getCard(), 2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
        assertThat(gd.cardIntensities.getOrDefault(arek.getCard().getId(), 0)).isEqualTo(2);

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arek, False Goldwarden");
        assertThat(gd.cardIntensities.getOrDefault(arek.getCard().getId(), 0)).isEqualTo(3);
    }

    @Test
    @DisplayName("A stolen Arek intensifies the copies its controller owns, not itself or its owner's copies")
    void stolenArekIntensifiesOnlyCardsItsControllerOwns() {
        ArekFalseGoldwarden stolenCard = new ArekFalseGoldwarden();
        stolenCard.setOwnerId(player2.getId());
        Permanent stolenArek = addCreatureReady(player1, stolenCard);
        setOwnerAndController(stolenArek, player2, player1);
        ArekFalseGoldwarden controllersCopy = new ArekFalseGoldwarden();
        ArekFalseGoldwarden ownersCopy = new ArekFalseGoldwarden();
        harness.setGraveyard(player1, List.of(controllersCopy));
        harness.setGraveyard(player2, List.of(ownersCopy));

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(controllersCopy.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(stolenCard.getId(), 0)).isZero();
        assertThat(gd.cardIntensities.getOrDefault(ownersCopy.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("The trigger intensifies an owned copy in exile but not a card with another name")
    void triggerIntensifiesExiledCopyButNotOtherNames() {
        addCreatureReady(player1, new ArekFalseGoldwarden());
        ArekFalseGoldwarden exiled = new ArekFalseGoldwarden();
        harness.setExile(player1, List.of(exiled));
        GrizzlyBears bears = new GrizzlyBears();

        harness.castFromHand(player1, bears, "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(exiled.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(bears.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("The ability can't be activated while Arek is summoning sick, and Arek isn't sacrificed")
    void abilityCannotBeActivatedWhileSummoningSick() {
        addCreatureReady(player1, new ArekFalseGoldwarden()).setSummoningSick(true);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        harness.assertOnBattlefield(player1, "Arek, False Goldwarden");
    }
}
