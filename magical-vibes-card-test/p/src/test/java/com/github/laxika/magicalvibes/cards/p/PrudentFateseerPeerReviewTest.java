package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PrudentFateseerPeerReview.class, GrizzlyBears.class, Opt.class})
class PrudentFateseerPeerReviewTest extends BaseCardTest {

    @Test
    @DisplayName("Prudent Fateseer enters prepared")
    void entersPrepared() {
        Permanent fateseer = castFateseer();

        assertThat(fateseer.isPrepared()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Scrying gives creatures you control +1/+0 until end of turn, opponents' creatures unaffected")
    void scryPumpsOwnCreaturesUntilEndOfTurn() {
        Permanent fateseer = castFateseer();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        castOptAndScry();

        assertThat(gqs.getEffectivePower(gd, fateseer)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, fateseer)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opposingBears)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.getEffectivePower(gd, fateseer)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("The ability triggers only once each turn")
    void triggersOnlyOnceEachTurn() {
        Permanent fateseer = castFateseer();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        castOptAndScry();
        castOptAndScry();

        assertThat(gqs.getEffectivePower(gd, fateseer)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Peer Review's surveil triggers the pump, which also reaches the new Cadet")
    void peerReviewSurveilTriggersPump() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent fateseer = castFateseer();

        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromExile(player1, fateseer.getPreparedSpellCardId());
        assertThat(fateseer.isPrepared()).isFalse();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, fateseer)).isEqualTo(2);
    }

    private void castOptAndScry() {
        harness.castFromHand(player1, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();
    }

    private Permanent castFateseer() {
        harness.setHand(player1, List.of(new PrudentFateseerPeerReview()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Prudent Fateseer");
    }
}
