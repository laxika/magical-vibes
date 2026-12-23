package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChainerNightmareAdept;
import com.github.laxika.magicalvibes.cards.f.FieryEmancipation;
import com.github.laxika.magicalvibes.cards.h.HealersFlock;
import com.github.laxika.magicalvibes.cards.o.OrnithopterOfParadise;
import com.github.laxika.magicalvibes.cards.t.TheUnderworldCookbook;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Asmoranomardicadaistinaculdacar.class, OrnithopterOfParadise.class,
        TheUnderworldCookbook.class, FieryEmancipation.class, HealersFlock.class, ChainerNightmareAdept.class})
class AsmoranomardicadaistinaculdacarTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast from the graveyard for {B/R} with Chainer's permission after being discarded to it")
    void castsFromGraveyardForAlternateCost() {
        harness.addToBattlefield(player1, new ChainerNightmareAdept());
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Asmoranomardicadaistinaculdacar");
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castNaming(HandAlternativeCost.PRINTED_ID, () -> harness.castFromGraveyard(player1, 0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.assertNotInGraveyard(player1, "Asmoranomardicadaistinaculdacar");
    }

    @Test
    @CardUsed({Asmoranomardicadaistinaculdacar.class, ChainerNightmareAdept.class})
    @DisplayName("Is listed as castable from the graveyard only while {B/R} can be paid, with that cost to name")
    void graveyardViewOffersTheAlternateCost() {
        harness.addToBattlefield(player1, new ChainerNightmareAdept());
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        var availability = harness.getGameActionAvailabilityService();

        assertThat(availability.getPlayableFlashbackIndices(gd, player1.getId())).isEmpty();
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThat(availability.getPlayableFlashbackIndices(gd, player1.getId())).containsExactly(0);
        assertThat(harness.publishedGameState(player1).graveyards().getFirst().getFirst().alternativeCosts())
                .extracting(cost -> cost.id()).containsExactly(HandAlternativeCost.PRINTED_ID);
        // The mana cost it doesn't have can't be paid (CR 118.6).
        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A card discarded to pay The Underworld Cookbook's cost lets it be cast for {B/R}")
    void discardingToCookbookEnablesAlternateCost() {
        harness.addToBattlefield(player1, new TheUnderworldCookbook());
        harness.setHand(player1, List.of(new OrnithopterOfParadise(), new Asmoranomardicadaistinaculdacar()));
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.assertNotInHand(player1, "Asmoranomardicadaistinaculdacar");
    }

    @Test
    @DisplayName("Can be cast for {B/R} after discarding a card and searches for The Underworld Cookbook")
    void castsAfterDiscardingAndSearchesForCookbook() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        harness.setLibrary(player1, List.of(new TheUnderworldCookbook(), new OrnithopterOfParadise()));
        LibraryHistoryFixtures.discarded(gd, player1.getId(), 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Asmoranomardicadaistinaculdacar");
        harness.assertInHand(player1, "The Underworld Cookbook");
    }

    @Test
    @DisplayName("The alternate cost requires a discard this turn")
    void alternateCostRequiresDiscard() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Sacrificing two Foods makes a target creature deal 6 damage to itself")
    void sacrificesTwoFoodsToDestroyTargetCreature() {
        Permanent asmoranomardicadaistinaculdacar =
                harness.addToBattlefieldAndReturn(player1, new Asmoranomardicadaistinaculdacar());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());

        harness.activateAbility(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(asmoranomardicadaistinaculdacar),
                null,
                target.getId());
        List<Permanent> foods = findPermanents(player1, "Food");
        harness.handlePermanentChosen(player1, foods.get(0).getId());
        harness.handlePermanentChosen(player1, foods.get(1).getId());
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Food")).isOne();
        harness.assertNotOnBattlefield(player2, "Ornithopter of Paradise");
    }

    @Test
    @DisplayName("Can't be cast normally, as it has no mana cost")
    void cannotBypassHybridCostByCastingNormally() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        LibraryHistoryFixtures.discarded(gd, player1.getId(), 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Asmoranomardicadaistinaculdacar");
    }

    @Test
    @DisplayName("The alternate cost can be paid with red mana and the search can be declined")
    void canPayAlternateCostWithRedAndDeclineSearch() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        TheUnderworldCookbook cookbook = new TheUnderworldCookbook();
        harness.setLibrary(player1, List.of(cookbook));
        LibraryHistoryFixtures.discarded(gd, player1.getId(), 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Asmoranomardicadaistinaculdacar");
        harness.assertNotInHand(player1, "The Underworld Cookbook");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(cookbook);
    }

    @Test
    @DisplayName("An opponent's discard doesn't enable the alternate cost")
    void opponentsDiscardDoesNotEnableAlternateCost() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        LibraryHistoryFixtures.discarded(gd, player2.getId(), 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An accepted search may fail to find The Underworld Cookbook")
    void acceptedSearchCanFailToFindCookbook() {
        harness.setHand(player1, List.of(new Asmoranomardicadaistinaculdacar()));
        harness.setLibrary(player1, List.of(new TheUnderworldCookbook()));
        LibraryHistoryFixtures.discarded(gd, player1.getId(), 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        harness.assertNotInHand(player1, "The Underworld Cookbook");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's Food can't be sacrificed for the ability")
    void cannotPaySacrificeCostWithOpponentsFood() {
        harness.addToBattlefield(player1, new Asmoranomardicadaistinaculdacar());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player2, foodToken());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player2, "Food")).isOne();
    }

    @Test
    @DisplayName("The ability can target a creature its controller controls")
    void canTargetItsOwnControllerCreature() {
        harness.addToBattlefield(player1, new Asmoranomardicadaistinaculdacar());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(countPermanents(player1, "Food")).isZero();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ornithopter of Paradise");
        assertThat(target.getMarkedDamage()).isEqualTo(6);
    }

    @Test
    @DisplayName("The ability controller's damage tripling doesn't apply to an opponent's creature damaging itself")
    void damageMultiplierUsesTargetControllerRatherThanAbilityController() {
        harness.addToBattlefield(player1, new Asmoranomardicadaistinaculdacar());
        harness.addToBattlefield(player1, new FieryEmancipation());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(countPermanents(player1, "Food")).isZero();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(6);
    }

    @Test
    @DisplayName("The target's controller's damage tripling applies to the damage it deals to itself")
    void targetControllersDamageMultiplierAppliesToSelfDamage() {
        harness.addToBattlefield(player1, new Asmoranomardicadaistinaculdacar());
        harness.addToBattlefield(player2, new FieryEmancipation());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(countPermanents(player1, "Food")).isZero();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(18);
    }

    @Test
    @DisplayName("A target with lifelink gains its own controller life for the damage it deals to itself")
    void targetsLifelinkGainsLifeForItsController() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new Asmoranomardicadaistinaculdacar());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HealersFlock());
        harness.addToBattlefield(player1, foodToken());
        harness.addToBattlefield(player1, foodToken());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(countPermanents(player1, "Food")).isZero();
        harness.passBothPriorities();

        harness.assertLife(player2, 26);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player2, "Healer's Flock");
    }

    private Card foodToken() {
        Card food = new Card();
        food.setName("Food");
        food.setType(CardType.ARTIFACT);
        food.setToken(true);
        food.setSubtypes(List.of(CardSubtype.FOOD));
        return food;
    }
}
