package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BorealDruid;
import com.github.laxika.magicalvibes.cards.b.BorealShelf;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredPlains;
import com.github.laxika.magicalvibes.cards.t.TimberProtector;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Avalanche.class, BorealDruid.class, BorealShelf.class, Plains.class, SnowCoveredForest.class,
        SnowCoveredPlains.class, TimberProtector.class})
class AvalancheTest extends BaseCardTest {

    private Permanent snowLand(Player controller) {
        return harness.addToBattlefieldAndReturn(controller, new SnowCoveredPlains());
    }

    private List<UUID> battlefieldIds(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream().map(Permanent::getId).toList();
    }

    @Test
    @DisplayName("X=2 destroys two target snow lands")
    void destroysTwoSnowLands() {
        Permanent s1 = snowLand(player2);
        Permanent s2 = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6); // X=2: {2}{2}{R}{R}

        harness.castSorcery(player1, 0, 2, List.of(s1.getId(), s2.getId()));
        harness.passBothPriorities();

        assertThat(battlefieldIds(player2)).doesNotContain(s1.getId(), s2.getId());
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getId())
                .contains(s1.getCard().getId(), s2.getCard().getId());
    }

    @Test
    @DisplayName("X=0 destroys nothing")
    void xZeroDestroysNothing() {
        Permanent snow = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 4); // X=0: {2}{R}{R}

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(battlefieldIds(player2)).contains(snow.getId());
    }

    @Test
    @DisplayName("Requires exactly X snow land targets")
    void requiresExactlyXTargets() {
        Permanent snow = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6); // X=2: {2}{2}{R}{R}

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 2, List.of(snow.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target that stops being snow before resolution is illegal")
    void targetThatStopsBeingSnowBeforeResolutionIsIllegal() {
        Permanent snow = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 5); // X=1: {2}{R}{R}
        harness.castSorcery(player1, 0, 1, List.of(snow.getId()));

        TestCards.mutableCard(snow).setSupertypes(EnumSet.of(CardSupertype.BASIC));
        harness.passBothPriorities();

        assertThat(battlefieldIds(player2)).contains(snow.getId());
    }

    @Test
    @DisplayName("Cannot target a non-snow land")
    void cannotTargetNonSnowLand() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 5); // X=1

        UUID plainsId = plains.getId();
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, List.of(plainsId)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("snow lands");
    }

    @Test
    @DisplayName("Only still-legal targets are destroyed when one land stops being snow")
    void destroysOnlyStillLegalTargets() {
        Permanent changed = snowLand(player2);
        Permanent unchanged = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castSorcery(player1, 0, 2, List.of(changed.getId(), unchanged.getId()));

        TestCards.mutableCard(changed).setSupertypes(EnumSet.of(CardSupertype.BASIC));
        harness.passBothPriorities();

        assertThat(battlefieldIds(player2)).contains(changed.getId()).doesNotContain(unchanged.getId());
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getId())
                .contains(unchanged.getCard().getId()).doesNotContain(changed.getCard().getId());
    }

    @Test
    @DisplayName("Snow lands controlled by either player can be targeted")
    void destroysSnowLandsOfBothPlayers() {
        Permanent ownLand = snowLand(player1);
        Permanent opposingLand = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, 2, List.of(ownLand.getId(), opposingLand.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Snow-Covered Plains");
        harness.assertNotOnBattlefield(player2, "Snow-Covered Plains");
        harness.assertInGraveyard(player1, "Snow-Covered Plains");
        harness.assertInGraveyard(player2, "Snow-Covered Plains");
    }

    @Test
    @CardUsed({Avalanche.class, BorealShelf.class})
    @DisplayName("Destroys a nonbasic snow land")
    void destroysNonbasicSnowLand() {
        Permanent shelf = harness.addToBattlefieldAndReturn(player2, new BorealShelf());
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, 1, List.of(shelf.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Boreal Shelf");
        harness.assertInGraveyard(player2, "Boreal Shelf");
    }

    @Test
    @CardUsed({Avalanche.class, BorealDruid.class})
    @DisplayName("Cannot target a snow permanent that isn't a land")
    void cannotTargetSnowCreature() {
        Permanent druid = harness.addToBattlefieldAndReturn(player2, new BorealDruid());
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, List.of(druid.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({Avalanche.class, SnowCoveredForest.class, SnowCoveredPlains.class, TimberProtector.class})
    @DisplayName("An indestructible snow land survives while the other target is destroyed")
    void indestructibleSnowLandSurvives() {
        harness.addToBattlefield(player2, new TimberProtector());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new SnowCoveredForest());
        Permanent plains = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, 2, List.of(forest.getId(), plains.getId()));
        harness.passBothPriorities();

        assertThat(battlefieldIds(player2)).contains(forest.getId()).doesNotContain(plains.getId());
        harness.assertInGraveyard(player2, "Snow-Covered Plains");
        harness.assertNotInGraveyard(player2, "Snow-Covered Forest");
    }

    @Test
    @DisplayName("Cannot choose more snow land targets than X")
    void cannotChooseMoreThanXTargets() {
        Permanent first = snowLand(player2);
        Permanent second = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1,
                List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The same snow land cannot be chosen twice for X=2")
    void cannotChooseDuplicateTargets() {
        Permanent snow = snowLand(player2);
        harness.setHand(player1, List.of(new Avalanche()));
        harness.addMana(player1, ManaColor.RED, 6);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 2,
                List.of(snow.getId(), snow.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
}
