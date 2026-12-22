package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({ArashinSunshield.class, AttunedHunter.class, GrizzlyBears.class, GroundSeal.class, LightningBolt.class})
class ArashinSunshieldTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles up to two cards from a single graveyard when it enters")
    void exilesCardsFromSingleGraveyardOnEnter() {
        Card first = new GrizzlyBears();
        Card second = new LightningBolt();
        Card untouched = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(first, second, untouched));
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(untouched);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Pays white and taps a target creature")
    void tapsTargetCreature() {
        Permanent sunshield = harness.addToBattlefieldAndReturn(player1, new ArashinSunshield());
        sunshield.setSummoningSick(false);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(sunshield.isTapped()).isTrue();
    }

    @Test
    @DisplayName("May target no cards even if a graveyard has cards")
    void mayChooseNoCardsFromNonemptyGraveyard() {
        Card card = new ArashinSunshield();
        harness.setGraveyard(player2, List.of(card));
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(card);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("May exile just one card from its controller's own graveyard")
    void mayExileOneCardFromOwnGraveyard() {
        Card chosen = new ArashinSunshield();
        Card untouched = new ArashinSunshield();
        harness.setGraveyard(player1, List.of(chosen, untouched));
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(untouched);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen);
    }

    @Test
    @DisplayName("Can't target cards from two different graveyards")
    void cannotChooseCardsFromDifferentGraveyards() {
        Card own = new ArashinSunshield();
        Card opposing = new ArashinSunshield();
        harness.setGraveyard(player1, List.of(own));
        harness.setGraveyard(player2, List.of(opposing));
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(own.getId(), opposing.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(opposing.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(own);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(opposing);
    }

    @Test
    @DisplayName("Still exiles the other target when one target has left the graveyard")
    void exilesRemainingTargetWhenOtherTargetLeavesGraveyard() {
        Card removed = new ArashinSunshield();
        Card remaining = new ArashinSunshield();
        harness.setGraveyard(player2, List.of(removed, remaining));
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(removed.getId(), remaining.getId()));
        harness.setGraveyard(player2, List.of(remaining));
        harness.setHand(player2, List.of(removed));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(remaining);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(removed);
    }

    @Test
    @DisplayName("Can't activate the tap ability while summoning sick")
    void cannotPayTapCostWhileSummoningSick() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ArashinSunshield());
        source.setSummoningSick(true);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ArashinSunshield());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(source.isTapped()).isFalse();
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @CardUsed({ArashinSunshield.class, GrizzlyBears.class})
    @DisplayName("Doesn't exile a targeted card that left the graveyard and came back before resolution")
    void doesNotExileATargetThatLeftTheGraveyardAndCameBack() {
        Card stayed = new GrizzlyBears();
        Card cameBack = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(stayed, cameBack));
        castSunshieldAndResolveSpell();
        harness.handleMultipleCardsChosen(player1, List.of(stayed.getId(), cameBack.getId()));

        gd.markGraveyardExit(cameBack.getId());
        gd.markGraveyardEntry(cameBack);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(stayed);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(cameBack);
    }

    @Test
    @CardUsed({ArashinSunshield.class, AttunedHunter.class, GrizzlyBears.class})
    @DisplayName("Two exiled cards leave the graveyard as one event, so a \"one or more cards\" ability triggers once")
    void exilesBothCardsAsOneEvent() {
        Permanent hunter = harness.addToBattlefieldAndReturn(player1, new AttunedHunter());
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        castSunshieldAndResolveSpell();
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({ArashinSunshield.class, GrizzlyBears.class})
    @DisplayName("Can't target more than two cards")
    void cannotTargetThreeCards() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(first, second, third));
        castSunshieldAndResolveSpell();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second, third);
    }

    @Test
    @CardUsed({ArashinSunshield.class, GrizzlyBears.class, GroundSeal.class})
    @DisplayName("Exiles nothing if cards in graveyards can't be targeted anymore as the ability resolves")
    void targetsBecomeIllegalBeforeResolution() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(first, second));
        castSunshieldAndResolveSpell();
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({ArashinSunshield.class, GroundSeal.class})
    @DisplayName("The tap ability can't target a noncreature permanent")
    void cannotTapNoncreaturePermanent() {
        Permanent sunshield = harness.addToBattlefieldAndReturn(player1, new ArashinSunshield());
        sunshield.setSummoningSick(false);
        Permanent seal = harness.addToBattlefieldAndReturn(player2, new GroundSeal());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, seal.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(sunshield.isTapped()).isFalse();
        assertThat(seal.isTapped()).isFalse();
    }

    @Test
    @CardUsed({ArashinSunshield.class, GrizzlyBears.class})
    @DisplayName("The tap ability can't be activated without white mana")
    void cannotActivateWithoutMana() {
        Permanent sunshield = harness.addToBattlefieldAndReturn(player1, new ArashinSunshield());
        sunshield.setSummoningSick(false);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(sunshield.isTapped()).isFalse();
        assertThat(target.isTapped()).isFalse();
    }

    private void castSunshieldAndResolveSpell() {
        harness.setHand(player1, List.of(new ArashinSunshield()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
