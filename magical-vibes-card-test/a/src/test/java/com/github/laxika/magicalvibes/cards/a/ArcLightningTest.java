package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.CastRequest;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.f.ForceAway;
import com.github.laxika.magicalvibes.cards.h.HowlOfTheHorde;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.s.SaguMauler;
import com.github.laxika.magicalvibes.cards.s.SarkhanTheDragonspeaker;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcLightning.class, AlpineGrizzly.class, ForceAway.class, SaguMauler.class,
        SarkhanTheDragonspeaker.class})
class ArcLightningTest extends BaseCardTest {

    @Test
    void dealsAllDamageToOneTarget() {
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(player2.getId(), 3));
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Must have a target: it names one, two, or three targets")
    void requiresATarget() {
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Arc Lightning");
    }

    @Test
    void dividesDamageAmongTwoTargets() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Alpine Grizzly");
        harness.assertLife(player2, 19);
    }

    @Test
    void dividesDamageAmongThreeTargets() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0,
                Map.of(first.getId(), 1, second.getId(), 1, player2.getId(), 1));
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        harness.assertLife(player2, 19);
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(p -> p.getMarkedDamage() == 1);
    }

    @Test
    void assignmentsMustSumToThree() {
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(player2.getId(), 4))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void everyTargetMustReceivePositiveDamage() {
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(player2.getId(), 3, player1.getId(), 0))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotChooseNoTargets() {
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canDamageControllerAndTheirCreature() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player1, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 2, player1.getId(), 1));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Alpine Grizzly");
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }

    @Test
    void dividedDamageRemovesPlaneswalkerLoyalty() {
        Permanent sarkhan = harness.enterBattlefieldAndReturn(player2, new SarkhanTheDragonspeaker());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(sarkhan.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(sarkhan.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Sarkhan, the Dragonspeaker");
        harness.assertLife(player2, 19);
    }

    @Test
    void cannotTargetOpponentsHexproofCreature() {
        Permanent mauler = harness.addToBattlefieldAndReturn(player2, new SaguMauler());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(mauler.getId(), 2, player2.getId(), 1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canTargetOwnHexproofCreature() {
        Permanent mauler = harness.addToBattlefieldAndReturn(player1, new SaguMauler());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(mauler.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(mauler.getMarkedDamage()).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Sagu Mauler");
        harness.assertLife(player2, 19);
    }

    @Test
    void damageAssignedToRemovedTargetIsNotRedistributed() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning(), new ForceAway()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 2, player2.getId(), 1));
        harness.castAndResolveInstant(player1, 0, grizzly.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Alpine Grizzly");
        harness.assertInHand(player2, "Alpine Grizzly");
        harness.assertLife(player2, 19);
        harness.assertInGraveyard(player1, "Arc Lightning");
    }

    @Test
    void doesNotResolveWhenItsOnlyTargetLeavesBattlefield() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning(), new ForceAway()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 3));
        harness.castAndResolveInstant(player1, 0, grizzly.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Alpine Grizzly");
        harness.assertInHand(player2, "Alpine Grizzly");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Arc Lightning");
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("The division can't add up to less than three damage")
    void assignmentsCannotSumToLessThanThree() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 1, player2.getId(), 1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed(AbzanBanner.class)
    @DisplayName("A noncreature artifact can't be one of the targets")
    void cannotTargetNoncreatureArtifact() {
        Permanent banner = harness.addToBattlefieldAndReturn(player2, new AbzanBanner());
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(banner.getId(), 1, player2.getId(), 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed(HowlOfTheHorde.class)
    @DisplayName("A copy given a new target deals all the damage divided to the old one to it")
    void copyWithNewTargetKeepsTheDivision() {
        harness.setHand(player1, List.of(new HowlOfTheHorde(), new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.castSorcery(player1, 0, Map.of(player2.getId(), 3));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({HowlOfTheHorde.class, IvoryMask.class})
    @DisplayName("A copy can't be given a player it already targets as the new target for another part of its damage")
    void copyCannotTargetTheSamePlayerTwice() {
        // The caster has shroud and the creature leaves, so the opponent is the only legal target left: neither
        // target can change, not even as part of a swap.
        harness.addToBattlefield(player1, new IvoryMask());
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setHand(player1, List.of(new HowlOfTheHorde(), new ArcLightning(), new ForceAway()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.castSorcery(player1, 0, Map.of(grizzly.getId(), 2, player2.getId(), 1));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, grizzly.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        resolveAllTriggers();
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed(FutureSight.class)
    @DisplayName("Cast from the top of the library, its damage is dealt as divided when cast")
    void libraryTopCastDealsDamageAsDivided() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        harness.setLibrary(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.ensurePriority(player1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder()
                .damageAssignments(Map.of(grizzly.getId(), 2, player2.getId(), 1)).build());
        harness.passBothPriorities();

        assertThat(grizzly.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Cast from exile, its damage is dealt as divided when cast")
    void exileCastDealsDamageAsDivided() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        ArcLightning arc = exileWithPlayPermission(player1, new ArcLightning());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(arc.getId())
                .damageAssignments(Map.of(grizzly.getId(), 2, player2.getId(), 1)).build());
        harness.passBothPriorities();

        assertThat(grizzly.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player2, 19);
    }

    @Test
    @CardUsed(Twincast.class)
    @DisplayName("A copy's two targets can be swapped, and each part of the damage goes to its new target")
    void copySwapsTargetsKeepingTheDivision() {
        Permanent grizzly = harness.addToBattlefieldAndReturn(player2, new AlpineGrizzly());
        ArcLightning arc = new ArcLightning();
        harness.setHand(player1, List.of(arc, new Twincast()));
        harness.addMana(player1, ManaColor.RED, 3);
        Map<java.util.UUID, Integer> division = new java.util.LinkedHashMap<>();
        division.put(grizzly.getId(), 2);
        division.put(player2.getId(), 1);
        harness.castSorcery(player1, 0, division);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, arc.getId());

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        // The creature is the opponent's old target now, so the second target has to change.
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, grizzly.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(grizzly.getMarkedDamage()).isEqualTo(1);
    }
}
