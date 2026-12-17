package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SoundwaveSonicSpy.class, SoundwaveSuperiorCaptain.class, GrizzlyBears.class, Shock.class,
        LightningStrike.class, Sleep.class, SaprolingMigration.class})
class SoundwaveSonicSpyTest extends BaseCardTest {

    @Test
    void moreThanMeetsTheEyeCastsSoundwaveConverted() {
        Permanent soundwave = castConvertedSoundwave();

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(soundwave.getCard()).isInstanceOf(SoundwaveSuperiorCaptain.class);
        assertThat(gqs.isArtifact(gd, soundwave)).isTrue();
    }

    @Test
    void oddSpellConvertsSoundwaveAndCreatesRavage() {
        Permanent soundwave = castConvertedSoundwave();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(soundwave.isTransformed()).isFalse();
        Permanent ravage = findPermanent(player1, "Ravage");
        assertThat(ravage.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(gqs.isCreature(gd, ravage)).isTrue();
        assertThat(gqs.hasKeyword(gd, ravage, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ravage, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    void evenSpellConvertsSoundwaveAndCreatesLaserbeak() {
        Permanent soundwave = castConvertedSoundwave();
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(soundwave.isTransformed()).isFalse();
        Permanent laserbeak = findPermanent(player1, "Laserbeak");
        assertThat(laserbeak.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(gqs.isCreature(gd, laserbeak)).isTrue();
        assertThat(gqs.hasKeyword(gd, laserbeak, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, laserbeak, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    void tokenCombatDamageCopiesMatchingManaValueSpellAndConvertsAfterCasting() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        LightningStrike lightningStrike = new LightningStrike();
        harness.setGraveyard(player2, List.of(lightningStrike));

        GrizzlyBears tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        Permanent token = addCreatureReady(player1, tokenCard);
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(lightningStrike.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(soundwave.getCard()).isInstanceOf(SoundwaveSuperiorCaptain.class);
    }

    @Test
    void castingTheCopyConvertsSoundwaveBeforePlayersReceivePriority() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        LightningStrike spell = new LightningStrike();
        harness.setGraveyard(player2, List.of(spell));
        Permanent token = addBearTokenReady();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(soundwave.getCard()).isInstanceOf(SoundwaveSuperiorCaptain.class);
        resolveAllTriggers();
        harness.assertLife(player2, 15);
        assertThat(gd.findExiledCard(spell.getId())).isNotNull();
    }

    @Test
    @DisplayName("An untargeted copy may be kicked, and casting it still converts Soundwave")
    void kickedUntargetedCopyConvertsSoundwave() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        SaprolingMigration spell = new SaprolingMigration();
        harness.setGraveyard(player2, List.of(spell));
        Permanent token = addBearTokenReady();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
        harness.handleListChoice(player1, "Pay the kicker cost ({4})");

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Saproling Migration")
                && entry.isKicked());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Saproling")).hasSize(4);
    }

    @Test
    @DisplayName("Declining the kicker of an untargeted copy casts it unkicked and converts Soundwave")
    void unkickedUntargetedCopyConvertsSoundwave() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        SaprolingMigration spell = new SaprolingMigration();
        harness.setGraveyard(player2, List.of(spell));
        Permanent token = addBearTokenReady();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Don't pay the kicker cost");

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Saproling")).hasSize(2);
    }

    @Test
    void decliningTheCopyKeepsSoundwaveOnItsFrontFaceAndTheOriginalExiled() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        LightningStrike spell = new LightningStrike();
        harness.setGraveyard(player2, List.of(spell));
        Permanent token = addBearTokenReady();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(soundwave.isTransformed()).isFalse();
        assertThat(gd.findExiledCard(spell.getId())).isNotNull();
        harness.assertNotInGraveyard(player2, "Lightning Strike");
        harness.assertLife(player2, 18);
    }

    @Test
    void simultaneousTokenDamageUsesTheTotalAndOffersOnlyOneCopy() {
        Permanent soundwave = harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        Sleep spell = new Sleep();
        LightningStrike wrongManaValue = new LightningStrike();
        harness.setGraveyard(player2, List.of(spell, wrongManaValue));
        Permanent first = addBearTokenReady();
        Permanent second = addBearTokenReady();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(first),
                gd.playerBattlefields.get(player1.getId()).indexOf(second)));
        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(soundwave.isTransformed()).isFalse();
        assertThat(gd.findExiledCard(spell.getId())).isNotNull();
        harness.assertInGraveyard(player2, "Lightning Strike");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 16);
    }

    @Test
    void nontokenCombatDamageDoesNotTriggerSoundwave() {
        harness.addToBattlefield(player1, new SoundwaveSonicSpy());
        harness.setGraveyard(player2, List.of(new LightningStrike()));
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(bear)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Lightning Strike");
        harness.assertLife(player2, 18);
    }

    @Test
    void tokenDamageCannotExileASpellWithTheWrongManaValue() {
        harness.addToBattlefield(player1, new SoundwaveSonicSpy());
        harness.setGraveyard(player2, List.of(new Shock()));
        Permanent token = addBearTokenReady();

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    void tokenDamageCannotTargetYourGraveyardOrACreatureCard() {
        harness.addToBattlefield(player1, new SoundwaveSonicSpy());
        harness.setGraveyard(player1, List.of(new LightningStrike()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        Permanent token = addBearTokenReady();

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Lightning Strike");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void opponentsSpellDoesNotConvertSoundwaveOrCreateAToken() {
        Permanent soundwave = castConvertedSoundwave();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.ensurePriority(player2);

        harness.castInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(soundwave.isTransformed()).isTrue();
        assertThat(findPermanents(player1, "Ravage")).isEmpty();
        assertThat(findPermanents(player1, "Laserbeak")).isEmpty();
        harness.assertLife(player1, 18);
    }

    @Test
    void stackedCastTriggersConvertOnlyOnceAndCreateOnlyTheFirstResolvingToken() {
        Permanent soundwave = castConvertedSoundwave();
        harness.setHand(player1, List.of(new Shock(), new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.ensurePriority(player1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(soundwave.isTransformed()).isFalse();
        assertThat(findPermanents(player1, "Laserbeak")).hasSize(1);
        assertThat(findPermanents(player1, "Ravage")).isEmpty();
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("With several opponents, only the damaged player's graveyard cards can be targeted")
    void targetsOnlyTheDamagedPlayersGraveyard() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefieldAndReturn(player1, new SoundwaveSonicSpy());
        LightningStrike damagedPlayersCard = new LightningStrike();
        LightningStrike otherOpponentsCard = new LightningStrike();
        harness.setGraveyard(player2, List.of(damagedPlayersCard));
        harness.setGraveyard(player3, List.of(otherOpponentsCard));

        GrizzlyBears tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        Permanent token = addCreatureReady(player1, tokenCard);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)),
                Map.of(gd.playerBattlefields.get(player1.getId()).indexOf(token), player2.getId()));
        resolveCombat();

        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(damagedPlayersCard.getId());
    }

    private Permanent addBearTokenReady() {
        GrizzlyBears card = new GrizzlyBears();
        card.setToken(true);
        return addCreatureReady(player1, card);
    }

    private Permanent castConvertedSoundwave() {
        harness.setHand(player1, List.of(new SoundwaveSonicSpy()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();
        return findPermanent(player1, "Soundwave, Superior Captain");
    }
}
