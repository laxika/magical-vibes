package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LivingWall;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Tunnel.class, LivingWall.class, GrizzlyBears.class})
class TunnelTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys target Wall")
    void destroysWall() {
        harness.addToBattlefield(player2, new LivingWall());
        harness.setHand(player1, List.of(new Tunnel()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Living Wall");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Living Wall");
        harness.assertInGraveyard(player2, "Living Wall");
    }

    @Test
    @DisplayName("Destroyed Wall cannot be regenerated")
    void wallCannotBeRegenerated() {
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new LivingWall());
        WaitingEffects.addRegenerationShields(gd, wall.getId(), 1);
        harness.setHand(player1, List.of(new Tunnel()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Living Wall");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Living Wall");
        harness.assertInGraveyard(player2, "Living Wall");
    }

    @Test
    @DisplayName("Cannot target a non-Wall creature")
    void cannotTargetNonWall() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Tunnel()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");

        assertThatThrownBy(() -> harness.castInstant(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can destroy a Wall controlled by the caster")
    void destroysOwnWall() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new LivingWall());
        harness.setHand(player1, List.of(new Tunnel()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, wall.getId());

        harness.assertNotOnBattlefield(player1, "Living Wall");
        harness.assertInGraveyard(player1, "Living Wall");
    }

    @Test
    @DisplayName("Bypasses regeneration activated in response")
    void bypassesRegenerationInResponse() {
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new LivingWall());
        harness.setHand(player1, List.of(new Tunnel()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, wall.getId());
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Living Wall");
        harness.assertInGraveyard(player2, "Living Wall");
    }
}
