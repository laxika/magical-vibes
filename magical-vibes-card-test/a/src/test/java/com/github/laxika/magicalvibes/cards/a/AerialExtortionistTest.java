package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MigratoryGreathorn;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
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

@CardUsed({AerialExtortionist.class, AncientGrudge.class, FountainOfYouth.class, Forest.class, GrizzlyBears.class,
        MigratoryGreathorn.class})
class AerialExtortionistTest extends BaseCardTest {

    @Test
    @DisplayName("Its enters-the-battlefield ability exiles up to one nonland permanent")
    void entersTheBattlefieldExilesUpToOneNonlandPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        castAerialExtortionist();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)
                .validIds()).contains(target.getId());
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(harness.getPermanentId(player2, "Forest"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid selection");

        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNotNull();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castFromExile(player2, target.getOriginalCard().getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Its combat-damage ability exiles up to one target nonland permanent")
    void combatDamageExilesUpToOneNonlandPermanent() {
        Permanent aerial = addCreatureReady(player1, new AerialExtortionist());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        aerial.setAttacking(true);
        aerial.setAttackTarget(player2.getId());

        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, target.getOriginalCard().getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Draws when another player casts a spell from outside their hand")
    void drawsWhenOpponentCastsFromGraveyard() {
        harness.addToBattlefield(player1, new AerialExtortionist());
        Permanent fountain = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setGraveyard(player2, List.of(new AncientGrudge()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castFlashback(player2, 0, fountain.getId());
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
    }

    @Test
    @DisplayName("Does not draw when another player casts a spell from their hand")
    void doesNotDrawWhenOpponentCastsFromHand() {
        harness.addToBattlefield(player1, new AerialExtortionist());
        Permanent fountain = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setHand(player2, List.of(new AncientGrudge()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castInstant(player2, 0, fountain.getId());
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore);
    }

    private void castAerialExtortionist() {
        harness.setHand(player1, List.of(new AerialExtortionist()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("When it exiles a mutated creature, its owner may cast each of the cards that represented it")
    void ownerMayCastEveryCardOfAnExiledMutatedCreature() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        MigratoryGreathorn greathorn = new MigratoryGreathorn();
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(greathorn));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");
        resolveAllTriggers();

        castAerialExtortionist();
        harness.handleMultiplePermanentsChosen(player1, List.of(host.getId()));
        resolveAllTriggers();

        assertThat(gd.findExiledCard(host.getOriginalCard().getId())).isNotNull();
        assertThat(gd.findExiledCard(greathorn.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, host.getOriginalCard().getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.holder(gd, greathorn.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Draws when an opponent casts the card it exiled")
    void drawsWhenOpponentCastsTheExiledCard() {
        Permanent target = exileOpposingBearsOnEntry();
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        castExiledBears(target);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
    }

    @Test
    @DisplayName("The owner may still cast the exiled card after Aerial Extortionist leaves the battlefield")
    void ownerMayCastExiledCardAfterSourceLeaves() {
        Permanent target = exileOpposingBearsOnEntry();
        gd.playerBattlefields.get(player1.getId()).remove(findPermanent(player1, "Aerial Extortionist"));
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        castExiledBears(target);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore);
    }

    private Permanent exileOpposingBearsOnEntry() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAerialExtortionist();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();
        return target;
    }

    private void castExiledBears(Permanent exiled) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castFromExile(player2, exiled.getOriginalCard().getId());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Its enters-the-battlefield ability may be given no target")
    void mayChooseNoTargetOnEntry() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAerialExtortionist();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNull();
    }

    @Test
    @DisplayName("Its combat-damage ability may be given no target")
    void mayChooseNoTargetAfterCombatDamage() {
        Permanent aerial = addCreatureReady(player1, new AerialExtortionist());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        aerial.setAttacking(true);
        aerial.setAttackTarget(player2.getId());

        resolveCombat();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNull();
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Does not draw when its controller casts a spell from their graveyard")
    void doesNotDrawWhenControllerCastsFromGraveyard() {
        harness.addToBattlefield(player1, new AerialExtortionist());
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setGraveyard(player1, List.of(new AncientGrudge()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castFlashback(player1, 0, fountain.getId());
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore);
        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
    }

    @Test
    @DisplayName("It may exile itself, and its owner may then cast it from exile")
    void mayExileItselfAndStillBeCastByItsOwner() {
        castAerialExtortionist();
        Permanent aerial = findPermanent(player1, "Aerial Extortionist");
        harness.handleMultiplePermanentsChosen(player1, List.of(aerial.getId()));
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Aerial Extortionist");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castFromExile(player1, aerial.getOriginalCard().getId());
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Aerial Extortionist");
    }
}
