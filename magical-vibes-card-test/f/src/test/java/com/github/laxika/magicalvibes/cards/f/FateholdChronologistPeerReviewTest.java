package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FateholdChronologistPeerReview.class, GrizzlyBears.class})
class FateholdChronologistPeerReviewTest extends BaseCardTest {

    @Test
    @DisplayName("Enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent chronologist = castChronologist();

        assertThat(chronologist.isPrepared()).isTrue();
        assertThat(chronologist.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Peer Review creates a 2/2 Cadet token, surveils 1, and unprepares the Chronologist")
    void peerReviewCreatesCadetAndSurveils() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent chronologist = castChronologist();

        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromExile(player1, chronologist.getPreparedSpellCardId());
        assertThat(chronologist.isPrepared()).isFalse();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(cadet.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting("name").contains("Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    private Permanent castChronologist() {
        harness.setHand(player1, List.of(new FateholdChronologistPeerReview()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Fatehold Chronologist");
    }
}
