package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.PlantBeans;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BeanstalkWurm.class, PlantBeans.class, Forest.class})
class BeanstalkWurmTest extends BaseCardTest {

    @Test
    void adventureGrantsAnAdditionalLandPlayAndExilesTheCard() {
        BeanstalkWurm card = new BeanstalkWurm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(2);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        BeanstalkWurm card = new BeanstalkWurm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Beanstalk Wurm");
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    void adventureAllowsOneMoreLandAfterTheNormalLandPlay() {
        harness.setHand(player1, List.of(new Forest(), new BeanstalkWurm(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.playLand(player1, 0);
        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();
        harness.playLand(player1, 0);

        assertThat(countPermanents(player1, "Forest")).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
    }

    @Test
    void multipleAdventuresGrantCumulativeLandPlays() {
        harness.setHand(player1, List.of(new BeanstalkWurm(), new BeanstalkWurm(),
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();
        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThat(countPermanents(player1, "Forest")).isEqualTo(3);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);
    }

    @Test
    void landPermissionExpiresButAdventureExilePermissionRemains() {
        BeanstalkWurm card = new BeanstalkWurm();
        harness.setHand(player1, List.of(card));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(1);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void castingCreatureFromHandDoesNotGrantAdditionalLandPlays() {
        harness.setHand(player1, List.of(new BeanstalkWurm()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Beanstalk Wurm");
        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(1);
        assertThat(ExilePlayPermissions.holders(gd)).isEmpty();
    }
}
