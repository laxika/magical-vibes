package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MairsilThePretender.class, RodOfRuin.class, TurnToFrog.class})
class MairsilThePretenderTest extends BaseCardTest {

    @Test
    void cagesCardFromHandAndGrantsItsActivatedAbilityOncePerTurn() {
        MairsilThePretender mairsil = new MairsilThePretender();
        RodOfRuin rodOfRuin = new RodOfRuin();
        harness.setHand(player1, List.of(mairsil, rodOfRuin));
        addMairsilMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class)).isNotNull();

        harness.handleMultipleCardsChosen(player1, List.of(rodOfRuin.getId()));

        assertThat(ExiledCards.withCounter(gd, CounterType.CAGE).keySet()).contains(rodOfRuin.getId());
        assertThat(gd.findExiledCard(rodOfRuin.getId()).sourcePermanentId()).isNull();

        Permanent mairsilPermanent = findMairsil(mairsil);
        mairsilPermanent.setSummoningSick(false);
        int mairsilIndex = gd.playerBattlefields.get(player1.getId()).indexOf(mairsilPermanent);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, mairsilIndex, 0, null, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);

        mairsilPermanent.untap();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.activateAbility(player1, mairsilIndex, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exiling a card from hand doesn't shuffle the library")
    void cagingACardFromHandKeepsTheLibraryOrder() {
        RodOfRuin rodOfRuin = new RodOfRuin();
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            library.add(new RodOfRuin());
        }
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new MairsilThePretender(), rodOfRuin));
        addMairsilMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(rodOfRuin.getId()));

        assertThat(ExiledCards.withCounter(gd, CounterType.CAGE).keySet()).contains(rodOfRuin.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyElementsOf(library.stream().map(Card::getId).toList());
    }

    @Test
    void cagesAnArtifactOrCreatureCardFromTheGraveyard() {
        MairsilThePretender mairsil = new MairsilThePretender();
        RodOfRuin rodOfRuin = new RodOfRuin();
        harness.setHand(player1, List.of(mairsil));
        harness.setGraveyard(player1, List.of(rodOfRuin));
        addMairsilMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(rodOfRuin.getId()));

        assertThat(ExiledCards.withCounter(gd, CounterType.CAGE).keySet()).contains(rodOfRuin.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    void losingAllAbilitiesLosesTheCagedCardsActivatedAbility() {
        MairsilThePretender mairsil = new MairsilThePretender();
        RodOfRuin rodOfRuin = new RodOfRuin();
        harness.setHand(player1, List.of(mairsil, rodOfRuin));
        addMairsilMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(rodOfRuin.getId()));
        Permanent mairsilPermanent = findMairsil(mairsil);
        mairsilPermanent.setSummoningSick(false);
        assertThat(gqs.computeStaticBonus(gd, mairsilPermanent).grantedActivatedAbilities()).isNotEmpty();

        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, mairsilPermanent.getId());

        // Turn to Frog removes Mairsil's static ability, and with it every ability it gained.
        assertThat(gqs.computeStaticBonus(gd, mairsilPermanent).grantedActivatedAbilities()).isEmpty();
        int mairsilIndex = gd.playerBattlefields.get(player1.getId()).indexOf(mairsilPermanent);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.activateAbility(player1, mairsilIndex, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addMairsilMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

    private Permanent findMairsil(MairsilThePretender mairsil) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(mairsil.getId()))
                .findFirst()
                .orElseThrow();
    }
}
