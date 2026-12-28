package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.c.CentaurCourser;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.f.FaeOfWishes;
import com.github.laxika.magicalvibes.cards.g.Granted;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MesmericGlare;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HypnoticSprite.class, MesmericGlare.class, CentaurCourser.class, CrawWurm.class,
        GiantGrowth.class, GrizzlyBears.class, FaeOfWishes.class, Granted.class})
class HypnoticSpriteTest extends BaseCardTest {

    @Test
    void adventureCountersSpellWithManaValueThreeAndExilesTheCard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        CentaurCourser target = new CentaurCourser();
        HypnoticSprite card = new HypnoticSprite();
        harness.setHand(player2, List.of(card));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castFromHand(player1, target, "{2}{G}");
        harness.passPriority(player1);
        harness.castAdventure(player2, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Centaur Courser");
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(harness.getGameData(), card.getId())).isEqualTo(player2.getId());
    }

    @Test
    void adventureCannotTargetSpellWithManaValueFourOrMore() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        CrawWurm target = new CrawWurm();
        HypnoticSprite card = new HypnoticSprite();
        harness.setHand(player2, List.of(card));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castFromHand(player1, target, "{4}{G}{G}");
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castAdventure(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        GiantGrowth target = new GiantGrowth();
        harness.setHand(player2, List.of(target));
        harness.addMana(player2, ManaColor.GREEN, 1);
        HypnoticSprite card = new HypnoticSprite();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.passPriority(player1);
        harness.castInstant(player2, 0, creature.getId());
        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hypnotic Sprite");
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNull();
    }

    @Test
    void adventureCannotTargetAnAdventureWithManaValueFourDespiteItsCheapCreatureFace() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        FaeOfWishes target = new FaeOfWishes();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player2, List.of(new HypnoticSprite()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, (java.util.UUID) null);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castAdventure(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureCanBeCastDirectlyWithoutGoingOnAnAdventure() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        HypnoticSprite card = new HypnoticSprite();
        harness.castFromHand(player1, card, "{U}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hypnotic Sprite");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        harness.assertNotInGraveyard(player1, "Hypnotic Sprite");
    }

    @Test
    void counteredAdventureGoesToGraveyardWithoutExilePermission() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        HypnoticSprite creature = new HypnoticSprite();
        HypnoticSprite counter = new HypnoticSprite();
        HypnoticSprite response = new HypnoticSprite();
        harness.setHand(player2, List.of(counter));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromHand(player1, creature, "{U}{U}");
        harness.passPriority(player1);
        harness.castAdventure(player2, 0, creature.getId());
        harness.setHand(player1, List.of(response));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAdventure(player1, 0,
                gd.stack.stream().filter(StackEntry::isCastWithAdventure).findFirst().orElseThrow()
                        .getTargetableId());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(counter);
        assertThat(gd.findExiledCard(counter.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(counter.getId());
        assertThat(gd.findExiledCard(response.getId())).isNotNull();
        harness.assertOnBattlefield(player1, "Hypnotic Sprite");
    }

    @Test
    void adventureWhoseTargetLeavesTheStackGoesToGraveyard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        HypnoticSprite creature = new HypnoticSprite();
        HypnoticSprite counter = new HypnoticSprite();
        HypnoticSprite response = new HypnoticSprite();
        harness.setHand(player2, List.of(counter));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromHand(player1, creature, "{U}{U}");
        harness.passPriority(player1);
        harness.castAdventure(player2, 0, creature.getId());
        harness.setHand(player1, List.of(response));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAdventure(player1, 0, creature.getId());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(counter);
        assertThat(gd.findExiledCard(counter.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(counter.getId());
        assertThat(gd.findExiledCard(response.getId())).isNotNull();
    }
}
