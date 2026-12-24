package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.c.ChandraNovicePyromancer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameStatus;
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

@CardUsed({AgonizingSyphon.class, GreenwoodSentinel.class, Forest.class, ChandraNovicePyromancer.class})
class AgonizingSyphonTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 3 damage to target player and its controller gains 3 life")
    void dealsDamageToTargetPlayerAndGainsLife() {
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Deals 3 damage to target creature and its controller gains 3 life")
    void dealsDamageToTargetCreatureAndGainsLife() {
        Permanent sentinel = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        harness.setLife(player1, 15);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, sentinel.getId());

        harness.assertNotOnBattlefield(player2, "Greenwood Sentinel");
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        UUID forestId = harness.getPermanentId(player2, "Forest");
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, forestId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature, planeswalker, battle, or player");
    }

    @Test
    @DisplayName("Gains no life when the target creature has left the battlefield before resolution")
    void fizzlesWithoutLifeGainWhenTargetCreatureLeavesBeforeResolution() {
        Permanent sentinel = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        harness.setLife(player1, 15);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, sentinel.getId());
        gd.playerBattlefields.get(player2.getId()).remove(sentinel);
        gd.playerGraveyards.get(player2.getId()).add(sentinel.getCard());
        harness.passBothPriorities();

        harness.assertLife(player1, 15);
    }

    @Test
    @DisplayName("Removes 3 loyalty from target planeswalker and its controller gains 3 life")
    void dealsDamageToPlaneswalkerAndGainsLife() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNovicePyromancer());
        chandra.setCounterCount(CounterType.LOYALTY, 5);
        harness.setLife(player1, 15);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, chandra.getId());

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Can target its own controller, who ends at the same life total")
    void canTargetController() {
        harness.setLife(player1, 15);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A controller at 3 life who targets themself gains the life before they could lose the game")
    void controllerSurvivesLethalDamageToSelf() {
        harness.setLife(player1, 3);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        harness.assertLife(player1, 3);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Gains the full 3 life even when all of the damage is prevented")
    void gainsFullLifeEvenWhenAllDamageIsPrevented() {
        Permanent sentinel = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        Prevention.add(gd, PreventDamageEffect.to(Subjects.allCreatures()));
        harness.setLife(player1, 15);
        harness.setHand(player1, List.of(new AgonizingSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, sentinel.getId());

        harness.assertOnBattlefield(player2, "Greenwood Sentinel");
        assertThat(sentinel.getMarkedDamage()).isZero();
        harness.assertLife(player1, 18);
    }
}
