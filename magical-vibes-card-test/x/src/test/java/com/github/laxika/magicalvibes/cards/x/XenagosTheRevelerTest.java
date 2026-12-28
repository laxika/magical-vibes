package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.n.NyleasEmissary;
import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({XenagosTheReveler.class, BronzeSable.class, Forest.class, Mountain.class,
        LightningStrike.class, GrafdiggersCage.class, NyleasEmissary.class})
class XenagosTheRevelerTest extends BaseCardTest {

    @Test
    @DisplayName("+1 adds one mana per creature in any combination of red and green")
    void plusOneAddsManaPerCreature() {
        Permanent xenagos = addReadyXenagos(3);
        harness.addToBattlefield(player1, new BronzeSable());
        harness.addToBattlefield(player1, new BronzeSable());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, ManaColor.RED.name());
        harness.handleListChoice(player1, ManaColor.GREEN.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(xenagos.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("0 creates a hasty 2/2 red and green Satyr token")
    void zeroCreatesSatyrToken() {
        Permanent xenagos = addReadyXenagos(3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        Permanent satyr = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(satyr.getCard().getPower()).isEqualTo(2);
        assertThat(satyr.getCard().getToughness()).isEqualTo(2);
        assertThat(satyr.getCard().getSubtypes()).contains(CardSubtype.SATYR);
        assertThat(gqs.hasKeyword(gd, satyr, Keyword.HASTE)).isTrue();
        assertThat(xenagos.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("-6 exiles seven cards and puts chosen creatures and lands onto the battlefield")
    void minusSixPutsChosenCreaturesAndLandsOntoBattlefield() {
        Permanent xenagos = addReadyXenagos(6);
        Card forest = new Forest();
        Card sable = new BronzeSable();
        Card strike = new LightningStrike();
        Card mountain = new Mountain();
        Card strike2 = new LightningStrike();
        Card forest2 = new Forest();
        Card sable2 = new BronzeSable();
        setLibrary(forest, sable, strike, mountain, strike2, forest2, sable2);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(
                forest.getId(), sable.getId(), mountain.getId(), forest2.getId(), sable2.getId());
        assertThat(choice.onto().rest()).isEqualTo(LookDestination.EXILE);

        harness.handleMultipleCardsChosen(player1, List.of(forest.getId(), sable.getId(), mountain.getId()));

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player1, "Bronze Sable");
        harness.assertOnBattlefield(player1, "Mountain");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Lightning Strike", "Lightning Strike", "Forest", "Bronze Sable");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(xenagos.getCounterCount(CounterType.LOYALTY)).isZero();
    }

    @Test
    @DisplayName("-6 may put nothing onto the battlefield and exiles all seven cards")
    void minusSixMayPutNothing() {
        addReadyXenagos(6);
        Card strike = new LightningStrike();
        setLibrary(strike, new LightningStrike(), new LightningStrike(), new LightningStrike(), new LightningStrike(), new LightningStrike(), new LightningStrike());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().isToken());
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName)
                .containsExactly("Lightning Strike", "Lightning Strike", "Lightning Strike", "Lightning Strike", "Lightning Strike", "Lightning Strike", "Lightning Strike");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void plusOneWithNoCreaturesAddsNoMana() {
        Permanent xenagos = addReadyXenagos(3);
        harness.addToBattlefield(player2, new BronzeSable());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(xenagos.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    void plusOneCountsCreaturesOnResolutionAndAllowsOnlyGreen() {
        addReadyXenagos(3);
        harness.addToBattlefield(player1, new BronzeSable());
        harness.addToBattlefield(player2, new BronzeSable());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        harness.addToBattlefield(player1, new BronzeSable());
        harness.passBothPriorities();
        harness.handleListChoice(player1, ManaColor.GREEN.name());
        harness.handleListChoice(player1, ManaColor.GREEN.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void minusSixExilesAllCardsBeforeChoosing() {
        addReadyXenagos(6);
        Card creature = new BronzeSable();
        Card land = new Forest();
        Card instant = new LightningStrike();
        setLibrary(creature, land, instant);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(creature, land, instant);
    }

    @Test
    void minusSixCanDeclineEligibleCardsWithShortLibrary() {
        addReadyXenagos(6);
        Card creature = new BronzeSable();
        Card land = new Forest();
        setLibrary(creature, land);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(creature, land);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    void minusSixPutsCreatureOntoBattlefieldFromExileDespiteGrafdiggersCage() {
        addReadyXenagos(6);
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card creature = new BronzeSable();
        Card land = new Forest();
        setLibrary(creature, land);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), land.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactlyInAnyOrder(creature, land);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allSatisfy(permanent -> assertThat(permanent.getEnteredFromZone()).isEqualTo(Zone.EXILE));
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void minusSixPutsBestowCardOntoBattlefieldAsCreature() {
        addReadyXenagos(6);
        Card emissary = new NyleasEmissary();
        setLibrary(emissary);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(emissary.getId()));

        Permanent permanent = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(permanent.getCard()).isSameAs(emissary);
        assertThat(gqs.isCreature(gd, permanent)).isTrue();
        assertThat(permanent.getCard().isAura()).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    void zeroCreatesExactlyOneRedAndGreenTokenForController() {
        addReadyXenagos(3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList();
        assertThat(tokens).hasSize(1);
        assertThat(tokens.getFirst().getCard().getColors())
                .containsExactlyInAnyOrder(CardColor.RED, CardColor.GREEN);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    void minusSixLeavesEighthCardInLibrary() {
        addReadyXenagos(6);
        Card eighth = new Forest();
        setLibrary(new LightningStrike(), new LightningStrike(), new LightningStrike(),
                new LightningStrike(), new LightningStrike(), new LightningStrike(),
                new LightningStrike(), eighth);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(7).doesNotContain(eighth);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(eighth);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void minusSixWithEmptyLibraryDoesNotRequestChoice() {
        addReadyXenagos(6);
        setLibrary();

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    private Permanent addReadyXenagos(int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new XenagosTheReveler());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }

    private void setLibrary(Card... cards) {
        harness.setLibrary(player1, List.of(cards));
    }
}
