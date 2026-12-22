package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AshcloudPhoenix.class, Humility.class})
class AshcloudPhoenixTest extends BaseCardTest {

    @Test
    @DisplayName("Turning it face up for its morph cost deals 2 damage to each player")
    void turningFaceUpDealsTwoDamageToEachPlayer() {
        harness.setHand(player1, List.of(new AshcloudPhoenix()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent phoenix = findPermanent(player1, "Ashcloud Phoenix");
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(phoenix));
        harness.passBothPriorities();

        assertThat(phoenix.isFaceDown()).isFalse();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("When it dies, it returns to the battlefield face down")
    void deathReturnsItToTheBattlefieldFaceDown() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(gqs.getEffectiveToughness(gd, phoenix));
        harness.runStateBasedActions();
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Ashcloud Phoenix");
        assertThat(returned.isFaceDown()).isTrue();
        assertThat(returned.getCard().getId()).isEqualTo(phoenix.getCard().getId());
        harness.assertNotInGraveyard(player1, "Ashcloud Phoenix");
    }

    @Test
    @DisplayName("It stays in the graveyard when it dies face down")
    void faceDownPhoenixDoesNotHaveItsDeathAbility() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setFaceDown(2, 2, java.util.Set.of(com.github.laxika.magicalvibes.model.CardType.CREATURE));
        phoenix.setMarkedDamage(2);
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Ashcloud Phoenix");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("After returning face down it can be turned face up, and returns again when it dies again")
    void returnedPhoenixCanTurnFaceUpAndReturnAgainAfterAnotherDeath() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Ashcloud Phoenix");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(returned));

        assertThat(returned.isFaceDown()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);

        returned.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        Permanent returnedAgain = findPermanent(player1, "Ashcloud Phoenix");
        assertThat(returnedAgain.isFaceDown()).isTrue();
        assertThat(returnedAgain.getId()).isNotEqualTo(returned.getId());
        harness.assertNotInGraveyard(player1, "Ashcloud Phoenix");
    }

    @Test
    @DisplayName("It doesn't return if it left the graveyard before the ability resolves")
    void deathAbilityDoesNotReturnCardRemovedFromGraveyardBeforeResolution() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Ashcloud Phoenix");

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(phoenix.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Ashcloud Phoenix");
    }

    @Test
    @DisplayName("A Phoenix owned by an opponent returns under the control of the player who controlled it")
    void stolenPhoenixReturnsUnderItsControllerRatherThanItsOwner() {
        AshcloudPhoenix card = new AshcloudPhoenix();
        card.setOwnerId(player2.getId());
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, card);
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();

        harness.assertInGraveyard(player2, "Ashcloud Phoenix");
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Ashcloud Phoenix");
        assertThat(returned.isFaceDown()).isTrue();
        assertThat(returned.getCard().getId()).isEqualTo(card.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertNotInGraveyard(player2, "Ashcloud Phoenix");
    }

    @Test
    @DisplayName("It returns as a 2/2 without flying and deals no damage by returning")
    void returnedPhoenixIsAVanillaTwoTwo() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        resolveAllTriggers();

        Permanent returned = findPermanent(player1, "Ashcloud Phoenix");
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("It doesn't return if it left the graveyard and came back before the ability resolves")
    void doesNotReturnAfterLeavingAndReenteringTheGraveyard() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        gd.markGraveyardExit(phoenix.getCard().getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Ashcloud Phoenix");
        harness.assertInGraveyard(player1, "Ashcloud Phoenix");
    }

    @Test
    @DisplayName("Dying with the turned-face-up ability on the stack, it returns face down and still deals its damage")
    void damageAbilityResolvesAfterThePhoenixDied() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        resolveAllTriggers();
        Permanent returned = findPermanent(player1, "Ashcloud Phoenix");
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(returned));

        returned.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Ashcloud Phoenix").isFaceDown()).isTrue();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("It stays in the graveyard when it dies while Humility removes its abilities")
    void doesNotReturnWhenItDiedWithoutAbilities() {
        harness.addToBattlefield(player2, new Humility());
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new AshcloudPhoenix());
        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Ashcloud Phoenix");
        harness.assertInGraveyard(player1, "Ashcloud Phoenix");
    }
}
