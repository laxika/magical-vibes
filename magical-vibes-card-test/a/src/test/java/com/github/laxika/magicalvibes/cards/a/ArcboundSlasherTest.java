package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blightbeetle;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundSlasher.class, Blightbeetle.class, DoomBlade.class, GrizzlyBears.class, Ornithopter.class})
class ArcboundSlasherTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with four +1/+1 counters and riot can add a fifth")
    void entersWithFourModularCountersAndRiotCanAddAnother() {
        Permanent slasher = castSlasher(true);

        assertThat(slasher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, slasher)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, slasher)).isEqualTo(5);
    }

    @Test
    @DisplayName("Riot can give haste instead of another counter")
    void riotCanGiveHasteInsteadOfAnotherCounter() {
        Permanent slasher = castSlasher(false);

        assertThat(slasher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, slasher, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("When it dies, its controller may put its +1/+1 counters on target artifact creature")
    void modularDeathMayMoveCountersToAnArtifactCreature() {
        Permanent slasher = addCreatureReady(player1, new ArcboundSlasher());
        slasher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent ornithopter = addCreatureReady(player1, new Ornithopter());

        destroySlasher(slasher);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(ornithopter.getId()).doesNotContain(bears.getId());

        harness.handlePermanentChosen(player1, ornithopter.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(ornithopter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Declining modular as it resolves puts no counters on the target")
    void modularCanBeDeclinedAfterChoosingATarget() {
        Permanent slasher = castSlasher(false);
        Permanent target = addCreatureReady(player1, new Ornithopter());

        destroySlasher(slasher);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof ArcboundSlasher);
    }

    @Test
    @DisplayName("Modular counts the riot counter and can target an opponent's artifact creature")
    void modularIncludesRiotCounterAndCanTargetOpponentsArtifactCreature() {
        Permanent slasher = castSlasher(true);
        Permanent target = addCreatureReady(player2, new Ornithopter());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroySlasher(slasher);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof ArcboundSlasher);
    }

    @Test
    @DisplayName("Choosing the riot counter does not give haste")
    void riotCounterDoesNotGiveHaste() {
        Permanent slasher = castSlasher(true);

        assertThat(gqs.hasKeyword(gd, slasher, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("With riot haste it can attack for four on the turn it enters")
    void riotHasteAllowsAttackingImmediately() {
        castSlasher(false);

        declareAttackers(List.of(0));
        resolveCombat(player1);

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Riot haste does not wear off as the turn ends")
    void riotHasteLastsIndefinitely() {
        Permanent slasher = castSlasher(false);

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.hasKeyword(gd, slasher, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("The riot choice is made before it is on the battlefield")
    void riotIsChosenBeforeItEnters() {
        harness.castFromHand(player1, new ArcboundSlasher(), "{4}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.assertNotOnBattlefield(player1, "Arcbound Slasher");
    }

    @Test
    @DisplayName("Dies as a 0/0 when it can't have +1/+1 counters put on it")
    void diesWhenItCannotHavePlusOneCounters() {
        harness.addToBattlefield(player2, new Blightbeetle());
        harness.castFromHand(player1, new ArcboundSlasher(), "{4}{R}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Arcbound Slasher");
        harness.assertInGraveyard(player1, "Arcbound Slasher");
    }

    @Test
    @DisplayName("Dying from -1/-1 counters still gives the target every +1/+1 counter it had")
    void deathFromMinusCountersStillUsesAllPlusCounters() {
        Permanent slasher = castSlasher(true);
        Permanent target = addCreatureReady(player1, new Ornithopter());
        slasher.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 5);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Slasher");
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular asks for nothing when there is no artifact creature to target")
    void modularDoesNothingWithoutAnArtifactCreature() {
        Permanent slasher = castSlasher(false);
        addCreatureReady(player1, new GrizzlyBears());

        destroySlasher(slasher);

        harness.assertInGraveyard(player1, "Arcbound Slasher");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private Permanent castSlasher(boolean riotCounter) {
        harness.castFromHand(player1, new ArcboundSlasher(), "{4}{R}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, riotCounter);
        return findPermanent(player1, "Arcbound Slasher");
    }

    private void destroySlasher(Permanent slasher) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, slasher.getId());
        harness.passBothPriorities();
    }
}
