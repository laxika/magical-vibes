package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdornedCrocodile.class, GrizzlyBears.class, Mountain.class})
class AdornedCrocodileTest extends BaseCardTest {

    @Test
    @DisplayName("When Adorned Crocodile dies, it creates a 2/2 black Zombie Druid")
    void createsZombieDruidWhenItDies() {
        Permanent crocodile = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, crocodile));
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Zombie Druid");
        assertThat(token.getCard().getPower()).isEqualTo(2);
        assertThat(token.getCard().getToughness()).isEqualTo(2);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.ZOMBIE, CardSubtype.DRUID);
    }

    @Test
    @DisplayName("Renew puts one +1/+1 counter on target creature and exiles Adorned Crocodile")
    void renewPutsCounterAndExilesSource() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        readyRenew();

        harness.activateGraveyardAbility(player1, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Adorned Crocodile");
    }

    @Test
    @DisplayName("Renew requires a creature target")
    void renewRequiresCreatureTarget() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Mountain());
        readyRenew();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Renew can only be activated as a sorcery")
    void renewIsSorcerySpeedOnly() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AdornedCrocodile()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The player who controlled Adorned Crocodile gets the token, and the card goes to its owner's graveyard")
    void lastControllerCreatesTokenWhenOwnedByOpponent() {
        AdornedCrocodile card = new AdornedCrocodile();
        card.setOwnerId(player1.getId());
        Permanent crocodile = harness.addToBattlefieldAndReturn(player2, card);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, crocodile));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Adorned Crocodile");
        assertThat(countPermanents(player2, "Zombie Druid")).isEqualTo(1);
        assertThat(countPermanents(player1, "Zombie Druid")).isZero();
    }

    @Test
    @DisplayName("After Adorned Crocodile dies, its renew ability can target the Zombie Druid it created")
    void renewCanTargetTokenCreatedByItsOwnDeath() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent crocodile = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, crocodile));
        harness.passBothPriorities();
        Permanent token = findPermanent(player1, "Zombie Druid");

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateGraveyardAbility(player1, 0, token.getId());
        harness.passBothPriorities();

        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Adorned Crocodile");
        assertThat(countPermanents(player1, "Zombie Druid")).isEqualTo(1);
    }

    @Test
    @DisplayName("Renew can target an opponent's creature and exiles Adorned Crocodile as the cost is paid")
    void renewCanTargetOpponentsCreatureAndPaysExileCostImmediately() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AdornedCrocodile());
        readyRenew();
        var source = gd.playerGraveyards.get(player1.getId()).getFirst();

        harness.activateGraveyardAbility(player1, 0, target.getId());

        harness.assertNotInGraveyard(player1, "Adorned Crocodile");
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(source.getId()));
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Zombie Druid")).isZero();
    }

    @Test
    @DisplayName("Renew can't be activated during its controller's upkeep")
    void renewCannotBeActivatedOutsideMainPhase() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        readyRenew();
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Adorned Crocodile");
    }

    @Test
    @DisplayName("Renew can't be activated while another ability is on the stack")
    void renewCannotBeActivatedWithNonemptyStack() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        harness.setGraveyard(player1, List.of(new AdornedCrocodile(), new AdornedCrocodile()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateGraveyardAbility(player1, 0, target.getId());

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        harness.passBothPriorities();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Renew can't be paid for with red mana")
    void renewRequiresBlackMana() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        harness.setGraveyard(player1, List.of(new AdornedCrocodile()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Adorned Crocodile");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Adorned Crocodile stays exiled when the target of renew leaves the battlefield before resolution")
    void renewDoesNotRefundCostWhenTargetLeavesBattlefield() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        readyRenew();
        var source = gd.playerGraveyards.get(player1.getId()).getFirst();
        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToExile(gd, target));
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(source.getId()));
        harness.assertNotInGraveyard(player1, "Adorned Crocodile");
        assertThat(countPermanents(player1, "Zombie Druid")).isZero();
    }

    @Test
    @DisplayName("Exiling Adorned Crocodile from the battlefield creates no token")
    void exileFromBattlefieldDoesNotTriggerDeathAbility() {
        Permanent crocodile = harness.addToBattlefieldAndReturn(player1, new AdornedCrocodile());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToExile(gd, crocodile));

        assertThat(gd.stack).isEmpty();
        assertThat(countPermanents(player1, "Zombie Druid")).isZero();
    }

    private void readyRenew() {
        harness.setGraveyard(player1, List.of(new AdornedCrocodile()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 1);
    }

}
