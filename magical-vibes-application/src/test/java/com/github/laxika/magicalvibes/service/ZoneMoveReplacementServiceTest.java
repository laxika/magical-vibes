package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.b.BlightsteelColossus;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MarkTargetCreatureExileInsteadOfDieThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.service.replacement.ZoneMoveReplacementService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BlightsteelColossus.class, GrizzlyBears.class, Humility.class, KalitasTraitorOfGhet.class, RestInPeace.class,
        Unsummon.class, WheelOfSunAndMoon.class})
class ZoneMoveReplacementServiceTest extends BaseCardTest {

    private static final List<Destination> ANYWHERE_ELSE = List.of(Destination.graveyard(), Destination.hand(),
            Destination.libraryTop(), Destination.commandZone(), Destination.stack(), Destination.outsideGame());

    private Permanent bears;

    @BeforeEach
    void setUpBears() {
        bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
    }

    private List<MoveOutcome> outcomes(Permanent permanent, Destination destination) {
        return GameTestEngineContext.get().getBean(ZoneMoveReplacementService.class).outcomes(gd,
                ZoneMoveEvent.ofPermanent(permanent, player1.getId(), player1.getId(), destination));
    }

    private List<Destination> destinations(Permanent permanent, Destination destination) {
        return outcomes(permanent, destination).stream().map(MoveOutcome::destination).toList();
    }

    @Test
    @DisplayName("A move nothing replaces has one outcome, the move itself")
    void unreplacedMove() {
        for (Destination destination : ANYWHERE_ELSE) {
            assertThat(destinations(bears, destination)).containsExactly(destination);
        }
    }

    @Test
    @DisplayName("An exile-if-it-leaves replacement applies to every move but one to exile, even after the abilities are lost")
    void exileIfItLeaves() {
        harness.addToBattlefield(player2, new Humility());
        bears.setExileIfLeavesBattlefield(true);

        for (Destination destination : ANYWHERE_ELSE) {
            assertThat(destinations(bears, destination)).containsExactly(Destination.exile());
        }
        Destination exiledElsewhere = Destination.exiledWith(player1.getId());
        assertThat(destinations(bears, exiledElsewhere)).containsExactly(exiledElsewhere);
    }

