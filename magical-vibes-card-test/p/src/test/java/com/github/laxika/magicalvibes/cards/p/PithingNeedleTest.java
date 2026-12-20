package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.c.Cinderbones;
import com.github.laxika.magicalvibes.cards.e.Entomb;
import com.github.laxika.magicalvibes.cards.f.FaerieMacabre;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JackOLantern;
import com.github.laxika.magicalvibes.cards.l.LightningStorm;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MikokoroCenterOfTheSea;
import com.github.laxika.magicalvibes.cards.s.SakuraTribeScout;
import com.github.laxika.magicalvibes.cards.s.ShinenOfFurysFire;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.v.VolrathsShapeshifter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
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

@CardUsed({PithingNeedle.class, SakuraTribeScout.class, MikokoroCenterOfTheSea.class,
        ShinenOfFurysFire.class, JackOLantern.class, VolrathsShapeshifter.class,
        Humility.class, MarchOfTheMachines.class, LightningStorm.class, SnowCoveredForest.class,
        FaerieMacabre.class, Cinderbones.class, PanglacialShinobi.class, Entomb.class, GrizzlyBears.class})
class PithingNeedleTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Pithing Needle puts it on the stack as artifact spell")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new PithingNeedle(), "{1}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Pithing Needle");
    }

    @Test
    @DisplayName("Resolving Pithing Needle awaits card name choice before entering battlefield")
    void resolvingTriggersCardNameChoice() {
        harness.castFromHand(player1, new PithingNeedle(), "{1}");
        harness.passBothPriorities();

        // As this artifact enters, its name choice must be made before it enters.
        harness.assertNotOnBattlefield(player1, "Pithing Needle");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Choosing a card name sets chosenName on the permanent")
    void choosingNameSetsOnPermanent() {
        harness.castFromHand(player1, new PithingNeedle(), "{1}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Sakura-Tribe Scout");

        Permanent perm = findPermanent(player1, "Pithing Needle");
        assertThat(perm.getChosenName()).isEqualTo("Sakura-Tribe Scout");
    }

    @Test
    @DisplayName("Card name choice clears awaiting state")
    void cardNameChoiceClearsAwaitingState() {
        harness.castFromHand(player1, new PithingNeedle(), "{1}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Sakura-Tribe Scout");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
    }

    @Test
    @DisplayName("Card name choice is logged")
    void cardNameChoiceIsLogged() {
        harness.castFromHand(player1, new PithingNeedle(), "{1}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Sakura-Tribe Scout");

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("Sakura-Tribe Scout") && log.contains("Pithing Needle"));
    }

    @Test
    @DisplayName("Blocks non-mana activated abilities of the named card")
    void blocksNonManaActivatedAbilities() {
        addReadyPithingNeedle(player1, "Sakura-Tribe Scout");
        addCreatureReady(player2, new SakuraTribeScout());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated")
                .hasMessageContaining("Pithing Needle");
    }

    @Test
    @DisplayName("Does NOT block mana abilities of the named card")
    void doesNotBlockManaAbilities() {
        addReadyPithingNeedle(player1, "Mikokoro, Center of the Sea");
        Permanent mikokoro = harness.addToBattlefieldAndReturn(player2, new MikokoroCenterOfTheSea());
        int manaBefore = gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS);

        harness.activateAbility(player2, 0, null, null);

        assertThat(mikokoro.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS))
                .isEqualTo(manaBefore + 1);
    }

    @Test
    @DisplayName("Does NOT block abilities of differently-named cards")
    void doesNotBlockDifferentlyNamedCards() {
        addReadyPithingNeedle(player1, "Mikokoro, Center of the Sea");
        addCreatureReady(player2, new SakuraTribeScout());

        harness.activateAbility(player2, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Sakura-Tribe Scout");
    }

    @Test
    @DisplayName("Blocks abilities of the controller's own named cards")
    void blocksOwnCardsAbilities() {
        addReadyPithingNeedle(player1, "Sakura-Tribe Scout");
        addCreatureReady(player1, new SakuraTribeScout());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("Blocks a named activated ability from a card in hand")
    void blocksHandActivatedAbility() {
        addReadyPithingNeedle(player1, "Shinen of Fury's Fire");
        Permanent target = addCreatureReady(player2, new SakuraTribeScout());
        harness.setHand(player2, List.of(new ShinenOfFurysFire()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated")
                .hasMessageContaining("Pithing Needle");
    }

    @Test
    @DisplayName("Blocks a named spell's ability on the stack")
    void blocksStackAbilityOfNamedSpell() {
        addReadyPithingNeedle(player1, "Lightning Storm");
        LightningStorm storm = new LightningStorm();
        harness.setHand(player1, List.of(storm));
        harness.setHand(player2, List.of(new SnowCoveredForest()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.activateStackAbility(player2, storm.getId(), 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pithing Needle");
        harness.assertInHand(player2, "Snow-Covered Forest");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Blocks a named card's hand ability that targets graveyards")
    void blocksHandAbilityTargetingGraveyards() {
        addReadyPithingNeedle(player1, "Faerie Macabre");
        harness.setHand(player2, List.of(new FaerieMacabre()));
        Card target = new Cinderbones();
        harness.setGraveyard(player1, List.of(target));

        assertThatThrownBy(() -> harness.activateHandAbilityWithGraveyardTargets(
                player2, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pithing Needle");
        harness.assertInHand(player2, "Faerie Macabre");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Blocks library ninjutsu of the named card")
    void blocksLibraryNinjutsuOfNamedCard() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        addReadyPithingNeedle(player2, "Panglacial Shinobi");
        PanglacialShinobi shinobi = new PanglacialShinobi();
        harness.setHand(player1, List.of(new Entomb()));
        harness.setLibrary(player1, List.of(shinobi));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shinobi);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(shinobi.getId()));
    }

    @Test
    @DisplayName("After Pithing Needle leaves the battlefield, abilities are usable again")
    void abilitiesWorkAfterNeedleRemoved() {
        Permanent needle = addReadyPithingNeedle(player1, "Sakura-Tribe Scout");
        addCreatureReady(player2, new SakuraTribeScout());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");

        gd.playerBattlefields.get(player1.getId()).remove(needle);

        harness.activateAbility(player2, 0, null, null);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Multiple Pithing Needles can name different cards")
    void multiplePithingNeedlesBlockDifferentCards() {
        addReadyPithingNeedle(player1, "Sakura-Tribe Scout");
        addReadyPithingNeedle(player1, "Mikokoro, Center of the Sea");
        addCreatureReady(player2, new SakuraTribeScout());
        harness.addToBattlefield(player2, new MikokoroCenterOfTheSea());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.activateAbility(player2, 1, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("Does NOT block a named mana ability from a card in the graveyard")
    void doesNotBlockGraveyardManaAbility() {
        addReadyPithingNeedle(player1, "Jack-o'-Lantern");
        harness.setGraveyard(player2, List.of(new JackOLantern()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateGraveyardAbility(player2, 0);

        assertThat(gd.stack).isEmpty();
        harness.assertNotInGraveyard(player2, "Jack-o'-Lantern");
        harness.handleListChoice(player2, "GREEN");
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Pithing Needle with no chosen name does not block anything")
    void noChosenNameDoesNotBlock() {
        harness.addToBattlefield(player1, new PithingNeedle());
        addCreatureReady(player2, new SakuraTribeScout());

        harness.activateAbility(player2, 0, null, null);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A source with a changed name is blocked by its current name")
    void blocksCurrentNameOfShapeshifter() {
        addReadyPithingNeedle(player1, "Sakura-Tribe Scout");
        addCreatureReady(player2, new VolrathsShapeshifter());
        harness.setGraveyard(player2, List.of(new SakuraTribeScout()));

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("A source that no longer has the chosen name can activate abilities")
    void doesNotBlockOldNameOfShapeshifter() {
        addReadyPithingNeedle(player1, "Volrath's Shapeshifter");
        Permanent shapeshifter = addCreatureReady(player2, new VolrathsShapeshifter());
        harness.setGraveyard(player2, List.of(new SakuraTribeScout()));

        harness.activateAbility(player2, 0, 0, null, null);

        assertThat(shapeshifter.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An animated Needle stops restricting abilities after Humility removes its abilities")
    void needleLosingAbilitiesStopsBlocking() {
        addReadyPithingNeedle(player1, "Mikokoro, Center of the Sea");
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        harness.addToBattlefield(player1, new Humility());
        Permanent mikokoro = harness.addToBattlefieldAndReturn(player2, new MikokoroCenterOfTheSea());
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player2, 0, 1, null, null);

        assertThat(mikokoro.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Entering without being cast still requires choosing a name before entry")
    void nonSpellEntryRequiresNameChoice() {
        harness.enterBattlefieldAndReturn(player1, new PithingNeedle());

        harness.assertNotOnBattlefield(player1, "Pithing Needle");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "Sakura-Tribe Scout");
        addCreatureReady(player2, new SakuraTribeScout());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("Needle does not remove an ability already on the stack")
    void doesNotCounterAlreadyActivatedAbility() {
        Permanent scout = addCreatureReady(player2, new SakuraTribeScout());
        harness.activateAbility(player2, 0, null, null);
        addReadyPithingNeedle(player1, "Sakura-Tribe Scout");

        assertThat(gd.stack).hasSize(1);
        assertThat(scout.isTapped()).isTrue();
        harness.passBothPriorities();
        // The ability resolves and waits on its "you may put a land card" choice (CR 608.2n).
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An ability of the named card isn't offered as one its controller can pay for")
    void blockedAbilityIsNotOfferedAsPayable() {
        Permanent cinderbones = addCreatureReady(player2, new Cinderbones());
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.ensurePriority(player2);
        assertThat(harness.getGameActionAvailabilityService()
                .getPotentialPayableAbilityIndices(gd, player2.getId()))
                .containsKey(cinderbones.getId());

        addReadyPithingNeedle(player1, "Cinderbones");

        assertThat(harness.getGameActionAvailabilityService()
                .getPotentialPayableAbilityIndices(gd, player2.getId()))
                .doesNotContainKey(cinderbones.getId());
    }

    private Permanent addReadyPithingNeedle(Player player, String chosenName) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new PithingNeedle());
        perm.setChosenName(chosenName);
        return perm;
    }
}
