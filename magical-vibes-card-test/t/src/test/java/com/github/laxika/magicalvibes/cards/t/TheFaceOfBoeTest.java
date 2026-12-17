package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.p.ProfaneTutor;
import com.github.laxika.magicalvibes.cards.p.Phthisis;
import com.github.laxika.magicalvibes.cards.p.PetrifiedPlating;
import com.github.laxika.magicalvibes.cards.b.BenalishCommander;
import com.github.laxika.magicalvibes.cards.d.Detritivore;
import com.github.laxika.magicalvibes.cards.j.JudoonEnforcers;
import com.github.laxika.magicalvibes.cards.s.Silence;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Detritivore.class, TheFaceOfBoe.class, ProfaneTutor.class, JudoonEnforcers.class,
        Phthisis.class, BenalishCommander.class, Silence.class, PetrifiedPlating.class})
class TheFaceOfBoeTest extends BaseCardTest {

    @Test
    @DisplayName("Offers a suspended spell and casts it for its suspend cost")
    void castsSpellForSuspendCost() {
        TheFaceOfBoe faceOfBoe = new TheFaceOfBoe();
        ProfaneTutor tutor = new ProfaneTutor();
        addCreatureReady(player1, faceOfBoe);
        harness.setHand(player1, List.of(tutor));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(tutor);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == tutor);
    }

    @Test
    @DisplayName("A targeted spell cast for its suspend cost pays it only once its target is chosen")
    void suspendCostIsPaidAfterTheTargetIsChosen() {
        addCreatureReady(player1, new TheFaceOfBoe());
        Phthisis spell = new Phthisis();
        harness.setHand(player1, List.of(spell));
        harness.addToBattlefield(player2, new JudoonEnforcers());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);

        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Judoon Enforcers"));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == spell);
    }

    @Test
    @DisplayName("Declining leaves the card in hand and the mana unspent")
    void decliningLeavesCardAndManaUntouched() {
        addCreatureReady(player1, new TheFaceOfBoe());
        ProfaneTutor tutor = new ProfaneTutor();
        harness.setHand(player1, List.of(tutor));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(tutor);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == tutor);
    }

    @Test
    @DisplayName("Can decline the first offered card and cast only the second")
    void canDeclineFirstCardAndCastOnlyTheSecond() {
        addCreatureReady(player1, new TheFaceOfBoe());
        JudoonEnforcers first = new JudoonEnforcers();
        JudoonEnforcers second = new JudoonEnforcers();
        harness.setHand(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == second);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == first);
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("A creature cast this way enters without suspend's haste or time counters")
    void creatureEntersWithoutSuspendHasteOrTimeCounters() {
        addCreatureReady(player1, new TheFaceOfBoe());
        JudoonEnforcers enforcers = new JudoonEnforcers();
        harness.setHand(player1, List.of(enforcers));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        var permanent = findPermanent(player1, "Judoon Enforcers");
        assertThat(permanent.isSummoningSick()).isTrue();
        assertThat(gqs.hasKeyword(gd, permanent, Keyword.HASTE)).isFalse();
        assertThat(permanent.getCounterCount(CounterType.TIME)).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(enforcers);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Can be activated only as a sorcery")
    void cannotActivateDuringUpkeep() {
        addCreatureReady(player1, new TheFaceOfBoe());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated while summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new TheFaceOfBoe());
        harness.forceActivePlayer(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A targeted spell with no legal target stays in hand and its suspend cost isn't paid")
    void uncastableTargetedSpellStaysInHandWithoutPayment() {
        TheFaceOfBoe face = new TheFaceOfBoe();
        addCreatureReady(player1, face);
        Phthisis spell = new Phthisis();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 0, 0, null, null);

        // Model the source leaving the battlefield before its ability resolves.
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.setGraveyard(player1, List.of(face));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("A suspended Aura with nothing to enchant stays in hand and its suspend cost isn't paid")
    void auraWithoutLegalTargetStaysInHandWithoutPayment() {
        TheFaceOfBoe face = new TheFaceOfBoe();
        addCreatureReady(player1, face);
        PetrifiedPlating plating = new PetrifiedPlating();
        harness.setHand(player1, List.of(plating));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 0, 0, null, null);

        gd.playerBattlefields.get(player1.getId()).clear();
        harness.setGraveyard(player1, List.of(face));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).contains(plating);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == plating);
    }

    @Test
    @DisplayName("A suspend cost with X has X announced against it and paid with it (CR 107.3a)")
    void allowsChoosingPositiveXForSuspendCost() {
        addCreatureReady(player1, new TheFaceOfBoe());
        BenalishCommander commander = new BenalishCommander();
        harness.setHand(player1, List.of(commander));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == commander && entry.getXValue() == 3);
    }

    @Test
    @DisplayName("Detritivore cast for its suspend cost pays {X}{3}{R} for the X its caster announces")
    void detritivorePaysItsSuspendCostWithX() {
        addCreatureReady(player1, new TheFaceOfBoe());
        Detritivore detritivore = new Detritivore();
        harness.setHand(player1, List.of(detritivore));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == detritivore && entry.getXValue() == 2);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(detritivore);
    }

    @Test
    @DisplayName("Suspend X's \"X can't be 0\" holds when Benalish Commander is cast for its suspend cost")
    void suspendXCostIsCastWithXAtLeastOne() {
        addCreatureReady(player1, new TheFaceOfBoe());
        BenalishCommander commander = new BenalishCommander();
        harness.setHand(player1, List.of(commander));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.XValueChoice choice = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(choice.minValue()).isEqualTo(1);
        assertThat(choice.maxValue()).isEqualTo(3);
        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Benalish Commander isn't cast for its suspend cost with only {W}{W}, as X can't be 0")
    void suspendXCostIsNotCastForXZero() {
        addCreatureReady(player1, new TheFaceOfBoe());
        BenalishCommander commander = new BenalishCommander();
        harness.setHand(player1, List.of(commander));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == commander);
        assertThat(gd.playerHands.get(player1.getId())).contains(commander);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Silence stops the cast, though the ability can still be activated")
    void cannotCastWhileSilencedButCanActivateTheAbility() {
        addCreatureReady(player1, new TheFaceOfBoe());
        JudoonEnforcers enforcers = new JudoonEnforcers();
        harness.forceActivePlayer(player1);
        harness.castFromHand(player2, new Silence(), "{W}");
        harness.passBothPriorities();
        assertThat(silencedPlayers()).contains(player1.getId());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(enforcers));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).contains(enforcers);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == enforcers);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Without the mana for the suspend cost the spell stays in hand")
    void insufficientManaLeavesTheSpellInHand() {
        addCreatureReady(player1, new TheFaceOfBoe());
        JudoonEnforcers enforcers = new JudoonEnforcers();
        harness.setHand(player1, List.of(enforcers));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).contains(enforcers);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == enforcers);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Offers no card without suspend")
    void doesNotOfferCardsWithoutSuspend() {
        addCreatureReady(player1, new TheFaceOfBoe());
        Silence spell = new Silence();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == spell);
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the suspend-cost cast, and the card and mana are untouched")
    void opponentsTeferiStopsTheCast() {
        addCreatureReady(player1, new TheFaceOfBoe());
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        ProfaneTutor tutor = new ProfaneTutor();
        harness.setHand(player1, List.of(tutor));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == tutor);
        assertThat(gd.playerHands.get(player1.getId())).contains(tutor);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }
}
