package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.b.BiblioplexTomekeeper;
import com.github.laxika.magicalvibes.cards.b.BlazingFiresingerSeethingSong;
import com.github.laxika.magicalvibes.cards.s.SeethingSong;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({InfiniteCoursework.class, AirElemental.class, BiblioplexTomekeeper.class,
        BlazingFiresingerSeethingSong.class, SeethingSong.class})
class InfiniteCourseworkTest extends BaseCardTest {

    @Test
    @DisplayName("Entering taps the enchanted creature")
    void tapsEnchantedCreature() {
        Permanent creature = addCreatureReady(player2, new AirElemental());

        castCoursework(creature.getId());

        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Entering unprepares a prepared enchanted creature and removes its exiled copy")
    void unpreparesEnchantedCreature() {
        Permanent firesinger = harness.addToBattlefieldAndReturn(player2, new BlazingFiresingerSeethingSong());
        prepareWithTomekeeper(firesinger);
        UUID copyId = firesinger.getPreparedSpellCardId();
        assertThat(copyId).isNotNull();

        castCoursework(firesinger.getId());

        assertThat(firesinger.isTapped()).isTrue();
        assertThat(firesinger.isPrepared()).isFalse();
        assertThat(gd.findExiledCard(copyId)).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(copyId);
    }

    @Test
    @DisplayName("Enchanted creature loses all abilities")
    void enchantedCreatureLosesAbilities() {
        Permanent creature = addCreatureReady(player2, new AirElemental());

        castCoursework(creature.getId());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Enchanted creature doesn't untap during its controller's untap step")
    void enchantedCreatureDoesNotUntap() {
        Permanent creature = addCreatureReady(player2, new AirElemental());
        castCoursework(creature.getId());

        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(creature.isTapped()).isTrue();
    }

    private void prepareWithTomekeeper(Permanent creature) {
        harness.setHand(player1, List.of(new BiblioplexTomekeeper()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Target creature becomes prepared");
        harness.handlePermanentChosen(player1, creature.getId());
        resolveAllTriggers();
    }

    private void castCoursework(UUID targetId) {
        harness.setHand(player1, List.of(new InfiniteCoursework()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
