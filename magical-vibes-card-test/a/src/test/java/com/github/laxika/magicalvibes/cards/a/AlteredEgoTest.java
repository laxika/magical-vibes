package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.h.HinterlandLogger;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.IridescentTiger;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlteredEgo.class, GrizzlyBears.class, Cancel.class, GloriousAnthem.class, HardenedScales.class,
        HinterlandLogger.class, Humility.class, IridescentTiger.class})
class AlteredEgoTest extends BaseCardTest {

    @Test
    @DisplayName("Copies a creature and enters with X additional +1/+1 counters")
    void copiesWithXCounters() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 5); // {2} + X=3

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();

        GameData gameData = harness.getGameData();
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)
                .playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bearsId);

        Permanent copy = findAlteredEgoCopy(player1);
        assertThat(copy).isNotNull();
        assertThat(copy.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(copy.getCard().getPower()).isEqualTo(2);
        assertThat(copy.getCard().getToughness()).isEqualTo(2);
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(5);
    }

    @Test
    @DisplayName("X=0 copy enters without additional counters")
    void copiesWithXZero() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Grizzly Bears"));

        Permanent copy = findAlteredEgoCopy(player1);
        assertThat(copy).isNotNull();
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining to copy enters as 0/0 with no counters and dies")
    void declinesWithoutCounters() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 5);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Altered Ego");
        harness.assertInGraveyard(player1, "Altered Ego");
    }

    @Test
    @DisplayName("This spell can't be countered")
    void cantBeCountered() {
        AlteredEgo ego = new AlteredEgo();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(ego));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 4);

        Cancel cancel = new Cancel();
        harness.setHand(player2, List.of(cancel));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).build());
        harness.passPriority(player1);

        harness.castInstant(player2, 0, ego.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.assertNotInGraveyard(player1, "Altered Ego");
        harness.assertInGraveyard(player2, "Cancel");
    }

    @Test
    @DisplayName("Without any creatures to copy, X does not keep Altered Ego alive")
    void noCreaturesToCopy() {
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 5);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertNotOnBattlefield(player1, "Altered Ego");
        harness.assertInGraveyard(player1, "Altered Ego");
    }

    @Test
    @DisplayName("Can copy its controller's creature without copying its counters or tapped state")
    void copiesOwnCreatureWithoutCountersOrTappedState() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bears = gd.playerBattlefields.get(player1.getId()).getFirst();
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        bears.tap();
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 4);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).build());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        Permanent copy = findAlteredEgoCopy(player1);
        assertThat(copy).isNotNull();
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(4);
        assertThat(copy.isTapped()).isFalse();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Copying the back face of a double-faced creature gives that face, which can't transform")
    void copiesBackFaceAndCannotTransform() {
        Permanent logger = harness.addToBattlefieldAndReturn(player1, new HinterlandLogger());
        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(logger.isTransformed()).isTrue();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        castAlteredEgo(1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, logger.getId());

        Permanent copy = findAlteredEgoCopy(player1);
        assertThat(copy.getCard().getName()).isEqualTo("Timber Shredder");
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(3);

        LastTurnFixtures.noSpellsCast(gd);
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(logger.isTransformed()).isFalse();
        assertThat(copy.isTransformed()).isFalse();
        assertThat(copy.getCard().getName()).isEqualTo("Timber Shredder");
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Hardened Scales adds one counter to the X additional counters")
    void hardenedScalesAddsOneCounter() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAlteredEgo(3);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(findAlteredEgoCopy(player1).getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Hardened Scales adds nothing when X is 0")
    void hardenedScalesAddsNothingForXZero() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAlteredEgo(0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(findAlteredEgoCopy(player1).getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Copying an uncopied Altered Ego offers its copy ability too, and both add X counters")
    void copyingUncopiedAlteredEgoAddsCountersTwice() {
        harness.addToBattlefield(player1, new GloriousAnthem());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAlteredEgo(0);
        harness.handleMayAbilityChosen(player1, false);
        Permanent uncopied = findPermanent(player1, "Altered Ego");
        assertThat(uncopied.isCast()).isTrue();

        castAlteredEgo(2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, uncopied.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        Permanent copy = findPermanent(player1, "Grizzly Bears");
        assertThat(copy.getOriginalCard().getName()).isEqualTo("Altered Ego");
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("A copied enters ability that asks whether you cast it triggers, because you cast Altered Ego")
    void copiedIfYouCastItAbilityTriggers() {
        Permanent tiger = harness.addToBattlefieldAndReturn(player2, new IridescentTiger());

        castAlteredEgo(1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, tiger.getId());
        resolveAllTriggers();

        assertThat(findAlteredEgoCopy(player1).getCard().getName()).isEqualTo("Iridescent Tiger");
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK,
                ManaColor.RED, ManaColor.GREEN)) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Cast while Humility removes its abilities, it enters as itself without a copy choice or counters")
    void humilityRemovesCopyChoice() {
        harness.addToBattlefield(player2, new Humility());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castAlteredEgo(3);

        assertThat(gd.interaction.activeInteraction()).isNull();
        Permanent ego = findPermanent(player1, "Altered Ego");
        assertThat(ego.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, ego)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, ego)).isEqualTo(1);
    }

    /** Casts Altered Ego for player1 with the exact mana for {@code x} and resolves it up to its copy choice. */
    private void castAlteredEgo(int x) {
        harness.setHand(player1, List.of(new AlteredEgo()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2 + x);
        harness.castCreature(player1, 0, x);
        harness.passBothPriorities();
    }

    private Permanent findAlteredEgoCopy(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getOriginalCard().getName().equals("Altered Ego"))
                .findFirst().orElse(null);
    }
}
