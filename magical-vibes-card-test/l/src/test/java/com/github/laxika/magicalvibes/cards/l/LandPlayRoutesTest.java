package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.b.BalduvianTradingPost;
import com.github.laxika.magicalvibes.cards.c.CavernOfSouls;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.c.CourserOfKruphix;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.d.DirtcowlWurm;
import com.github.laxika.magicalvibes.cards.d.DjinnOfWishes;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GixYawgmothPraetor;
import com.github.laxika.magicalvibes.cards.g.GladeOfThePumpSpells;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HordeOfNotions;
import com.github.laxika.magicalvibes.cards.h.HowltoothHollow;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.StompingGround;
import com.github.laxika.magicalvibes.cards.t.TemporalAperture;
import com.github.laxika.magicalvibes.cards.v.Vesuva;
import com.github.laxika.magicalvibes.cards.v.VoltaicVisionary;
import com.github.laxika.magicalvibes.cards.x.XanatharGuildKingpin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/** A land is played once and reported once whatever zone it is played from and whatever its entering asks first. */
@CardUsed({BalduvianTradingPost.class, CavernOfSouls.class, ContainmentPriest.class, CourserOfKruphix.class,
        CrucibleOfWorlds.class, DirtcowlWurm.class, DjinnOfWishes.class, DryadArbor.class, Forest.class,
        GixYawgmothPraetor.class, GladeOfThePumpSpells.class, GrizzlyBears.class, HordeOfNotions.class,
        HowltoothHollow.class, LandEquilibrium.class, LotusVale.class, Mountain.class, StompingGround.class,
        TemporalAperture.class, Vesuva.class, VoltaicVisionary.class, XanatharGuildKingpin.class})
class LandPlayRoutesTest extends BaseCardTest {

    enum Route { HAND, GRAVEYARD, EXILE, OUTSIDE_THE_GAME, LIBRARY_TOP, RESOLVING_FROM_EXILE, RESOLVING_FROM_LIBRARY,
        RESOLVING_FROM_GRAVEYARD, HIDEAWAY }

    private Permanent wurm;

