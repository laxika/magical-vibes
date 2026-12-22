package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GreaterWerewolf;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArlinnVoiceOfThePack.class, AvianChangeling.class, GrizzlyBears.class,
        GreaterWerewolf.class, ArlinnsWolf.class, ArcaneAdaptation.class})
class ArlinnVoiceOfThePackTest extends BaseCardTest {

    @Test
    @DisplayName("Wolf and Werewolf creatures you control enter with an additional +1/+1 counter")
    void wolfAndWerewolfCreaturesEnterWithCounters() {
        addReadyArlinn(player1);

        castCreature(new ArlinnsWolf(), "{2}{G}");
        castCreature(new GreaterWerewolf(), "{4}{B}");
        castCreature(new GrizzlyBears(), "{1}{G}");

        assertThat(findPermanent(player1, "Arlinn's Wolf")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanent(player1, "Greater Werewolf")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanent(player1, "Grizzly Bears")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature that is both a Wolf and a Werewolf gets only one counter")
    void creatureMatchingBothSubtypesGetsOneCounter() {
        addReadyArlinn(player1);

        castCreature(new AvianChangeling(), "{2}{W}");

        assertThat(findPermanent(player1, "Avian Changeling")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability creates a green Wolf token that also gets the static counter")
    void minusTwoCreatesWolfTokenWithCounter() {
        Permanent arlinn = addReadyArlinn(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Wolf");
        assertThat(arlinn.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(3);
    }

    @Test
    @DisplayName("The static ability does not affect an opponent's Wolf")
    void opponentWolfDoesNotGetCounter() {
        addReadyArlinn(player1);

        harness.enterBattlefieldAndReturn(player2, new ArlinnsWolf());

        assertThat(findPermanent(player2, "Arlinn's Wolf")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Spending Arlinn's last loyalty still creates a Wolf, but without her counter")
    void lastLoyaltyCreatesWolfWithoutCounter() {
        Permanent arlinn = addReadyArlinn(player1);
        arlinn.setCounterCount(CounterType.LOYALTY, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(arlinn);
        Permanent token = findPermanent(player1, "Wolf");
        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("Arlinn does not add counters to Wolves already on the battlefield")
    void existingWolfDoesNotGetCounter() {
        Permanent wolf = harness.enterBattlefieldAndReturn(player1, new ArlinnsWolf());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new ArlinnVoiceOfThePack(), "{4}{G}{G}");
        harness.passBothPriorities();

        assertThat(wolf.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({ArlinnVoiceOfThePack.class, ArcaneAdaptation.class, GrizzlyBears.class})
    @DisplayName("A creature that another effect makes a Wolf as it enters gets the counter")
    void creatureThatWouldBeWolfOnBattlefieldGetsCounter() {
        addReadyArlinn(player1);
        harness.addToBattlefieldAndReturn(player1, new ArcaneAdaptation()).setChosenSubtype(CardSubtype.WOLF);

        castCreature(new GrizzlyBears(), "{1}{G}");

        assertThat(findPermanent(player1, "Grizzly Bears")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent addReadyArlinn(Player player) {
        Permanent arlinn = harness.addToBattlefieldAndReturn(player, new ArlinnVoiceOfThePack());
        arlinn.setCounterCount(CounterType.LOYALTY, 3);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return arlinn;
    }

    private void castCreature(com.github.laxika.magicalvibes.model.Card card, String manaCost) {
        harness.castFromHand(player1, card, manaCost);
        harness.passBothPriorities();
    }
}
