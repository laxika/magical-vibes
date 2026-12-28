package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MoltenTide;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PyreRhymerMoltenTide.class, MoltenTide.class, Mountain.class, Forest.class})
class PyreRhymerMoltenTideTest extends BaseCardTest {

    @Test
    @DisplayName("Pyre Rhymer enters prepared with a castable Molten Tide copy in exile")
    void entersPrepared() {
        Permanent rhymer = castPyreRhymer();

        assertThat(rhymer.isPrepared()).isTrue();
        UUID copyId = rhymer.getPreparedSpellCardId();
        assertThat(gd.findExiledCard(copyId)).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, copyId)).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("After Molten Tide resolves, your Mountains tapped for mana add an additional {R}")
    void yourMountainsAddExtraRed() {
        harness.addToBattlefield(player1, new Mountain());
        castMoltenTide();

        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting Molten Tide unprepares Pyre Rhymer")
    void castingUnprepares() {
        Permanent rhymer = castMoltenTide();

        assertThat(rhymer.isPrepared()).isFalse();
        assertThat(rhymer.getPreparedSpellCardId()).isNull();
    }

    @Test
    @DisplayName("Opponents' Mountains and your non-Mountain lands get no extra mana")
    void onlyYourMountains() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        castMoltenTide();

        harness.tapPermanent(player1, 0);
        harness.tapPermanent(player2, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("The extra mana ends at end of turn")
    void expiresAtEndOfTurn() {
        harness.addToBattlefield(player1, new Mountain());
        castMoltenTide();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        gd.playerManaPools.get(player1.getId()).clear();
        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    private Permanent castMoltenTide() {
        Permanent rhymer = castPyreRhymer();
        harness.forceActivePlayer(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, rhymer.getPreparedSpellCardId());
        // Prowess triggers on the noncreature spell and resolves first.
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        return rhymer;
    }

    private Permanent castPyreRhymer() {
        harness.castFromHand(player1, new PyreRhymerMoltenTide(), "{1}{R}{R}");
        harness.passBothPriorities();
        return findPermanent(player1, "Pyre Rhymer");
    }
}
