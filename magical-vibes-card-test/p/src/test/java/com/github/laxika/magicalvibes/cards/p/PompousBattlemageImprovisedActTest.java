package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImprovisedAct;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PompousBattlemageImprovisedAct.class, ImprovisedAct.class, GrizzlyBears.class, Forest.class})
class PompousBattlemageImprovisedActTest extends BaseCardTest {

    @Test
    @DisplayName("Pompous Battlemage enters prepared with a castable Improvised Act copy in exile")
    void entersPrepared() {
        Permanent battlemage = castBattlemage();

        assertThat(battlemage.isPrepared()).isTrue();
        UUID copyId = battlemage.getPreparedSpellCardId();
        assertThat(gd.findExiledCard(copyId)).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, copyId)).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Casting Improvised Act and discarding a card draws a card and unprepares the creature")
    void discardToDraw() {
        Permanent battlemage = castBattlemage();
        UUID copyId = battlemage.getPreparedSpellCardId();
        GrizzlyBears discarded = new GrizzlyBears();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromExile(player1, copyId);
        assertThat(battlemage.isPrepared()).isFalse();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, battlemage)).isEqualTo(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @DisplayName("Declining to discard draws no card")
    void declineDrawsNothing() {
        Permanent battlemage = castBattlemage();
        UUID copyId = battlemage.getPreparedSpellCardId();
        GrizzlyBears kept = new GrizzlyBears();
        Forest top = new Forest();
        harness.setHand(player1, List.of(kept));
        harness.setLibrary(player1, List.of(top));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromExile(player1, copyId);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
    }

    private Permanent castBattlemage() {
        harness.castFromHand(player1, new PompousBattlemageImprovisedAct(), "{R}");
        harness.passBothPriorities();
        return findPermanent(player1, "Pompous Battlemage");
    }
}
