package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CathedralSanctifier;
import com.github.laxika.magicalvibes.cards.c.ConsumingBlob;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AssembleFromParts.class, CathedralSanctifier.class, ConsumingBlob.class, GrizzlyBears.class,
        LightningBolt.class, PsychogenicProbe.class})
class AssembleFromPartsTest extends BaseCardTest {

    @Test
    @DisplayName("The granted ability shuffles the card into its owner's library and creates a 4/4 black Zombie copy")
    void perpetuallyGrantsAbilityAndCreatesZombieCopyThatShufflesSource() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new AssembleFromParts()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerDecks.get(player1.getId())).contains(bears);
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.ZOMBIE);
    }

    @Test
    @DisplayName("Can't target a noncreature card in your graveyard")
    void onlyTargetsCreatureCardsInYourGraveyard() {
        Card assemble = new AssembleFromParts();
        harness.setHand(player1, List.of(assemble));
        harness.addMana(player1, ManaColor.BLACK, 1);
        Card noncreature = new LightningBolt();
        harness.setGraveyard(player1, List.of(noncreature));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, noncreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a creature card in an opponent's graveyard")
    void cannotTargetCreatureInOpponentsGraveyard() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));
        harness.setHand(player1, List.of(new AssembleFromParts()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The token keeps the copied card's mana cost and creature types")
    void tokenCopyRetainsSourcesManaCost() {
        Card bears = grantAbilityToBears();
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
        assertThat(token.getCard().getManaCost()).isEqualTo(bears.getManaCost());
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.BEAR, CardSubtype.ZOMBIE);
    }

    @Test
    @DisplayName("The card is exiled from the graveyard as a cost, before the ability resolves")
    void exilesSourceAsCostBeforeAbilityResolves() {
        Card bears = grantAbilityToBears();
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The granted ability can't be activated outside a main phase or during an opponent's turn")
    void cannotActivateOutsideMainPhaseOrDuringOpponentsTurn() {
        Card bears = grantAbilityToBears();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player2);
        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("The granted ability can't be activated while a spell is on the stack")
    void cannotActivateWithSpellOnStack() {
        Card bears = grantAbilityToBears();
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castInstant(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
    }

    @Test
    @DisplayName("The card keeps the ability after it returns to the graveyard from the library")
    void grantedAbilityPersistsAfterSourceReturnsFromLibraryToGraveyard() {
        Card bears = grantAbilityToBears();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.playerDecks.get(player1.getId())).contains(bears);

        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(bears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).contains(bears);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(2);
    }

    @Test
    @DisplayName("The granted ability can't be activated with only one black mana")
    void activationRequiresTwoBlackMana() {
        Card bears = grantAbilityToBears();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("The owner's library is still shuffled when the exiled card left exile before the ability resolves")
    void shufflesTheLibraryEvenWhenTheCardLeftExile() {
        Card bears = grantAbilityToBears();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);
        gd.removeFromExile(bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("The token is 4/4 even when the copied card's own ability defines its power and toughness")
    void tokenDoesNotCopyPowerToughnessDefiningAbility() {
        grantAbilityTo(new ConsumingBlob());
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Consuming Blob");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
    }

    @Test
    @DisplayName("The token is only black and its copied enters ability triggers")
    void tokenReplacesColorAndCopiesEntersAbility() {
        grantAbilityTo(new CathedralSanctifier());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent token = findPermanent(player1, "Cathedral Sanctifier");
        assertThat(token.getCard().getColors()).containsExactly(CardColor.BLACK);
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("A card that left the graveyard before the spell resolves doesn't gain the ability")
    void targetThatLeftTheGraveyardGainsNothing() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new AssembleFromParts()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castInstant(player1, 0, bears.getId());

        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Assemble from Parts");

        harness.setGraveyard(player1, List.of(bears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
    }

    private Card grantAbilityToBears() {
        Card bears = new GrizzlyBears();
        grantAbilityTo(bears);
        return bears;
    }

    private void grantAbilityTo(Card creature) {
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AssembleFromParts()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveInstant(player1, 0, creature.getId());
    }
}
