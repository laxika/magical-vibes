package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.v.VitalSurge;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeThisTurnEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FlamesOfTheBloodHand.class, VitalSurge.class, ChandraNalaar.class})
class FlamesOfTheBloodHandTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 4 damage to the targeted player and stops only that player gaining life")
    void deals4AndLocksTargetPlayerLifeGain() {
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        // Replacing life gain does not prohibit it: competing replacements must remain applicable.
        assertThat(gqs.canPlayerGainLife(gd, player2.getId())).isTrue();
        assertThat(gqs.canPlayerGainLife(gd, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A life gain spell the targeted player resolves afterwards gains nothing")
    void laterLifeGainByTargetIsIgnored() {
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 16);

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new VitalSurge(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Vital Surge");
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("May target its controller")
    void mayTargetItsController() {
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
        assertThat(gqs.canPlayerGainLife(gd, player1.getId())).isTrue();
        assertThat(gqs.canPlayerGainLife(gd, player2.getId())).isTrue();
    }

    @Test
    @CardUsed(ChandraNalaar.class)
    @DisplayName("Deals 4 damage to a planeswalker and stops its controller gaining life")
    void damagesPlaneswalkerAndLocksItsControllerLifeGain() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, chandra.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(gqs.canPlayerGainLife(gd, player2.getId())).isTrue();
        assertThat(gqs.canPlayerGainLife(gd, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("The damage can't be prevented")
    void damageIsUnpreventable() {
        Prevention.addOnPlayer(gd, PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()), player2.getId());

        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("The life gain lock wears off at end of turn")
    void lockClearedAtEndOfTurn() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player2.getId(),
                new PlayersCantGainLifeThisTurnEffect(), player2.getId(), Duration.UNTIL_END_OF_TURN));

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        assertThat(gd.hasFloatingEffectOnPlayer(player2.getId(), PlayersCantGainLifeThisTurnEffect.class)).isFalse();
        assertThat(gqs.canPlayerGainLife(gd, player2.getId())).isTrue();
    }

    @Test
    @DisplayName("The caster can still gain life after targeting the opponent")
    void unaffectedPlayerStillGainsLife() {
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.castFromHand(player1, new VitalSurge(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 16);
    }

    @Test
    @CardUsed(ChandraNalaar.class)
    @DisplayName("Life gain remains replaced after the targeted planeswalker dies")
    void lifeGainStillReplacedAfterPlaneswalkerDies() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 4);
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, chandra.getId());

        harness.assertInGraveyard(player2, "Chandra Nalaar");
        harness.castFromHand(player2, new VitalSurge(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(ChandraNalaar.class)
    @DisplayName("An absent planeswalker target prevents the entire spell resolving")
    void absentTargetDoesNotReplaceItsControllersLifeGain() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, chandra.getId());
        gd.playerBattlefields.get(player2.getId()).remove(chandra);
        harness.passBothPriorities();

        harness.castFromHand(player2, new VitalSurge(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertLife(player2, 23);
        harness.assertInGraveyard(player1, "Flames of the Blood Hand");
    }
}
