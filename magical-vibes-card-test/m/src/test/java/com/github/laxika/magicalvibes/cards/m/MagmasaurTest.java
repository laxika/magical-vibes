package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.CanyonWildcat;
import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.l.Lifelink;
import com.github.laxika.magicalvibes.cards.n.NecromancersMagemark;
import com.github.laxika.magicalvibes.cards.s.SpinalGraft;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({Magmasaur.class, CanyonWildcat.class, WindDrake.class, Capsize.class,
        SpinalGraft.class, Lifelink.class})
class MagmasaurTest extends BaseCardTest {

    @Test
    @DisplayName("Magmasaur enters the battlefield with five +1/+1 counters")
    void entersWithFiveCounters() {
        harness.setHand(player1, List.of(new Magmasaur()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent magmasaur = findPermanent(player1, "Magmasaur");
        assertThat(magmasaur.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, magmasaur)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, magmasaur)).isEqualTo(5);
    }

    @Test
    @DisplayName("Removing a +1/+1 counter at upkeep keeps Magmasaur alive and deals no damage")
    void removingCounterKeepsItAlive() {
        Permanent magmasaur = addMagmasaur(player1, 5);
        Permanent wildcat = harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Magmasaur");
        assertThat(magmasaur.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(wildcat.getMarkedDamage()).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Declining sacrifices Magmasaur and blasts each creature without flying and each player")
    void decliningSacrificesAndBlasts() {
        addMagmasaur(player1, 5);
        Permanent ownWildcat = harness.addToBattlefieldAndReturn(player1, new CanyonWildcat());
        harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());
        Permanent windDrake = harness.addToBattlefieldAndReturn(player2, new WindDrake());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Magmasaur");
        harness.assertNotOnBattlefield(player2, "Canyon Wildcat");
        harness.assertOnBattlefield(player2, "Wind Drake");
        assertThat(ownWildcat.getMarkedDamage()).isEqualTo(5);
        assertThat(windDrake.getMarkedDamage()).isZero();
        harness.assertLife(player1, 15);
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Leaving before resolution uses Magmasaur's last known counters for its damage")
    void damageUsesLastKnownCountersAfterLeavingBattlefield() {
        Permanent magmasaur = addMagmasaur(player1, 5);
        Permanent wildcat = harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());
        Permanent windDrake = harness.addToBattlefieldAndReturn(player2, new WindDrake());

        advanceToUpkeep(player1);
        harness.setHand(player1, List.of(new Capsize()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, magmasaur.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Magmasaur");
        assertThat(wildcat.getMarkedDamage()).isEqualTo(5);
        assertThat(windDrake.getMarkedDamage()).isZero();
        harness.assertLife(player1, 15);
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("The damage is only as large as the counters left on Magmasaur")
    void damageScalesWithRemainingCounters() {
        addMagmasaur(player1, 2);
        Permanent wildcat = harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Magmasaur");
        assertThat(wildcat.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("With no +1/+1 counters left Magmasaur is sacrificed without a prompt and deals no damage")
    void noCountersSacrificesWithoutPrompt() {
        Permanent magmasaur = addMagmasaur(player1, 0);
        Permanent graft = harness.addToBattlefieldAndReturn(player1, new SpinalGraft());
        graft.setAttachedTo(magmasaur.getId());
        Permanent wildcat = harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Magmasaur");
        assertThat(wildcat.getMarkedDamage()).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Removing the last counter causes Magmasaur to die without blasting")
    void removingLastCounterDoesNotDealDamage() {
        addMagmasaur(player1, 1);
        Permanent wildcat = harness.addToBattlefieldAndReturn(player2, new CanyonWildcat());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Magmasaur");
        harness.assertInGraveyard(player1, "Magmasaur");
        assertThat(wildcat.getMarkedDamage()).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Magmasaur does not trigger during its opponent's upkeep")
    void doesNotTriggerOnOpponentsUpkeep() {
        Permanent magmasaur = addMagmasaur(player1, 5);

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(magmasaur.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        harness.assertOnBattlefield(player1, "Magmasaur");
    }

    @Test
    @DisplayName("Magmasaur's blast retains lifelink after it is sacrificed")
    void sacrificedMagmasaurRetainsLifelinkForDamage() {
        Permanent magmasaur = addMagmasaur(player1, 5);
        Permanent lifelink = harness.addToBattlefieldAndReturn(player1, new Lifelink());
        lifelink.setAttachedTo(magmasaur.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Magmasaur");
        harness.assertLife(player1, 25);
        harness.assertLife(player2, 15);
    }

    private Permanent addMagmasaur(Player player, int counters) {
        Permanent magmasaur = harness.addToBattlefieldAndReturn(player, new Magmasaur());
        magmasaur.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        return magmasaur;
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, NecromancersMagemark.class})
    @DisplayName("Declining asks for Magmasaur's death replacement before it is sacrificed or deals damage")
    void decliningAsksForTheDeathReplacementBeforeMagmasaurIsSacrificed() {
        Permanent magmasaur = addMagmasaur(player1, 2);
        enchantWithMagemarkAgainstKalitas(magmasaur);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertDeathReplacementAskedWhileMagmasaurStays(magmasaur);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.handleListChoice(player1, MAGEMARK_RETURN);

        assertMagmasaurReturnedToHandWithoutZombie(magmasaur);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, NecromancersMagemark.class})
    @DisplayName("With no +1/+1 counter, asks for Magmasaur's death replacement before it is sacrificed")
    void noCountersAsksForTheDeathReplacementBeforeMagmasaurIsSacrificed() {
        Permanent magmasaur = addMagmasaur(player1, 0);
        enchantWithMagemarkAgainstKalitas(magmasaur);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertDeathReplacementAskedWhileMagmasaurStays(magmasaur);

        harness.handleListChoice(player1, MAGEMARK_RETURN);

        assertMagmasaurReturnedToHandWithoutZombie(magmasaur);
    }

    private static final String MAGEMARK_RETURN = "Return it to its owner's hand (Necromancer's Magemark)";

    private void assertDeathReplacementAskedWhileMagmasaurStays(Permanent creature) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder(MAGEMARK_RETURN, "Kalitas, Traitor of Ghet");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOfSatisfying(ChoiceContext.ZoneMoveChoice.class,
                        choice -> assertThat(choice.subject()).isInstanceOfSatisfying(
                                ChoiceContext.ZoneMoveChoice.Subject.OfPermanent.class,
                                subject -> assertThat(subject.inDepartureBatch()).isTrue()));
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("sacrific")).isEmpty();
    }

    private void assertMagmasaurReturnedToHandWithoutZombie(Permanent creature) {
        assertThat(gd.playerHands.get(player1.getId())).contains(creature.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .doesNotContain("Zombie");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void enchantWithMagemarkAgainstKalitas(Permanent creature) {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        harness.addToBattlefieldAndReturn(player1, new NecromancersMagemark()).setAttachedTo(creature.getId());
    }
}
