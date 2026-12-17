package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.cards.i.IcefallRegent;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.a.Artillerize;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.a.AuraOfSilence;
import com.github.laxika.magicalvibes.cards.d.Dismember;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.s.SurgicalExtraction;
import com.github.laxika.magicalvibes.cards.t.TrollAscetic;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GitaxianProbe;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.VillageRites;
import com.github.laxika.magicalvibes.cards.h.HeartsDesire;
import com.github.laxika.magicalvibes.cards.l.LovestruckBeast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;

import java.util.UUID;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OmenMachine.class, GrizzlyBears.class, Plains.class, Pyroclasm.class, Shock.class,
        Dismember.class, SurgicalExtraction.class, TrollAscetic.class, RuleOfLaw.class,
        AuraOfSilence.class, Artillerize.class, GitaxianProbe.class})
class OmenMachineTest extends BaseCardTest {

    private void advanceToDraw(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        gd.turnNumber = 2; // avoid first-turn draw skip
        harness.forceStep(TurnStep.UPKEEP);
        harness.passUntil(activePlayer, TurnStep.DRAW);
    }

    @Test
    @DisplayName("Normal draw step draw is prevented")
    void normalDrawIsPrevented() {
        harness.addToBattlefield(player1, new OmenMachine());
        // Put a known card on top so we can track it
        Card topCard = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(topCard);

        advanceToDraw(player1);

        // The normal draw should not have added any cards to hand
        // (Omen Machine trigger may have changed the deck, but hand should not grow from draw)
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("Opponent's draw step draw is also prevented")
    void opponentDrawIsPrevented() {
        harness.addToBattlefield(player1, new OmenMachine());

        Card topCard = new GrizzlyBears();
        gd.playerDecks.get(player2.getId()).addFirst(topCard);

        advanceToDraw(player2);

        // Opponent should not draw the card into hand
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("Land on top of library is put onto the battlefield")
    void landOnTopGoesToBattlefield() {
        harness.addToBattlefield(player1, new OmenMachine());

        Card plains = new Plains();
        gd.playerDecks.get(player1.getId()).addFirst(plains);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger

        // Plains should be on the battlefield
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() == plains);

        // Not in exile
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(plains);

        // Not in library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(plains);
    }

    @Test
    @DisplayName("Non-targeted sorcery on top is cast without paying mana cost")
    void nonTargetedSorceryIsCastForFree() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2

        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger — Pyroclasm goes on stack

        // Pyroclasm should be on the stack
        assertThat(gd.stack).anyMatch(se -> se.getCard() == pyroclasm);

        // Resolve Pyroclasm
        harness.passBothPriorities();

        // Grizzly Bears (2/2) should be dead from 2 damage
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        // Pyroclasm goes to graveyard
        harness.assertInGraveyard(player1, "Pyroclasm");

        // No mana was spent
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Targeted instant on top prompts for target and is cast without paying")
    void targetedInstantPrompsForTarget() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2

        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger — prompts for target

        // Should be prompting for a target
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        // Choose Grizzly Bears as target
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bearsId);

        // Shock should be on the stack
        assertThat(gd.stack).anyMatch(se -> se.getCard() == shock);

        // Resolve Shock
        harness.passBothPriorities();

