package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SemesterForeseerPeerReview.class, GrizzlyBears.class})
class SemesterForeseerPeerReviewTest extends BaseCardTest {

    @Test
    @DisplayName("Enters prepared and surveils 1 on entering")
    void entersPreparedAndSurveils() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent foreseer = castForeseer();

        assertThat(foreseer.isPrepared()).isTrue();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting("name").contains("Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Peer Review creates a 2/2 Cadet token, surveils 1, and unprepares the Foreseer")
    void peerReviewCreatesCadetAndSurveils() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent foreseer = castForeseer();
        harness.handleMayAbilityChosen(player1, false);

        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castFromExile(player1, foreseer.getPreparedSpellCardId());
        assertThat(foreseer.isPrepared()).isFalse();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(cadet.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting("name").contains("Grizzly Bears");
    }

    private Permanent castForeseer() {
        harness.setHand(player1, List.of(new SemesterForeseerPeerReview()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Semester Foreseer");
    }
}
