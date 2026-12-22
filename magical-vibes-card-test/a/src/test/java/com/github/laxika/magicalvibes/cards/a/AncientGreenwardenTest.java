package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HornOfGreed;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.p.PiranhaMarsh;
import com.github.laxika.magicalvibes.cards.s.ScuteSwarm;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.cards.t.TatyovaBenthicDruid;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncientGreenwarden.class, Forest.class, GrizzlyBears.class, HornOfGreed.class,
        TatyovaBenthicDruid.class, AshayaSoulOfTheWild.class, KazanduMammoth.class,
        ScuteSwarm.class, TurnToFrog.class, PiranhaMarsh.class, AnkhOfMishra.class, SoulWarden.class})
class AncientGreenwardenTest extends BaseCardTest {

    @Test
    @DisplayName("A land's own enters ability triggers twice, each time choosing its own target")
    void doublesLandsOwnEntersAbilityWithSeparateTargets() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new PiranhaMarsh()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, player1.getId());

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("An opponent's land entering makes your permanent's ability trigger twice")
    void doublesYourTriggerCausedByOpponentsLand() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new AnkhOfMishra());
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player2, 0);

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A nonland creature entering doesn't cause an additional trigger")
    void doesNotDoubleTriggerCausedByNonlandCreature() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new SoulWarden());
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Ancient Greenwarden entering as a land doubles the landfall it causes")
    void doublesLandfallCausedByItsOwnEntryAsLand() {
        harness.addToBattlefield(player1, new AshayaSoulOfTheWild());
        harness.addToBattlefield(player1, new ScuteSwarm());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new AncientGreenwarden(), "{4}{G}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(2);
    }

    @Test
    @DisplayName("Can't play a modal double-faced card's nonland face from the graveyard")
    void cannotPlayNonlandFaceFromGraveyard() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        KazanduMammoth mammoth = new KazanduMammoth();
        harness.setGraveyard(player1, List.of(mammoth));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> gs.playGraveyardLand(gd, player1, mammoth.getId(), 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Kazandu Mammoth");
        harness.assertNotOnBattlefield(player1, "Kazandu Mammoth");
    }

    @Test
    @DisplayName("Can't play a land from an opponent's graveyard")
    void cannotPlayLandFromOpponentsGraveyard() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        Forest forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.playGraveyardLand(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Can't play a land from the graveyard outside a main phase")
    void cannotPlayGraveyardLandOutsideMainPhase() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.playGraveyardLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Its controller may play a land from their graveyard")
    void controllerMayPlayLandsFromGraveyard() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playGraveyardLand(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("A land you control entering makes your landfall ability trigger twice")
    void doublesLandfallTriggerFromLandEnteringUnderControllerControl() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new TatyovaBenthicDruid());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player1, 0);

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An ability that triggers on playing a land triggers only once")
    void doesNotDoubleLandPlayTriggers() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new HornOfGreed());
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player2, 0);

        // Horn of Greed triggers on playing a land, rather than a land entering.
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With two Ancient Greenwardens a landfall ability triggers three times")
    void twoGreenwardensAddTwoTriggersRatherThanMultiplying() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new ScuteSwarm());
        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player1, 0);

        assertThat(gd.stack).hasSize(3);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(3);
    }

    @Test
    @DisplayName("An opponent's landfall ability triggers only once")
    void doesNotDoubleOpponentsLandfall() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player2, new ScuteSwarm());
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playLand(player2, 0);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(1);
    }

    @Test
    @DisplayName("Playing a land from the graveyard uses up the turn's land play")
    void playingGraveyardLandUsesNormalLandAllowance() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.setGraveyard(player1, List.of(new Forest(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.playGraveyardLand(player1, 0);

        assertThatThrownBy(() -> harness.playGraveyardLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Plays a modal double-faced card's land back face from the graveyard")
    void mayPlayNonlandFrontModalCardsLandFaceFromGraveyard() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.setGraveyard(player1, List.of(new KazanduMammoth()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        gs.playGraveyardLand(gd, player1, gd.playerGraveyards.get(player1.getId()).getFirst().getId(), 1);

        harness.assertOnBattlefield(player1, "Kazandu Valley");
        assertThat(findPermanent(player1, "Kazandu Valley").isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A creature entering as a land because of Ashaya makes landfall abilities trigger twice")
    void doublesLandfallForCreatureEnteringAsLandDueToAshaya() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new AshayaSoulOfTheWild());
        harness.addToBattlefield(player1, new ScuteSwarm());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new KazanduMammoth(), "{1}{G}{G}");
        harness.passBothPriorities();

        // Kazandu Mammoth is a land as it enters, so its own landfall sees that entry (CR 603.6a) and is
        // doubled too: two Scute Swarm triggers plus two Mammoth triggers.
        assertThat(gd.stack).hasSize(4);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(2);
    }

    @Test
    @DisplayName("Landfall triggers only once after Ancient Greenwarden loses its abilities")
    void doesNotDoubleLandfallAfterLosingAbilities() {
        harness.addToBattlefield(player1, new AncientGreenwarden());
        harness.addToBattlefield(player1, new ScuteSwarm());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, findPermanent(player1, "Ancient Greenwarden").getId());
        resolveAllTriggers();
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(1);
    }
}
