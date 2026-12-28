package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.w.WormsOfTheEarth;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.t.TorporOrb;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.networking.model.ActivatedAbilityView;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.cards.r.RampagingBaloths;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.s.SteppeLynx;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HallowedMoonlight;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({YedoraGraveGardener.class, RampagingBaloths.class, TorporOrb.class, GrizzlyBears.class,
        HallowedMoonlight.class, GrafdiggersCage.class, WormsOfTheEarth.class})
class YedoraGraveGardenerTest extends BaseCardTest {

    @Test
    void mayDeclineReturningCreature() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void doesNotTriggerForItsOwnDeath() {
        Permanent yedora = harness.addToBattlefieldAndReturn(player1, new YedoraGraveGardener());
        yedora.setMarkedDamage(5);

        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Yedora, Grave Gardener");
    }

    @Test
    void doesNotTriggerForOpponentsCreature() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void doesNotTriggerForTokenCreature() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        GrizzlyBears token = new GrizzlyBears();
        token.setToken(true);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, token);
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void returnsCreatureToOwnerRatherThanController() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        GrizzlyBears card = new GrizzlyBears();
        card.setOwnerId(player2.getId());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(card.getId());
                    assertThat(permanent.isFaceDown()).isTrue();
                    assertThat(gqs.getEffectiveCardTypes(gd, permanent)).containsExactly(CardType.LAND);
                });
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(card.getId()));
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void triggersWhenYedoraAndAnotherCreatureDieSimultaneously() {
        Permanent yedora = harness.addToBattlefieldAndReturn(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        yedora.setMarkedDamage(5);
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Yedora, Grave Gardener");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(bears.getCard().getId());
                    assertThat(permanent.isFaceDown()).isTrue();
                });
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotReturnCreatureThatLeftGraveyard() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        GrizzlyBears card = new GrizzlyBears();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        bears.setMarkedDamage(2);
        harness.runStateBasedActions();

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(card));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }

    @Test
    void oldTriggerCannotReturnCreatureAfterItLeavesGraveyardAndDiesAgain() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        GrizzlyBears card = new GrizzlyBears();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        bears.setMarkedDamage(2);
        harness.runStateBasedActions();

        harness.setGraveyard(player1, List.of());
        Permanent reanimated = harness.enterBattlefieldAndReturn(player1, card);
        reanimated.setMarkedDamage(2);
        harness.runStateBasedActions();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void hallowedMoonlightDoesNotExileReturningForest() {
        harness.setHand(player1, List.of(new HallowedMoonlight()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0);
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(bears.getCard().getId());
                    assertThat(permanent.isFaceDown()).isTrue();
                    assertThat(gqs.getEffectiveCardTypes(gd, permanent)).containsExactly(CardType.LAND);
                });
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(bears.getCard());
    }

    @Test
    void mayReturnAnotherNontokenCreatureAsFaceDownForest() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(bears.getCard().getId()))
                .findFirst().orElseThrow();
        assertThat(returned.isFaceDown()).isTrue();
        assertThat(gqs.getEffectiveCardTypes(gd, returned)).containsExactly(CardType.LAND);
        assertThat(gqs.hasEffectiveSubtype(gd, returned, CardSubtype.FOREST)).isTrue();
        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(gqs.isLand(gd, returned)).isTrue();

        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(returned));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @CardUsed({SteppeLynx.class})
    @DisplayName("The face-down Forest enters as a land, so landfall triggers")
    void returningForestTriggersLandfall() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent lynx = harness.addToBattlefieldAndReturn(player1, new SteppeLynx());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, lynx)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature card returned face down as a Forest is a land, so Torpor Orb doesn't stop its landfall")
    void faceDownForestIsNotJudgedAsACreatureByTorporOrb() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        harness.addToBattlefield(player1, new TorporOrb());
        harness.addToBattlefield(player1, new RampagingBaloths());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Rampaging Baloths"));
    }

    @Test
    @CardUsed({LlanowarElves.class})
    @DisplayName("The face-down Forest's only ability is the Forest's mana ability, which its controller can activate and sees")
    void faceDownForestHasOnlyTheForestManaAbility() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        elves.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        Permanent forest = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown).findFirst().orElseThrow();

        assertThat(gs.getEffectiveActivatedAbilities(gd, forest)).hasSize(1);
        PermanentView view = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                .createGameStateMessages(gd, List.of(), List.of(player1.getId())).get(player1.getId())
                .battlefields().stream().flatMap(List::stream)
                .filter(permanent -> permanent.id().equals(forest.getId())).findFirst().orElseThrow();
        assertThat(view.card().activatedAbilities()).singleElement().matches(ActivatedAbilityView::isManaAbility);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(forest), 0, null, null);

        assertThat(forest.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Worms of the Earth keeps the card in the graveyard, as it would enter as a land")
    void cardStaysInTheGraveyardWhileLandsCannotEnter() {
        harness.addToBattlefield(player2, new WormsOfTheEarth());

        assertDyingBearsStayInTheGraveyard();
    }

    @Test
    @DisplayName("Grafdigger's Cage keeps the card in the graveyard, as it is a creature card there")
    void creatureCardStaysInTheGraveyardWithGrafdiggersCage() {
        harness.addToBattlefield(player2, new GrafdiggersCage());

        assertDyingBearsStayInTheGraveyard();
    }

    private void assertDyingBearsStayInTheGraveyard() {
        harness.addToBattlefield(player1, new YedoraGraveGardener());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setMarkedDamage(2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isFaceDown);
    }
}
