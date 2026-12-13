package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.ArdentMilitia;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArdentMilitia.class, SamutHazoretsChampion.class})
class SamutHazoretsChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Samut itself has haste and can attack the turn it enters")
    void samutHasHaste() {
        Permanent samut = harness.addToBattlefieldAndReturn(player1, new SamutHazoretsChampion());
        samut.setSummoningSick(true);

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThat(samut.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Other creatures you control have haste and can attack while summoning sick")
    void otherCreaturesHaveHaste() {
        harness.addToBattlefield(player1, new SamutHazoretsChampion());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArdentMilitia());
        creature.setSummoningSick(true);

        declareAttackersAndPrepareBlockers(List.of(1));

        assertThat(creature.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Opponents' creatures do not gain haste")
    void opponentCreaturesDoNotHaveHaste() {
        harness.addToBattlefield(player1, new SamutHazoretsChampion());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new ArdentMilitia());

        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Haste grant ends when Samut leaves the battlefield")
    void hasteEndsWhenSamutLeaves() {
        Permanent samut = harness.addToBattlefieldAndReturn(player1, new SamutHazoretsChampion());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArdentMilitia());
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(samut);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
    }
}
