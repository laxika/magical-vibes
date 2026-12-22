package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzogMoriasRuin.class, AirElemental.class, Forest.class, GrizzlyBears.class, Unsummon.class})
class AzogMoriasRuinTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys an opponent's creature and that player amasses Goblins equal to its power")
    void destroysAnOpposingCreatureAndItsControllerAmassesGoblinsByPower() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        castAzog(target.getId());

        harness.assertNotOnBattlefield(player2, "Air Elemental");
        harness.assertInGraveyard(player2, "Air Elemental");
        Permanent army = findPermanent(player2, "Goblin Army");
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(army.getCard().getSubtypes()).containsExactly(CardSubtype.GOBLIN, CardSubtype.ARMY);
    }

    @Test
    @DisplayName("Destroying your own creature has you amass Goblins and draw a card")
    void destroysYourCreatureAmassesAndDraws() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));

        castAzog(target.getId());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
        assertThat(findPermanent(player1, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("An existing Army gets the counters and becomes a Goblin instead of a new token being created")
    void addsCountersAndGoblinSubtypeToAnExistingArmy() {
        Permanent army = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentGrants.subtype(gd, army, CardSubtype.ARMY);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        castAzog(target.getId());

        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(PermanentGrants.subtypesOf(gd, army)).contains(CardSubtype.ARMY, CardSubtype.GOBLIN);
    }

    @Test
    @DisplayName("With no target chosen, no player amasses")
    void doesNothingWhenTheOptionalTargetIsDeclined() {
        harness.castFromHand(player1, new AzogMoriasRuin(), "{2}{B}");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AzogMoriasRuin()));
        addManaForAzog();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("another creature");
    }

    @Test
    @DisplayName("X is the destroyed creature's power as it last existed")
    void usesTheTargetsModifiedPowerBeforeDestruction() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.getCounters().put(CounterType.PLUS_ONE_PLUS_ONE, 3);

        castAzog(target.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(findPermanent(player2, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Its controller still amasses and you still draw when the creature isn't destroyed")
    void amassesAndDrawsEvenWhenYourCreatureIsIndestructible() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, target, Keyword.INDESTRUCTIBLE);
        harness.setLibrary(player1, List.of(new Forest()));

        castAzog(target.getId());

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
        assertThat(findPermanent(player1, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Amassing 0 still makes the chosen Army a Goblin")
    void zeroPowerStillMakesAnExistingArmyAGoblinAndDraws() {
        Permanent army = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        PermanentGrants.subtype(gd, army, CardSubtype.ARMY);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, target, -2);
        harness.setLibrary(player1, List.of(new Forest()));

        castAzog(target.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(PermanentGrants.subtypesOf(gd, army)).contains(CardSubtype.ARMY, CardSubtype.GOBLIN);
        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
    }

    @Test
    @DisplayName("The destroyed creature's controller chooses which of their Armies is amassed")
    void theTargetsControllerChoosesWhichArmyReceivesCounters() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentGrants.subtype(gd, first, CardSubtype.ARMY);
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentGrants.subtype(gd, second, CardSubtype.ARMY);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        castAzog(target.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, second.getId());
        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(PermanentGrants.subtypesOf(gd, first)).doesNotContain(CardSubtype.GOBLIN);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(PermanentGrants.subtypesOf(gd, second)).contains(CardSubtype.GOBLIN);
        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
    }

    @Test
    @DisplayName("Destroying a creature you control but don't own has you, not its owner, amass and draw")
    void stolenCreaturesControllerAmassesAndDraws() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        setOwnerAndController(target, player2, player1);
        harness.setLibrary(player1, List.of(new Forest()));

        castAzog(target.getId());

        harness.assertInGraveyard(player2, "Air Elemental");
        harness.assertInHand(player1, "Forest");
        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
        assertThat(findPermanent(player1, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Destroying a player's only Army has them create a new Goblin Army token")
    void destroyingTheOnlyArmyCreatesANewArmy() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        PermanentGrants.subtype(gd, target, CardSubtype.ARMY);

        castAzog(target.getId());

        harness.assertInGraveyard(player2, "Air Elemental");
        assertThat(findPermanent(player2, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @CardUsed(Unsummon.class)
    @DisplayName("If the target leaves the battlefield before the ability resolves, no player amasses or draws")
    void illegalTargetMeansNoAmassAndNoDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new AzogMoriasRuin()));
        addManaForAzog();
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player1, "Forest");
        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
    }

    private void castAzog(UUID targetId) {
        harness.setHand(player1, List.of(new AzogMoriasRuin()));
        addManaForAzog();
        harness.castCreature(player1, 0, targetId);
        resolveAllTriggers();
    }

    private void addManaForAzog() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
