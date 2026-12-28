package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SmaugTheGreatCalamity.class, SpewFlame.class, GrizzlyBears.class, ColossalDreadmaw.class})
class SmaugTheGreatCalamityTest extends BaseCardTest {

    @Test
    void adventureDealsFiveDamageToTargetCreatureAndExilesTheCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        SmaugTheGreatCalamity card = new SmaugTheGreatCalamity();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(harness.getGameData(), card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void adventureCannotTargetAPlayer() {
        SmaugTheGreatCalamity card = new SmaugTheGreatCalamity();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        SmaugTheGreatCalamity card = new SmaugTheGreatCalamity();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Smaug, the Great Calamity");
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNull();
    }

    @Test
    void adventureDealsExactlyFiveDamageToAnOwnCreatureThatSurvives() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ColossalDreadmaw());
        SmaugTheGreatCalamity card = new SmaugTheGreatCalamity();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Colossal Dreadmaw");
        assertThat(target.getMarkedDamage()).isEqualTo(5);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    void adventureGoesToGraveyardWhenItsOnlyTargetLeavesBeforeResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        SmaugTheGreatCalamity card = new SmaugTheGreatCalamity();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAdventure(player1, 0, target.getId());

        target.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Smaug, the Great Calamity");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    void creatureFaceCanBeCastDirectlyWithoutATargetOrAdventure() {
        harness.castFromHand(player1, new SmaugTheGreatCalamity(), "{5}{R}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Smaug, the Great Calamity");
        harness.assertNotInGraveyard(player1, "Smaug, the Great Calamity");
    }
}
