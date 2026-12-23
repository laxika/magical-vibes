package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.e.ExtusOriqOverlord;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.m.MatterReshaper;
import com.github.laxika.magicalvibes.cards.m.MycosynthLattice;
import com.github.laxika.magicalvibes.cards.s.SowerOfTemptation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArvinoxTheMindFlail.class, Forest.class, GrizzlyBears.class, GiantGrowth.class, SowerOfTemptation.class})
class ArvinoxTheMindFlailTest extends BaseCardTest {

    @Test
    @DisplayName("Isn't a creature until its controller controls three permanents they do not own")
    void becomesCreatureWithThreePermanentsNotOwned() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new SowerOfTemptation(), new SowerOfTemptation(),
                new SowerOfTemptation()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThat(gqs.isCreature(gd, arvinox)).isFalse();
        assertThat(gqs.isEnchantment(gd, arvinox)).isTrue();

        castAndResolveSower(first.getId());
        castAndResolveSower(second.getId());
        assertThat(gqs.isCreature(gd, arvinox)).isFalse();

        castAndResolveSower(third.getId());
        assertThat(gqs.isCreature(gd, arvinox)).isTrue();
    }

    @Test
    @DisplayName("Exiles the bottom card of each opponent's library face down at your end step")
    void exilesBottomCardOfEachOpponentsLibrary() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card ownBottom = new Forest();
        Card opponentTop = new Forest();
        Card opponentBottom = new GrizzlyBears();
        harness.setLibrary(player1, List.of(ownBottom));
        harness.setLibrary(player2, List.of(opponentTop, opponentBottom));

        resolveEndStep(player1);

        assertThat(gd.getCardsExiledByPermanent(arvinox.getId())).containsExactly(opponentBottom);
        assertThat(gd.exiledCards).filteredOn(entry -> arvinox.getId().equals(entry.sourcePermanentId()))
                .allMatch(ExiledCardEntry::faceDown);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownBottom);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentTop);
    }

    @Test
    @DisplayName("May cast an exiled permanent with mana of any color")
    void mayCastExiledPermanentWithAnyColorMana() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card exiled = new GrizzlyBears();
        harness.setLibrary(player2, List.of(new Forest(), exiled));

        resolveEndStep(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(exiled.getId()));
        assertThat(gd.getCardsExiledByPermanent(arvinox.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not grant permission to cast exiled lands")
    void doesNotAllowCastingExiledLand() {
        harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card exiledLand = new Forest();
        harness.setLibrary(player2, List.of(new GrizzlyBears(), exiledLand));

        resolveEndStep(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromExile(player1, exiledLand.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The permission lasts while the exiled card remains exiled")
    void permissionRemainsAfterArvinoxLeaves() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card exiled = new GrizzlyBears();
        harness.setLibrary(player2, List.of(new Forest(), exiled));

        resolveEndStep(player1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, arvinox));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(exiled.getId()));
    }

    @Test
    @DisplayName("Can't cast an exiled instant card")
    void cannotCastExiledInstant() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card instant = new GiantGrowth();
        harness.setLibrary(player2, List.of(instant));
        resolveEndStep(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, instant.getId(), target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An exiled creature card can't be cast during the end step")
    void permanentSpellsStillRequireNormalTiming() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card creature = new GrizzlyBears();
        harness.setLibrary(player2, List.of(creature));
        resolveEndStep(player1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Only the ability's controller may look at an exiled land card, even after Arvinox leaves")
    void mayStillLookAtExiledLandAfterArvinoxLeaves() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        harness.setLibrary(player2, List.of(new Forest()));
        resolveEndStep(player1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, arvinox));
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getMessagesContaining("\"name\":\"Forest\"")).isNotEmpty();
        assertThat(harness.getConn2().getMessagesContaining("\"name\":\"Forest\"")).isEmpty();
    }

    @Test
    @DisplayName("A new controller of Arvinox can't cast cards exiled under its previous controller")
    void newControllerCannotCastCardsExiledByPreviousController() {
        Permanent arvinox = createCreatureArvinox();
        Card exiled = new GrizzlyBears();
        harness.setLibrary(player2, List.of(exiled));
        resolveEndStep(player1);
        stealArvinox(arvinox);
        harness.addMana(player2, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromExile(player2, exiled.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The previous controller may still look at the exiled cards after Arvinox changes control")
    void lookPermissionStaysWithPreviousController() {
        Permanent arvinox = createCreatureArvinox();
        harness.setLibrary(player2, List.of(new Forest()));
        resolveEndStep(player1);
        stealArvinox(arvinox);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getMessagesContaining("\"name\":\"Forest\"")).isNotEmpty();
        assertThat(harness.getConn2().getMessagesContaining("\"name\":\"Forest\"")).isEmpty();
    }

    @Test
    @DisplayName("A trigger on the stack still exiles and lets the card be cast after Arvinox leaves")
    void pendingTriggerStillExilesAndGrantsPermissionAfterSourceLeaves() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card creature = new GrizzlyBears();
        harness.setLibrary(player2, List.of(creature));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, arvinox));
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Stops being a creature when its controller drops below three permanents they don't own")
    void stopsBeingCreatureWhenStolenPermanentReturnsToOwner() {
        Permanent arvinox = createCreatureArvinox();
        Permanent sower = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof SowerOfTemptation)
                .findFirst().orElseThrow();
        assertThat(gqs.isCreature(gd, arvinox)).isTrue();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, sower));

        assertThat(gqs.isCreature(gd, arvinox)).isFalse();
        assertThat(gqs.isEnchantment(gd, arvinox)).isTrue();
    }

    @Test
    @DisplayName("Doesn't trigger at the beginning of an opponent's end step")
    void doesNotTriggerOnOpponentsEndStep() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card bottom = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bottom));

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(arvinox.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bottom);
    }

    @Test
    @CardUsed(MycosynthLattice.class)
    @DisplayName("Keeps the artifact type it has gained while it isn't a creature (CR 205.1a)")
    void keepsOtherCardTypesWhileNotACreature() {
        harness.enterBattlefieldAndReturn(player1, new MycosynthLattice());
        Permanent arvinox = harness.enterBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());

        assertThat(gqs.isCreature(gd, arvinox)).isFalse();
        assertThat(gqs.isEnchantment(gd, arvinox)).isTrue();
        assertThat(gqs.isArtifact(gd, arvinox)).isTrue();
    }

    @Test
    @CardUsed(MatterReshaper.class)
    @DisplayName("Colored mana can't pay the {C} in an exiled spell's cost (CR 107.4c)")
    void coloredManaCannotPayColorlessSymbol() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card exiled = new MatterReshaper();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        startMainPhase();
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castFromExile(player1, exiled.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }

    @Test
    @CardUsed(MatterReshaper.class)
    @DisplayName("Colorless mana pays the {C} in an exiled spell's cost")
    void colorlessManaPaysColorlessSymbol() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card exiled = new MatterReshaper();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        startMainPhase();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Matter Reshaper");
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("An exiled creature card can't be cast as its instant Adventure (CR 716.3a)")
    void cannotCastInstantAdventureOfExiledCreatureCard() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card exiled = new BonecrusherGiant();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        startMainPhase();
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castAdventureFromExile(player1, exiled.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("An exiled creature card with an Adventure can be cast as the creature")
    void castsExiledAdventurerCardAsCreature() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card exiled = new BonecrusherGiant();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        startMainPhase();
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Bonecrusher Giant");
    }

    @Test
    @DisplayName("Exiles nothing when the opponent's library is empty")
    void exilesNothingFromEmptyLibrary() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        harness.setLibrary(player2, List.of());

        resolveEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(arvinox.getId())).isEmpty();
    }

    private void startMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private Permanent createCreatureArvinox() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        harness.setHand(player1, List.of(new SowerOfTemptation(), new SowerOfTemptation(),
                new SowerOfTemptation()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        for (int i = 0; i < 3; i++) {
            Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            castAndResolveSower(bear.getId());
        }
        return arvinox;
    }

    private void stealArvinox(Permanent arvinox) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new SowerOfTemptation()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0, 0, arvinox.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(arvinox);
    }

    private void castAndResolveSower(UUID targetId) {
        harness.castCreature(player1, 0, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void resolveEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);
    }

    @Test
    @CardUsed(ExtusOriqOverlord.class)
    @DisplayName("An exiled modal double-faced creature card can't be cast as its sorcery back face (CR 712.8c)")
    void cannotCastSorceryBackFaceOfExiledCreatureCard() {
        harness.addToBattlefield(player1, new ArvinoxTheMindFlail());
        Card exiled = new ExtusOriqOverlord();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        startMainPhase();
        harness.addMana(player1, ManaColor.BLACK, 8);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1,
                CastRequest.forCard(exiled.getId()).xValue(1).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("An exiled creature card can't be cast as its instant Adventure after Arvinox leaves the battlefield")
    void cannotCastInstantAdventureAfterArvinoxLeaves() {
        Permanent arvinox = harness.addToBattlefieldAndReturn(player1, new ArvinoxTheMindFlail());
        Card exiled = new BonecrusherGiant();
        harness.setLibrary(player2, List.of(new Forest(), exiled));
        resolveEndStep(player1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, arvinox));
        startMainPhase();
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castAdventureFromExile(player1, exiled.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }
}
