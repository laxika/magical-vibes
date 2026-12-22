package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BiosynthicBurst;
import com.github.laxika.magicalvibes.cards.c.Cryoshatter;
import com.github.laxika.magicalvibes.cards.f.FieryCannonade;
import com.github.laxika.magicalvibes.cards.g.Gravkill;
import com.github.laxika.magicalvibes.cards.m.MemorialTeamLeader;
import com.github.laxika.magicalvibes.cards.m.MonoistSentry;
import com.github.laxika.magicalvibes.cards.s.StationMonitor;
import com.github.laxika.magicalvibes.cards.s.StoicStarCaptain;
import com.github.laxika.magicalvibes.cards.t.TheDominionBracelet;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdagiaWindsweptBastion.class, AnticausalVestige.class, AllFatesScroll.class,
        BiosynthicBurst.class, MonoistSentry.class, StationMonitor.class, Gravkill.class, Cryoshatter.class,
        StoicStarCaptain.class, MemorialTeamLeader.class, FieryCannonade.class, TheDominionBracelet.class})
class AdagiaWindsweptBastionTest extends BaseCardTest {

    @Test
    @DisplayName("Enters the battlefield tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new AdagiaWindsweptBastion()));

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> harness.playLand(player1, 0));

        assertThat(findPermanent(player1, "Adagia, Windswept Bastion").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Taps for white mana without any charge counters")
    void tapsForWhiteManaWithoutChargeCounters() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());

        harness.tapPermanent(player1, battlefieldIndex(adagia));

