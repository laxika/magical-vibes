package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.b.BottomlessPoolLockerRoom;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.k.KabiraTakedown;
import com.github.laxika.magicalvibes.cards.p.PhyrexianFleshgorger;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DreamDevourer.class, GrizzlyBears.class, DoomskarOracle.class,
        SnowCoveredForest.class, AncestralVision.class, WearTear.class, AngelicChorus.class,
        BottomlessPoolLockerRoom.class, PhyrexianFleshgorger.class, KabiraTakedown.class})
class DreamDevourerTest extends BaseCardTest {

    @BeforeEach
    void clearOpponentsHand() {
        harness.setHand(player2, List.of());
    }

    @Test
    void grantsForetellWithReducedCostAndBoostsWhenCardIsForetold() {
        Permanent dreamDevourer = addCreatureReady(player1, new DreamDevourer());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.foretell(player1, 0);
        resolveAllTriggers();

        ExiledCardEntry entry = gd.findExiledCard(bears.getId());
        assertThat(entry).isNotNull();
        assertThat(entry.faceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, dreamDevourer)).isEqualTo(2);

        gd.turnNumber++;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castFromExile(player1, bears.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    void canForetellNonlandCardWithNoManaCost() {
        Permanent devourer = addCreatureReady(player1, new DreamDevourer());
        AncestralVision vision = new AncestralVision();
        harness.setHand(player1, List.of(vision));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.foretell(player1, 0);
        resolveAllTriggers();

        assertThat(gd.findExiledCard(vision.getId())).isNotNull();
        assertThat(gd.findExiledCard(vision.getId()).faceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, devourer)).isEqualTo(2);
    }

    @Test
    void nativeForetellTriggersEachDevourerAndBonusesExpire() {
        Permanent first = addCreatureReady(player1, new DreamDevourer());
        Permanent second = addCreatureReady(player1, new DreamDevourer());
        DoomskarOracle oracle = new DoomskarOracle();
        harness.setHand(player1, List.of(oracle, new DoomskarOracle()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.foretell(player1, 0);
        resolveAllTriggers();
        harness.foretell(player1, 0);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(3);
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(gqs.getEffectivePower(gd, first)).isZero();
        assertThat(gqs.getEffectivePower(gd, second)).isZero();
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromExile(player1, oracle.getId());
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Doomskar Oracle");
        assertThat(gqs.getEffectivePower(gd, first)).isZero();
    }

    @Test
    void doesNotGrantForetellToLandsOrOpponentsCards() {
        addCreatureReady(player1, new DreamDevourer());
        harness.setHand(player1, List.of(new SnowCoveredForest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.foretell(player1, 0))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("does not have foretell");

        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new DreamDevourer()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.foretell(player2, 0))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("does not have foretell");
    }

    @Test
    void grantedCostSurvivesSourceLeavingAndCannotBeUsedOnSameTurn() {
        Permanent devourer = addCreatureReady(player1, new DreamDevourer());
        DreamDevourer card = new DreamDevourer();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        gd.playerBattlefields.get(player1.getId()).remove(devourer);

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castFromExile(player1, card.getId());
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Dream Devourer");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    void opponentsForetellDoesNotBoostDevourer() {
        Permanent devourer = addCreatureReady(player1, new DreamDevourer());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new DoomskarOracle()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.foretell(player2, 0);
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, devourer)).isZero();
    }

    @Test
    @DisplayName("A foretold split card's second half costs that half's mana cost reduced by {2}")
    void foretoldSplitCardCostsTheHalfCast() {
        WearTear wearTear = new WearTear();
        foretellWithDreamDevourer(wearTear);
        Permanent chorus = harness.addToBattlefieldAndReturn(player2, new AngelicChorus());
        harness.addMana(player1, ManaColor.RED, 1);
        CastRequest tear = CastRequest.forCard(wearTear.getId()).xValue(1).targetId(chorus.getId()).build();
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, tear)).isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.WHITE, 1);
        gs.playCardFromExile(gd, player1, tear);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("A foretold Room's second door costs that half's mana cost reduced by {2}")
    void foretoldRoomCostsTheHalfCast() {
        BottomlessPoolLockerRoom room = new BottomlessPoolLockerRoom();
        foretellWithDreamDevourer(room);
        harness.addMana(player1, ManaColor.BLUE, 1);
        CastRequest lockerRoom = CastRequest.forCard(room.getId()).xValue(1).build();
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, lockerRoom))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        gs.playCardFromExile(gd, player1, lockerRoom);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A foretold card cast prototyped costs its prototype mana cost reduced by {2}, and is offered for it")
    void foretoldPrototypeCardCostsItsPrototypeCost() {
        PhyrexianFleshgorger fleshgorger = new PhyrexianFleshgorger();
        foretellWithDreamDevourer(fleshgorger);
        harness.addMana(player1, ManaColor.BLACK, 2);
        assertThat(harness.publishedGameState(player1).playableExileCards()).hasSize(1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(fleshgorger.getId()).prototyped(true).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A foretold modal double-faced card's land face can't be played")
    void foretoldModalCardIsNotPlayedAsALand() {
        KabiraTakedown takedown = new KabiraTakedown();
        foretellWithDreamDevourer(takedown);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1,
                CastRequest.forCard(takedown.getId()).xValue(1).build())).isInstanceOf(IllegalStateException.class);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    /** Foretells {@code card} with Dream Devourer and goes to its owner's next turn. */
    private void foretellWithDreamDevourer(Card card) {
        addCreatureReady(player1, new DreamDevourer());
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        resolveAllTriggers();
        gd.turnNumber++;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
