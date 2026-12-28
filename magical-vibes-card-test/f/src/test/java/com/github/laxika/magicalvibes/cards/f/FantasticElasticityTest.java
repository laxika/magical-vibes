package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FantasticElasticity.class, DarkRitual.class, GrizzlyBears.class, Forest.class})
class FantasticElasticityTest extends BaseCardTest {

    @Test
    @DisplayName("Bounce mode returns a target nonland permanent to its owner's hand")
    void bouncesNonlandPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast(0, target.getId());

        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Graveyard mode returns an instant or sorcery card to hand")
    void returnsInstantOrSorceryFromGraveyard() {
        Card spell = new DarkRitual();
        harness.setGraveyard(player1, List.of(spell));

        cast(1, spell.getId());

        harness.assertInHand(player1, "Dark Ritual");
        harness.assertNotInGraveyard(player1, "Dark Ritual");
    }

    @Test
    @DisplayName("Bounce mode cannot target a land")
    void bounceModeRejectsLand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new FantasticElasticity()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Graveyard mode cannot target a creature card")
    void graveyardModeRejectsCreature() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new FantasticElasticity()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Rebound exiles the spell and schedules a cast at the next upkeep")
    void reboundSchedulesNextUpkeepCast() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FantasticElasticity card = new FantasticElasticity();
        harness.setHand(player1, List.of(card));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0, target.getId());

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();
    }

    private void cast(int mode, java.util.UUID targetId) {
        harness.setHand(player1, List.of(new FantasticElasticity()));
        addMana();
        harness.castAndResolveSorcery(player1, 0, mode, targetId);
    }

    @Test
    void returnsAnotherFantasticElasticityFromGraveyard() {
        Card spell = new FantasticElasticity();
        harness.setGraveyard(player1, List.of(spell));

        cast(1, spell.getId());

        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        harness.assertNotInGraveyard(player1, "Fantastic Elasticity");
    }

    @Test
    void graveyardModeRejectsOpponentsInstant() {
        Card spell = new DarkRitual();
        harness.setGraveyard(player2, List.of(spell));
        harness.setHand(player1, List.of(new FantasticElasticity()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void illegalGraveyardTargetPreventsResolutionAndRebound() {
        Card spell = new DarkRitual();
        FantasticElasticity card = new FantasticElasticity();
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of(card));
        addMana();
        harness.castSorcery(player1, 0, 1, spell.getId());
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(spell));

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Fantastic Elasticity");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        harness.assertNotInHand(player1, "Dark Ritual");
    }

    @Test
    @DisplayName("Declining the rebound cast leaves the card exiled, with no other offer")
    void decliningReboundLeavesCardExiledWithoutAnotherOffer() {
        Card spell = new DarkRitual();
        FantasticElasticity card = new FantasticElasticity();
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of(card));
        addMana();
        harness.castAndResolveSorcery(player1, 0, 1, spell.getId());
        harness.addToBattlefield(player2, new GrizzlyBears());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        harness.assertNotInGraveyard(player1, "Fantastic Elasticity");
    }

    @Test
    void reboundChoosesModeBeforeSpellGoesOnStack() {
        Card spell = new DarkRitual();
        FantasticElasticity card = new FantasticElasticity();
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of(card));
        addMana();
        harness.castAndResolveSorcery(player1, 0, 1, spell.getId());
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player2, new GrizzlyBears());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
