package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.s.SythisHarvestsHand;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfiniteReflection;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KavaronConsumed.class, GrizzlyBears.class, InfiniteReflection.class, SolRing.class, SythisHarvestsHand.class})
class KavaronConsumedTest extends BaseCardTest {

    @Test
    @DisplayName("Offers artifact and creature cards in hand and puts only the chosen one")
    void offersArtifactAndCreatureCards() {
        GrizzlyBears bears = new GrizzlyBears();
        SolRing solRing = new SolRing();
        harness.setHand(player1, List.of(new KavaronConsumed(), bears, solRing));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), solRing.getId());
        harness.handleMultipleCardsChosen(player1, List.of(solRing.getId()));

        harness.assertOnBattlefield(player1, "Sol Ring");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Perpetually makes the chosen card an artifact creature and sacrifices it at the next end step")
    void changesAndSacrificesChosenCard() {
        harness.setHand(player1, List.of(new KavaronConsumed(), new SolRing()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        Permanent chosen = findPermanent(player1, "Sol Ring");
        assertThat(gqs.isArtifact(gd, chosen)).isTrue();
        assertThat(gqs.isCreature(gd, chosen)).isTrue();
        assertThat(gqs.getEffectivePower(gd, chosen)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chosen)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Sol Ring");
        harness.assertInGraveyard(player1, "Sol Ring");
        Card graveyardCard = gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Sol Ring"))
                .findFirst()
                .orElseThrow();
        assertThat(graveyardCard.getType()).isEqualTo(CardType.CREATURE);
        assertThat(graveyardCard.getAdditionalTypes()).containsExactly(CardType.ARTIFACT);
        assertThat(graveyardCard.getPower()).isEqualTo(4);
        assertThat(graveyardCard.getToughness()).isEqualTo(4);
        assertThat(graveyardCard.hasKeyword(Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Declining leaves the eligible card in hand")
    void canDeclinePuttingCardOntoBattlefield() {
        harness.setHand(player1, List.of(new KavaronConsumed(), new GrizzlyBears()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Kavaron Consumed");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Resolves without an eligible card in hand")
    void resolvesWithNoEligibleCards() {
        harness.setHand(player1, List.of(new KavaronConsumed(), new KavaronConsumed()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInHand(player1, "Kavaron Consumed");
        harness.assertInGraveyard(player1, "Kavaron Consumed");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A creature becomes a hasty 4/4 artifact creature without paying its mana cost")
    void changesChosenCreature() {
        harness.setHand(player1, List.of(new KavaronConsumed(), new GrizzlyBears()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        Permanent chosen = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.isArtifact(gd, chosen)).isTrue();
        assertThat(gqs.isCreature(gd, chosen)).isTrue();
        assertThat(gqs.getEffectivePower(gd, chosen)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chosen)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.HASTE)).isTrue();
        harness.assertNotInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature that enters as a copy is sacrificed as its own card, perpetually a 4/4 artifact creature")
    void changesThePhysicalCardOfACopy() {
        Permanent sythis = addCreatureReady(player2, new SythisHarvestsHand());
        harness.addToBattlefieldAndReturn(player1, new InfiniteReflection()).setAttachedTo(sythis.getId());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new KavaronConsumed(), bears));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        Permanent copy = findPermanent(player1, "Sythis, Harvest's Hand");
        assertThat(gqs.isArtifact(gd, copy)).isTrue();
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(4);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        Card graveyardCard = gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card.getId().equals(bears.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(graveyardCard.getName()).isEqualTo("Grizzly Bears");
        assertThat(graveyardCard.getAdditionalTypes()).containsExactly(CardType.ARTIFACT);
        assertThat(graveyardCard.getPower()).isEqualTo(4);
    }

    @Test
    @DisplayName("Becoming an artifact creature retains the enchantment card type")
    void retainsEnchantmentType() {
        harness.setHand(player1, List.of(new KavaronConsumed(), new SythisHarvestsHand()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        Permanent chosen = findPermanent(player1, "Sythis, Harvest's Hand");
        assertThat(gqs.isArtifact(gd, chosen)).isTrue();
        assertThat(gqs.isCreature(gd, chosen)).isTrue();
        assertThat(gqs.isEnchantment(gd, chosen)).isTrue();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
    }
}
