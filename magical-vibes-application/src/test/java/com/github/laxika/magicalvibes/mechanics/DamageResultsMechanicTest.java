package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AlliesAtLast;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.ObNixilisCaptiveKingpin;
import com.github.laxika.magicalvibes.cards.r.RakdosCharm;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TyphoidRats;
import com.github.laxika.magicalvibes.cards.w.WolverineFierceFighter;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What damage results in (CR 120.3) when several sources deal it to one player or permanent at once: it is one damage
 * event (CR 120.4d), while each source keeps its own results.
 */
@CardUsed({AlliesAtLast.class, ColossalDreadmaw.class, GrizzlyBears.class, ObNixilisCaptiveKingpin.class,
        RakdosCharm.class, ToralfGodOfFury.class, TyphoidRats.class, WolverineFierceFighter.class})
class DamageResultsMechanicTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures that each deal a player 1 damage at once make that player lose life once")
    void damageAtOnceIsOneLossOfLife() {
        Permanent obNixilis = harness.addToBattlefieldAndReturn(player1, new ObNixilisCaptiveKingpin());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new RakdosCharm()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(obNixilis.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("With one deathtouch source among several, all the damage but 1 is excess damage")
    void excessDamageWithOneDeathtouchSource() {
        harness.addToBattlefield(player1, new ToralfGodOfFury());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        bearsAndRatsDamage(victim);

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A creature that heals when it is dealt damage keeps all the damage dealt to it at once")
    void healingKeepsTheDamageDealtAtOnce() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player2, new WolverineFierceFighter());
        wolverine.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        wolverine.setCounterCount(CounterType.INDESTRUCTIBLE, 1);
        wolverine.setMarkedDamage(4);

        bearsAndRatsDamage(wolverine);

        assertThat(wolverine.getMarkedDamage()).isEqualTo(3);
    }

    /** A 2/2 and a 1/1 with deathtouch deal damage equal to their power to {@code victim} at once. */
    private void bearsAndRatsDamage(Permanent victim) {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent rats = harness.addToBattlefieldAndReturn(player1, new TyphoidRats());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bears.getId(), rats.getId()));
        harness.passBothPriorities();
    }
}