        // Grizzly Bears should be dead
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creature on top is cast without paying (put on stack as creature spell)")
    void creatureOnTopIsCast() {
        harness.addToBattlefield(player1, new OmenMachine());

        Card bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(bears);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger — creature goes on stack

        // Grizzly Bears should be on the stack
        assertThat(gd.stack).anyMatch(se -> se.getCard() == bears);

        // Resolve creature spell
        harness.passBothPriorities();

        // Grizzly Bears should be on the battlefield
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() == bears);
    }

    @Test
    @DisplayName("Trigger fires on opponent's draw step as well")
    void triggerFiresOnOpponentDrawStep() {
        harness.addToBattlefield(player1, new OmenMachine());

        Card plains = new Plains();
        gd.playerDecks.get(player2.getId()).addFirst(plains);

        advanceToDraw(player2);
        harness.passBothPriorities(); // resolve Omen Machine trigger

        // Plains should be on opponent's battlefield
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard() == plains);
    }

    @Test
    @DisplayName("Empty library — trigger does nothing")
    void emptyLibraryDoesNothing() {
        harness.addToBattlefield(player1, new OmenMachine());
        gd.playerDecks.get(player1.getId()).clear();

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger — nothing happens

        // No crash, game continues normally
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Creature-only spell with no legal targets remains in exile")
    void targetedSpellNoValidTargetsStaysInExile() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card dismember = new Dismember();
        harness.setLibrary(player1, List.of(dismember));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(dismember);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == dismember);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Casting from Omen Machine counts as spell cast")
    void castCountsAsSpellCast() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve trigger — Pyroclasm goes on stack

        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Card exiled by Omen Machine never enters the hand")
    void cardNeverEntersHand() {
        harness.addToBattlefield(player1, new OmenMachine());

        Card bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(bears);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger

        // Bears should not be in hand — it was cast from exile directly to stack
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Graveyard-targeting spell must be cast when a legal target exists")
    void graveyardTargetIsAvailable() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.setGraveyard(player2, List.of(new Dismember()));
        Card surgicalExtraction = new SurgicalExtraction();
        harness.setLibrary(player1, List.of(surgicalExtraction));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
    }

    @Test
    @DisplayName("An opponent's hexproof creature is not a legal target")
    void hexproofCreatureDoesNotAllowCasting() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new TrollAscetic());
        Card dismember = new Dismember();
        harness.setLibrary(player1, List.of(dismember));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(dismember);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == dismember);
    }

    @Test
    @DisplayName("Rule of Law prevents casting a second spell through Omen Machine")
    void castingLimitLeavesCardInExile() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new RuleOfLaw());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));
        harness.setHand(player1, List.of(new Shock()));

        advanceToDraw(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(pyroclasm);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == pyroclasm);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cost increases still apply to spells cast without paying their mana cost")
    void unpaidCostIncreaseLeavesCardInExile() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new AuraOfSilence());
        Card artifact = new OmenMachine();
        harness.setLibrary(player1, List.of(artifact));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(artifact);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == artifact);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Artillerize requires an artifact or creature sacrifice before it is cast")
    void requiredSacrificeIsPaidBeforeCasting() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card artillerize = new Artillerize();
        harness.setLibrary(player1, List.of(artillerize));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == artillerize);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Draws from spells are prevented as well as the draw step draw")
    void spellDrawIsPrevented() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new GitaxianProbe()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        harness.assertInGraveyard(player1, "Gitaxian Probe");
    }

    @Test
    @DisplayName("Each Omen Machine independently processes the next library card")
    void multipleMachinesProcessSuccessiveCards() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new OmenMachine());
        Card firstLand = new Plains();
        Card secondLand = new Plains();
        harness.setLibrary(player1, List.of(firstLand, secondLand));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == firstLand)
                .anyMatch(permanent -> permanent.getCard() == secondLand);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(firstLand, secondLand);
    }
    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("An exiled split card is cast as one half, chosen with its target before the stack")
    void exiledSplitCardIsCastAsOneHalf() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        WearTear wearTear = new WearTear();
        gd.playerDecks.get(player1.getId()).addFirst(wearTear);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve Omen Machine trigger

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Wear — Destroy target artifact", "Tear — Destroy target enchantment");
        harness.handleListChoice(player1, "Tear — Destroy target enchantment");
        assertThat(gd.findExiledCard(wearTear.getId())).isNotNull();
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Tear");
        assertThat(gd.findExiledCard(wearTear.getId())).isNull();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler means the exiled spell can't be cast, and it remains in exile")
    void opponentsTeferiStopsTheCast() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.stack).noneMatch(se -> se.getCard() == pyroclasm);
        assertThat(gd.findExiledCard(pyroclasm.getId())).isNotNull();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("A cost increase is paid from the mana pool and the spell is cast")
    void costIncreaseIsPaidFromThePool() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));

        advanceToDraw(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();

        assertThat(gd.stack).anyMatch(se -> se.getCard() == pyroclasm);
        assertThat(gd.findExiledCard(pyroclasm.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({VillageRites.class})
    @DisplayName("A spell's mandatory sacrifice is paid as it is cast")
    void mandatorySacrificeIsPaid() {
        harness.addToBattlefield(player1, new OmenMachine());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card rites = new VillageRites();
        harness.setLibrary(player1, List.of(rites));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).anyMatch(se -> se.getCard() == rites);
    }

    @Test
    @CardUsed({LovestruckBeast.class, HeartsDesire.class})
    @DisplayName("An adventurer card may be cast as its Adventure, and the trigger then finishes resolving")
    void adventurerCardMayBeCastAsItsAdventure() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card beast = new LovestruckBeast();
        harness.setLibrary(player1, List.of(beast));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Cast Lovestruck Beast", "Cast Heart's Desire");
        harness.handleListChoice(player1, "Cast Heart's Desire");

        assertThat(gd.stack).anyMatch(se -> se.getCard().getName().equals("Heart's Desire"));
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A cost increase may be paid by tapping a land while the payment is asked, and the spell is cast")
    void costIncreaseIsPaidWithAnUntappedLand() {
        harness.addToBattlefield(player1, new OmenMachine());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == pyroclasm);
        assertThat(mountain.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A cost increase its caster won't pay leaves the card in exile")
    void declinedCostIncreaseLeavesCardInExile() {
        harness.addToBattlefield(player1, new OmenMachine());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.findExiledCard(pyroclasm.getId())).isNotNull();
        assertThat(gd.stack).noneMatch(se -> se.getCard() == pyroclasm);
        assertThat(mountain.isTapped()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(BurstLightning.class)
    @DisplayName("The spell it must cast may still be kicked: the kicker is asked before its target")
    void mandatoryCastOffersTheKicker() {
        harness.addToBattlefield(player1, new OmenMachine());
        Card burst = new BurstLightning();
        harness.setLibrary(player1, List.of(burst));

        advanceToDraw(player1);
        harness.addMana(player1, ManaColor.RED, 4);
        harness.passBothPriorities();

        harness.handleListChoice(player1, "Pay the kicker cost ({4})");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @CardUsed(BurstLightning.class)
    @DisplayName("Its kicker is asked when only untapped lands can pay it, and they are tapped at the payment step")
    void kickerOfferedWhenPayableWithManaAbilities() {
        harness.addToBattlefield(player1, new OmenMachine());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        Card burst = new BurstLightning();
        harness.setLibrary(player1, List.of(burst));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
        harness.handleListChoice(player1, "Pay the kicker cost ({4})");
        harness.handlePermanentChosen(player1, player2.getId());
        // Mana abilities are activated at the payment step (CR 601.2g).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        for (int i = 0; i < gd.playerBattlefields.get(player1.getId()).size(); i++) {
            if (gd.playerBattlefields.get(player1.getId()).get(i).getCard().getName().equals("Mountain")) {
                harness.tapPermanent(player1, i);
            }
        }
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A targeted spell chooses its target before its cost increase is asked")
    void targetIsChosenBeforeTheCostIncrease() {
        harness.addToBattlefield(player1, new OmenMachine());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.findExiledCard(shock.getId())).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A cost increase declined after the target is chosen leaves the card in exile")
    void declinedAfterTheTargetLeavesCardInExile() {
        harness.addToBattlefield(player1, new OmenMachine());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        assertThat(gd.stack).noneMatch(se -> se.getCard() == shock);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({IcefallRegent.class})
    @DisplayName("An exiled spell that can't pay Icefall Regent's tax is logged once as not cast")
    void unpayableTaxIsLoggedOnce() {
        Permanent regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent());
        harness.addToBattlefield(player1, new OmenMachine());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .filteredOn(line -> line.contains("can't be cast") || line.contains("isn't cast")
                        || line.contains("declines"))
                .containsExactly("Shock isn't cast. It stays in exile.");
    }
}
