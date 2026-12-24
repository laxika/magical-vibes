package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({SongOfStupefaction.class, FountainOfYouth.class, GrizzlyBears.class, SleekSchooner.class,
        Shock.class})
class SongOfStupefactionTest extends BaseCardTest {

    @Test
    @DisplayName("Entering may mill two cards")
    void enteringMayMillTwoCards() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new FountainOfYouth()));

        castAndResolveAura(bears);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining the entering may does not mill")
    void decliningEnteringMayDoesNotMill() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new FountainOfYouth()));

        castAndResolveAura(bears);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Counts only permanent cards in the Aura controller's graveyard")
    void countsOnlyPermanentCardsInAurasControllersGraveyard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Shock()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new SongOfStupefaction());
        aura.setAttachedTo(bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can enchant a Vehicle but not another noncreature permanent")
    void targetsCreatureOrVehicle() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player2, new SleekSchooner());
        harness.setHand(player1, List.of(new SongOfStupefaction()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, vehicle.getId());

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(findPermanent(player1, "Song of Stupefaction").getAttachedTo()).isEqualTo(vehicle.getId());

        harness.setHand(player1, List.of(new SongOfStupefaction()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, fountain.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature or Vehicle");
    }

    @Test
    @DisplayName("Power reduction updates as permanent cards enter and leave the graveyard")
    void powerReductionUpdatesWithGraveyard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAndResolveAura(bears);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new FountainOfYouth(),
                new SleekSchooner(), new Shock()));

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(-1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);

        harness.setGraveyard(player1, List.of(new Shock()));

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("With one card in the library the enter trigger can't choose to mill two (CR 701.17b)")
    void millsRemainingCardFromShortLibrary() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FountainOfYouth remainingCard = new FountainOfYouth();
        harness.setLibrary(player1, List.of(remainingCard));
        harness.setHand(player1, List.of(new SongOfStupefaction()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remainingCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Aura resolves attached to an uncrewed Vehicle and triggers its mill")
    void resolvesOnUncrewedVehicle() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player2, new SleekSchooner());
        GrizzlyBears milledCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milledCard, new Shock()));

        castAndResolveAura(vehicle);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanent(player1, "Song of Stupefaction").getAttachedTo())
                .isEqualTo(vehicle.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2).contains(milledCard);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(vehicle);
    }

    private void castAndResolveAura(Permanent target) {
        harness.setHand(player1, List.of(new SongOfStupefaction()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }
}
