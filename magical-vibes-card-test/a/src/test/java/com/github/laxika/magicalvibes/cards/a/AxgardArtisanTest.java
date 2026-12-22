package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Battlegrowth;
import com.github.laxika.magicalvibes.cards.b.BondBeetle;
import com.github.laxika.magicalvibes.cards.d.Demystify;
import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.cards.s.StasisField;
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

@CardUsed({AxgardArtisan.class, Battlegrowth.class, BondBeetle.class, Demystify.class,
        RenataCalledToTheHunt.class, StasisField.class})
class AxgardArtisanTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Treasure when a +1/+1 counter is put on it")
    void createsTreasureWhenCounterIsPutOnIt() {
        Permanent artisan = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        harness.setHand(player1, List.of(new BondBeetle()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        castBondBeetle(artisan);

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("Creates only one Treasure in a turn and triggers again on the following turn")
    void createsOnlyOneTreasurePerTurnAndTriggersAgainOnTheFollowingTurn() {
        Permanent artisan = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        harness.setHand(player1, List.of(new BondBeetle(), new BondBeetle()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        castBondBeetle(artisan);
        castBondBeetle(artisan);

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new BondBeetle()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 1);
        castBondBeetle(artisan);

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(findPermanents(player1, "Treasure")).hasSize(2);
    }

    @Test
    @DisplayName("Creates no Treasure for the turn's second counter placement when it had no abilities for the first")
    void secondPlacementDoesNotTriggerAfterAbilityReturns() {
        Permanent artisan = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new StasisField());
        aura.setAttachedTo(artisan.getId());
        harness.setHand(player1, List.of(new Battlegrowth(), new Demystify(), new Battlegrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, artisan.getId());

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
        assertThat(gd.stack).isEmpty();

        harness.castAndResolveInstant(player1, 0, aura.getId());
        harness.assertNotOnBattlefield(player2, "Stasis Field");

        harness.castAndResolveInstant(player1, 0, artisan.getId());

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("Entering with a +1/+1 counter creates a Treasure and is the first placement of the turn")
    void enteringWithCounterIsTheFirstPlacement() {
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.setHand(player1, List.of(new AxgardArtisan(), new Battlegrowth()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        Permanent artisan = findPermanent(player1, "Axgard Artisan");
        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);

        harness.castAndResolveInstant(player1, 0, artisan.getId());

        assertThat(artisan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("A counter put on it by an opponent creates a Treasure for its controller")
    void opponentsCounterCreatesTreasureForController() {
        Permanent artisan = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Battlegrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, artisan.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(findPermanents(player2, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("Each Artisan triggers only for its own first counters")
    void eachArtisanTriggersForItsOwnCounters() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AxgardArtisan());
        harness.setHand(player1, List.of(new Battlegrowth(), new Battlegrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveInstant(player1, 0, first.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);

        harness.castAndResolveInstant(player1, 0, second.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Treasure")).hasSize(2);
    }

    private void castBondBeetle(Permanent target) {
        harness.castCreature(player1, 0, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
