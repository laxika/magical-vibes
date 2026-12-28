package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.m.MaelstromWanderer;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AtlantisAttacks.class, Forest.class, GrizzlyBears.class, LeylineOfSanctity.class,
        MaelstromWanderer.class, Ornithopter.class})
class AtlantisAttacksTest extends BaseCardTest {

    @Test
    @DisplayName("Token mode creates a hexproof blue Leviathan for the target player")
    void createsLeviathanTokenForTargetPlayer() {
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0},
                List.of(player2.getId()), null);
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.getCard().getPower()).isEqualTo(6);
        assertThat(token.getCard().getToughness()).isEqualTo(5);
        assertThat(token.getCard().getColors()).containsExactly(CardColor.BLUE);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.LEVIATHAN);
        assertThat(gqs.hasKeyword(gd, token, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    @DisplayName("Bounce mode returns one or two target nonland permanents")
    void returnsTwoNonlandPermanents() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(first.getId(), second.getId()), null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).filteredOn(card -> card.getName().equals("Grizzly Bears"))
                .hasSize(2);
    }

    @Test
    @DisplayName("Bounce mode cannot target a land")
    void rejectsLandTarget() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(forest.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Teamwork requires both modes and taps creatures with total power at least four")
    void teamworkResolvesBothModes() {
        Permanent firstTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent bounced = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), bounced.getId()),
                List.of(firstTapper.getId(), secondTapper.getId()));
        harness.passBothPriorities();

        assertThat(firstTapper.isTapped()).isTrue();
        assertThat(secondTapper.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(permanent ->
                permanent.getId().equals(bounced.getId()));
        assertThat(gd.playerHands.get(player2.getId())).filteredOn(card -> card.getName().equals("Grizzly Bears"))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(permanent ->
                permanent.getCard().isToken() && permanent.getCard().getName().equals("Leviathan"));
    }

    @Test
    @DisplayName("Teamwork cannot be paid while choosing only one mode")
    void teamworkRequiresBothModes() {
        Permanent firstTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2,
                new int[]{0}, List.of(player2.getId()), List.of(firstTapper.getId(), secondTapper.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("requires choosing all modes");
        assertThat(firstTapper.isTapped()).isFalse();
        assertThat(secondTapper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Bounce mode can return a single nonland permanent, including the caster's own")
    void returnsOneNonlandPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(target.getId()), null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("With teamwork, it creates the token and returns two target permanents")
    void teamworkResolvesTokenAndTwoBounceTargets() {
        Permanent firstTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent firstTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player1.getId(), firstTarget.getId(), secondTarget.getId()),
                List.of(firstTapper.getId(), secondTapper.getId()));
        harness.passBothPriorities();

        assertThat(firstTapper.isTapped()).isTrue();
        assertThat(secondTapper.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        harness.assertOnBattlefield(player1, "Leviathan");
    }

    @Test
    @DisplayName("Both modes can't be chosen without teamwork")
    void rejectsBothModesWithoutTeamwork() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(player1, 0, 1, 2,
                new int[]{0, 1}, List.of(player1.getId(), target.getId()), null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Atlantis Attacks");
    }

    @Test
    @DisplayName("Teamwork can't be paid with creatures whose total power is less than four")
    void rejectsTeamworkWithInsufficientPower() {
        Permanent tapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2,
                new int[]{0, 1}, List.of(player1.getId(), target.getId()), List.of(tapper.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(tapper.isTapped()).isFalse();
        harness.assertInHand(player1, "Atlantis Attacks");
    }

    @Test
    @DisplayName("Teamwork can't be paid by tapping an opponent's creature")
    void rejectsOpponentCreatureForTeamwork() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2,
                new int[]{0, 1}, List.of(player1.getId(), opponentCreature.getId()),
                List.of(ownCreature.getId(), opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ownCreature.isTapped()).isFalse();
        assertThat(opponentCreature.isTapped()).isFalse();
        harness.assertInHand(player1, "Atlantis Attacks");
    }

    @Test
    @DisplayName("With teamwork, the token is still created when the bounce target has left the battlefield")
    void teamworkStillCreatesTokenWhenBounceTargetLeavesBattlefield() {
        Permanent firstTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player1.getId(), target.getId()),
                List.of(firstTapper.getId(), secondTapper.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(target);
        gd.playerGraveyards.get(player2.getId()).add(target.getCard());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Leviathan");
        harness.assertNotInHand(player2, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("With teamwork, the permanent is still returned when the target player has gained hexproof")
    @CardUsed({LeylineOfSanctity.class})
    void teamworkStillBouncesWhenTargetPlayerBecomesIllegal() {
        Permanent firstTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTapper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModesAndTaps(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), target.getId()),
                List.of(firstTapper.getId(), secondTapper.getId()));
        harness.addToBattlefield(player2, new LeylineOfSanctity());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Leviathan");
        harness.assertNotOnBattlefield(player2, "Leviathan");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Bounce mode still returns one target when the other has left the battlefield")
    void returnsRemainingTargetWhenOtherLeaves() {
        Permanent departed = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent remaining = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(departed.getId(), remaining.getId()), null);
        gd.playerBattlefields.get(player2.getId()).remove(departed);
        gd.playerGraveyards.get(player2.getId()).add(departed.getCard());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(remaining.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(departed.getCard());
    }

    @Test
    @DisplayName("Bounce mode can't target the same permanent twice")
    void rejectsDuplicateBounceTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(target.getId(), target.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bounce mode can't target three permanents")
    void rejectsThreeBounceTargets() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AtlantisAttacks()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1},
                List.of(first.getId(), second.getId(), third.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cast by cascade, teamwork is offered when the caster's creatures can reach its power")
    @CardUsed({MaelstromWanderer.class})
    void cascadeOffersTeamwork() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());

        cascadeIntoAtlantisAttacks();

        assertThat(harness.optionLabels(player1)).contains(CastAnnouncer.PAY_FOR_ALL_MODES);
    }

    @Test
    @DisplayName("Cast by cascade, choosing to pay teamwork goes on to ask the targets of both modes")
    @CardUsed({MaelstromWanderer.class})
    void cascadePayingTeamworkAsksTargets() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        cascadeIntoAtlantisAttacks();

        harness.handleListChoice(player1, CastAnnouncer.PAY_FOR_ALL_MODES);

        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Cast by cascade, teamwork is offered even if the caster also controls a creature with negative power")
    @CardUsed({MaelstromWanderer.class, Ornithopter.class})
    void negativePowerCreatureDoesNotPreventTeamwork() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent weakened = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        weakened.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        assertThat(gqs.getEffectivePower(gd, weakened)).isEqualTo(-1);

        cascadeIntoAtlantisAttacks();

        // Tapping only the two 2-power creatures pays teamwork 4; the -1/1 needn't be tapped.
        assertThat(harness.optionLabels(player1)).contains(CastAnnouncer.PAY_FOR_ALL_MODES);
    }

    private void cascadeIntoAtlantisAttacks() {
        harness.setLibrary(player1, List.of(new AtlantisAttacks()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new MaelstromWanderer(), "{5}{U}{R}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
    }
}
