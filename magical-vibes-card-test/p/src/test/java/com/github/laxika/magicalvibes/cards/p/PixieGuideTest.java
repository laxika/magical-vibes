package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.c.ContactOtherPlane;
import com.github.laxika.magicalvibes.cards.f.FeywildTrickster;
import com.github.laxika.magicalvibes.cards.m.MinimusContainment;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PixieGuide.class, ContactOtherPlane.class, FeywildTrickster.class, MinimusContainment.class})
class PixieGuideTest extends BaseCardTest {

    @Test
    void rollsAnAdditionalDieAndUsesTheHighestResult() {
        harness.forceDieRolls(9, 10);
        harness.addToBattlefield(player1, new PixieGuide());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0);

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
    }

    @Test
    void ignoredDieDoesNotCauseAnAdditionalDiceTrigger() {
        harness.forceDieRolls(9, 10);
        harness.addToBattlefield(player1, new PixieGuide());
        harness.addToBattlefield(player1, new FeywildTrickster());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0);

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Faerie Dragon"))
                .hasSize(1);
    }

    @Test
    void multipleGuidesEachAddADie() {
        harness.forceDieRolls(1, 9, 20);
        harness.addToBattlefield(player1, new PixieGuide());
        harness.addToBattlefield(player1, new PixieGuide());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveInstant(player1, 0);

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1, 2), List.of()));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    void opponentsGuideDoesNotModifyYourRoll() {
        harness.forceDieRolls(9);
        harness.addToBattlefield(player2, new PixieGuide());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(harness.diceRolled()).hasSize(1);
    }

    @Test
    void guideThatLostItsAbilitiesDoesNotAddADie() {
        harness.forceDieRolls(9);
        var guide = harness.addToBattlefieldAndReturn(player1, new PixieGuide());
        harness.setHand(player1, List.of(new MinimusContainment(), new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0, guide.getId());
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(), new PixieGuide()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(harness.diceRolled()).hasSize(1);
    }
}
