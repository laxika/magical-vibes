package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BloodScrivener;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.n.NefariousLich;
import com.github.laxika.magicalvibes.cards.p.Peek;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.cards.u.UbaMask;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlhammarretsArchive.class, Forest.class, GrizzlyBears.class, Island.class, Peek.class,
        ArtificersEpiphany.class, ThoughtReflection.class, UbaMask.class, BloodScrivener.class, NefariousLich.class})
class AlhammarretsArchiveTest extends BaseCardTest {

    @Test
    @DisplayName("A draw outside the controller's draw step draws two cards instead")
    void doublesNonDrawStepDraw() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLibrary(player1, List.of(
                new Forest(),
                new GrizzlyBears(),
                new Island()
        ));
        harness.setHand(player1, List.of(new Peek()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertInHand(player1, "Forest");
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The first draw in the controller's own draw step is not doubled, later ones are")
    void exemptsFirstDrawStepDraw() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLibrary(player1, List.of(
                new Forest(),
                new GrizzlyBears(),
                new Island(),
                new Forest()
        ));
        harness.forceStep(TurnStep.DRAW);
        harness.forceActivePlayer(player1);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A draw during the opponent's draw step is doubled for the controller")
    void doublesDrawInOpponentsDrawStep() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLibrary(player1, List.of(
                new Forest(),
                new GrizzlyBears(),
                new Island()
        ));
        harness.forceStep(TurnStep.DRAW);
        harness.forceActivePlayer(player2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The controller gains twice as much life")
    void doublesLifeGain() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLife(player1, 20);

        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));

        harness.assertLife(player1, 26);
    }

    @Test
    @DisplayName("An opponent's life gain and draws are unaffected")
    void doesNotAffectOpponent() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLife(player2, 20);
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player2.getId(), 3));
        harness.assertLife(player2, 23);

        harness.setLibrary(player2, List.of(
                new Forest(),
                new GrizzlyBears()
        ));
        harness.setHand(player2, List.of(new Peek()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertInHand(player2, "Forest");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Each card of a multi-card draw is doubled")
    void doublesEachCardOfMultiCardDraw() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island(), new Forest()));
        harness.setHand(player1, List.of(new ArtificersEpiphany()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With Thought Reflection, one draw outside the draw step becomes four")
    void drawDoublersApplyCumulatively() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island(), new Forest()));
        harness.setHand(player1, List.of());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With Thought Reflection, the first draw of the draw step becomes three")
    void firstDrawStepDrawDoubledByReflectionDrawsThreeWithArchive() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A draw-step draw replaced by Uba Mask leaves the next draw as the first one drawn")
    void replacedDrawDoesNotConsumeFirstActualDrawStepDrawExemption() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player2, new UbaMask());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.inMutationScope(() -> gd.playerBattlefields.get(player2.getId()).clear());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Setting the life total to a higher number doubles the life gained")
    void doublesLifeGainedWhenLifeTotalIsSetHigher() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.setLife(player1, 3);

        harness.inMutationScope(() -> harness.getLifeSupport().applySetLifeTotal(gd, player1.getId(), 10));

        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("The second card Blood Scrivener draws for the first draw-step draw is doubled")
    void doublesSecondCardDrawnWithBloodScrivener() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new BloodScrivener());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island()));
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.assertLife(player1, 19);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Outside the draw step both cards Blood Scrivener draws are doubled when it is applied first")
    void doublesBothCardsDrawnWithBloodScrivener() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new BloodScrivener());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Blood Scrivener")).findFirst().orElseThrow());

        harness.assertLife(player1, 19);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("When a set life total would gain life, the controller can double the gain before Nefarious Lich replaces it")
    void canDoubleSetLifeTotalGainBeforeNefariousLich() {
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new NefariousLich());
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Forest(), new Island(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        harness.inMutationScope(() -> harness.getLifeSupport().applySetLifeTotal(gd, player1.getId(), 21));

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).as("the choice between the two life-gain replacements").isNotNull();
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Alhammarret's Archive"))
                .findFirst().orElseThrow());

        // One life doubled to two, replaced by two draws, each of them doubled in turn.
        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }
}
