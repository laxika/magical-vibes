package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.UmezawasJitte;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({IcyReception.class, GrizzlyBears.class, Shock.class, UmezawasJitte.class})
class IcyReceptionTest extends BaseCardTest {

    @Test
    @DisplayName("Counter mode counters a creature spell whose controller doesn't pay {3}")
    void countersCreatureSpellWhenNotPaid() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        giveIcyReception();

        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Counter mode doesn't counter the spell when its controller pays {3}")
    void spellResolvesWhenPaid() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.addMana(player1, ManaColor.WHITE, 3);
        giveIcyReception();

        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Counter mode can target a legendary noncreature spell")
    void countersLegendaryNoncreatureSpell() {
        UmezawasJitte jitte = new UmezawasJitte();
        harness.castFromHand(player1, jitte, "{2}");
        giveIcyReception();

        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, jitte.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Umezawa's Jitte");
    }

    @Test
    @DisplayName("Counter mode can't target a nonlegendary noncreature spell")
    void cannotTargetNonlegendaryNoncreatureSpell() {
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.setHand(player2, List.of(new IcyReception()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, 0, shock.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Debuff mode gives target creature -5/-0 until end of turn")
    void debuffsTargetCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        giveIcyReception();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player2, 0, 1, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(-3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Debuff mode can't target a noncreature permanent")
    void debuffRejectsNoncreature() {
        Permanent jitte = harness.addToBattlefieldAndReturn(player1, new UmezawasJitte());
        giveIcyReception();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, 1, jitte.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void giveIcyReception() {
        harness.setHand(player2, List.of(new IcyReception()));
        harness.addMana(player2, ManaColor.BLUE, 2);
    }
}
