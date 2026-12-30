package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.k.KarmicGuide;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.a.AuthorityOfTheConsuls;
import com.github.laxika.magicalvibes.cards.d.DukharaPeafowl;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.f.FlametongueKavu;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.i.IchorWellspring;
import com.github.laxika.magicalvibes.cards.i.InallaArchmageRitualist;
import com.github.laxika.magicalvibes.cards.n.NikoAris;
import com.github.laxika.magicalvibes.cards.r.RecklessFireweaver;
import com.github.laxika.magicalvibes.cards.t.TatyovaBenthicDruid;
import com.github.laxika.magicalvibes.cards.t.TaxCollector;
import com.github.laxika.magicalvibes.cards.w.WoodlandChampion;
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

@CardUsed({KarmicGuide.class, GrizzlyBears.class, Panharmonicon.class, AuthorityOfTheConsuls.class, ElvishVisionary.class,
        Forest.class, FugitiveWizard.class, IchorWellspring.class, TatyovaBenthicDruid.class,
        PropheticPrism.class, DukharaPeafowl.class, NikoAris.class, WoodlandChampion.class,
        RecklessFireweaver.class, InallaArchmageRitualist.class, FlametongueKavu.class, GiantSpider.class,
        TaxCollector.class})
class PanharmoniconTest extends BaseCardTest {

    @Test
    @DisplayName("Panharmonicon doubles a creature's enter-the-battlefield ability")
    void doublesCreatureEnterAbility() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.setHand(player1, List.of(new ElvishVisionary()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Panharmonicon doubles an artifact's enter-the-battlefield ability")
    void doublesArtifactEnterAbility() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.setHand(player1, List.of(new IchorWellspring()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Panharmonicon doubles a controlled trigger caused by an opponent's creature entering")
    void doublesTriggerFromOpponentCreatureEntering() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new FugitiveWizard()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Panharmonicon does not double a trigger caused by a land entering")
    void doesNotDoubleLandfallTrigger() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.addToBattlefield(player1, new TatyovaBenthicDruid());
        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.clearPriorityPassed();
        harness.playLand(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Two Panharmonicons add two triggers rather than doubling twice")
    void multipleCopiesAddTriggers() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.setHand(player1, List.of(new PropheticPrism()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Panharmonicon does not add triggers to an opponent's permanent")
    void doesNotIncreaseOpponentsTriggers() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new PropheticPrism()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castArtifact(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An artifact creature causes only one additional trigger per Panharmonicon")
    void artifactCreatureDoesNotCountTwice() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.addToBattlefield(player1, new AuthorityOfTheConsuls());
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new DukharaPeafowl()));
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Enchantment-only tokens do not cause additional triggers")
    void doesNotIncreaseTriggersFromShardTokens() {
        harness.addToBattlefield(player1, new Panharmonicon());
        var champion = harness.addToBattlefieldAndReturn(player1, new WoodlandChampion());
        var niko = harness.addToBattlefieldAndReturn(player1, new NikoAris());
        niko.setCounterCount(CounterType.LOYALTY, 3);

        harness.activateAbility(player1, 2, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(champion.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Panharmonicon applies to triggers caused by its own entry")
    void addsTriggerWhenPanharmoniconItselfEnters() {
        harness.addToBattlefield(player1, new RecklessFireweaver());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Panharmonicon()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Panharmonicon does not increase entry triggers from the command zone")
    void doesNotIncreaseCommandZoneTriggers() {
        harness.addToBattlefield(player1, new Panharmonicon());
        gd.playerCommandZones.get(player1.getId()).add(new InallaArchmageRitualist());
        harness.setHand(player1, List.of(new FugitiveWizard()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Each time a targeted enters ability triggers, that instance chooses its own target")
    void eachAdditionalInstanceChoosesItsOwnTarget() {
        harness.addToBattlefield(player1, new Panharmonicon());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        harness.setHand(player1, List.of(new FlametongueKavu()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, first.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, second.getId());
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(first, second);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Each time a modal enters ability triggers, that instance announces its own mode and target")
    void eachAdditionalInstanceChoosesItsOwnModeAndTarget() {
        harness.addToBattlefield(player1, new Panharmonicon());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        harness.setHand(player1, List.of(new TaxCollector()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.handleListChoice(player1, "Arrest — Detain target creature an opponent controls");
        harness.handlePermanentChosen(player1, first.getId());
        harness.handleListChoice(player1, "Arrest — Detain target creature an opponent controls");
        harness.handlePermanentChosen(player1, second.getId());
        resolveAllTriggers();

        assertThat(gqs.isLockedFromAttacking(gd, first.getId())).isTrue();
        assertThat(gqs.isLockedFromAttacking(gd, second.getId())).isTrue();
    }

    @Test
    @DisplayName("Two entering abilities that target different cards in a graveyard are put on the stack in the chosen order")
    void ordersDoubledAbilitiesWithDifferentCardTargets() {
        Card first = new GrizzlyBears();
        Card second = new ElvishVisionary();
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.setAutoOrderTriggers(player1, false);
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new KarmicGuide()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options()).hasSize(2);
    }
}
