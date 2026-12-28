package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BlazingFiresingerSeethingSong;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SeethingSong;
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

@CardUsed({CodieRavenousCodex.class, BlazingFiresingerSeethingSong.class, SeethingSong.class, GrizzlyBears.class})
class CodieRavenousCodexTest extends BaseCardTest {

    @Test
    @DisplayName("Activated ability prepares each creature you control that has a prepare spell, not an opponent's")
    void activationPreparesEachCreatureYouControl() {
        harness.addToBattlefieldAndReturn(player1, new CodieRavenousCodex()).setSummoningSick(false);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new BlazingFiresingerSeethingSong());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new BlazingFiresingerSeethingSong());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponents = harness.addToBattlefieldAndReturn(player2, new BlazingFiresingerSeethingSong());

        activateCodie();

        assertThat(first.isPrepared()).isTrue();
        assertThat(second.isPrepared()).isTrue();
        assertThat(first.getPreparedSpellCardId()).isNotEqualTo(second.getPreparedSpellCardId());
        assertThat(ExilePlayPermissions.holder(gd, first.getPreparedSpellCardId())).isEqualTo(player1.getId());
        assertThat(bears.isPrepared()).isFalse();
        assertThat(opponents.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("Casting a prepared spell copies it")
    void castingPreparedSpellCopiesIt() {
        harness.addToBattlefieldAndReturn(player1, new CodieRavenousCodex()).setSummoningSick(false);
        Permanent firesinger = harness.addToBattlefieldAndReturn(player1, new BlazingFiresingerSeethingSong());
        activateCodie();
        UUID copyId = firesinger.getPreparedSpellCardId();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.castFromExile(player1, copyId);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(10);
    }

    @Test
    @DisplayName("Casting the same spell from hand doesn't copy it")
    void castingFromHandDoesNotCopy() {
        harness.addToBattlefieldAndReturn(player1, new CodieRavenousCodex()).setSummoningSick(false);
        harness.setHand(player1, List.of(new SeethingSong()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(5);
    }

    private void activateCodie() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }
}
