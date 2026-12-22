package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtisanOfKozilek.class, Cancel.class, GideonJura.class, GrizzlyBears.class, Mountain.class,
        Spellbook.class})
class ArtisanOfKozilekTest extends BaseCardTest {

    @Test
    @DisplayName("The cast trigger still returns the creature card when Artisan is countered in response")
    void castTriggerResolvesAfterArtisanIsCountered() {
        GrizzlyBears bears = new GrizzlyBears();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player2, List.of(new Cancel()));
        harness.castFromHand(player1, artisan, "{9}");
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, artisan.getId());

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artisan, bears);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(p -> assertThat(p.getCard().getId()).isEqualTo(bears.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(artisan);
    }

    @Test
    @DisplayName("The defending player can't sacrifice fewer than two permanents while controlling more")
    void annihilatorRequiresExactlyTwoPermanents() {
        addCreatureReady(player1, new ArtisanOfKozilek());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.addToBattlefield(player2, new Mountain());
        harness.addToBattlefield(player2, new Mountain());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player2, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Sacrificing the attacked planeswalker to annihilator means Artisan deals no combat damage")
    void sacrificingAttackedPlaneswalkerLeavesNothingToDamage() {
        Permanent artisan = addCreatureReady(player1, new ArtisanOfKozilek());
        Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
        gideon.setCounterCount(CounterType.LOYALTY, 6);
        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        Permanent survivor = harness.addToBattlefieldAndReturn(player2, new Mountain());
        int lifeBefore = gd.getLife(player2.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, gideon.getId()));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player2, List.of(gideon.getId(), mountain.getId()));
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(survivor);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artisan);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Casting Artisan returns a targeted creature card from the graveyard")
    void castReturnsTargetedCreature() {
        GrizzlyBears bears = new GrizzlyBears();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, artisan, "{9}");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(bears.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(artisan.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(artisan.getId()));
    }

    @Test
    @DisplayName("Declining Artisan's cast trigger leaves the graveyard unchanged")
    void declineCastTriggerDoesNothing() {
        GrizzlyBears bears = new GrizzlyBears();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, artisan, "{9}");

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(artisan.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Artisan cannot target a noncreature card in the graveyard")
    void castDoesNotTargetNoncreature() {
        Spellbook spellbook = new Spellbook();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player1, List.of(spellbook));
        harness.castFromHand(player1, artisan, "{9}");

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(artisan.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(spellbook.getId()));
    }

    @Test
    void castTriggerDoesNotReturnTargetThatLeftGraveyard() {
        GrizzlyBears bears = new GrizzlyBears();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, artisan, "{9}");
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(bears));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(bears.getId()))
                .anyMatch(p -> p.getCard().getId().equals(artisan.getId()));
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void enteringWithoutCastingDoesNotReturnCreature() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));

        Permanent artisan = harness.enterBattlefieldAndReturn(player1, new ArtisanOfKozilek());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(artisan);
    }

    @Test
    void opponentGraveyardIsNotEligibleForCastTrigger() {
        GrizzlyBears bears = new GrizzlyBears();
        ArtisanOfKozilek artisan = new ArtisanOfKozilek();
        harness.setGraveyard(player2, List.of(bears));

        harness.castFromHand(player1, artisan, "{9}");
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(artisan.getId()));
    }

    @Test
    void annihilatorSacrificesOnlyPermanentWhenDefenderHasOne() {
        Permanent artisan = addCreatureReady(player1, new ArtisanOfKozilek());
        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(mountain.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artisan);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Attacking Artisan makes the defending player sacrifice two permanents")
    void attackForcesDefendingPlayerToSacrificeTwoPermanents() {
        Permanent artisan = addCreatureReady(player1, new ArtisanOfKozilek());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player2, new Spellbook());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validIds()).contains(bears.getId(), mountain.getId(), spellbook.getId());

        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId(), mountain.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(spellbook);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artisan);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(bears.getCard().getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(mountain.getCard().getId()));
    }
}
