package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.b.BlisterstickShaman;
import com.github.laxika.magicalvibes.cards.b.BurningSunsAvatar;
import com.github.laxika.magicalvibes.cards.d.DelverOfSecrets;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HomaridExplorer;
import com.github.laxika.magicalvibes.cards.m.MirriCatWarrior;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CacklingCounterpart.class, GrizzlyBears.class, HomaridExplorer.class,
        BlisterstickShaman.class, BurningSunsAvatar.class, MirriCatWarrior.class, DelverOfSecrets.class,
        QueenAllenalOfRuadach.class, ParallelLives.class, RenataCalledToTheHunt.class, HardenedScales.class, CorpsejackMenace.class})
class CacklingCounterpartTest extends BaseCardTest {

    @Test
    @DisplayName("Queen Allenal adds a Soldier to the token copy")
    void queenAddsSoldierToTokenCopy() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        castOnGrizzlyBears();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        assertThat(countPermanents(player1, "Soldier")).isEqualTo(1);
    }

    @Test
    @DisplayName("With Queen Allenal and Parallel Lives, the creating player orders them before the copy is created")
    void asksToOrderTokenReplacementsForTokenCopy() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        castOnGrizzlyBears();

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("Applying Queen Allenal before Parallel Lives doubles both the copy and the added Soldier")
    void queenFirstDoublesTokenCopyAndSoldier() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        castOnGrizzlyBears();

        chooseReplacement("Queen Allenal of Ruadach");

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(3);
        assertThat(countPermanents(player1, "Soldier")).isEqualTo(2);
    }

    @Test
    @DisplayName("Applying Parallel Lives before Queen Allenal adds one undoubled Soldier")
    void parallelLivesFirstAddsOneSoldier() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        castOnGrizzlyBears();

        chooseReplacement("Parallel Lives");

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(3);
        assertThat(countPermanents(player1, "Soldier")).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Cackling Counterpart");
    }

    private void castOnGrizzlyBears() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        harness.passBothPriorities();
    }

    private void chooseReplacement(String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }

    @Test
    @DisplayName("Creates a token copy of target creature you control")
    void createsTokenCopyOfCreatureYouControl() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        long bearsCount = countPermanents(player1, "Grizzly Bears");
        assertThat(bearsCount).isEqualTo(2);

        long tokenCount = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken())
                .count();
        assertThat(tokenCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target opponent's creature")
    void cannotTargetOpponentsCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        assertThatThrownBy(() -> harness.castInstant(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Spell goes to graveyard after normal cast")
    void spellGoesToGraveyardAfterNormalCast() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Cackling Counterpart");
    }

    @Test
    @DisplayName("Flashback creates a token copy from graveyard")
    void flashbackCreatesTokenCopy() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castFlashback(player1, 0, targetId);
        harness.passBothPriorities();

        long bearsCount = countPermanents(player1, "Grizzly Bears");
        assertThat(bearsCount).isEqualTo(2);

        long tokenCount = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken())
                .count();
        assertThat(tokenCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Flashback exiles the card after resolving")
    void flashbackExilesAfterResolving() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castFlashback(player1, 0, targetId);
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Cackling Counterpart");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Cackling Counterpart"));
    }

    @Test
    @DisplayName("Fizzles when target creature is removed before resolution")
    void fizzlesWhenTargetRemoved() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);

        // Remove the target before resolution
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    // ===== Token copy ETB target selection (CR 603.3) =====

    @Test
    @DisplayName("Token copy of creature with targeted ETB prompts for target at trigger time")
    void tokenCopyOfTargetedETBPromptsForTarget() {
        harness.addToBattlefield(player1, new HomaridExplorer());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID originalHomaridId = harness.getPermanentId(player1, "Homarid Explorer");
        harness.castInstant(player1, 0, originalHomaridId);
        harness.passBothPriorities(); // Cackling Counterpart resolves → token created → ETB target prompt

        // Engine must be awaiting a target choice for the token's ETB ability.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Token of Homarid Explorer mills the chosen player when its ETB resolves")
    void tokenHomaridExplorerMillsChosenPlayer() {
        // Trim Bob's deck so we can easily see mill counts.
        List<com.github.laxika.magicalvibes.model.Card> deck = gd.playerDecks.get(player2.getId());
        harness.setLibrary(player2, deck.subList(Math.max(0, deck.size() - 10), deck.size()));

        harness.addToBattlefield(player1, new HomaridExplorer());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID originalHomaridId = harness.getPermanentId(player1, "Homarid Explorer");
        harness.castInstant(player1, 0, originalHomaridId);
        harness.passBothPriorities(); // resolves CC → token ETB awaits target

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player2.getId());

        // The ETB is now on the stack targeting Bob.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());

        harness.passBothPriorities(); // resolve the ETB trigger
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(6);
    }

    @Test
    @DisplayName("Token of Blisterstick Shaman deals 1 damage to chosen any-target")
    void tokenBlisterstickShamanDealsDamageToAnyTarget() {
        harness.addToBattlefield(player1, new BlisterstickShaman());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        int startingLife = gd.getLife(player2.getId());

        UUID originalId = harness.getPermanentId(player1, "Blisterstick Shaman");
        harness.castInstant(player1, 0, originalId);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());

        harness.passBothPriorities(); // resolve the ETB trigger
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 1);
    }

    @Test
    @DisplayName("Token copy of creature without targeted ETB does not prompt for a target")
    void tokenCopyOfNonTargetedETBDoesNotPrompt() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID bearsId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, bearsId);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Token of Homarid Explorer can target the controller (self-mill)")
    void tokenHomaridExplorerCanTargetSelf() {
        List<com.github.laxika.magicalvibes.model.Card> deck = gd.playerDecks.get(player1.getId());
        harness.setLibrary(player1, deck.subList(Math.max(0, deck.size() - 10), deck.size()));

        harness.addToBattlefield(player1, new HomaridExplorer());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID originalHomaridId = harness.getPermanentId(player1, "Homarid Explorer");
        harness.castInstant(player1, 0, originalHomaridId);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player1.getId());

        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> !c.getName().equals("Cackling Counterpart"))
                .hasSize(4);
    }

    // ===== Multi-target ETB on token copies =====

    @Test
    @DisplayName("Token of Burning Sun's Avatar prompts for two targets (mandatory + optional)")
    void tokenBurningSunsAvatarPromptsForTwoTargets() {
        harness.addToBattlefield(player1, new BurningSunsAvatar());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player2, 20);

        UUID avatarId = harness.getPermanentId(player1, "Burning Sun's Avatar");
        harness.castInstant(player1, 0, avatarId);
        harness.passBothPriorities(); // CC resolves, token created, first group prompt

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        // Choose Bob for the opponent/planeswalker group (mandatory).
        harness.handlePermanentChosen(player1, player2.getId());

        // Second group (optional creature) now prompts.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handleMultiplePermanentsChosen(player1, List.of(bearsId));

        // ETB is now on the stack with both targets.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(player2.getId(), bearsId);

        harness.passBothPriorities(); // resolve ETB trigger
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Token of Burning Sun's Avatar can skip optional creature target")
    void tokenBurningSunsAvatarCanSkipOptionalTarget() {
        harness.addToBattlefield(player1, new BurningSunsAvatar());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player2, 20);

        UUID avatarId = harness.getPermanentId(player1, "Burning Sun's Avatar");
        harness.castInstant(player1, 0, avatarId);
        harness.passBothPriorities();

        // First group: choose Bob.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player2.getId());

        // Second group: skip by choosing our own player ID.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultiplePermanentsChosen(player1, List.of());

        // ETB on the stack with only the first target.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(player2.getId());

        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        // Grizzly Bears survives (not targeted).
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Token copy of creature with an 'up to 2 creatures' ETB group announces fewer targets in one choice")
    void tokenCopyUpToTwoCreaturesMayChooseOneTarget() {
        // Synthetic test creature: single group with max=2 creature targets
        // (exercises the choice of several targets on token copies).
        Card upToTwoCreature = new Card();
        upToTwoCreature.setName("Test Multi Target");
        upToTwoCreature.setType(CardType.CREATURE);
        upToTwoCreature.setPower(2);
        upToTwoCreature.setToughness(2);
        upToTwoCreature.setManaCost("{2}{R}");
        upToTwoCreature.target(
                new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "creature"),
                0, 2
        ).addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toTargetCreature(1));

        harness.addToBattlefield(player1, upToTwoCreature);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID sourceId = harness.getPermanentId(player1, "Test Multi Target");
        harness.castInstant(player1, 0, sourceId);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        UUID bear1 = findPermanent(player2, "Grizzly Bears").getId();
        harness.handleMultiplePermanentsChosen(player1, List.of(bear1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(bear1);
    }

    @Test
    @DisplayName("Token copy of creature with an 'up to 2 creatures' ETB group fills both slots when player picks two")
    void tokenCopyUpToTwoCreaturesFillsBothSlots() {
        Card upToTwoCreature = new Card();
        upToTwoCreature.setName("Test Multi Target");
        upToTwoCreature.setType(CardType.CREATURE);
        upToTwoCreature.setPower(2);
        upToTwoCreature.setToughness(2);
        upToTwoCreature.setManaCost("{2}{R}");
        upToTwoCreature.target(
                new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "creature"),
                0, 2
        ).addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toTargetCreature(1));

        harness.addToBattlefield(player1, upToTwoCreature);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID sourceId = harness.getPermanentId(player1, "Test Multi Target");
        harness.castInstant(player1, 0, sourceId);
        harness.passBothPriorities();

        List<UUID> bears = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears"))
                .map(Permanent::getId)
                .toList();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, bears);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactlyInAnyOrder(bears.get(0), bears.get(1));
    }

    // ===== Legend rule on token copies (CR 704.5j) =====

    @Test
    @DisplayName("Token copy of a legendary creature triggers the legend rule; keeping the original removes the token")
    void tokenCopyOfLegendaryTriggersLegendRule() {
        harness.addToBattlefield(player1, new MirriCatWarrior());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID mirriId = harness.getPermanentId(player1, "Mirri, Cat Warrior");
        harness.castInstant(player1, 0, mirriId);
        harness.passBothPriorities();

        // The state-based legend rule check prompts for which Mirri to keep.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.LegendRule.class);

        harness.handlePermanentChosen(player1, mirriId);

        List<Permanent> mirris = findPermanents(player1, "Mirri, Cat Warrior");
        assertThat(mirris).hasSize(1);
        assertThat(mirris.getFirst().getId()).isEqualTo(mirriId);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Legend rule on token copy: keeping the token puts the original into the graveyard")
    void tokenCopyOfLegendaryKeepingTokenKillsOriginal() {
        harness.addToBattlefield(player1, new MirriCatWarrior());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID mirriId = harness.getPermanentId(player1, "Mirri, Cat Warrior");
        harness.castInstant(player1, 0, mirriId);
        harness.passBothPriorities();

        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.LegendRule.class);
        UUID tokenId = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Mirri, Cat Warrior") && p.getCard().isToken())
                .findFirst().orElseThrow().getId();

        harness.handlePermanentChosen(player1, tokenId);

        List<Permanent> mirris = findPermanents(player1, "Mirri, Cat Warrior");
        assertThat(mirris).hasSize(1);
        assertThat(mirris.getFirst().getId()).isEqualTo(tokenId);
        harness.assertInGraveyard(player1, "Mirri, Cat Warrior");
    }

    @Test
    @DisplayName("Token copy has same abilities as the original")
    void tokenCopyHasSameAbilities() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        Permanent tokenCopy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken())
                .findFirst().orElseThrow();

        // Token should have copied the card's keywords
        assertThat(tokenCopy.getCard().getKeywords()).isEqualTo(
                gd.playerBattlefields.get(player1.getId()).stream()
                        .filter(p -> p.getCard().getName().equals("Grizzly Bears") && !p.getCard().isToken())
                        .findFirst().orElseThrow().getCard().getKeywords()
        );
    }

    @Test
    @DisplayName("Copying a transforming creature creates a token that can transform")
    void tokenCopyOfDelverCanTransform() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new DelverOfSecrets());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, original.getId());
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .findFirst().orElseThrow();
        gd.playerBattlefields.get(player1.getId()).remove(original);
        harness.setLibrary(player1, List.of(new CacklingCounterpart()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(token.isTransformed()).isTrue();
        assertThat(token.getCard().getName()).isEqualTo("Insectile Aberration");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        assertThat(token.getCard().isToken()).isTrue();
    }

    @Test
    @DisplayName("Token copy does not copy tapped state, counters, or marked damage")
    void tokenCopyDoesNotCopyPermanentState() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        original.tap();
        original.setSummoningSick(false);
        original.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 2);
        original.setMarkedDamage(1);
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, original.getId());
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .findFirst().orElseThrow();
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isSummoningSick()).isTrue();
        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(token.getMarkedDamage()).isZero();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("Flashback exiles the spell even when its target disappears")
    void flashbackExilesWhenTargetDisappears() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castFlashback(player1, 0, original.getId());
        gd.playerBattlefields.get(player1.getId()).remove(original);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Cackling Counterpart");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Cackling Counterpart"));
    }

    @Test
    @DisplayName("A token copy's controller orders the replacements of the counters it enters with")
    void tokenCopyIsAskedForItsCounterOrder() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(1);
        harness.handleListChoiceContaining(player1, "Corpsejack Menace");

        assertThat(findPermanents(player1, "Grizzly Bears")).filteredOn(bears -> bears.getCard().isToken())
                .singleElement().satisfies(token -> assertThat(
                        token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3));
    }
}
