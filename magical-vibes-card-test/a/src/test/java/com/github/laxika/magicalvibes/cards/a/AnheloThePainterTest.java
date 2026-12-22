package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FaithlessLooting;
import com.github.laxika.magicalvibes.cards.f.FyndhornElves;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MarangRiverRegent;
import com.github.laxika.magicalvibes.cards.p.Ponder;
import com.github.laxika.magicalvibes.cards.h.Hex;
import com.github.laxika.magicalvibes.cards.s.SpiritWaterRevival;
import com.github.laxika.magicalvibes.cards.w.WanderingMusicians;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantNoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnheloThePainter.class, FyndhornElves.class, GrizzlyBears.class, LightningBolt.class, Ponder.class, Hex.class})
class AnheloThePainterTest extends BaseCardTest {

    @Test
    @DisplayName("The first instant or sorcery each turn has casualty 2")
    void firstInstantOrSorceryHasCasualtyTwo() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(fodder.getId()));
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).anyMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && entry.getEffectsToResolve().stream().anyMatch(CopyControllerCastSpellEffect.class::isInstance));
    }

    @Test
    @DisplayName("Anhelo's casualty cannot be paid with a creature below power 2")
    void casualtyRequiresPowerTwo() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new FyndhornElves());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("power 2");
    }

    @Test
    @DisplayName("Only the first instant or sorcery each turn gets casualty")
    void onlyFirstInstantOrSorceryGetsCasualty() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(fodder.getId()));
    }

    @Test
    void sacrificingAnheloDoesNotTriggerTheGrantedCasualty() {
        Permanent anhelo = harness.addToBattlefieldAndReturn(player1, new AnheloThePainter());
        anhelo.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castWithCasualty(player1, 0, player2.getId(), List.of(anhelo.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(anhelo);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    void casualtyCopyResolvesBeforeOriginalAndCanKeepItsTarget() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId()));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().isCopy()).isTrue();
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof LightningBolt).hasSize(1);
    }

    @Test
    void casualtyCopyCanChooseANewTarget() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent newTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId()));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, newTarget.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(newTarget);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    void enteringAfterAnInstantWasCastDoesNotGrantCasualtyToTheNextSpell() {
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fodder);
    }

    @Test
    void creatureSpellDoesNotUseUpTheFirstInstantOrSorcery() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
    }

    @Test
    @CardUsed({AnheloThePainter.class, Ponder.class, GrizzlyBears.class})
    void firstSorceryHasCasualty() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        harness.setHand(player1, List.of(new Ponder()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
        harness.passBothPriorities();
        assertThat(gd.stack.getLast().isCopy()).isTrue();
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
    }

    @Test
    void casualtyIsAvailableAgainOnTheOpponentsTurn() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castWithCasualty(player1, 0, player2.getId(), List.of(fodder.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
    }

    @Test
    void opponentsSpellDoesNotGetCasualtyOrConsumeControllersGrant() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent ownFodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingFodder = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castWithCasualty(player2, 0, player1.getId(), List.of(opposingFodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castWithCasualty(player1, 0, player2.getId(), List.of(ownFodder.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingFodder);
    }

    @Test
    @CardUsed({AnheloThePainter.class, Hex.class, GrizzlyBears.class})
    void multipleTargetCasualtyCopyOffersNewTargets() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        List<java.util.UUID> targets = java.util.stream.IntStream.range(0, 6)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId())
                .toList();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Hex()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castWithCasualty(player1, 0, null, targets, List.of(fodder.getId()));
        harness.passBothPriorities();

        assertThat(gd.stagedCopies).hasSize(1);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("A cast request paying the casualty also pays the optional waterbend it announces")
    @CardUsed({AnheloThePainter.class, GrizzlyBears.class, SpiritWaterRevival.class, WanderingMusicians.class})
    void casualtyCastRequestKeepsItsWaterbendChoice() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new SpiritWaterRevival()));
        harness.setLibrary(player1, IntStream.range(0, 20).<Card>mapToObj(i -> new WanderingMusicians()).toList());
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                .waterbendPaid(true).pay(CostPayment.permanents(CostKey.of(CostKey.Group.CASUALTY, 0), List.of(fodder.getId())))
                .build());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(2);
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        assertThat(gd.floatingEffectsOnPlayer(player1.getId(), GrantNoMaximumHandSizeEffect.class))
                .extracting(FloatingContinuousEffect::duration).contains(Duration.PERMANENT);
    }

    @Test
    @DisplayName("The casualty of the first instant or sorcery can be paid when it is cast with flashback")
    @CardUsed({AnheloThePainter.class, FaithlessLooting.class, GrizzlyBears.class})
    void flashbackSpellHasCasualty() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new FaithlessLooting()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.CASUALTY, 0), fodder.getId())).build());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().isCopy()).isTrue();
    }

    @Test
    @DisplayName("The casualty of the first instant or sorcery can be paid when it is cast as an Omen")
    @CardUsed({AnheloThePainter.class, MarangRiverRegent.class, GrizzlyBears.class})
    void omenSpellHasCasualty() {
        harness.addToBattlefield(player1, new AnheloThePainter());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MarangRiverRegent()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.CASUALTY, 0), fodder.getId())).build());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
        assertThat(gd.stack).hasSize(2);
    }
}
