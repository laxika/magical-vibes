package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.a.ArvadTheCursed;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KarnsTemporalSundering;
import com.github.laxika.magicalvibes.cards.r.RepulsiveMutation;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Each instance of the word "target" on a spell takes only what its own text allows (CR 601.2c). */
@CardUsed({ArvadTheCursed.class, GrizzlyBears.class, KarnsTemporalSundering.class,
        RepulsiveMutation.class})
@DisplayName("What a spell with several targets offers for the one no filter describes")
class UnfilteredTargetSlotTest extends BeginCastMessageTestBase {

    private Permanent bears;
    private KarnsTemporalSundering sundering;

    @BeforeEach
    void castable() {
        harness.addToBattlefield(player1, new ArvadTheCursed());
        bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        sundering = new KarnsTemporalSundering();
        harness.setHand(player1, List.of(sundering));
        harness.addMana(player1, ManaColor.BLUE, 6);
    }

    private ValidTargetsResponse targetsAfter(UUID... chosen) {
        return harness.getValidTargetService().computeValidTargetsForSpell(gd, sundering, player1.getId(),
                List.of(chosen), null, null);
    }

    @Test
    @DisplayName("\"Target player\" offers the players and no creature, and the next target only permanents")
    void targetPlayerOffersNoCreature() throws Exception {
        click(player1, 0);

        assertNoError();
        PendingInteraction.PermanentChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(asked.validPermanentIds()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
        assertThat(targetsAfter().validPlayerIds()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
        assertThat(targetsAfter().validPermanentIds()).isEmpty();
        assertThat(targetsAfter(player1.getId()).validPermanentIds()).contains(bears.getId());
        assertThat(targetsAfter(player1.getId()).validPlayerIds()).isEmpty();
    }

    @Test
    @DisplayName("\"Target player\" refuses a creature")
    void targetPlayerRefusesACreature() {
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sundering);
    }

    @Test
    @DisplayName("A second target that is a spell offers no creature, though the first target is one")
    void targetSpellOffersNoCreature() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        ValidTargetsResponse second = harness.getValidTargetService().computeValidTargetsForSpell(gd,
                new RepulsiveMutation(), player1.getId(), List.of(own.getId()), 0, null);

        assertThat(second.validPermanentIds()).isEmpty();
    }
}
