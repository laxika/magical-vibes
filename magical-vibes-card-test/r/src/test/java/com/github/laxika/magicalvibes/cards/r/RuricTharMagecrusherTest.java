package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RuricTharMagecrusher.class, Shock.class, Cancel.class, RabidBite.class, GreenwoodSentinel.class})
class RuricTharMagecrusherTest extends BaseCardTest {

    private static final String NAME = "Ruric Thar, Magecrusher";

    @Test
    @DisplayName("Can't be countered")
    void cantBeCountered() {
        RuricTharMagecrusher ruric = new RuricTharMagecrusher();
        harness.setHand(player1, List.of(ruric));
        harness.addMana(player1, ManaColor.GREEN, 7);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, ruric.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, NAME);
        harness.assertInGraveyard(player2, "Cancel");
    }

    @Test
    @DisplayName("Has hexproof before it has dealt combat damage")
    void hasHexproofBeforeCombatDamage() {
        Permanent ruric = addCreatureReady(player1, new RuricTharMagecrusher());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, ruric.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
    }

    @Test
    @DisplayName("Loses hexproof after dealing combat damage")
    void losesHexproofAfterCombatDamage() {
        Permanent ruric = addCreatureReady(player1, new RuricTharMagecrusher());

        declareAttackers(player1, List.of(0));
        resolveCombat(player1);

        assertThat(gqs.hasKeyword(gd, ruric, Keyword.HEXPROOF)).isFalse();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, ruric.getId());

        assertThat(ruric.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Dealing noncombat damage does not remove hexproof")
    void keepsHexproofAfterNoncombatDamage() {
        Permanent ruric = addCreatureReady(player1, new RuricTharMagecrusher());
        Permanent sentinel = addCreatureReady(player2, new GreenwoodSentinel());
        harness.setHand(player1, List.of(new RabidBite()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, List.of(ruric.getId(), sentinel.getId()));

        harness.assertInGraveyard(player2, "Greenwood Sentinel");
        assertThat(gqs.hasKeyword(gd, ruric, Keyword.HEXPROOF)).isTrue();
    }
}