    private void play(Route route, Card land) {
        wurm = harness.addToBattlefieldAndReturn(player2, new DirtcowlWurm());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (ManaColor color : ManaColor.values()) {
            harness.addMana(player1, color, 4);
        }
        switch (route) {
            case HAND -> {
                harness.setHand(player1, List.of(land));
                harness.playLand(player1, 0);
            }
            case GRAVEYARD -> {
                harness.addToBattlefield(player1, new CrucibleOfWorlds());
                harness.setGraveyard(player1, List.of(land));
                harness.playLandFromGraveyard(player1, 0);
            }
            case EXILE -> {
                gd.addToExile(player1.getId(), land);
                gd.grantExilePlayPermission(land.getId(), player1.getId(), Duration.UNTIL_END_OF_TURN);
                harness.castFromExile(player1, land.getId());
            }
            case OUTSIDE_THE_GAME -> {
                gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(land)));
                gd.permitPlayFromOutsideGame("Wish", null, player1.getId(), Set.of(land.getId()), true, false);
                harness.castFromExile(player1, land.getId());
            }
            case LIBRARY_TOP -> {
                harness.addToBattlefield(player1, new CourserOfKruphix());
                harness.setLibrary(player1, List.of(land, new GrizzlyBears()));
                harness.castFromLibraryTop(player1);
            }
            case RESOLVING_FROM_EXILE -> {
                harness.setHand(player1, List.of(new GrizzlyBears()));
                harness.setLibrary(player2, List.of(land, new GrizzlyBears()));
                activate(addCreatureReady(player1, new GixYawgmothPraetor()), 1, player2);
                harness.handleCardChosen(player1, 0);
                harness.passBothPriorities();
                harness.castInTurn(player1, List.of(land.getId()));
            }
            case RESOLVING_FROM_LIBRARY -> {
                Permanent djinn = addCreatureReady(player1, new DjinnOfWishes());
                djinn.setCounterCount(CounterType.WISH, 3);
                harness.setLibrary(player1, List.of(land, new GrizzlyBears()));
                activate(djinn, null, null);
                harness.passBothPriorities();
                harness.handleMayAbilityChosen(player1, true);
            }
            case RESOLVING_FROM_GRAVEYARD -> {
                land.setSubtypes(List.of(CardSubtype.ELEMENTAL));
                Permanent horde = addCreatureReady(player1, new HordeOfNotions());
                harness.setGraveyard(player1, List.of(land));
                harness.activateAbility(player1, indexOf(horde), 0, null, land.getId(), Zone.GRAVEYARD);
                harness.passBothPriorities();
                harness.handleMayAbilityChosen(player1, true);
            }
            case HIDEAWAY -> {
                Permanent hollow = harness.addToBattlefieldAndReturn(player1, new HowltoothHollow());
                gd.setImprintedCard(hollow.getCard(), land);
                gd.addToExile(player1.getId(), land);
                activate(hollow, null, null);
                harness.passBothPriorities();
                harness.handleMayAbilityChosen(player1, true);
            }
        }
    }

    private int indexOf(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private void activate(Permanent source, Integer xValue, Player target) {
        harness.activateAbility(player1, indexOf(source), 0, xValue, target == null ? null : target.getId());
    }

    private void assertPlayedOnce(Card land) {
        assertPlayCountedOnce();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getOriginalCard() == land).hasSize(1);
    }

    private void assertPlayCountedOnce() {
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        resolveAllTriggers();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land that asks nothing is played once")
    void plainLand(Route route) {
        Card land = new Forest();
        play(route, land);
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land that enters as a copy is played once")
    void copyingLand(Route route) {
        Permanent copied = harness.addToBattlefieldAndReturn(player2, new Forest());
        Card land = new Vesuva();
        play(route, land);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, copied.getId());
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land that asks for a sacrifice before it enters is played once")
    void landAskingBeforeItEnters(Route route) {
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card land = new BalduvianTradingPost();
        play(route, land);
        harness.handlePermanentChosen(player1, mountain.getId());
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land that asks for life as it enters is played once")
    void landAskingForLife(Route route) {
        Card land = new StompingGround();
        play(route, land);
        harness.handleMayAbilityChosen(player1, true);
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land that asks for a creature type as it enters is played once")
    void landAskingForACreatureType(Route route) {
        Card land = new CavernOfSouls();
        play(route, land);
        harness.handleListChoice(player1, "GOBLIN");
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land played under Land Equilibrium is played once although a land is chosen to sacrifice")
    void landUnderLandEquilibrium(Route route) {
        harness.addToBattlefield(player2, new LandEquilibrium());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card land = new Forest();
        play(route, land);
        harness.handlePermanentChosen(player1, mountain.getId());
        assertPlayedOnce(land);
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A land put into the graveyard because its sacrifice is declined was played once")
    void playedLandThatIsNotPaidForGoesToTheGraveyard(Route route) {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());

        play(route, new LotusVale());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        harness.assertNotOnBattlefield(player1, "Lotus Vale");
        assertPlayCountedOnce();
    }

    @ParameterizedTest
    @EnumSource(Route.class)
    @DisplayName("A creature land exiled instead of entering was played once")
    void playedLandThatIsExiledInstead(Route route) {
        harness.addToBattlefield(player2, new ContainmentPriest());

        play(route, new DryadArbor());

        harness.assertNotOnBattlefield(player1, "Dryad Arbor");
        assertPlayCountedOnce();
    }

    private void playExiledWithVoltaicVisionary(Supplier<Card> land, Runnable answers) {
        Permanent visionary = addCreatureReady(player1, new VoltaicVisionary());
        harness.setLibrary(player1, List.of(land.get(), new GrizzlyBears()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player1, indexOf(visionary), 0, null, null);
        harness.passBothPriorities();
        harness.castFromExile(player1, gd.getPlayerExiledCards(player1.getId()).getFirst().getId());
        answers.run();
        resolveAllTriggers();
        assertThat(visionary.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("A land exiled with a creature is a card exiled with it played, though it enters as a copy")
    void copyingLandExiledWithSource() {
        Permanent copied = harness.addToBattlefieldAndReturn(player2, new Forest());
        playExiledWithVoltaicVisionary(Vesuva::new, () -> {
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, copied.getId());
        });
    }

    @Test
    @DisplayName("A land exiled with a creature is a card exiled with it played, though it asks before it enters")
    void askingLandExiledWithSource() {
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        playExiledWithVoltaicVisionary(BalduvianTradingPost::new,
                () -> harness.handlePermanentChosen(player1, mountain.getId()));
    }

    @Test
    @DisplayName("A land exiled with a creature that asks nothing is a card exiled with it played")
    void plainLandExiledWithSource() {
        playExiledWithVoltaicVisionary(Forest::new, () -> { });
    }

    private void revealWithTemporalAperture(Card top) {
        Permanent aperture = harness.addToBattlefieldAndReturn(player1, new TemporalAperture());
        harness.setLibrary(player1, List.of(top));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, indexOf(aperture), 0, null, null);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A land played from the library's top without paying its mana cost costs nothing")
    void freeLandFromTheLibrarysTop() {
        revealWithTemporalAperture(new GladeOfThePumpSpells());

        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
    }

    @Test
    @DisplayName("Playing an opponent's top land leaves the free play of your own top card")
    void opponentsTopLandKeepsYourOwnFreePlay() {
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.addToBattlefield(player1, new XanatharGuildKingpin());
        harness.forceActivePlayer(player1);
        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        revealWithTemporalAperture(new GrizzlyBears());

        harness.castFromLibraryTopOf(player1, player2);
        harness.assertOnBattlefield(player1, "Forest");
        harness.castFromLibraryTopOf(player1, player1);

        assertThat(gd.stack).hasSize(1);
    }
}
