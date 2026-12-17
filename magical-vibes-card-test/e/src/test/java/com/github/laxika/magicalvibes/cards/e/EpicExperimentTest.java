package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.DeathsDuet;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GoblinRally;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IzzetStaticaster;
import com.github.laxika.magicalvibes.cards.l.LaunchParty;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.s.SaidDone;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EpicExperiment.class, Forest.class, GiantGrowth.class, GrizzlyBears.class,
        Shock.class, Cancel.class, GoblinRally.class, IzzetStaticaster.class, LaunchParty.class, RuleOfLaw.class})
class EpicExperimentTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top X cards of the library")
    void exilesTopXCards() {
        Forest a = new Forest();
        Forest b = new Forest();
        Forest c = new Forest();
        Forest leftover = new Forest();
        cast(2, List.of(a, b, c, leftover));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(c, leftover);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(a, b);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Offers only exiled instants/sorceries with mana value X or less")
    void onlyOffersInstantsAndSorceriesAtOrBelowX() {
        Shock shock = new Shock();                 // instant, MV 1
        GiantGrowth growth = new GiantGrowth();    // instant, MV 1
        GrizzlyBears bears = new GrizzlyBears();   // creature — not castable
        Forest forest = new Forest();              // land — not castable

        cast(3, List.of(shock, growth, bears, forest));

        PendingInteraction.ImprovisationCapstoneCastChoice interaction =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(interaction.validCardIds()).containsExactlyInAnyOrder(shock.getId(), growth.getId());
        assertThat(interaction.validCardIds()).doesNotContain(bears.getId(), forest.getId());
    }

    @Test
    @DisplayName("Instant/sorcery with mana value greater than X is not offered")
    void excludesSpellsAboveX() {
        // Cancel is {1}{U}{U} = MV 3; X=2 should not offer it.
        Cancel cancel = new Cancel();
        Shock shock = new Shock();

        cast(2, List.of(cancel, shock));

        PendingInteraction.ImprovisationCapstoneCastChoice interaction =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(interaction.validCardIds()).containsExactly(shock.getId());
        assertThat(interaction.validCardIds()).doesNotContain(cancel.getId());
    }

    @Test
    @DisplayName("Choosing an exiled instant casts it without paying; unchosen cards go to the graveyard")
    void castsChosenAndGraveyardsRemainder() {
        Shock shock = new Shock();
        Forest forest = new Forest();
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast(2, List.of(shock, forest));

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        UUID bearId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bearId);

        assertThat(gd.stack.stream().anyMatch(e -> e.getCard().getName().equals("Shock"))).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("Declining every cast puts all exiled cards into the graveyard")
    void decliningPutsAllIntoGraveyard() {
        Shock shock = new Shock();
        Forest forest = new Forest();

        cast(2, List.of(shock, forest));

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock, forest);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("X zero leaves the library untouched")
    void zeroDoesNothing() {
        Forest forest = new Forest();
        cast(0, List.of(forest));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A library shorter than X exiles only the available cards")
    void shorterLibrary() {
        Forest forest = new Forest();
        cast(5, List.of(forest));

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An eligible spell with no legal targets goes to the graveyard")
    void noLegalTargets() {
        GiantGrowth growth = new GiantGrowth();
        cast(1, List.of(growth));
        harness.handleMultipleCardsChosen(player1, List.of(growth.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(growth);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A sorcery at the mana-value limit is cast and resolves for free")
    void castsSorceryAtLimit() {
        GoblinRally rally = new GoblinRally();
        cast(5, List.of(rally));
        harness.handleMultipleCardsChosen(player1, List.of(rally.getId()));

        assertThat(gd.stack).extracting(entry -> entry.getCard()).containsExactly(rally);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(4);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(rally);
    }

    @Test
    @DisplayName("Multiple spells are cast in the chosen order and their X is zero")
    void castsMultipleXSpells() {
        EpicExperiment first = new EpicExperiment();
        EpicExperiment second = new EpicExperiment();
        Forest remaining = new Forest();
        cast(2, List.of(first, second, remaining));
        harness.handleMultipleCardsChosen(player1, List.of(second.getId(), first.getId()));

        assertThat(gd.stack).extracting(entry -> entry.getCard()).containsExactly(second, first);
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first).doesNotContain(second);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("A payable additional sacrifice cost does not prevent casting")
    void permitsPayableAdditionalCost() {
        LaunchParty launchParty = new LaunchParty();
        harness.addToBattlefield(player1, new IzzetStaticaster());
        harness.addToBattlefield(player2, new IzzetStaticaster());
        cast(4, List.of(launchParty));
        harness.handleMultipleCardsChosen(player1, List.of(launchParty.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(launchParty);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Rule of Law prevents casting spells after Epic Experiment")
    void respectsSpellLimit() {
        harness.addToBattlefield(player1, new RuleOfLaw());
        EpicExperiment exiled = new EpicExperiment();
        Forest forest = new Forest();
        cast(2, List.of(exiled, forest));
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMultipleCardsChosen(player1, List.of(exiled.getId()));
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(exiled, forest);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("A creature card whose instant Adventure has mana value X or less is cast as the Adventure")
    void castsInstantAdventureOfCreatureCard() {
        BonecrusherGiant adventurer = new BonecrusherGiant();
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast(2, List.of(adventurer));

        PendingInteraction.ImprovisationCapstoneCastChoice interaction =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        assertThat(interaction.validCardIds()).containsExactly(adventurer.getId());
        harness.handleMultipleCardsChosen(player1, List.of(adventurer.getId()));
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Grizzly Bears"));

        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Stomp");
    }

    @Test
    @CardUsed({WearTear.class, AngelicChorus.class, FountainOfYouth.class})
    @DisplayName("A split card is cast only as a half with mana value X or less")
    void castsOnlySplitHalfWithinX() {
        WearTear wearTear = new WearTear();
        harness.addToBattlefield(player2, new AngelicChorus());
        harness.addToBattlefield(player2, new FountainOfYouth());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");

        cast(1, List.of(wearTear));
        harness.handleMultipleCardsChosen(player1, List.of(wearTear.getId()));

        // Tear's mana value is 1, Wear's 2 and the fused spell's 3 (CR 709.3a): Tear, the only half it may be cast
        // as, is cast without a question and targets an enchantment.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(chorusId);
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).contains("Tear");
    }

    @Test
    @CardUsed({MorbidPlunder.class, LlanowarElves.class})
    @DisplayName("A multi graveyard-target spell cast without paying asks for its graveyard targets as it is cast")
    void castsMultiGraveyardTargetSpellWithItsTargets() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card plunder = new MorbidPlunder();
        harness.setGraveyard(player1, List.of(bears, elves));

        cast(3, List.of(plunder));
        harness.handleMultipleCardsChosen(player1, List.of(plunder.getId()));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Morbid Plunder"));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(bears, elves);
        harness.assertInGraveyard(player1, "Morbid Plunder");
    }

    @Test
    @CardUsed({RaiseDead.class})
    @DisplayName("A single graveyard-target spell cast without paying chooses its graveyard target as it is cast")
    void castsSingleGraveyardTargetSpellWithItsTarget() {
        Card bears = new GrizzlyBears();
        Card raiseDead = new RaiseDead();
        harness.setGraveyard(player1, List.of(bears));

        cast(1, List.of(raiseDead));
        harness.handleMultipleCardsChosen(player1, List.of(raiseDead.getId()));
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Raise Dead"));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        harness.assertInGraveyard(player1, "Raise Dead");
    }

    @Test
    @CardUsed({DeathsDuet.class})
    @DisplayName("A spell needing more graveyard targets than there are isn't cast and goes to the graveyard")
    void tooFewGraveyardTargetsIsNotCast() {
        Card bears = new GrizzlyBears();
        Card duet = new DeathsDuet();
        harness.setGraveyard(player1, List.of(bears));

        cast(3, List.of(duet));
        harness.handleMultipleCardsChosen(player1, List.of(duet.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(duet, bears);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @CardUsed({SaidDone.class})
    @DisplayName("A split card's half that can't choose the graveyard card it must target isn't offered")
    void splitHalfWithoutItsGraveyardTargetIsNotOffered() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        SaidDone saidDone = new SaidDone();

        cast(4, List.of(saidDone));
        harness.handleMultipleCardsChosen(player1, List.of(saidDone.getId()));

        // Said must target an instant or sorcery card in its caster's graveyard (CR 601.2c), so Done is cast.
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).contains("Done");
    }

    private void cast(int xValue, List<Card> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new EpicExperiment()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, xValue);
        harness.castAndResolveSorcery(player1, 0, xValue);
    }
}
