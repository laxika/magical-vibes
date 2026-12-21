package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.c.ChandraTorchOfDefiance;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GaleWaterdeepProdigy;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarnessTheStorm;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MagmaticChasm;
import com.github.laxika.magicalvibes.cards.o.Overrun;
import com.github.laxika.magicalvibes.cards.w.WizardsRetort;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JodahArchmageEternal.class, CrawWurm.class, GrizzlyBears.class, LightningBolt.class,
        JayasImmolatingInferno.class, WizardsRetort.class, HarnessTheStorm.class, MagmaticChasm.class,
        Overrun.class, GaleWaterdeepProdigy.class, FireIce.class, ChandraTorchOfDefiance.class})
class JodahArchmageEternalTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Jodah puts it on the stack as a creature spell")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new JodahArchmageEternal(), "{1}{U}{R}{W}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard()).isInstanceOf(JodahArchmageEternal.class);
    }

    @Test
    @DisplayName("Resolving Jodah puts it onto the battlefield")
    void resolvesOntoBattlefield() {
        harness.castFromHand(player1, new JodahArchmageEternal(), "{1}{U}{R}{W}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Jodah, Archmage Eternal");
    }

    @Test
    @DisplayName("Creature with higher mana cost can be cast for WUBRG with Jodah on battlefield")
    void highCostCreatureCastForWubrg() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        // Craw Wurm costs {4}{G}{G} (6 CMC) — with Jodah it can be cast for {W}{U}{B}{R}{G}
        harness.setHand(player1, List.of(new CrawWurm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        castForJodahsCost(() -> harness.castCreature(player1, 0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Craw Wurm");
    }

    @Test
    @DisplayName("WUBRG payment is deducted from pool when using alternative cost")
    void wubrgPaymentDeducted() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new CrawWurm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        castForJodahsCost(() -> harness.castCreature(player1, 0));

        // All mana should be spent
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Lightning Bolt can be cast normally while Jodah is on the battlefield")
    void instantCastNormallyWithJodah() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Lightning Bolt");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Normal mana cost is used when player can afford it even with Jodah")
    void normalCostUsedWhenAffordable() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        // Grizzly Bears costs {1}{G} — player can afford this normally
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        // Normal cost paid: {1}{G} → 2 green spent (1 colored + 1 generic)
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Cannot cast with insufficient mana even with Jodah (need full WUBRG)")
    void cannotCastWithInsufficientMana() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new CrawWurm()));
        // Only 4 of 5 colors — missing green
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> castForJodahsCost(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Opponent's spells are not affected by your Jodah")
    void opponentSpellsNotAffected() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        // Opponent tries to cast Craw Wurm with only WUBRG — should fail since Jodah is player1's
        harness.setHand(player2, List.of(new CrawWurm()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Jodah effect is removed when it leaves the battlefield")
    void effectRemovedWhenSourceLeaves() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new CrawWurm()));

        // Remove Jodah from battlefield
        gd.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Jodah, Archmage Eternal"));

        // Now Craw Wurm cannot be cast for WUBRG
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An instant with an unaffordable normal cost can be cast for WUBRG")
    void counterspellCastForWubrg() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new CrawWurm(), "{4}{G}{G}");
        var spellId = gd.stack.getFirst().getCard().getId();
        harness.setHand(player1, List.of(new WizardsRetort()));
        addWubrgMana();

        castForJodahsCost(() -> harness.castInstant(player1, 0, spellId));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Craw Wurm");
    }

    @Test
    @DisplayName("Jodah's alternative cost requires X to be zero")
    void cannotUseWubrgToCastForNonzeroX() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new JayasImmolatingInferno()));
        addWubrgMana();

        assertThatThrownBy(() -> castForJodahsCost(() -> harness.castSorcery(player1, 0, 10, List.of(player2.getId()))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell with X can be cast for WUBRG with X equal to zero")
    void xSpellCastForWubrgWithZeroX() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.setHand(player1, List.of(new JayasImmolatingInferno()));
        addWubrgMana();

        castForJodahsCost(() -> harness.castSorcery(player1, 0, 0, List.of(player2.getId())));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertLife(player2, 20);
    }

    private void addWubrgMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    private void castForJodahsCost(Runnable cast) {
        harness.castNaming(harness.permanentAlternativeCostId(player1, "Jodah, Archmage Eternal"), cast);
    }

    @Test
    @DisplayName("A card cast from exile with an affordable mana cost can be cast for WUBRG")
    void exileCastForWubrgWhenItsManaCostIsAffordable() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        GrizzlyBears bears = exileWithPlayPermission(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 2);

        castForJodahsCost(() -> harness.castFromExile(player1, bears.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A card cast from exile naming no alternative cost pays its mana cost, not WUBRG")
    void exileCastNamingNoCostPaysItsManaCost() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        CrawWurm wurm = exileWithPlayPermission(player1, new CrawWurm());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, wurm.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(wurm.getId())).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
    }

    @Test
    @DisplayName("A card an effect lets be cast from a graveyard, with an affordable mana cost, can be cast for WUBRG")
    void graveyardResolutionCastForWubrgWhenItsManaCostIsAffordable() {
        MagmaticChasm graveyardChasm = offerGraveyardChasmThroughHarnessTheStorm();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        castForJodahsCost();

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(graveyardChasm.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A card an effect lets be cast from a graveyard, with an affordable mana cost, may pay its mana cost")
    void graveyardResolutionCastMayPayItsAffordableManaCost() {
        MagmaticChasm graveyardChasm = offerGraveyardChasmThroughHarnessTheStorm();

        harness.handleListChoice(player1, HandAlternativeCost.MANA_COST_ID);

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(graveyardChasm.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("A card an effect lets be cast from a graveyard, with an unaffordable mana cost, can be cast for WUBRG")
    void graveyardResolutionCastForWubrgWhenItsManaCostIsUnaffordable() {
        Overrun graveyardOverrun = offerGraveyardOverrunThroughHarnessTheStorm();

        PendingInteraction.ColorChoice question = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(question.disabledOptions()).containsExactly(HandAlternativeCost.MANA_COST_ID);
        castForJodahsCost();

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(graveyardOverrun.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A graveyard cast can't name its greyed-out unaffordable mana cost, and the cost choice stays awaited")
    void graveyardResolutionCastCannotNameItsUnaffordableManaCost() {
        Overrun graveyardOverrun = offerGraveyardOverrunThroughHarnessTheStorm();
        PendingInteraction.ColorChoice question = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);

        assertThatThrownBy(() -> harness.handleListChoice(player1, HandAlternativeCost.MANA_COST_ID))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(gd.interaction.activeInteraction()).isSameAs(question);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardOverrun);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(graveyardOverrun.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
    }

    @Test
    @DisplayName("A split card an effect lets be cast from a graveyard names the cost of its half and can pay WUBRG")
    void splitGraveyardResolutionCastForWubrg() {
        FireIce fireIce = new FireIce();
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.addToBattlefield(player1, new GaleWaterdeepProdigy());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(fireIce));
        harness.setHand(player1, List.of(new MagmaticChasm()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(fireIce.getId()));
        addWubrgMana();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.ColorChoice halves = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, halves.keys().stream().filter(key -> key.startsWith("Ice")).findFirst()
                .orElseThrow());

        castForJodahsCost();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Grizzly Bears"));

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(fireIce.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A card an effect lets be cast from exile, with an unaffordable mana cost, can be cast for WUBRG")
    void exileResolutionCastForWubrg() {
        CrawWurm wurm = new CrawWurm();
        offerExiledCardThroughChandra(wurm);

        PendingInteraction.ColorChoice question = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(question.disabledOptions()).containsExactly(HandAlternativeCost.MANA_COST_ID);
        castForJodahsCost();

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(wurm.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A card an effect lets be cast from exile, with an affordable mana cost, may pay its mana cost")
    void exileResolutionCastMayPayItsManaCost() {
        GrizzlyBears bears = new GrizzlyBears();
        offerExiledCardThroughChandra(bears);

        harness.handleListChoice(player1, HandAlternativeCost.MANA_COST_ID);

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    /**
     * Activates the first +1 of a Chandra, Torch of Defiance next to Jodah with {@code topCard} on top of the library
     * and WUBRG in the pool, and accepts the offer to cast the card it exiles.
     */
    private void offerExiledCardThroughChandra(com.github.laxika.magicalvibes.model.Card topCard) {
        harness.addToBattlefieldAndReturn(player1, new ChandraTorchOfDefiance())
                .setCounterCount(CounterType.LOYALTY, 4);
        gd.playerBattlefields.get(player1.getId()).getFirst().setSummoningSick(false);
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        gd.playerDecks.get(player1.getId()).addFirst(topCard);
        addWubrgMana();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
    }

    /**
     * Casts an Overrun from hand with Harness the Storm and Jodah on the battlefield, targets the Overrun in the
     * graveyard, whose mana cost WUBRG can't pay, adds WUBRG and accepts the offer to cast it.
     */
    private Overrun offerGraveyardOverrunThroughHarnessTheStorm() {
        Overrun graveyardOverrun = new Overrun();
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.addToBattlefield(player1, new HarnessTheStorm());
        harness.setGraveyard(player1, List.of(graveyardOverrun));
        harness.setHand(player1, List.of(new Overrun()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardOverrun.getId()));
        addWubrgMana();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        return graveyardOverrun;
    }

    /**
     * Casts a Magmatic Chasm from hand with Harness the Storm and Jodah on the battlefield, targets the Magmatic Chasm in
     * the graveyard, adds WUBRG and accepts the offer to cast it, which asks for the cost it pays.
     */
    private MagmaticChasm offerGraveyardChasmThroughHarnessTheStorm() {
        MagmaticChasm graveyardChasm = new MagmaticChasm();
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        harness.addToBattlefield(player1, new HarnessTheStorm());
        harness.setGraveyard(player1, List.of(graveyardChasm));
        harness.setHand(player1, List.of(new MagmaticChasm()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardChasm.getId()));
        addWubrgMana();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        return graveyardChasm;
    }

    private void castForJodahsCost() {
        harness.handleListChoice(player1, harness.permanentAlternativeCostId(player1, "Jodah, Archmage Eternal"));
    }
}
