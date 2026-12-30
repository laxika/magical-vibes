package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.r.RiveteersProvocateur;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({VekoDeathsDoorkeeper.class, GrizzlyBears.class, Shock.class, RiveteersProvocateur.class})
class VekoDeathsDoorkeeperTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a creature card with perpetual Spirit, 1/1, and {W/B} modifications")
    void returnsPerpetuallyModifiedCreatureCardAndAllowsAlternateCast() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));

        activate(veko, target);

        Card modified = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(modified.getId()).isEqualTo(target.getId());
        assertThat(gqs.getCardSubtypes(modified, gd, player1.getId())).contains(CardSubtype.SPIRIT);
        assertThat(gqs.getEffectiveCardPower(gd, modified)).isEqualTo(1);
        assertThat(gqs.getEffectiveCardToughness(gd, modified)).isEqualTo(1);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(target.getId())
                        && gqs.hasEffectiveSubtype(gd, permanent, CardSubtype.SPIRIT)
                        && gqs.getEffectivePower(gd, permanent) == 1
                        && gqs.getEffectiveToughness(gd, permanent) == 1);
    }

    @Test
    @DisplayName("\"Perpetually becomes a Spirit\" replaces the card's creature types (CR 205.1a)")
    void spiritReplacesTheCreatureTypes() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));

        activate(veko, target);

        Card returned = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(gqs.getCardSubtypes(returned, gd, player1.getId())).containsExactly(CardSubtype.SPIRIT);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();
        Permanent spirit = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(target.getId()))
                .findFirst().orElseThrow();
        assertThat(gqs.effectiveCreatureSubtypes(gd, spirit)).containsExactly(CardSubtype.SPIRIT);
    }

    @Test
    @DisplayName("A Clone of the returned Spirit copies the printed Grizzly Bears, not the perpetual changes (CR 707.2)")
    @CardUsed(com.github.laxika.magicalvibes.cards.c.Clone.class)
    void cloneCopiesPrintedValues() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        activate(veko, target);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();
        Permanent spirit = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(target.getId()))
                .findFirst().orElseThrow();
        gd.playerBattlefields.get(player1.getId()).remove(veko);

        harness.castFromHand(player1, new com.github.laxika.magicalvibes.cards.c.Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, spirit.getId());
        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof com.github.laxika.magicalvibes.cards.c.Clone)
                .findFirst().orElseThrow();

        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(2);
        assertThat(gqs.effectiveCreatureSubtypes(gd, copy)).containsExactly(CardSubtype.BEAR);
    }

    @Test
    @DisplayName("A target card that left the graveyard before resolution is neither returned nor changed")
    void targetThatLeftTheGraveyardIsNotChanged() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(veko);
        harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of(target.getId()));

        harness.setGraveyard(player1, List.of());
        gd.playerHands.get(player1.getId()).add(target);
        harness.passBothPriorities();

        assertThat(gqs.getCardSubtypes(target, gd, player1.getId())).containsExactly(CardSubtype.BEAR);
        assertThat(gqs.getEffectiveCardPower(gd, target)).isEqualTo(2);
        assertThat(gqs.castGrants().handAlternativeCosts(gd, player1.getId(), target, null)).isEmpty();
    }

    @Test
    @DisplayName("Only a creature card in the controller's graveyard is a legal target")
    void onlyOwnCreatureCardsAreTargetable() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card nonCreature = new Shock();
        Card opponentCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(nonCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(veko);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, index, 0, List.of(nonCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, index, 0, List.of(opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate without a non-Spirit creature to sacrifice")
    void requiresNonSpiritCreatureForSacrifice() {
        Permanent veko = addReadyVeko();
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(veko);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, index, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A returned card that also gained blitz offers both its perpetual alternative costs")
    void returnedCardThatGainedBlitzOffersBothCosts() {
        Card bears = returnBearsThatGainBlitz();

        assertThat(gqs.castGrants().handAlternativeCosts(gd, player1.getId(), bears, null))
                .extracting(HandAlternativeCost::label)
                .containsExactly("Alternative cost", "Blitz");
    }

    @Test
    @DisplayName("A returned card that also gained blitz can be cast for blitz")
    void returnedCardThatGainedBlitzCastsForBlitz() {
        Card bears = returnBearsThatGainBlitz();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castForAlternativeCost(player1, 0, costId(bears, "Blitz"), List.of());
        harness.passBothPriorities();

        Permanent spirit = findPermanent(player1, "Grizzly Bears");
        assertThat(spirit.getCard()).isSameAs(bears);
        assertThat(gqs.hasKeyword(gd, spirit, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A returned card that also gained blitz can still be cast for {W/B}, without blitz")
    void returnedCardThatGainedBlitzCastsForItsOtherCost() {
        Card bears = returnBearsThatGainBlitz();
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castForAlternativeCost(player1, 0, costId(bears, "Alternative cost"), List.of());
        harness.passBothPriorities();

        Permanent spirit = findPermanent(player1, "Grizzly Bears");
        assertThat(spirit.getCard()).isSameAs(bears);
        assertThat(gqs.hasKeyword(gd, spirit, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A cast can't name an alternative cost the card doesn't have")
    void castCannotNameAnUnknownAlternativeCost() {
        Card bears = returnBearsThatGainBlitz();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castForAlternativeCost(player1, 0, HandAlternativeCost.PRINTED_ID, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
    }

    /**
     * Veko returns a Grizzly Bears, which a Riveteers Provocateur then gives blitz; Veko leaves, and the Bears is the
     * only card in hand.
     */
    private Card returnBearsThatGainBlitz() {
        Permanent veko = addReadyVeko();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        activate(veko, target);
        gd.playerBattlefields.get(player1.getId()).remove(veko);

        gd.playerHands.get(player1.getId()).add(new RiveteersProvocateur());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        return target;
    }

    private String costId(Card card, String label) {
        return gqs.castGrants().handAlternativeCosts(gd, player1.getId(), card, null).stream()
                .filter(cost -> cost.label().equals(label))
                .map(HandAlternativeCost::id)
                .findFirst().orElseThrow();
    }

    private Permanent addReadyVeko() {
        Permanent veko = harness.addToBattlefieldAndReturn(player1, new VekoDeathsDoorkeeper());
        veko.setSummoningSick(false);
        return veko;
    }

    private void activate(Permanent veko, Card target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(veko);
        harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of(target.getId()));
        harness.passBothPriorities();
    }
}
