package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AinokSurvivalist.class, FountainOfYouth.class, GloriousAnthem.class, GrizzlyBears.class,
        SoulSummons.class})
class AinokSurvivalistTest extends BaseCardTest {

    @Test
    @DisplayName("Turned face up, it destroys the chosen artifact or enchantment an opponent controls")
    void turningFaceUpCanDestroyAnOpponentArtifactOrEnchantment() {
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        Permanent opponentEnchantment = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        Permanent survivalist = castFaceDown();

        turnFaceUp(survivalist);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(opponentArtifact.getId(), opponentEnchantment.getId());
        harness.handlePermanentChosen(player1, opponentArtifact.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertOnBattlefield(player2, "Glorious Anthem");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownArtifact);
    }

    @Test
    @DisplayName("Can't target your own artifacts and enchantments or an opponent's other permanents")
    void turningFaceUpHasNoTargetWhenOnlyOwnArtifactsOrEnchantmentsExist() {
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent survivalist = castFaceDown();

        turnFaceUp(survivalist);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(survivalist.isFaceDown()).isFalse();
        harness.assertOnBattlefield(player1, "Fountain of Youth");
        harness.assertOnBattlefield(player1, "Glorious Anthem");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Turned face up for its megamorph cost, it gets a +1/+1 counter even with nothing to target")
    void payingMegamorphCostAddsCounterEvenWithoutLegalTargets() {
        Permanent survivalist = castFaceDown();

        turnFaceUp(survivalist);

        assertThat(survivalist.isFaceDown()).isFalse();
        assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The megamorph counter is placed before the destruction trigger resolves")
    void megamorphCounterIsPlacedBeforeEnchantmentDestructionResolves() {
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        Permanent survivalist = castFaceDown();

        turnFaceUp(survivalist);

        assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Glorious Anthem");
        harness.handlePermanentChosen(player1, enchantment.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Cast face up, it gets no counter and destroys nothing")
    void castingFaceUpNeitherAddsCounterNorTriggersDestruction() {
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.castFromHand(player1, new AinokSurvivalist(), "{1}{G}");
        harness.passBothPriorities();

        Permanent survivalist = findPermanent(player1, "Ainok Survivalist");
        assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }

    @ParameterizedTest(name = "{0}: {1} counter(s)")
    @CsvSource({"Mana cost, 0", "Morph cost, 1"})
    @DisplayName("Manifested, it triggers for either equal cost but gets a counter only for the megamorph cost")
    void manifestedSurvivalistGetsCounterOnlyForTheMegamorphCost(String chosenCost, int expectedCounters) {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setLibrary(player1, List.of(new AinokSurvivalist()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();
        Permanent survivalist = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();

        turnFaceUp(survivalist);
        harness.handleListChoice(player1, chosenCost);

        assertThat(survivalist.isFaceDown()).isFalse();
        assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(expectedCounters);
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fountain of Youth");
    }

    @Test
    @DisplayName("Turned face up by an effect, it triggers but gets no megamorph counter")
    void turningFaceUpWithoutPayingStillDestroysButAddsNoCounter() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        Permanent survivalist = castFaceDown();

        harness.inMutationScope(() -> {
            gs.turnPermanentFaceUpWithoutPayingManaCost(gd, survivalist);
            harness.beginTriggerChoices();
        });
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fountain of Youth");
        assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The target isn't destroyed if an opponent no longer controls it on resolution")
    void targetSurvivesIfTriggerControllerGainsControlOfIt() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        Permanent survivalist = castFaceDown();
        turnFaceUp(survivalist);
        harness.handlePermanentChosen(player1, artifact.getId());

        gd.playerBattlefields.get(player2.getId()).remove(artifact);
        gd.playerBattlefields.get(player1.getId()).add(artifact);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Fountain of Youth");
        harness.assertNotInGraveyard(player2, "Fountain of Youth");
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AinokSurvivalist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Ainok Survivalist");
    }

    private void turnFaceUp(Permanent survivalist) {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(survivalist));
    }
}
