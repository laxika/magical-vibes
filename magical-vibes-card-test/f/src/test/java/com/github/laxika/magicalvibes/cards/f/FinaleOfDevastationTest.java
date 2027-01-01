package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.d.DesecratedTomb;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.u.UginsConjurant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FinaleOfDevastation.class, OppositionAgent.class, AirElemental.class, GrizzlyBears.class, LlanowarElves.class,
        UginsConjurant.class,
        DesecratedTomb.class,
        GrafdiggersCage.class})
class FinaleOfDevastationTest extends BaseCardTest {

    @Test
    @DisplayName("Searches either zone for a creature with mana value at most X")
    void searchesLibraryAndGraveyardWithinX() {
        Card libraryBear = new GrizzlyBears();
        Card libraryAirElemental = new AirElemental();
        Card graveyardBear = new GrizzlyBears();
        Card graveyardAirElemental = new AirElemental();
        harness.setLibrary(player1, libraryBear, libraryAirElemental);
        harness.setGraveyard(player1, List.of(graveyardBear, graveyardAirElemental));

        castFinale(2);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                harness.getGameData().interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        assertThat(choice.params().cards()).containsExactly(libraryBear, graveyardBear);

        harness.handleCardFound(player1, graveyardBear);

        assertThat(harness.getGameData().playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == graveyardBear);
        assertThat(harness.getGameData().playerGraveyards.get(player1.getId())).doesNotContain(graveyardBear);
        assertThat(harness.getGameData().playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(libraryBear, libraryAirElemental);
    }

    @Test
    @DisplayName("At X=10, gives all controlled creatures +X/+X and haste")
    void givesBonusAtTen() {
        Card libraryCreature = new LlanowarElves();
        harness.setLibrary(player1, libraryCreature);
        harness.addToBattlefield(player1, new GrizzlyBears());

        castFinale(10);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                harness.getGameData().interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        harness.handleCardFound(player1, libraryCreature);

        GameData gd = harness.getGameData();
        Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .findFirst().orElseThrow();
        Permanent elves = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() == libraryCreature)
                .findFirst().orElseThrow();
        assertThat(elves.getEnteredFromZone()).isEqualTo(Zone.LIBRARY);
        assertThat(elves.getEnteredFromGraveyardOwnerId()).isNull();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, bears)).isEqualTo(12);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, bears)).isEqualTo(12);
        assertThat(harness.getGameQueryService().hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, elves)).isEqualTo(11);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, elves)).isEqualTo(11);
        assertThat(harness.getGameQueryService().hasKeyword(gd, elves, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("No bonus below ten")
    void noBonusBelowTen() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, creature);
        castFinale(9);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, creature);

        GameData gd = harness.getGameData();
        Permanent permanent = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, permanent)).isEqualTo(2);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, permanent)).isEqualTo(2);
        assertThat(harness.getGameQueryService().hasKeyword(gd, permanent, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Bonus without finding creature only affects existing own creatures and expires")
    void bonusWithoutFindingCreatureOnlyAffectsExistingOwnCreaturesAndExpires() {
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        castFinale(12);
        harness.handleMayAbilityChosen(player1, true);

        GameData gd = harness.getGameData();
        Permanent own = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent opposing = gd.playerBattlefields.get(player2.getId()).getFirst();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, own)).isEqualTo(14);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, own)).isEqualTo(14);
        assertThat(harness.getGameQueryService().hasKeyword(gd, own, Keyword.HASTE)).isTrue();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, opposing)).isEqualTo(2);
        assertThat(harness.getGameQueryService().hasKeyword(gd, opposing, Keyword.HASTE)).isFalse();

        harness.addToBattlefield(player1, new LlanowarElves());
        Permanent later = gd.playerBattlefields.get(player1.getId()).getLast();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, later)).isEqualTo(1);
        assertThat(harness.getGameQueryService().hasKeyword(gd, later, Keyword.HASTE)).isFalse();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(harness.getGameQueryService().getEffectivePower(gd, own)).isEqualTo(2);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, own)).isEqualTo(2);
        assertThat(harness.getGameQueryService().hasKeyword(gd, own, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Bonus still applies when library search finds nothing by choice")
    void bonusStillAppliesWhenLibrarySearchFindsNothingByChoice() {
        harness.setLibrary(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new GrizzlyBears());
        castFinale(10);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        GameData gd = harness.getGameData();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Permanent creature = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, creature)).isEqualTo(12);
        assertThat(harness.getGameQueryService().hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A creature with X in its cost gets the bonus before state-based actions")
    void creatureWithXInItsCostGetsBonusBeforeStateBasedActions() {
        Card creature = new UginsConjurant();
        harness.setLibrary(player1, creature);
        castFinale(10);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, creature);

        GameData gd = harness.getGameData();
        harness.assertOnBattlefield(player1, "Ugin's Conjurant");
        Permanent permanent = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(harness.getGameQueryService().getEffectivePower(gd, permanent)).isEqualTo(10);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, permanent)).isEqualTo(10);
        assertThat(harness.getGameQueryService().hasKeyword(gd, permanent, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Without the library the only creature in the graveyard is found unasked and leaves it as one event")
    void onlyGraveyardCreatureIsFoundUnasked() {
        Card bears = new GrizzlyBears();
        harness.addToBattlefield(player1, new DesecratedTomb());
        harness.setLibrary(player1, new LlanowarElves());
        harness.setGraveyard(player1, List.of(bears));
        castFinale(2);

        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Bat")).hasSize(1);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
    }

    @Test
    @DisplayName("Under Grafdigger's Cage no creature is offered from the library or the graveyard, and the bonus still applies")
    void creaturesThatCannotEnterAreNotOffered() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.setLibrary(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        castFinale(10);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(11);
        assertThat(gqs.hasKeyword(gd, elves, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Under an opponent's Opposition Agent, the found creature is exiled instead of entering")
    void oppositionAgentExilesTheFoundCreature() {
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, bears);
        harness.setGraveyard(player1, List.of());
        harness.addToBattlefield(player2, new OppositionAgent());
        castFinale(2);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player2, bears);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears);
        assertThat(ExilePlayPermissions.holder(gd, bears.getId())).isEqualTo(player2.getId());
    }

    private void castFinale(int xValue) {
        harness.setHand(player1, List.of(new FinaleOfDevastation()));
        harness.addMana(player1, ManaColor.GREEN, xValue + 2);
        harness.castAndResolveSorcery(player1, 0, xValue);
    }
}
