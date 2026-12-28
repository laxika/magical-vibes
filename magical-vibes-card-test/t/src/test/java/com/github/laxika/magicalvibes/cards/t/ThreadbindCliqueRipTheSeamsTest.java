package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.r.RipTheSeams;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThreadbindCliqueRipTheSeams.class, RipTheSeams.class})
class ThreadbindCliqueRipTheSeamsTest extends BaseCardTest {

    @Test
    void adventureDestroysTappedCreatureAndExilesTheCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ThreadbindCliqueRipTheSeams());
        target.tap();
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void adventureRejectsUntappedCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ThreadbindCliqueRipTheSeams());
        harness.setHand(player1, List.of(new ThreadbindCliqueRipTheSeams()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ThreadbindCliqueRipTheSeams());
        target.tap();
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == card);
    }

    @Test
    void untappedTargetMakesAdventureGoToGraveyardWithoutCastPermission() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ThreadbindCliqueRipTheSeams());
        target.tap();
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, target.getId());
        target.untap();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    void departedTargetMakesAdventureGoToGraveyardWithoutCastPermission() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ThreadbindCliqueRipTheSeams());
        target.tap();
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    void adventureCanDestroyControllersOwnTappedCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ThreadbindCliqueRipTheSeams());
        target.tap();
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(target.getCard());
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    void creatureCanBeCastDirectlyFromHandWithoutAnAdventureTarget() {
        ThreadbindCliqueRipTheSeams card = new ThreadbindCliqueRipTheSeams();

        harness.castFromHand(player1, card, "{3}{U}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }
}
