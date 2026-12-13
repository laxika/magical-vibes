package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BarkformHarvester;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TomikIzzetSparkmage.class, BarkformHarvester.class, GiantSpider.class, LightningStrike.class})
class TomikIzzetSparkmageTest extends BaseCardTest {

    private void castStrikeAt(UUID targetId) {
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, targetId);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Noncombat damage to an opponent is increased by 1")
    void boostsNoncombatDamageToOpponent() {
        harness.addToBattlefield(player1, new TomikIzzetSparkmage());

        castStrikeAt(player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Noncombat damage to a permanent an opponent controls is increased by 1")
    void boostsNoncombatDamageToOpponentPermanent() {
        harness.addToBattlefield(player1, new TomikIzzetSparkmage());
        Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());

        castStrikeAt(spider.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(spider);
    }

    @Test
    @DisplayName("Noncombat damage to you is not increased")
    void doesNotBoostDamageToController() {
        harness.addToBattlefield(player1, new TomikIzzetSparkmage());

        castStrikeAt(player1.getId());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Combat damage is not increased")
    void doesNotBoostCombatDamage() {
        harness.addToBattlefield(player1, new TomikIzzetSparkmage());
        Permanent attacker = addCreatureReady(player1, new BarkformHarvester());

        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }
}
