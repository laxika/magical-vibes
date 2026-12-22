package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CaughtInTheBrights;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AethergeodeMiner.class, CaughtInTheBrights.class, Shock.class})
class AethergeodeMinerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking gives its controller two energy counters")
    void getsTwoEnergyCountersWhenItAttacks() {
        addCreatureReady(player1, new AethergeodeMiner());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Paying two energy exiles it and returns it as a new permanent")
    void paysTwoEnergyToExileAndReturnIt() {
        Permanent miner = addCreatureReady(player1, new AethergeodeMiner());
        UUID oldId = miner.getId();
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Aethergeode Miner");
        assertThat(returned.getId()).isNotEqualTo(oldId);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("The ability can't be activated without energy")
    void cannotActivateWithoutTwoEnergyCounters() {
        addCreatureReady(player1, new AethergeodeMiner());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Energy is paid on activation, and a tapped Miner returns untapped and summoning sick")
    void paysEnergyBeforeResolutionAndReturnsUntappedAsANewCreature() {
        Permanent miner = addCreatureReady(player1, new AethergeodeMiner());
        miner.tap();
        gd.playerEnergyCounters.put(player1.getId(), 3);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(findPermanent(player1, "Aethergeode Miner").getId()).isEqualTo(miner.getId());
        assertThat(miner.isTapped()).isTrue();

        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Aethergeode Miner");
        assertThat(returned.getId()).isNotEqualTo(miner.getId());
        assertThat(returned.isTapped()).isFalse();
        assertThat(returned.isSummoningSick()).isTrue();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability can't be activated with only one energy counter, which is kept")
    void cannotActivateWithOnlyOneEnergyCounter() {
        addCreatureReady(player1, new AethergeodeMiner());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A Miner controlled by another player returns under its owner's control")
    void returnsToItsOwnerRatherThanItsController() {
        AethergeodeMiner card = new AethergeodeMiner();
        card.setOwnerId(player2.getId());
        Permanent miner = addCreatureReady(player1, card);
        gd.stolenCreatures.put(miner.getId(), player2.getId());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aethergeode Miner");
        assertThat(findPermanent(player2, "Aethergeode Miner").getId()).isNotEqualTo(miner.getId());
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("An earlier activation doesn't exile the new permanent returned by a later one")
    void earlierActivationCannotFlickerTheNewPermanent() {
        addCreatureReady(player1, new AethergeodeMiner());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();

        harness.passBothPriorities();
        UUID returnedId = findPermanent(player1, "Aethergeode Miner").getId();
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Aethergeode Miner").getId()).isEqualTo(returnedId);
        assertThat(countPermanents(player1, "Aethergeode Miner")).isEqualTo(1);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Exiled in response to its own attack trigger, it leaves combat and the trigger still gives two energy")
    void leavesCombatWhenFlickeredInResponseToItsAttackTrigger() {
        Permanent miner = addCreatureReady(player1, new AethergeodeMiner());
        gd.playerEnergyCounters.put(player1.getId(), 2);
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Aethergeode Miner");
        assertThat(returned.getId()).isNotEqualTo(miner.getId());
        assertThat(returned.isAttacking()).isFalse();
        assertThat(returned.isTapped()).isFalse();

        resolveAllTriggers();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);

        resolveCombat();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("It returns without its +1/+1 counters, and an Aura attached to it goes to its owner's graveyard")
    void losesCountersAndAurasWhenItReturns() {
        Permanent miner = addCreatureReady(player1, new AethergeodeMiner());
        miner.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new CaughtInTheBrights());
        aura.setAttachedTo(miner.getId());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Aethergeode Miner");
        assertThat(returned.getId()).isNotEqualTo(miner.getId());
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertNotOnBattlefield(player2, "Caught in the Brights");
        harness.assertInGraveyard(player2, "Caught in the Brights");
    }

    @Test
    @DisplayName("If it dies before the ability resolves, it stays in the graveyard and the energy stays spent")
    void staysInGraveyardWhenItDiesInResponse() {
        Permanent miner = addCreatureReady(player1, new AethergeodeMiner());
        gd.playerEnergyCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.castInstant(player1, 0, miner.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Aethergeode Miner");
        harness.assertInGraveyard(player1, "Aethergeode Miner");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("The ability can be activated while it is summoning sick")
    void canActivateWhileSummoningSick() {
        Permanent miner = harness.addToBattlefieldAndReturn(player1, new AethergeodeMiner());
        miner.setSummoningSick(true);
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Aethergeode Miner").getId()).isNotEqualTo(miner.getId());
    }
}
