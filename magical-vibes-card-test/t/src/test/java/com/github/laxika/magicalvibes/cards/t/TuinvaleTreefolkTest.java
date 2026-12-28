package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GingerbreadCabin;
import com.github.laxika.magicalvibes.cards.s.SporecapSpider;
import com.github.laxika.magicalvibes.cards.o.OakenBoon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TuinvaleTreefolk.class, OakenBoon.class, SporecapSpider.class, GingerbreadCabin.class})
class TuinvaleTreefolkTest extends BaseCardTest {

    @Test
    void adventurePutsTwoCountersOnTargetCreatureAndExilesTheCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SporecapSpider());
        TuinvaleTreefolk card = new TuinvaleTreefolk();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void adventureCannotTargetNoncreaturePermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GingerbreadCabin());
        harness.setHand(player1, List.of(new TuinvaleTreefolk()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SporecapSpider());
        TuinvaleTreefolk card = new TuinvaleTreefolk();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Tuinvale Treefolk");
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    void creatureFaceCanBeCastDirectlyFromHand() {
        TuinvaleTreefolk card = new TuinvaleTreefolk();
        harness.castFromHand(player1, card, "{5}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Tuinvale Treefolk");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    void adventureAddsCountersToOwnCreatureOnRepeatedResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SporecapSpider());
        harness.setHand(player1, List.of(new TuinvaleTreefolk(), new TuinvaleTreefolk()));

        for (int i = 0; i < 2; i++) {
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 3);
            harness.castAdventure(player1, 0, target.getId());
            harness.passBothPriorities();
        }

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    void adventureWithMissingTargetGoesToGraveyardWithoutExilePermission() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SporecapSpider());
        TuinvaleTreefolk card = new TuinvaleTreefolk();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAdventure(player1, 0, target.getId());

        harness.getPermanentRemovalService().removePermanentToHand(gd, target);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Tuinvale Treefolk");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
