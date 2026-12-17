package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Stifle;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.p.PettyTheft;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.ProsperTomeBound;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.ValkiGodOfLies;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodbraidElf.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        LlanowarElves.class, Mountain.class, Plains.class, ProsperTomeBound.class, ValkiGodOfLies.class})
class BloodbraidElfTest extends BaseCardTest {

    @Test
    @DisplayName("Cascade skips lands and equal/greater-cost nonlands, stopping at the first lesser one")
    void cascadeDigsToFirstLesserNonland() {
        setupCasterTurn();

        // Bloodbraid Elf is {2}{R}{G} = mana value 4. Dig should skip the land and the MV-4 Hill Giant
        // (equal, not less), stop at Grizzly Bears (MV 2 < 4), and never touch the Elves beneath it.
        LlanowarElves belowHit = new LlanowarElves();
        harness.setLibrary(player1, List.of(
                new Mountain(), new HillGiant(), new GrizzlyBears(), belowHit));

        castBloodbraidElf();
        harness.passBothPriorities(); // resolve the cascade trigger

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        List<String> castable = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getName).toList();
        assertThat(castable).containsExactly("Grizzly Bears");

        // The dig stopped at the hit — the card beneath it stays on the library.
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(belowHit);
    }

    @Test
    @DisplayName("Casting the cascade hit puts it on the stack for free; the rest go to the bottom")
    void castingHitPutsItOnStack() {
        setupCasterTurn();

        LlanowarElves belowHit = new LlanowarElves();
        Mountain land = new Mountain();
        HillGiant skipped = new HillGiant();
        harness.setLibrary(player1, List.of(land, skipped, new GrizzlyBears(), belowHit));

        castBloodbraidElf();
        harness.passBothPriorities();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.stack).anyMatch(se -> se.getCard().getName().equals("Grizzly Bears")
                && se.getEntryType() == StackEntryType.CREATURE_SPELL);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(belowHit, land, skipped);
    }

    @Test
    @DisplayName("Cascade with no qualifying nonland bottoms everything and prompts nothing")
    void noQualifyingCardBottomsEverything() {
        setupCasterTurn();

        harness.setLibrary(player1, List.of(new Forest(), new Mountain(), new Plains()));

        castBloodbraidElf();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Declining cascade bottoms the hit with the skipped cards beneath the untouched library")
    void decliningHitReturnsAllDugCardsToBottom() {
        setupCasterTurn();
        Mountain skipped = new Mountain();
        GrizzlyBears hit = new GrizzlyBears();
        LlanowarElves untouched = new LlanowarElves();
        harness.setLibrary(player1, List.of(skipped, hit, untouched));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(untouched);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 3))
                .containsExactlyInAnyOrder(skipped, hit);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bloodbraid Elf");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An empty library does not prevent Bloodbraid Elf from resolving")
    void emptyLibraryStillAllowsCreatureToResolve() {
        setupCasterTurn();
        harness.setLibrary(player1, List.of());

        castBloodbraidElf();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Bloodbraid Elf");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bloodbraid Elf can attack on the turn it resolves")
    void hasteAllowsImmediateAttack() {
        setupCasterTurn();
        harness.setLibrary(player1, List.of());
        castBloodbraidElf();
        harness.passBothPriorities();
        harness.passBothPriorities();

        declareAttackers(List.of(0));

        assertThat(findPermanent(player1, "Bloodbraid Elf").isTapped()).isTrue();
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Casting a cascade hit from exile triggers Prosper's Treasure ability")
    void cascadeHitTriggersPlayingFromExileAbility() {
        setupCasterTurn();
        harness.addToBattlefield(player1, new ProsperTomeBound());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Treasure");
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A split card hit is cast as one half, chosen with its target before it is put on the stack")
    void splitCardHitIsCastAsOneHalfWithoutFuse() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.setLibrary(player1, List.of(new WearTear()));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        // Fuse applies only while the card is in a hand (CR 702.102a), so cascade offers only the halves.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Wear — Destroy target artifact", "Tear — Destroy target enchantment");
        harness.handleListChoice(player1, "Tear — Destroy target enchantment");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Tear"));
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Tear");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("A cascade hit pays its cost increase from the mana pool as it is cast")
    void cascadeHitPaysCostIncrease() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Pyroclasm hit = new Pyroclasm();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.stack).anyMatch(se -> se.getCard() == hit);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("A cascade hit whose cost increase can't be paid isn't cast and goes to the bottom")
    void cascadeHitWithUnpayableCostIncreaseIsBottomed() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Pyroclasm hit = new Pyroclasm();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.stack).noneMatch(se -> se.getCard() == hit);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(hit);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("A cascade hit's cost increase may be paid by tapping a land while the payment is asked")
    void cascadeHitCostIncreaseIsPaidWithAnUntappedLand() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Pyroclasm hit = new Pyroclasm();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == hit);
        assertThat(mountain.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("Not casting a cascade hit at the payment step for its cost increase leaves it uncast and puts it on the bottom")
    void decliningTheCostIncreaseBottomsTheHit() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Pyroclasm hit = new Pyroclasm();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == hit);
        assertThat(mountain.isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(hit);
    }

    @Test
    @DisplayName("A cascade into a modal double-faced card casts only a face whose mana value is less than the cascade spell's")
    void cascadeCastsOnlyAFaceWithLesserManaValue() {
        setupCasterTurn();
        ValkiGodOfLies valki = new ValkiGodOfLies();
        harness.setLibrary(player1, List.of(valki));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        PendingInteraction.ColorChoice faceChoice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (faceChoice != null) {
            assertThat(faceChoice.options()).containsExactly("Valki, God of Lies");
            harness.handleListChoice(player1, "Valki, God of Lies");
        }
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(valki.getId())
                && entry.getCard().getName().equals("Valki, God of Lies"));
    }

    @Test
    @CardUsed({ValentinDeanOfTheVein.class})
    @DisplayName("A cascade into a modal double-faced card without a face-choice mode casts its front face when its back face costs too much")
    void cascadeCastsTheFrontFaceWhenTheBackFaceCostsTooMuch() {
        setupCasterTurn();
        // Valentin is mana value 1; Lisette is 4, not less than Bloodbraid Elf's 4.
        Card valentin = new ValentinDeanOfTheVein();
        harness.setLibrary(player1, List.of(valentin));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(valentin.getId())
                && entry.getCard().getName().equals("Valentin, Dean of the Vein"));
    }

    @Test
    @CardUsed({BrazenBorrower.class, PettyTheft.class})
    @DisplayName("A cascaded adventurer whose Adventure has no legal target is cast as its creature, never put into hand")
    void adventurerHitWithoutAdventureTargetIsCastAsCreature() {
        setupCasterTurn();
        BrazenBorrower hit = new BrazenBorrower();
        Forest belowHit = new Forest();
        harness.setLibrary(player1, List.of(hit, belowHit));

        castBloodbraidElf();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice) {
            harness.handleListChoice(player1, "Cast Petty Theft");
        }

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(hit);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == hit
                && entry.getEntryType() == StackEntryType.CREATURE_SPELL);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(belowHit);
    }

    private void setupCasterTurn() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
    }

    private void castBloodbraidElf() {
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shock.class})
    @DisplayName("A targeted cascade hit chooses its target before its payment, cost increase included, is asked")
    void targetedHitChoosesItsTargetBeforeTheCostIncrease() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock hit = new Shock();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard()).isSameAs(hit);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shock.class})
    @DisplayName("A targeted cascade hit pays its cost increase after its target is chosen, even from a pool that covers it")
    void targetedHitPaysItsCostIncreaseFromThePoolAfterItsTarget() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Shock hit = new Shock();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack.getLast().getCard()).isSameAs(hit);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(hit);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shock.class})
    @DisplayName("Not casting a targeted cascade hit at the payment step after its target leaves it uncast")
    void decliningAfterTheTargetLeavesTheHitUncast() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Shock hit = new Shock();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == hit);
        assertThat(gd.playerDecks.get(player1.getId())).contains(hit);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(Stifle.class)
    @DisplayName("A Stifle cascaded into can target the resolving cascade ability, then fizzles once it has left")
    void cascadeIntoStifleTargetsTheResolvingCascadeAbility() {
        setupCasterTurn();
        Stifle hit = new Stifle();
        harness.setLibrary(player1, List.of(hit));

        castBloodbraidElf();
        UUID cascadeAbilityId = gd.stack.getLast().getTargetableId();
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(cascadeAbilityId);
        harness.handlePermanentChosen(player1, cascadeAbilityId);

        assertThat(gd.stack.getLast().getCard()).isSameAs(hit);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(cascadeAbilityId);
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);

        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(hit);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bloodbraid Elf");
    }
}
