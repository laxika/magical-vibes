package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.h.HowltoothHollow;
import com.github.laxika.magicalvibes.cards.t.TidechannelPathway;
import com.github.laxika.magicalvibes.cards.w.WalkingAtlas;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarkchannelPathway.class, TidechannelPathway.class})
class BarkchannelPathwayTest extends BaseCardTest {

    @Test
    @DisplayName("The front face taps for green mana only")
    void playingFrontFaceProducesGreenMana() {
        harness.setHand(player1, List.of(new BarkchannelPathway()));

        harness.playLand(player1, 0);
        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        land.untap();
        harness.activateAbility(player1, 0, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(mana.get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("The back face taps for blue mana only")
    void playingBackFaceProducesBlueMana() {
        harness.setHand(player1, List.of(new BarkchannelPathway()));

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());
        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        land.untap();
        harness.activateAbility(player1, 0, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(mana.get(ManaColor.GREEN)).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Either face enters untapped and can be tapped for mana at once, without using the stack")
    void eitherFaceEntersUntappedAndPaysTapCostForImmediateMana(int face) {
        harness.setHand(player1, List.of(new BarkchannelPathway()));

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(face).build());

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(land.isTapped()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();

        harness.activateAbility(player1, 0, 0, null, null);

        ManaColor produced = face == 0 ? ManaColor.GREEN : ManaColor.BLUE;
        ManaColor other = face == 0 ? ManaColor.BLUE : ManaColor.GREEN;
        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(produced)).isEqualTo(1);
        assertThat(mana.get(other)).isZero();
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(mana.get(produced)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Playing either face uses the land play for the turn")
    void eitherFaceUsesTheNormalLandPlayForTheTurn(int face) {
        harness.setHand(player1, List.of(new BarkchannelPathway(), new BarkchannelPathway()));

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(face).build());

        harness.ensurePriority(player1);
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1 - face).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @CardUsed({Boomerang.class})
    @DisplayName("Returned to hand, the card can be played again with its other face up")
    void otherFaceCanBePlayedAfterReturningToHand(int face) {
        harness.setHand(player1, List.of(new BarkchannelPathway(), new Boomerang()));
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(face).build());
        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, land.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        harness.allowAnotherLandPlay(player1);
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1 - face).build());
        harness.activateAbility(player1, 0, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(face == 0 ? ManaColor.BLUE : ManaColor.GREEN)).isEqualTo(1);
        assertThat(mana.get(face == 0 ? ManaColor.GREEN : ManaColor.BLUE)).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @CardUsed({CrucibleOfWorlds.class})
    @DisplayName("Either face can be played from the graveyard with Crucible of Worlds")
    void eitherFaceCanBePlayedFromGraveyard(int face) {
        BarkchannelPathway pathway = new BarkchannelPathway();
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        harness.setGraveyard(player1, List.of(pathway));
        harness.setHand(player1, List.of());

        harness.ensurePriority(player1);
        gs.playGraveyardLand(gd, player1, pathway.getId(), face);
        harness.activateAbility(player1, 1, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(face == 0 ? ManaColor.GREEN : ManaColor.BLUE)).isEqualTo(1);
        assertThat(mana.get(face == 0 ? ManaColor.BLUE : ManaColor.GREEN)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({WalkingAtlas.class})
    @DisplayName("An effect that puts the card onto the battlefield puts it there with its front face up")
    void putOntoBattlefieldWithFrontFaceUp() {
        Permanent atlas = harness.addToBattlefieldAndReturn(player1, new WalkingAtlas());
        atlas.setSummoningSick(false);
        harness.setHand(player1, List.of(new BarkchannelPathway()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
        harness.activateAbility(player1, 1, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(mana.get(ManaColor.BLUE)).isZero();
    }

    @Test
    @CardUsed({HowltoothHollow.class})
    @DisplayName("Playing the card as Howltooth Hollow's ability resolves lets the player choose the face")
    void playedDuringResolutionAsksForTheFace() {
        BarkchannelPathway pathway = new BarkchannelPathway();
        Permanent hollow = harness.addToBattlefieldAndReturn(player1, new HowltoothHollow());
        gd.setImprintedCard(hollow.getCard(), pathway);
        gd.addToExile(player1.getId(), pathway);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput())
                .as("the player is asked which land face to play")
                .isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(hollow);
    }

    @Test
    @DisplayName("The back face chosen as Howltooth Hollow's ability resolves is the land that is played")
    void playedDuringResolutionAsTheChosenBackFace() {
        BarkchannelPathway pathway = new BarkchannelPathway();
        Permanent hollow = harness.addToBattlefieldAndReturn(player1, new HowltoothHollow());
        gd.setImprintedCard(hollow.getCard(), pathway);
        gd.addToExile(player1.getId(), pathway);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Play Tidechannel Pathway");

        Permanent land = findPermanent(player1, "Tidechannel Pathway");
        assertThat(land.getOriginalCard()).isSameAs(pathway);
        assertThat(gd.findExiledCard(pathway.getId())).isNull();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