    @Test
    @DisplayName("Exile instead of dying this turn doesn't replace a return to hand")
    void exileInsteadOfDying() {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null,
                player1.getId(), new MarkTargetCreatureExileInsteadOfDieThisTurnEffect(), bears.getId(),
                Duration.UNTIL_END_OF_TURN)));

        assertThat(destinations(bears, Destination.graveyard())).containsExactly(Destination.exile());
        assertThat(destinations(bears, Destination.hand())).containsExactly(Destination.hand());
    }

    @Test
    @DisplayName("Replacements that do the same thing are one outcome, so nobody is asked")
    void equalReplacementsAreOneOutcome() {
        harness.addToBattlefield(player1, new RestInPeace());
        harness.addToBattlefield(player2, new RestInPeace());
        harness.inMutationScope(() -> bears.setCounterCount(CounterType.FINALITY, 1));

        assertThat(destinations(bears, Destination.graveyard())).containsExactly(Destination.exile());
    }

    @Test
    @DisplayName("A card that reveals itself and is shuffled into the library is logged as revealed, one exiled after all isn't")
    void ownShuffleRevealsTheCard() {
        Permanent colossus = harness.addToBattlefieldAndReturn(player1, new BlightsteelColossus());

        MoveOutcome shuffled = outcomes(colossus, Destination.graveyard()).getFirst();
        assertThat(ZoneMoveReplacementService.logLine(colossus.getCard(), Zone.GRAVEYARD, shuffled).plainText())
                .isEqualTo("Blightsteel Colossus is revealed and shuffled into its owner's library instead of being put into"
                        + " a graveyard.");

        colossus.setExileIfLeavesBattlefield(true);
        List<MoveOutcome> outcomes = outcomes(colossus, Destination.graveyard());
        assertThat(outcomes).extracting(MoveOutcome::destination).containsExactly(Destination.exile());
        assertThat(outcomes.getFirst().riders()).isEmpty();
    }

    @Test
    @DisplayName("A plain exile is offered before the one that makes a token for the opponent")
    void plainExileComesFirst() {
        harness.addToBattlefield(player1, new RestInPeace());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());

        List<MoveOutcome> outcomes = outcomes(bears, Destination.graveyard());

        assertThat(outcomes).extracting(MoveOutcome::key).containsExactly("0", "1");
        assertThat(outcomes).extracting(MoveOutcome::destination)
                .containsExactly(Destination.exile(), Destination.exile());
        assertThat(outcomes.getFirst().riders()).isEmpty();
        assertThat(outcomes.getLast().riders(MoveRider.OpponentReplacement.class)).hasSize(1);
    }

    @Nested
    @DisplayName("A spell on its way to the graveyard")
    class OfSpell {

        private StackEntry spell;

        @BeforeEach
        void setUpSpell() {
            Card card = new Unsummon();
            spell = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1.getId(), card.getName(), List.of());
        }

        private List<MoveOutcome> outcomes(boolean resolving) {
            return GameTestEngineContext.get().getBean(ZoneMoveReplacementService.class).outcomes(gd,
                    ZoneMoveEvent.ofSpell(spell, resolving, Destination.graveyard()));
        }

        private List<String> labels(boolean resolving) {
            return outcomes(resolving).stream().map(outcome -> outcome.label().renderPublic()).toList();
        }

        private void wheelOnPlayer1() {
            harness.addToBattlefieldAndReturn(player2, new WheelOfSunAndMoon()).setAttachedTo(player1.getId());
        }

        private SpellExileReplacement dreamCounter() {
            return new SpellExileReplacement(TriggeringSpellExile.DREAM_COUNTER, null, new GrizzlyBears(), 0);
        }

        private SpellExileReplacement trackedBy(Permanent source) {
            return new SpellExileReplacement(TriggeringSpellExile.TRACKED_BY_SOURCE, source.getId(),
                    source.getCard(), 0);
        }

        @Test
        @DisplayName("Flashback exiles the card whatever else would take it to a library")
        void flashbackBeatsTheLibrary() {
            wheelOnPlayer1();
            spell.setCastWithFlashback(true);
            spell.setPutOnBottomOfOwnersLibraryInsteadOfGraveyard(true);

            assertThat(labels(true)).containsExactly("Exile it");
            assertThat(labels(false)).containsExactly("Exile it");
        }

        @Test
        @DisplayName("Rebound applies only as the spell resolves")
        void reboundOnlyAsItResolves() {
            wheelOnPlayer1();
            spell.setSourceZone(Zone.HAND);
            spell.grantKeywordsOnEntry(Set.of(Keyword.REBOUND), Duration.PERMANENT);

            assertThat(labels(true)).containsExactly("Put it on the bottom of its owner's library",
                    "Exile it with rebound");
            assertThat(labels(false)).containsExactly("Put it on the bottom of its owner's library");
        }

        @Test
        @DisplayName("A countered spell marked to be exiled can still go to the library another effect sends it to")
        void counteredExileSpellCompetesWithTheLibrary() {
            wheelOnPlayer1();
            spell.setExileInsteadOfGraveyard(true);

            assertThat(labels(false)).containsExactly("Put it on the bottom of its owner's library", "Exile it");
        }

        @Test
        @DisplayName("Equal triggered exiles are one outcome, and a source another player controls is named with them")
        void triggeredExiles() {
            Permanent source = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            spell.getTriggeredExileReplacements().addAll(List.of(trackedBy(source), dreamCounter(), dreamCounter()));

            assertThat(labels(true)).containsExactly("Exile it with Grizzly Bears controlled by "
                    + gd.playerIdToName.get(player2.getId()), "Exile it with a dream counter");
            assertThat(outcomes(true).getLast().riders())
                    .containsExactly(new MoveRider.Counters(CounterType.DREAM, 1));
        }

        @Test
        @DisplayName("Two sources with the same name are told apart")
        void sameNameSources() {
            spell.getTriggeredExileReplacements().addAll(List.of(trackedBy(bears),
                    trackedBy(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()))));

            assertThat(labels(true)).containsExactly("Exile it with Grizzly Bears", "Exile it with Grizzly Bears (2)");
        }

        @Test
        @DisplayName("Exiled with a source that has left the battlefield is a plain exile")
        void trackedByAGoneSource() {
            harness.addToBattlefield(player2, new RestInPeace());
            spell.getTriggeredExileReplacements().add(trackedBy(new Permanent(new GrizzlyBears())));

            assertThat(outcomes(true)).extracting(MoveOutcome::destination).containsExactly(Destination.exile());
        }
    }
}
