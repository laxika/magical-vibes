package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AlmightyBrushwagg;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.m.MosscoatGoriak;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BackForMore.class, MosscoatGoriak.class, AlmightyBrushwagg.class, Clone.class})
class BackForMoreTest extends BaseCardTest {

    @Test
    @DisplayName("The returned creature fights the chosen creature an opponent controls")
    void returnsCreatureThenFightsChosenOpponentCreature() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(opposingCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(returnedCard.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposingCreature);
    }

    @Test
    @DisplayName("Its controller may choose no target for the fight")
    void mayChooseNoCreatureForTheReflexiveFight() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(returnedCard.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingCreature);
    }

    @Test
    @DisplayName("The fight can't target a creature you control")
    void reflexiveFightCannotTargetYourOwnCreature() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new AlmightyBrushwagg());
        // With no creature to fight, "up to one target" has nothing to offer and no choice is asked.
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(opposingCreature.getId())
                .doesNotContain(ownCreature.getId());
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The creature returns even when no opposing creature can be fought")
    void returnsCreatureWithoutAnyOpposingCreatures() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mosscoat Goriak");
        harness.assertNotInGraveyard(player1, "Mosscoat Goriak");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Nothing returns and no fight ability triggers if the target card left the graveyard")
    void missingGraveyardTargetDoesNotReturnOrFight() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castInstant(player1, 0, returnedCard.getId());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Mosscoat Goriak");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(opposingCreature.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("An opponent can respond to the fight ability, and the fight uses each creature's current power")
    void opponentCanRespondToFightAndDamageUsesCurrentPower() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(opposingCreature.getId()));
        assertThat(opposingCreature.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Mosscoat Goriak");

        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mosscoat Goriak");
        harness.assertNotOnBattlefield(player1, "Mosscoat Goriak");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingCreature);
        assertThat(opposingCreature.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("No damage is dealt if the returned creature left before the fight ability resolves")
    void noFightDamageIfReturnedCreatureLeavesBeforeFightResolves() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(opposingCreature.getId()));
        gd.playerBattlefields.get(player1.getId()).removeIf(
                permanent -> permanent.getCard().getId().equals(returnedCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingCreature);
        assertThat(opposingCreature.getMarkedDamage()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("No damage is dealt if the target creature left before the fight ability resolves")
    void noFightDamageIfTargetLeavesBeforeFightResolves() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(opposingCreature.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(opposingCreature);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mosscoat Goriak");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allSatisfy(permanent -> assertThat(permanent.getMarkedDamage()).isZero());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't target a creature card in an opponent's graveyard")
    void cannotReturnCreatureFromOpponentsGraveyard() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        prepareCast(returnedCard);
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of(returnedCard));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, returnedCard.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a noncreature card")
    void cannotReturnNoncreatureCard() {
        MosscoatGoriak returnedCard = new MosscoatGoriak();
        prepareCast(returnedCard);
        BackForMore noncreature = new BackForMore();
        harness.setGraveyard(player1, List.of(noncreature));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, noncreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({BackForMore.class, Clone.class, MosscoatGoriak.class, AlmightyBrushwagg.class})
    @DisplayName("A returned Clone that enters as a copy fights the chosen creature")
    void returnedCloneFights() {
        Clone returnedCard = new Clone();
        Permanent copied = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new AlmightyBrushwagg());
        prepareCast(returnedCard);

        harness.castAndResolveInstant(player1, 0, returnedCard.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, copied.getId());

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(returnedCard.getId()))
                .findFirst().orElseThrow();
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).as("the fight ability chooses its target").isNotNull();
        assertThat(choice.validIds()).contains(opposingCreature.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(opposingCreature.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Almighty Brushwagg");
        assertThat(copy.getMarkedDamage()).isEqualTo(1);
        assertThat(copied.getMarkedDamage()).isZero();
    }

    private void prepareCast(Card returnedCard) {
        harness.setGraveyard(player1, List.of(returnedCard));
        harness.setHand(player1, List.of(new BackForMore()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
