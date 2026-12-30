package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.b.BolassCitadel;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OneWithTheMultiverse;
import com.github.laxika.magicalvibes.cards.k.KozilekTheGreatDistortion;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VoidmageProdigy;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({XanatharGuildKingpin.class, Forest.class, GrizzlyBears.class, Shock.class,
        FutureSight.class, VoidmageProdigy.class, KozilekTheGreatDistortion.class, Boomerang.class,
        BolassCitadel.class,
        OneWithTheMultiverse.class})
class XanatharGuildKingpinTest extends BaseCardTest {

    private void resolveUpkeepTrigger(Card topCard) {
        harness.setLibrary(player2, List.of(topCard));
        harness.addToBattlefield(player1, new XanatharGuildKingpin());
        harness.forceActivePlayer(player1);
        gd.turnNumber = 2;
        advanceToUpkeep(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The controller can cast the target opponent's top spell with any color of mana")
    void castsTargetOpponentsTopSpellWithAnyColorMana() {
        GrizzlyBears bears = new GrizzlyBears();
        resolveUpkeepTrigger(bears);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("One with the Multiverse's \"your library\" doesn't cast the opponent's top spell for free")
    void oneWithTheMultiverseIsNotForTheOpponentsLibrary() {
        harness.addToBattlefield(player1, new OneWithTheMultiverse());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        GrizzlyBears bears = new GrizzlyBears();
        resolveUpkeepTrigger(bears);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromLibraryTopOf(player1, player2))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("The controller can play the target opponent's top land")
    void playsTargetOpponentsTopLand() {
        Forest forest = new Forest();
        resolveUpkeepTrigger(forest);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("The chosen opponent can't cast spells until end of turn")
    void chosenOpponentCannotCastSpells() {
        resolveUpkeepTrigger(new Forest());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The chosen opponent can't cast from their own library either")
    void chosenOpponentCannotCastFromTheirLibrary() {
        resolveUpkeepTrigger(new Shock());
        harness.addToBattlefield(player2, new FutureSight());
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player2, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The opponent's top card can be cast face down")
    void canCastOpponentsTopCardFaceDown() {
        VoidmageProdigy prodigy = new VoidmageProdigy();
        resolveUpkeepTrigger(prodigy);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.ensurePriority(player1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().castFaceDown(true).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.isFaceDown()
                        && permanent.getOriginalCard().getId().equals(prodigy.getId()));
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(prodigy);
    }

    @Test
    @DisplayName("Colored mana can't pay a {C} symbol of a spell cast this way")
    void coloredManaCannotPayExplicitColorlessCosts() {
        KozilekTheGreatDistortion kozilek = new KozilekTheGreatDistortion();
        resolveUpkeepTrigger(kozilek);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 10);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(kozilek);
    }

    @Test
    @DisplayName("The controller alone sees the opponent's top card, castable or not")
    void topCardIsVisiblePrivatelyEvenWithoutEnoughMana() {
        GrizzlyBears bears = new GrizzlyBears();
        resolveUpkeepTrigger(bears);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\"")
                        && message.contains(bears.getId().toString()));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains(bears.getId().toString()));
    }

    @Test
    @DisplayName("Successive top cards can be cast and stay owned by the opponent")
    void canCastSuccessiveTopCardsAndSpellsKeepTheirOwner() {
        Shock first = new Shock();
        Shock second = new Shock();
        resolveUpkeepTrigger(first);
        harness.setLibrary(player2, List.of(first, second));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveFromLibraryTop(player1, player2.getId());
        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 16);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A creature from the opponent's library still needs sorcery timing")
    void cannotCastCreatureDuringUpkeep() {
        GrizzlyBears bears = new GrizzlyBears();
        resolveUpkeepTrigger(bears);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("The permission doesn't waive the mana cost")
    void permissionDoesNotWaiveManaCost() {
        GrizzlyBears bears = new GrizzlyBears();
        resolveUpkeepTrigger(bears);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A land from the opponent's library uses the normal land play")
    void cannotPlayASecondLandFromOpponentsLibrary() {
        Forest first = new Forest();
        Forest second = new Forest();
        resolveUpkeepTrigger(first);
        harness.setLibrary(player2, List.of(first, second));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromLibraryTop(player1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second);
        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
    }

    @Test
    @DisplayName("The permissions and the spell lock end at end of turn")
    void permissionsAndSpellLockExpireAtEndOfTurn() {
        Shock topCard = new Shock();
        resolveUpkeepTrigger(topCard);
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.assertLife(player1, 18);
        harness.clearMessages();
        harness.publishState();
        assertThat(harness.getConn1().getSentMessages())
                .noneMatch(message -> message.contains(topCard.getId().toString()));
    }

    @Test
    @DisplayName("The opponent may cast spells before the ability resolves")
    void opponentCanRespondBeforeUpkeepAbilityResolves() {
        harness.setLibrary(player2, List.of(new Forest()));
        harness.addToBattlefield(player1, new XanatharGuildKingpin());
        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The resolved permission lasts after Xanathar leaves the battlefield")
    void resolvedPermissionSurvivesXanatharLeavingBattlefield() {
        resolveUpkeepTrigger(new Shock());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Xanathar, Guild Kingpin"));
        harness.assertNotOnBattlefield(player1, "Xanathar, Guild Kingpin");
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A land played this way still belongs to its library's owner")
    void playedLandStillBelongsToItsLibraryOwner() {
        Forest forest = new Forest();
        forest.setOwnerId(player2.getId());
        resolveUpkeepTrigger(forest);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromLibraryTop(player1);
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Forest"));

        assertThat(gd.playerHands.get(player2.getId())).contains(forest);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("Future Sight still opens the controller's own library top alongside the granted opponent's")
    void offersOwnAndGrantedTopCardsTogether() {
        GrizzlyBears ownBears = new GrizzlyBears();
        Shock opponentsShock = new Shock();
        harness.addToBattlefield(player1, new FutureSight());
        resolveUpkeepTrigger(opponentsShock);
        harness.setLibrary(player1, List.of(ownBears));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.clearMessages();

        harness.publishState();

        var mapper = JsonMapper.builder().build();
        assertThat(harness.getConn1().getSentMessages()).anyMatch(message -> {
            var playable = mapper.readTree(message).get("playableLibraryTopCards");
            return playable != null && playable.toString().contains(ownBears.getId().toString())
                    && playable.toString().contains(opponentsShock.getId().toString())
                    && playable.toString().contains(player1.getId().toString())
                    && playable.toString().contains(player2.getId().toString());
        });
    }

    @Test
    @DisplayName("Future Sight and the grant each let the controller play their own library's top card")
    void castsOwnAndGrantedTopCardsInTheSameTurn() {
        GrizzlyBears ownBears = new GrizzlyBears();
        Shock opponentsShock = new Shock();
        harness.addToBattlefield(player1, new FutureSight());
        resolveUpkeepTrigger(opponentsShock);
        harness.setLibrary(player1, List.of(ownBears));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castFromLibraryTopOf(player1, player1);
        harness.passBothPriorities();
        harness.ensurePriority(player1);
        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().targetId(player2.getId())
                .libraryOwnerId(player2.getId()).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 18);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(ownBears);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(opponentsShock);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opponentsShock);
    }

    @Test
    @DisplayName("Bolas's Citadel's pay-life casting covers only its controller's own library")
    void ownLibraryLifePermissionDoesNotCoverGrantedLibrary() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefield(player1, new BolassCitadel());
        resolveUpkeepTrigger(bears);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromLibraryTopOf(player1, player2))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bears);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new XanatharGuildKingpin());
        gd.turnNumber = 2;

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("A top spell with a {C} symbol isn't shown castable with colored mana only")
    void viewDoesNotOfferColorlessSymbolToAnyColorMana() {
        KozilekTheGreatDistortion kozilek = new KozilekTheGreatDistortion();
        resolveUpkeepTrigger(kozilek);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 10);
        harness.clearMessages();

        harness.publishState();

        var mapper = JsonMapper.builder().build();
        assertThat(harness.getConn1().getSentMessages()).noneMatch(message -> {
            var playable = mapper.readTree(message).get("playableLibraryTopCards");
            return playable != null && playable.toString().contains(kozilek.getId().toString());
        });

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn1().getSentMessages()).anyMatch(message -> {
            var playable = mapper.readTree(message).get("playableLibraryTopCards");
            return playable != null && playable.toString().contains(kozilek.getId().toString());
        });
    }

    @Test
    @DisplayName("The grant doesn't open the controller's own library")
    void grantDoesNotOpenOwnLibrary() {
        GrizzlyBears ownBears = new GrizzlyBears();
        resolveUpkeepTrigger(new Shock());
        harness.setLibrary(player1, List.of(ownBears));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTopOf(player1, player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownBears);
    }

    @Test
    @DisplayName("Mana as though any color pays only for spells cast from the opponent's library")
    void anyColorManaOnlyForSpellsCastThisWay() {
        GrizzlyBears ownBears = new GrizzlyBears();
        harness.addToBattlefield(player1, new FutureSight());
        resolveUpkeepTrigger(new Shock());
        harness.setLibrary(player1, List.of(ownBears));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTopOf(player1, player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownBears);
    }
}
