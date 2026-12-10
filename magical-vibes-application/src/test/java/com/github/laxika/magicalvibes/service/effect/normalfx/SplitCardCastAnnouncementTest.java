package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvokeCalamity;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A split card cast without paying its mana cost announces its kicker after its half and before its targets
 * (CR 601.2b), through {@link SplitCardCastSupport}. No printed split card has a kicker, so Fire // Ice is given one.
 */
@CardUsed({FireIce.class, InvokeCalamity.class, GrizzlyBears.class})
class SplitCardCastAnnouncementTest extends BaseCardTest {

    private static final String ICE = "Ice — Tap target permanent. Draw a card";

    @Test
    @DisplayName("A free split cast offers its kicker after the half and before the target, and is kicked")
    void offersTheKickerAfterTheHalf() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FireIce fireIce = kickedFireIce();
        castFromGraveyardWithInvokeCalamity(fireIce);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.handleListChoice(player1, ICE);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(harness.promptText(player1)).contains("kicker");
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(fireIce.getId());
        assertThat(gd.stack.getLast().isKicked()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A free split cast with its kicker declined isn't kicked and keeps the mana")
    void declinedKickerIsNotKicked() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FireIce fireIce = kickedFireIce();
        castFromGraveyardWithInvokeCalamity(fireIce);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.handleListChoice(player1, ICE);
        harness.handleMayAbilityChosen(player1, false);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack.getLast().isKicked()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    private static FireIce kickedFireIce() {
        FireIce fireIce = new FireIce();
        fireIce.addStaticEffect(new KickerEffect("{1}"));
        return fireIce;
    }

    private void castFromGraveyardWithInvokeCalamity(FireIce fireIce) {
        harness.setGraveyard(player1, List.of(fireIce));
        harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(fireIce.getId()));
        harness.handleMayAbilityChosen(player1, true);
    }
}
