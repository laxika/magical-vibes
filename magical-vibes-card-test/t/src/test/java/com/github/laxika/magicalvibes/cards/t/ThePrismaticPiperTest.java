package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.CommandTower;
import com.github.laxika.magicalvibes.cards.c.CommandersPlate;
import com.github.laxika.magicalvibes.cards.c.Cytoshape;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ThePrismaticPiper.class, Clone.class, CommandTower.class, CommandersPlate.class, Cytoshape.class, GrizzlyBears.class})
class ThePrismaticPiperTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast from the command zone as a commander, which adds commander tax")
    void canBeCastFromCommandZone() {
        ThePrismaticPiper piper = new ThePrismaticPiper();
        piper.setOwnerId(player1.getId());
        piper.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), piper);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(piper)));
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        gd.activePlayerId = player1.getId();
        gd.priorityPassedBy.clear();
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        gs.castCommander(gd, player1, piper.getId(),
                () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()));

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(piper.getId()));
        assertThat(gd.commanderTaxByCardId.get(piper.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Resolves from the command zone and is still the commander on the battlefield")
    void resolvesFromCommandZoneAndRemainsTheCommander() {
        ThePrismaticPiper piper = new ThePrismaticPiper();
        piper.setOwnerId(player1.getId());
        piper.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), piper);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(piper)));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        gs.castCommander(gd, player1, piper.getId(),
                () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "The Prismatic Piper");
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gd.isCommander(piper.getId())).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    /** The Piper as player 1's commander in the command zone, with red chosen for it before the game. */
    private ThePrismaticPiper redCommander() {
        ThePrismaticPiper piper = new ThePrismaticPiper();
        piper.setOwnerId(player1.getId());
        piper.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), piper);
        gd.commanderColorChoices.put(piper.getId(), CardColor.RED);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(piper)));
        return piper;
    }

    @Test
    @DisplayName("Is the chosen color in the command zone, on the stack, on the battlefield and in the graveyard")
    void isTheChosenColorInEveryZone() {
        ThePrismaticPiper piper = redCommander();
        assertThat(gqs.getEffectiveCardColors(gd, piper)).containsExactly(CardColor.RED);
        assertThat(harness.publishedGameState(player1).commander().commandZones().get(player1.getId()).getFirst().colors())
                .containsExactly(CardColor.RED);
        assertThat(harness.publishedGameState(player2).commander().commandZones().get(player1.getId()).getFirst().colors())
                .containsExactly(CardColor.RED);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        gs.castCommander(gd, player1, piper.getId(), () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()));
        assertThat(gqs.getEffectiveCardColors(gd, gd.stack.getLast().getCard())).containsExactly(CardColor.RED);

        harness.passBothPriorities();
        Permanent permanent = findPermanent(player1, "The Prismatic Piper");
        assertThat(gqs.getEffectiveColors(gd, permanent)).containsExactly(CardColor.RED);
        assertThat(gqs.getEffectiveColor(gd, permanent)).isEqualTo(CardColor.RED);

        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, permanent));
        assertThat(gqs.getEffectiveCardColors(gd, piper)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("The chosen color is in the commander's color identity")
    void chosenColorIsInTheColorIdentity() {
        redCommander();
        harness.addToBattlefield(player1, new CommandTower());
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Piper that isn't the commander is colorless")
    void isColorlessWhenNotTheCommander() {
        redCommander();
        Permanent other = harness.addToBattlefieldAndReturn(player1, new ThePrismaticPiper());
        assertThat(gqs.getEffectiveColors(gd, other)).isEmpty();
    }

    @Test
    @DisplayName("A copy of the commander doesn't copy the chosen color")
    void copyHasNoChosenColor() {
        harness.addToBattlefield(player1, redCommander());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, gd.playerBattlefields.get(player1.getId()).getFirst().getId());

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof Clone).findFirst().orElseThrow();
        assertThat(copy.getCard().getName()).isEqualTo("The Prismatic Piper");
        assertThat(gqs.getEffectiveColors(gd, copy)).isEmpty();
    }

    @Test
    @DisplayName("While the commander is a copy of another creature it has that creature's color")
    void losesTheChosenColorWhileACopyOfAnotherCreature() {
        Permanent piper = harness.addToBattlefieldAndReturn(player1, redCommander());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Cytoshape()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, piper.getId());
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player1, bears.getId());
        }

        assertThat(piper.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.getEffectiveColors(gd, piper)).containsExactly(CardColor.GREEN);
    }
}
