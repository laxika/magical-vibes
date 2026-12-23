package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.k.KavaronHarrier;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.o.OutlawStitcher;
import com.github.laxika.magicalvibes.cards.o.OpulentPalace;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.r.RampantGrowth;
import com.github.laxika.magicalvibes.cards.r.RiteOfReplication;
import com.github.laxika.magicalvibes.cards.r.RootMaze;
import com.github.laxika.magicalvibes.cards.s.SplendidReclamation;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchelosLagoonMystic.class, ArmyOfTheDamned.class, Forest.class, GrizzlyBears.class, RootMaze.class,
        Humble.class, OpulentPalace.class, RaiseTheAlarm.class, RampantGrowth.class, SplendidReclamation.class,
        KavaronHarrier.class, LightningBolt.class, OutlawStitcher.class, RiteOfReplication.class})
class ArchelosLagoonMysticTest extends BaseCardTest {

    @Test
    @DisplayName("Another permanent enters tapped while Archelos is tapped")
    void otherPermanentsEnterTappedWhileArchelosIsTapped() {
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        archelos.tap();
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Grizzly Bears").isTapped()).isTrue();
    }

    @Test
    @DisplayName("A land's controller chooses how it enters when untapped Archelos conflicts with Root Maze")
    void controllerChoosesEntryStateWhenUntappedArchelosConflictsWithRootMaze() {
        harness.addToBattlefield(player1, new RootMaze());
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleListChoice(player1, "Tapped");
        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Tapped Archelos makes an opponent's permanents enter tapped")
    void tappedArchelosAffectsPermanentsEnteringUnderAnOpponentsControl() {
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        archelos.tap();
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.playLand(player2, 0);

        assertThat(findPermanent(player2, "Forest").isTapped()).isTrue();
    }

    @Test
    @DisplayName("An entering Archelos doesn't make itself enter untapped")
    void enteringArchelosDoesNotApplyItsOwnUntappedEffect() {
        Permanent existingArchelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        existingArchelos.tap();
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new ArchelosLagoonMystic(), "{1}{B}{G}{U}");
        harness.passBothPriorities();

        assertThat(findPermanent(player2, "Archelos, Lagoon Mystic").isTapped()).isTrue();
    }