        assertThat(adagia.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Station can be activated while the land is tapped, by tapping a summoning-sick creature")
    void stationWorksWhileLandIsTappedAndCreatureIsSummoningSick() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        adagia.tap();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AnticausalVestige());
        creature.setSummoningSick(true);

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(7);
    }

    @Test
    @DisplayName("Station uses the tapped creature's power as the ability resolves")
    void stationUsesPowerWhenItResolves() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AnticausalVestige());
        harness.setHand(player1, List.of(new BiosynthicBurst()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(8);
    }

    @Test
    @DisplayName("Station cannot tap an already tapped creature or an opponent's creature")
    void stationCannotTapAnAlreadyTappedOrOpposingCreature() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AnticausalVestige());
        creature.tap();
        harness.addToBattlefield(player2, new AnticausalVestige());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Station and the copy ability can be activated only as a sorcery")
    void bothAbilitiesRequireSorceryTiming() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        harness.addToBattlefield(player1, new AnticausalVestige());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AllFatesScroll());
        adagia.setCounterCount(CounterType.CHARGE, 12);
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The copy ability resolves after the charge counters are lost, and the token has the copied ability")
    void copyResolvesAfterChargeCountersAreLostAndRetainsCopiedAbility() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AllFatesScroll());
        adagia.setCounterCount(CounterType.CHARGE, 13);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, artifact.getId());
        assertThat(adagia.isTapped()).isTrue();
        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(13);
        adagia.setCounterCount(CounterType.CHARGE, 0);
        harness.passBothPriorities();

        Permanent token = findPermanents(player1, "All-Fates Scroll").stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        assertThat(token.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
        harness.activateAbility(player1, battlefieldIndex(token), 0, null, null);
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The copy ability cannot target a creature that is neither an artifact nor an enchantment")
    void copyRejectsAnOrdinaryCreature() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AnticausalVestige());
        adagia.setCounterCount(CounterType.CHARGE, 12);
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Station adds charge counters equal to another creature's power")
    void stationAddsChargeCountersFromAnotherCreaturePower() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent creature = addCreatureReady(player1, creature("Stationing Creature", 3, 3));

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("At twelve charge counters, it copies a controlled artifact as a legendary token")
    void twelveCountersUnlockLegendaryArtifactCopy() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, permanent("Target Artifact", CardType.ARTIFACT));
        adagia.setCounterCount(CounterType.CHARGE, 12);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, artifact.getId());
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).hasSize(1);
        assertThat(tokens.getFirst().getCard().getName()).isEqualTo("Target Artifact");
        assertThat(tokens.getFirst().getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(tokens.getFirst().getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
    }

    @Test
    @DisplayName("At twelve charge counters, it copies a controlled enchantment")
    void twelveCountersUnlockEnchantmentCopy() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent enchantment = harness.addToBattlefieldAndReturn(
                player1, permanent("Target Enchantment", CardType.ENCHANTMENT));
        adagia.setCounterCount(CounterType.CHARGE, 12);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, enchantment.getId());
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).hasSize(1);
        assertThat(tokens.getFirst().getCard().hasType(CardType.ENCHANTMENT)).isTrue();
        assertThat(tokens.getFirst().getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
    }

    @Test
    @DisplayName("The copy ability requires twelve charge counters and a controlled artifact or enchantment")
    void copyAbilityRejectsInsufficientCountersAndIllegalTargets() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, permanent("Own Artifact", CardType.ARTIFACT));
        adagia.setCounterCount(CounterType.CHARGE, 11);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(adagia), 1, null, ownArtifact.getId()))
                .isInstanceOf(IllegalStateException.class);

        adagia.setCounterCount(CounterType.CHARGE, 12);
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(
                player2, permanent("Opponent Artifact", CardType.ARTIFACT));

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(adagia), 1, null, opponentArtifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Station lets its controller choose which creature to tap and uses that creature's power")
    void stationUsesTheChosenCreature() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new MonoistSentry());
        Permanent monitor = harness.addToBattlefieldAndReturn(player1, new StationMonitor());

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.handlePermanentChosen(player1, monitor.getId());
        harness.passBothPriorities();

        assertThat(monitor.isTapped()).isTrue();
        assertThat(sentry.isTapped()).isFalse();
        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Station uses the tapped creature's last known power if it left the battlefield")
    void stationUsesLastKnownPower() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new MonoistSentry());
        prepareGravkill();

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.castAndResolveInstant(player1, 0, sentry.getId());
        harness.assertNotOnBattlefield(player1, "Monoist Sentry");
        harness.passBothPriorities();

        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(4);
    }

    @Test
    @DisplayName("A tapped creature with negative power neither adds nor removes charge counters")
    void stationWithNegativePowerDoesNotChangeCounters() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        adagia.setCounterCount(CounterType.CHARGE, 3);
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new MonoistSentry());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Cryoshatter());
        aura.setAttachedTo(sentry.getId());

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Monoist Sentry");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Station keeps Stoic Star-Captain's bonus for a tapped creature that left the battlefield")
    void stationKeepsStationBonusOfDepartedCreature() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        harness.addToBattlefieldAndReturn(player1, new StoicStarCaptain()).tap();
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new MonoistSentry());
        prepareGravkill();

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.castAndResolveInstant(player1, 0, sentry.getId());
        harness.assertNotOnBattlefield(player1, "Monoist Sentry");
        harness.passBothPriorities();

        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(6);
    }

    @Test
    @DisplayName("Station's last known power includes a boost from a creature that died at the same time")
    void stationKeepsBoostFromCreatureThatDiedSimultaneously() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        Permanent leader = harness.addToBattlefieldAndReturn(player1, new MemorialTeamLeader());
        leader.tap();
        leader.setMarkedDamage(1);
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new MonoistSentry());
        assertThat(gqs.getEffectivePower(gd, sentry)).isEqualTo(5);
        harness.setHand(player1, List.of(new FieryCannonade()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.activateAbility(player1, battlefieldIndex(adagia), 0, null, null);
        harness.castAndResolveInstant(player1, 0);
        harness.assertInGraveyard(player1, "Memorial Team Leader");
        harness.assertInGraveyard(player1, "Monoist Sentry");
        harness.passBothPriorities();

        assertThat(adagia.getCounterCount(CounterType.CHARGE)).isEqualTo(5);
    }

    @Test
    @DisplayName("A token copy of an Aura enters attached to the creature its controller chooses")
    void copiedAuraIsAttachedToChosenCreature() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        adagia.setCounterCount(CounterType.CHARGE, 12);
        Permanent sentry = harness.addToBattlefieldAndReturn(player2, new MonoistSentry());
        Permanent monitor = harness.addToBattlefieldAndReturn(player2, new StationMonitor());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new Cryoshatter());
        aura.setAttachedTo(sentry.getId());
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, aura.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, monitor.getId());

        List<Permanent> auras = findPermanents(player1, "Cryoshatter");
        assertThat(auras).hasSize(2).contains(aura);
        Permanent token = auras.stream().filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        assertThat(token.getAttachedTo()).isEqualTo(monitor.getId());
        assertThat(aura.getAttachedTo()).isEqualTo(sentry.getId());
        assertThat(gqs.getEffectivePower(gd, monitor)).isEqualTo(-3);
    }

    @Test
    @DisplayName("Copying a legendary artifact makes its controller keep only one of the two")
    void copyingLegendaryArtifactAppliesLegendRule() {
        Permanent adagia = harness.addToBattlefieldAndReturn(player1, new AdagiaWindsweptBastion());
        adagia.setCounterCount(CounterType.CHARGE, 12);
        Permanent bracelet = harness.addToBattlefieldAndReturn(player1, new TheDominionBracelet());
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, battlefieldIndex(adagia), 1, null, bracelet.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.permanentChoiceContext()).isInstanceOf(PermanentChoiceContext.LegendRule.class);
        Permanent token = findPermanents(player1, "The Dominion Bracelet").stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        harness.handlePermanentChosen(player1, token.getId());

        assertThat(findPermanents(player1, "The Dominion Bracelet")).containsExactly(token);
        harness.assertInGraveyard(player1, "The Dominion Bracelet");
    }

    private void prepareGravkill() {
        harness.setHand(player1, List.of(new Gravkill()));
        harness.addMana(player1, ManaColor.BLACK, 4);
    }

    private Card creature(String name, int power, int toughness) {
        Card card = permanent(name, CardType.CREATURE);
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private Card permanent(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
