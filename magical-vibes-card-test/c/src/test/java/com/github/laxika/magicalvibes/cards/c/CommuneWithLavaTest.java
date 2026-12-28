package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.g.GrayOgre;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.a.AgadeemTheUndercrypt;
import com.github.laxika.magicalvibes.cards.a.AgadeemsAwakening;
import com.github.laxika.magicalvibes.cards.d.DiscoveryDispersal;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.Friarball;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HalvarGodOfBattle;
import com.github.laxika.magicalvibes.cards.s.SpellSnare;
import com.github.laxika.magicalvibes.cards.t.TimeWarp;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CommuneWithLava.class, Forest.class, GrizzlyBears.class, HalvarGodOfBattle.class, SpellSnare.class,
        TimeWarp.class})
class CommuneWithLavaTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top X cards and grants play permission until the end of the next turn")
    void exilesTopXCardsAndGrantsPlayPermission() {
        Card first = new Forest();
        Card second = new GrizzlyBears();
        Card third = new Forest();
        Card fourth = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second, third, fourth));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 5);
        prepareMainPhase();

        harness.castInstantForX(player1, 0, 3, List.of());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactly(first, second, third);
        assertThat(ExilePlayPermissions.holders(gd))
                .containsEntry(first.getId(), player1.getId())
                .containsEntry(second.getId(), player1.getId())
                .containsEntry(third.getId(), player1.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fourth);
    }

    @Test
    @DisplayName("Allows playing lands and casting creatures from the exiled cards")
    void playsAndCastsFromExile() {
        Card exiledLand = new Forest();
        Card exiledCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(exiledLand, exiledCreature));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 4);
        prepareMainPhase();

        harness.castInstantForX(player1, 0, 2, List.of());
        harness.passBothPriorities();

        gs.playCardFromExile(gd, player1, CastRequest.forCard(exiledLand.getId()).build());
        harness.addMana(player1, ManaColor.GREEN, 2);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(exiledCreature.getId()).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An exiled modal double-faced card may be cast as its nonland back face for that face's mana cost")
    void castsExiledModalDoubleFacedCardAsItsBackFace() {
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 2);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(halvar.getId()).xValue(1).build());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Sword of the Realms"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Sword of the Realms");
        harness.assertNotOnBattlefield(player1, "Halvar, God of Battle");
    }

    @Test
    @DisplayName("An exiled modal double-faced card is offered as playable when only its back face is affordable")
    void exiledModalDoubleFacedCardIsPlayableWhenOnlyItsBackFaceIsAffordable() {
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .singleElement()
                .satisfies(view -> assertThat(view.id()).isEqualTo(halvar.getId()));
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("An exiled split card is playable when only one half is affordable, and is cast as that half")
    void exiledSplitCardIsPlayableAndCastWhenOnlyOneHalfIsAffordable() {
        Card fireIce = new FireIce();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(fireIce));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        // Ice costs {1}{U}; Fire's {1}{R} and the whole card's {1}{R}{1}{U} can't be paid (CR 709.3a).
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .singleElement()
                .satisfies(view -> assertThat(view.id()).isEqualTo(fireIce.getId()));

        gs.playCardFromExile(gd, player1, CastRequest.forCard(fireIce.getId()).xValue(1).targetId(bears.getId()).build());
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Ice"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("An exiled split card cast as one half pays that half's mana cost, not the other half's")
    void exiledSplitHalfPaysItsOwnManaCost() {
        Card fireIce = new FireIce();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(fireIce));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        // {R}{R} pays Fire's {1}{R}, not Ice's {1}{U} (CR 709.3b).
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(fireIce.getId()).xValue(1).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(fireIce);
    }

    @Test
    @CardUsed(DiscoveryDispersal.class)
    @DisplayName("On an opponent's turn an exiled split card can be cast as its instant half but not as its sorcery half")
    void exiledSplitCardIsTimedByTheHalfCast() {
        Card discoveryDispersal = new DiscoveryDispersal();
        exileWithCommune(discoveryDispersal);
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        // Only the chosen half is evaluated to see if it can be cast (CR 709.3a): Discovery is a sorcery.
        assertThatThrownBy(() -> harness.castModalFromExileForX(
                player1, discoveryDispersal.getId(), 0, 0, null, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(discoveryDispersal);

        harness.castModalFromExileForX(player1, discoveryDispersal.getId(), 1, 0, null, List.of());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed({DiscoveryDispersal.class, MeddlingMage.class})
    @DisplayName("A spell name chosen for Meddling Mage stops only the split half of that name from being cast from exile")
    void exiledSplitCardNamedHalfIsForbiddenOnlyAsThatHalf() {
        Card discoveryDispersal = new DiscoveryDispersal();
        exileWithCommune(discoveryDispersal);
        Permanent mage = harness.addToBattlefieldAndReturn(player2, new MeddlingMage());
        mage.setChosenName("Discovery");
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalFromExileForX(
                player1, discoveryDispersal.getId(), 0, 0, null, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.castModalFromExileForX(player1, discoveryDispersal.getId(), 1, 0, null, List.of());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("An exiled split card is not playable when neither half is affordable")
    void exiledSplitCardIsNotPlayableWhenNeitherHalfIsAffordable() {
        Card fireIce = new FireIce();
        harness.setLibrary(player1, List.of(fireIce));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(harness.publishedGameState(player1).playableExileCards()).isEmpty();
    }

    @Test
    @DisplayName("An exiled modal double-faced card is not playable when neither face is affordable")
    void exiledModalDoubleFacedCardIsNotPlayableWhenNeitherFaceIsAffordable() {
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThat(harness.publishedGameState(player1).playableExileCards()).isEmpty();
    }

    @Test
    @DisplayName("A back face cast from exile has that face's mana value, so Spell Snare can counter Sword of the Realms")
    void exiledBackFaceSpellHasItsOwnManaValue() {
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 2);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(halvar.getId()).xValue(1).build());

        assertThat(gd.spellManaValueOf(gd.stack.getLast())).isEqualTo(2);
        harness.setHand(player2, List.of(new SpellSnare()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, halvar.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Sword of the Realms");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(halvar);
    }

    @Test
    @DisplayName("An exiled modal double-faced card cast as its front face is that face")
    void castsExiledModalDoubleFacedCardAsItsFrontFace() {
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 4);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(halvar.getId()).xValue(0).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Halvar, God of Battle");
        harness.assertNotOnBattlefield(player1, "Sword of the Realms");
    }

    @Test
    @CardUsed({AgadeemsAwakening.class})
    @DisplayName("An exiled modal double-faced card may be played as its land back face, using the turn's land play")
    void playsExiledModalDoubleFacedCardAsItsLandBackFace() {
        Card awakening = new AgadeemsAwakening();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(awakening, forest));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 4);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 2, List.of());
        harness.passBothPriorities();

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .extracting(view -> view.id())
                .containsExactlyInAnyOrder(awakening.getId(), forest.getId());

        gs.playCardFromExile(gd, player1, CastRequest.forCard(awakening.getId()).xValue(1).build());
        harness.handleMayAbilityChosen(player1, false);

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(land.getCard()).isInstanceOf(AgadeemTheUndercrypt.class);
        assertThat(land.getOriginalCard().getId()).isEqualTo(awakening.getId());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(forest);
        assertThat(harness.publishedGameState(player1).playableExileCards()).isEmpty();
        assertThatThrownBy(() -> harness.castFromExile(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AgadeemsAwakening.class})
    @DisplayName("An exiled modal double-faced card's land back face can't be played once the turn's land is played")
    void cannotPlayExiledModalDoubleFacedLandBackFaceAfterLandPlay() {
        Card forest = new Forest();
        Card awakening = new AgadeemsAwakening();
        harness.setLibrary(player1, List.of(forest, awakening));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 4);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 2, List.of());
        harness.passBothPriorities();

        harness.castFromExile(player1, forest.getId());

        assertThat(harness.publishedGameState(player1).playableExileCards()).isEmpty();
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(awakening.getId()).xValue(1).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(awakening);
    }

    @Test
    @CardUsed({AgadeemsAwakening.class})
    @DisplayName("An exiled modal double-faced card cast as its {X} front face gets the X its caster announces")
    void exiledModalDoubleFacedFrontFaceGetsAnnouncedX() {
        Card awakening = new AgadeemsAwakening();
        harness.setLibrary(player1, List.of(awakening));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalFromExileForX(player1, awakening.getId(), 0, 3, null, List.of());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Agadeem's Awakening");
            assertThat(entry.getXValue()).isEqualTo(3);
        });
    }

    @Test
    @CardUsed({Friarball.class})
    @DisplayName("A land played from exile counts among the lands played this turn")
    void landPlayedFromExileCountsAmongLandsPlayedThisTurn() {
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.castFromExile(player1, forest.getId());

        // Friarball copies itself once per mana value among Commune with Lava (3) and the Forest (0).
        harness.castFromHand(player1, new Friarball(), "{3}{W}");
        resolveAllTriggers();

        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(3);
    }

    @Test
    void zeroXLeavesLibraryUnchanged() {
        Card top = new Forest();
        harness.setLibrary(player1, List.of(top));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();

        harness.castInstantForX(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Commune with Lava");
    }

    @Test
    void exilesOnlyAvailableCardsWhenXExceedsLibrarySize() {
        Card top = new Forest();
        harness.setLibrary(player1, List.of(top));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 5);
        prepareMainPhase();

        harness.castInstantForX(player1, 0, 3, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(top);
        harness.castFromExile(player1, top.getId());
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    void permissionDoesNotWaiveManaCostsOrCreatureTiming() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(creature));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.END_STEP);
        assertThatThrownBy(() -> harness.castFromExile(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void permissionDoesNotGrantAdditionalLandPlays() {
        Card first = new Forest();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 4);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 2, List.of());
        harness.passBothPriorities();

        harness.castFromExile(player1, first.getId());
        assertThatThrownBy(() -> harness.castFromExile(player1, second.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(second);
    }

    @Test
    void permissionLastsThroughNextTurnAndUnplayedCardsRemainExiled() {
        harness.setHand(player2, List.of());
        Card first = new Forest();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(first, second,
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 4);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 2, List.of());
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, first.getId());
        harness.assertOnBattlefield(player1, "Forest");
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player1, second.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(second);
    }

    @Test
    void permissionExpiresAtEndOfControllersExtraTurn() {
        harness.setHand(player2, List.of());
        Card exiledLand = new Forest();
        harness.setLibrary(player1, List.of(exiledLand,
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new CommuneWithLava(), new TimeWarp()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.UPKEEP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiledLand.getId());
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player1, exiledLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(exiledLand);
    }

    @Test
    void opponentsExtraTurnDoesNotExpirePermissionBeforeControllersNextTurn() {
        Card exiledLand = new Forest();
        harness.setLibrary(player1, List.of(exiledLand,
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.setHand(player2, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.BLUE, 5);
        harness.castSorcery(player2, 0, player2.getId());
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, exiledLand.getId());

        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @CardUsed({RaiseDead.class})
    @DisplayName("A single graveyard-target spell cast from exile returns the target announced with the cast")
    void exiledSingleGraveyardTargetSpellReturnsItsTarget() {
        Card creature = new GrizzlyBears();
        Card raiseDead = new RaiseDead();
        exileWithCommune(raiseDead);
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castFromExile(player1, raiseDead.getId(), creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @CardUsed({MorbidPlunder.class, LlanowarElves.class})
    @DisplayName("A multi graveyard-target spell cast from exile asks for its graveyard targets as it is cast")
    void exiledMultiGraveyardTargetSpellChoosesItsTargets() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card plunder = new MorbidPlunder();
        exileWithCommune(plunder);
        harness.setGraveyard(player1, List.of(bears, elves));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castFromExile(player1, plunder.getId());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());
        assertThat(gd.stack).isEmpty();

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getSourceZone()).isEqualTo(Zone.EXILE));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(bears, elves);
        harness.assertInGraveyard(player1, "Morbid Plunder");
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class})
    @DisplayName("Agadeem's Awakening cast from exile asks for its graveyard targets, each of mana value X or less")
    void exiledAgadeemsAwakeningChoosesItsTargets() {
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        Card awakening = new AgadeemsAwakening();
        exileWithCommune(awakening);
        harness.setGraveyard(player1, List.of(memnite, elves, bears));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castModalFromExileForX(player1, awakening.getId(), 0, 0, null, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(1);
        assertThat(choice.validCardIds()).containsExactly(memnite.getId());

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(elves, bears);
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class, RuneclawBear.class, GrayOgre.class,
            HillGiant.class})
    @DisplayName("Agadeem's Awakening cast from exile with X 3 offers creature cards of mana value 3 or less and returns the chosen ones")
    void exiledAgadeemsAwakeningChoosesItsTargetsWithXThree() {
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        Card runeclaw = new RuneclawBear();
        Card ogre = new GrayOgre();
        Card giant = new HillGiant();
        Card awakening = new AgadeemsAwakening();
        exileWithCommune(awakening);
        harness.setGraveyard(player1, List.of(memnite, elves, bears, runeclaw, ogre, giant));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalFromExileForX(player1, awakening.getId(), 0, 3, null, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(memnite.getId(), elves.getId(), bears.getId(),
                runeclaw.getId(), ogre.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), runeclaw.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different mana values");

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId(), elves.getId(), bears.getId(), ogre.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Gray Ogre");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(runeclaw, giant);
    }

    private void exileWithCommune(Card card) {
        harness.setLibrary(player1, List.of(card));
        harness.setHand(player1, List.of(new CommuneWithLava()));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();
        harness.castInstantForX(player1, 0, 1, List.of());
        harness.passBothPriorities();
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }
}