    @Test
    @DisplayName("With one Archelos tapped and another untapped, a land's controller can have it enter untapped")
    void opposingTappedAndUntappedArchelosAllowControllerToChooseEntryState() {
        Permanent tappedArchelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        tappedArchelos.tap();
        harness.addToBattlefield(player2, new ArchelosLagoonMystic());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleListChoice(player1, "Untapped");
        assertThat(findPermanent(player1, "Forest").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapping Archelos changes how later permanents enter")
    void untappingArchelosChangesHowLaterPermanentsEnter() {
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        archelos.tap();
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        archelos.untap();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Grizzly Bears"))
                .extracting(Permanent::isTapped).containsExactly(true, false);
    }

    @Test
    @DisplayName("Tapped Archelos stops making permanents enter tapped after losing its abilities")
    void tappedArchelosStopsAffectingEntryAfterLosingItsAbilities() {
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        archelos.tap();
        harness.setHand(player1, List.of(new Humble(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castInstant(player1, 0, archelos.getId());
        harness.passBothPriorities();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Grizzly Bears").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapped Archelos stops competing with Root Maze after losing its abilities")
    void untappedArchelosStopsOverridingRootMazeAfterLosingItsAbilities() {
        harness.addToBattlefield(player1, new RootMaze());
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        harness.setHand(player1, List.of(new Humble(), new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, archelos.getId());
        harness.passBothPriorities();
        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
    }

    @Test
    @DisplayName("A land put onto the battlefield tapped by a spell enters untapped while Archelos is untapped")
    void untappedArchelosOverridesAnInstructionToPutALandOntoBattlefieldTapped() {
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Forest").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Lands returned together tapped by a spell all enter untapped while Archelos is untapped")
    void untappedArchelosAppliesToEveryLandReturnedTogether() {
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        harness.setGraveyard(player1, List.of(new Forest(), new Forest()));
        harness.castFromHand(player1, new SplendidReclamation(), "{3}{G}");

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Forest")).hasSize(2).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A land with its own enters tapped ability can enter untapped under an opponent's untapped Archelos")
    void controllerChoosesEntryStateOfLandThatEntersTapped() {
        harness.addToBattlefield(player2, new ArchelosLagoonMystic());
        harness.setHand(player1, List.of(new OpulentPalace()));

        harness.playLand(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleListChoice(player1, "Untapped");
        assertThat(findPermanent(player1, "Opulent Palace").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Creature tokens enter tapped while Archelos is tapped")
    void tappedArchelosAffectsTokens() {
        Permanent archelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        archelos.tap();
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(creatureTokensOfPlayer1()).hasSize(2).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Tokens a spell creates tapped enter untapped while Archelos is untapped")
    void untappedArchelosOverridesAnInstructionToCreateTappedTokens() {
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        harness.castFromHand(player1, new ArmyOfTheDamned(), "{5}{B}{B}{B}");

        harness.passBothPriorities();

        assertThat(creatureTokensOfPlayer1()).hasSize(13).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Both tokens enter when their controller chooses between a tapped and an untapped Archelos")
    void bothTokensEnterWhenOpposingArchelosRequireAChoice() {
        Permanent tappedArchelos = harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic());
        tappedArchelos.tap();
        harness.addToBattlefield(player2, new ArchelosLagoonMystic());
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();
        for (int answered = 0; answered < 2 && gd.interaction.activeInteraction() != null; answered++) {
            harness.handleListChoice(player1, "Untapped");
        }

        assertThat(creatureTokensOfPlayer1()).hasSize(2).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Tokens created together are asked one after the other and may enter differently")
    void tokensCreatedTogetherMayEnterDifferently() {
        opposingArchelos();
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(creatureTokensOfPlayer1()).isEmpty();
        harness.handleListChoice(player1, "Tapped");
        assertThat(creatureTokensOfPlayer1()).isEmpty();
        harness.handleListChoice(player1, "Untapped");

        assertThat(creatureTokensOfPlayer1()).extracting(Permanent::isTapped).containsExactly(true, false);
        assertThat(gd.pendingBattlefieldEntryBatch).isNull();
        assertThat(gd.pendingBattlefieldEntryRequests).isEmpty();
    }

    @Test
    @DisplayName("Every token copy enters when each needs a tapped or untapped choice")
    void everyTokenCopyEntersWhenEachNeedsAChoice() {
        opposingArchelos();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new RiteOfReplication()));
        harness.addMana(player1, ManaColor.BLUE, 9);
        harness.castKickedSorceryWithSacrificeNoKickerTarget(player1, 0, bears.getId(), null);
        harness.passBothPriorities();

        for (String answer : List.of("Tapped", "Untapped", "Tapped", "Untapped", "Untapped")) {
            harness.handleListChoice(player1, answer);
        }

        assertThat(creatureTokensOfPlayer1()).extracting(Permanent::isTapped)
                .containsExactly(true, false, true, false, false);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An effect goes on with its token once the token's tapped or untapped choice is made")
    void effectGoesOnWithTheTokenAfterItsChoice() {
        opposingArchelos();
        harness.setHand(player1, List.of(new LightningBolt(), new OutlawStitcher()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Untapped");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Tapped");

        assertThat(creatureTokensOfPlayer1()).singleElement().satisfies(token -> {
            assertThat(token.isTapped()).isTrue();
            assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("A token created tapped and attacking enters untapped and attacking while Archelos is untapped")
    void tappedAndAttackingTokenEntersUntappedAndAttacking() {
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        Permanent harrier = addCreatureReady(player1, new KavaronHarrier());
        // Something to do in combat, so the steps aren't passed over.
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(harrier)));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(creatureTokensOfPlayer1()).singleElement().satisfies(robot -> {
            assertThat(robot.isTapped()).isFalse();
            assertThat(robot.isAttacking()).isTrue();
        });
    }

    /** A tapped Archelos of player 1 and an untapped one of player 2, whose effects conflict. */
    private void opposingArchelos() {
        harness.addToBattlefieldAndReturn(player1, new ArchelosLagoonMystic()).tap();
        harness.addToBattlefield(player2, new ArchelosLagoonMystic());
    }

    private List<Permanent> creatureTokensOfPlayer1() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }
}
