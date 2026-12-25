package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Build-time backstop for player text: a face-down object is named only to the players who may look at it
 * (CR 708.5, 708.6), which holds only while text that can name an object is a {@code GameText} of references made by
 * {@code FaceDownVisibility} and rendered for its reader where it leaves the engine. A {@code String} can't be
 * rendered per reader, so it either names the object to everybody or to nobody.
 */
class PlayerTextArchTest {

    /** Record components whose name says they hold text a player reads. */
    private static final Pattern DISPLAY_TEXT = Pattern.compile(
            "(?i).*(prompt|description|label|name|names|option|options|text|message|question|title)");

    private static final String FIXED = "fixed text, counts, player names or a label the card's own effect sets: names no object";
    private static final String UNHIDDEN_CARD = "a card in a hand, library or graveyard, outside the game, exiled face up, "
            + "or a spell cast face up: never a face-down object";
    private static final String INSTANT_OR_SORCERY = "the resolving instant or sorcery, which is never face down";
    private static final String PUBLIC = "the source is named with FaceDownVisibility.ref(...).renderPublic(), so a "
            + "face-down one reads as its public label to everybody";
    private static final String TO_CONTROLLER = "the resolving ability's source, named only in a prompt to that "
            + "ability's controller, who may look at it (CR 708.5) with whoever controls them (CR 724.4)";
    private static final String SEARCHED_NAME = "a card name a search matches against: one the card names, a card "
            + "already found, or SubjectResolutionService.names, which gives none for a face-down object (CR 708.2)";
    private static final String OWN_ABILITY = "a spell cast face up, or the source of its own ability, which it had only "
            + "while face up (CR 708.2); no card gives this effect to another permanent";
    private static final String CHOSEN_NAME = "a card name a player chose, not an object";
    private static final String REVEALED = "a card that has left the battlefield or stack for a library, which its owner "
            + "reveals to all players as it moves (CR 708.9)";
    private static final String NEVER_SHOWN = "never sent to a player: a server log line or a floating effect's label, "
            + "which GameData relabels while its source is face down";

    /**
     * {@code PendingInteraction} text that stays a {@code String}, as {@code Record#component}, each with the reason it
     * can't name a hidden object to a player who may not look at it. Before adding one, check every place that builds
     * it; text that can name a face-down object to another player becomes {@code GameText} instead.
     */
    private static final Map<String, String> ALLOWED_STRING_TEXT = Map.ofEntries(
            entry("RevealNextCardForLife#sourceName", INSTANT_OR_SORCERY),
            entry("SacrificeAgain#sourceName", INSTANT_OR_SORCERY),
            entry("PutExiledPermanentOntoBattlefield#sourceName", INSTANT_OR_SORCERY),
            entry("CreaturePositionChoice#options", FIXED),
            entry("SagaChapterCounterAssignment#chapterName", FIXED),
            entry("SagaChapterCounterDistribution#chapterName", FIXED),
            entry("SagaChapterTargetSelection#chapterName", FIXED),
            entry("LegacyWordChoice#options", FIXED),
            entry("VoteChoice#options", FIXED),
            entry("OptionChoice#options", FIXED),
            entry("VillainousChoice#putOption", FIXED),
            entry("LibraryEndChoice#firstOption", FIXED),
            entry("DestroyRestChoice#choicePrompt", FIXED),
            entry("PowerToughnessForm#label", FIXED),
            entry("DualCardNameChoice#firstChosenName", CHOSEN_NAME),
            entry("LiarsPendulumChoice#chosenName", CHOSEN_NAME),
            entry("LibraryEndChoice#cardName", REVEALED),
            entry("TextChangeFromWord#sourceCardName", NEVER_SHOWN),
            entry("TextChangeToWord#sourceCardName", NEVER_SHOWN),
            entry("KeywordGrantChoice#sourceCardName", NEVER_SHOWN),
            entry("BecomeChosenColorsChoice#sourceCardName", PUBLIC),
            entry("RemoveOneCounterChoice#sourceCardName", PUBLIC),
            entry("VoteChoice#sourceName", PUBLIC),
            entry("OptionChoice#sourceName", PUBLIC),
            entry("ObjectVoteChoice#sourceName", PUBLIC),
            entry("AdditionalVoteChoice#sourceName", PUBLIC),
            entry("PrisonersDilemmaChoice#sourceName", INSTANT_OR_SORCERY),
            entry("ZndrsplatsJudgmentChoice#sourceName", INSTANT_OR_SORCERY),
            entry("ForbiddenRitualPenaltyChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("WintersChillPaymentChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("ForgottenLorePaymentChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("PutAttackingCreaturesOnLibrary#sourceCardName", INSTANT_OR_SORCERY),
            entry("PutPermanentsOnTopOfOwnersLibraries#sourceCardName", INSTANT_OR_SORCERY),
            entry("TargetPlayerSacrificesCreatureAndPlaneswalker#sourceName", INSTANT_OR_SORCERY),
            entry("EachOpponentSacrificesArtifactAndNonartifactCreature#sourceName", INSTANT_OR_SORCERY),
            entry("WinnowingChoice#sourceName", INSTANT_OR_SORCERY),
            entry("EachPlayerSacrificeOneOfEachTypeChoice#sourceName", INSTANT_OR_SORCERY),
            entry("MoveCountersAmountChoice#sourceCardName", OWN_ABILITY),
            entry("AllLandsProduceChosenColorChoice#sourceCardName", OWN_ABILITY),
            entry("AdjustChosenCounterTypeChoice#sourceCardName", OWN_ABILITY),
            entry("AdjustChosenCounterActionChoice#sourceCardName", OWN_ABILITY),
            entry("AddAnotherCounterTypeChoice#sourceCardName", OWN_ABILITY),
            entry("ChooseCounterForEachControlledCounterKindChoice#sourceCardName", OWN_ABILITY),
            entry("MoveOneCounterChoice#sourceCardName", OWN_ABILITY),
            entry("EachPlayerChoosesPlanarModeChoice#sourceName", OWN_ABILITY),
            entry("TormentPenaltyChoice#sourceCardName", OWN_ABILITY),
            entry("EachPlayerSacrificeOrDiscardChoice#sourceCardName", OWN_ABILITY),
            entry("VillainousChoice#sourceCardName", OWN_ABILITY),
            entry("TimeTravelActionChoice#sourceCardName", OWN_ABILITY),
            entry("AddAnotherCounterTypeOnEachNonSagaPermanentChoice#sourceCardName", OWN_ABILITY),
            entry("UntapChosenPermanent#sourceName", PUBLIC),
            entry("TapChosenPermanents#sourceName", PUBLIC),
            entry("TapPermanentsForAmount#sourceName", PUBLIC),
            entry("UntapChosenPermanents#sourceName", PUBLIC),
            entry("UntapPermanentsForAmount#sourceName", PUBLIC),
            entry("TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosen#sourceCardName", OWN_ABILITY),
            entry("DestroyRestChoice#sourceName", OWN_ABILITY),
            entry("ForcedDestroy#sourceName", OWN_ABILITY),
            entry("RaidingPartyTapChoice#sourceName", OWN_ABILITY),
            entry("RaidingPartyPlainsChoice#sourceName", OWN_ABILITY),
            entry("ChooseLandOfEachBasicTypeThenDestroyChoice#sourceName", OWN_ABILITY),
            entry("ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOne#sourceName", OWN_ABILITY),
            entry("ActivatedAbilityGraveyardExileCostChoice#prompt", FIXED),
            entry("ActivatedAbilityGraveyardLibraryCostChoice#prompt", FIXED),
            entry("BeholdChoice#prompt", FIXED),
            entry("CommandZoneCardChoice#prompt", FIXED),
            entry("DiscardCostChoice#prompt", FIXED),
            entry("EachPlayerMayPutCardFromHandChoice#label", FIXED),
            entry("ExchangeOutsideGameHandChoice#prompt", FIXED),
            entry("ExileFromHandChoice#prompt", FIXED),
            entry("GraveyardExileCostChoice#prompt", FIXED),
            entry("HandCardChoice#drawAndRepeatLabel", FIXED),
            entry("HandCardChoice#prompt", FIXED),
            entry("ImprintFromHandChoice#prompt", FIXED),
            entry("ImprovisationCapstoneCastChoice#prompt", FIXED),
            entry("LibraryReorder#prompt", FIXED),
            entry("MasterOfPredicamentsCardChoice#prompt", FIXED),
            entry("MaySearchLibraryChoice#searchPrompt", FIXED),
            entry("PerpetualCreatureCardChoice#prompt", FIXED),
            entry("PerpetualCreatureCardOrPermanentChoice#prompt", FIXED),
            entry("PerpetualHandOrGraveyardCardChoice#prompt", FIXED),
            entry("PerpetualPowerToughnessChoice#prompt", FIXED),
            entry("PerpetualStaticEffectCardChoice#prompt", FIXED),
            entry("PlanarAbilityHandCardChoice#prompt", FIXED),
            entry("PlanarCardChoice#prompt", FIXED),
            entry("PutCardFromHandOrGraveyardChoice#label", FIXED),
            entry("RemoveTimeCounterCostChoice#prompt", FIXED),
            entry("RevealedHandChoice#prompt", FIXED),
            entry("SearchLibraryAndOrGraveyardChoice#cardLabel", FIXED),
            entry("SearchLibraryToTopChoice#cardLabel", FIXED),
            entry("WordOfCommandCardChoice#prompt", FIXED),
            entry("SagaChapterTarget#chapterName", FIXED),
            entry("SagaChapterPlayerTarget#chapterName", FIXED),
            entry("SagaChapterGraveyardTarget#chapterName", FIXED),
            entry("BasicLandToHandPick#description", FIXED),
            entry("PredicatePick#prompt", FIXED),
            entry("SecondBoundedPick#prompt", FIXED),
            entry("ToHandPick#label", FIXED),
            entry("LibrarySearchParams#prompt", FIXED + ", or a GameText rendered with renderPublic() "
                    + "(LibrarySearchSupport)"),
            entry("Choice#option", "the key of an option a choice step offered, never an object's name"),
            entry("ColorChoice#disabledOptions", "option keys an answer is matched by, never shown as text"),
            entry("MultiZoneExileChoice#cardName", UNHIDDEN_CARD),
            entry("RippleFreeCastGroup#cardName", UNHIDDEN_CARD),
            entry("ToHandPick#cardName", SEARCHED_NAME),
            entry("LibrarySearchParams#filterCardName", SEARCHED_NAME),
            entry("LibrarySearchParams#excludedCardNames", SEARCHED_NAME),
            entry("SameNamePickQueue#names", SEARCHED_NAME),
            entry("LegendRule#cardName", "a name from GameQueryService.getEffectiveName, which a face-down permanent "
                    + "doesn't have (CR 708.2)"),
            entry("PendingBendOrBreak#sourceName", INSTANT_OR_SORCERY),
            entry("StrongholdGambitCardChoice#sourceName", INSTANT_OR_SORCERY),
            entry("PendingMemoriesReturningChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("PendingWhimsOfTheFates#sourceName", INSTANT_OR_SORCERY),
            entry("CelestialJudgmentChoice#sourceName", INSTANT_OR_SORCERY),
            entry("MemoriesReturningOpponentChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("ZndrsplatsJudgmentCreatureChoice#sourceCardName", INSTANT_OR_SORCERY),
            entry("EachPlayerMayPutCardFromHandChoice#cardName", PUBLIC),
            entry("CombatAttackTarget#name", PUBLIC + "; a player's name otherwise"),
            entry("ManaAbilityAddToChosenPlayer#sourceCardName", PUBLIC),
            entry("PutCardFromHandOrGraveyardChoice#cardName", PUBLIC),
            entry("PutUpToCardsFromHandOntoBattlefieldChoice#cardName", PUBLIC),
            entry("GraveyardChoice#prompt", PUBLIC + " where another player chooses; otherwise " + TO_CONTROLLER),
            entry("LibraryRevealChoice#prompt", PUBLIC + " or fixed text"),
            entry("ArtifactPermanentOrGraveyardCardChoice#prompt", TO_CONTROLLER),
            entry("AttachAurasChoice#sourceName", TO_CONTROLLER),
            entry("RevealedMatchingHandCardChoice#prompt", TO_CONTROLLER),
            entry("SpellbookDraftToExileChoice#sourceCardName", TO_CONTROLLER),
            entry("SuspendedCardTimeCounterChoice#sourceCardName", TO_CONTROLLER),
            entry("ChooseOpponentThenSearchLandDifference#sourceCardName", "the source of a leaves-the-battlefield "
                    + "trigger, which its owner revealed as it left if it was face down (CR 708.9)"),
            entry("BalduvianWarlordChoosesAttacker#sourceCardName", NEVER_SHOWN),
            entry("ChooseOpponentForSelfFlicker#sourceCardName", NEVER_SHOWN),
            entry("ChooseOpponentForTargetingRelay#sourceCardName", NEVER_SHOWN),
            entry("ChooseOpponentGainsControlOfSource#sourceCardName", NEVER_SHOWN),
            entry("ChooseOpponentGainsControlOfSourceAndMatchingPermanents#sourceCardName", NEVER_SHOWN),
            entry("DestroyChosenCreature#sourceCardName", NEVER_SHOWN),
            entry("GainControlOfDefendingPlayerCreatureAndAttack#sourceCardName", NEVER_SHOWN));

    /** The sealed contexts a prompt carries to say what its answer does. */
    private static final Set<Class<?>> CONTEXTS = Set.of(
            ChoiceContext.class, MultiPermanentChoiceContext.class, PermanentChoiceContext.class,
            YesNoContext.class, CardOrderContext.class);

    /**
     * The classes that may construct a {@code GameText.ObjectRef}: {@code FaceDownVisibility}, which decides who may
     * look at the object, and {@code GameText}, whose {@code ObjectRef.visible} names an object everybody may look at.
     */
    private static final Set<String> REFERENCE_MAKERS = Set.of(
            "com.github.laxika.magicalvibes.service.FaceDownVisibility",
            "com.github.laxika.magicalvibes.model.text.GameText");

    /**
     * The classes that may read a face-down object's real name for text: {@code FaceDownVisibility}, which makes the
     * references, and the renderers that turn a reference into what one reader sees.
     */
    private static final Set<String> NAME_READERS = Set.of(
            "com.github.laxika.magicalvibes.service.FaceDownVisibility",
            "com.github.laxika.magicalvibes.model.text.GameText",
            "com.github.laxika.magicalvibes.model.GameLog",
            "com.github.laxika.magicalvibes.model.Permanent");

    @Test
    @DisplayName("Interaction text that can name an object is GameText, not a String")
    void interactionTextIsGameText() {
        Set<String> violations = new TreeSet<>();
        Set<String> seen = new HashSet<>();
        for (Class<?> record : interactionRecords()) {
            for (RecordComponent component : record.getRecordComponents()) {
                String key = simpleName(record) + "#" + component.getName();
                seen.add(key);
                if (DISPLAY_TEXT.matcher(component.getName()).matches() && isStringText(component.getGenericType())
                        && !ALLOWED_STRING_TEXT.containsKey(key)) {
                    violations.add(key + " : " + component.getGenericType().getTypeName());
                }
            }
        }

        assertThat(violations)
                .as("PendingInteraction text that can name an object must be GameText built with FaceDownVisibility "
                        + "references, rendered for its reader at the edge. Text that can never name a hidden object "
                        + "goes in ALLOWED_STRING_TEXT with the reason")
                .isEmpty();
        assertThat(ALLOWED_STRING_TEXT.keySet())
                .as("allowed String text that no longer exists; remove it from ALLOWED_STRING_TEXT")
                .allMatch(seen::contains);
    }

    @Test
    @DisplayName("Only FaceDownVisibility and the renderers read the name text gives an object")
    void onlyFaceDownVisibilityAndRenderersCallDisplayName() {
        noClasses()
                .that(DescribedPredicate.describe("are not FaceDownVisibility or a text renderer",
                        (JavaClass javaClass) -> !NAME_READERS.contains(javaClass.getName().replaceAll("\\$.*", ""))))
                .should().accessTargetWhere(DescribedPredicate.describe("call Permanent.displayName",
                        (JavaAccess<?> access) -> access.getTargetOwner().isEquivalentTo(Permanent.class)
                                && access.getName().equals("displayName")))
                .because("a face-down object's name reaches text only through a FaceDownVisibility reference, "
                        + "rendered for its reader (CR 708.5); name an object with FaceDownVisibility.ref")
                .check(productionClasses());
    }

    @Test
    @DisplayName("Only FaceDownVisibility makes a reference that may hide its object from some players")
    void onlyFaceDownVisibilityConstructsReferences() {
        noClasses()
                .that(DescribedPredicate.describe("are not FaceDownVisibility or GameText",
                        (JavaClass javaClass) -> !REFERENCE_MAKERS.contains(
                                javaClass.getName().replaceAll("\\$.*", ""))))
                .should().accessTargetWhere(DescribedPredicate.describe("construct a GameText.ObjectRef",
                        (JavaAccess<?> access) -> access.getTargetOwner().isEquivalentTo(GameText.ObjectRef.class)
                                && access.getName().equals("<init>")))
                .because("who may look at an object is decided only by FaceDownVisibility's rules (CR 708.5, "
                        + "724.4), so the board, prompts, errors and the log name it to the same players; make a "
                        + "reference with FaceDownVisibility, or GameText.ObjectRef.visible for an object everybody "
                        + "may look at")
                .check(productionClasses());
    }

    /** The production classes of every module, without the card classes, which build no text by name. */
    private static JavaClasses productionClasses() {
        return new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(location -> !location.contains("test-fixtures")
                        && !location.contains("testFixtures")
                        && !location.contains("/classes/java/test/"))
                .withImportOption(location -> !location.contains("/com/github/laxika/magicalvibes/cards/"))
                .importPackages("com.github.laxika.magicalvibes");
    }

    /**
     * Every record a {@link PendingInteraction} is, and every model record one of them holds, also each record of the
     * {@link #CONTEXTS}.
     */
    private static List<Class<?>> interactionRecords() {
        Set<Class<?>> seen = new HashSet<>();
        Deque<Class<?>> queue = new ArrayDeque<>(List.of(PendingInteraction.class));
        List<Class<?>> records = new java.util.ArrayList<>();
        while (!queue.isEmpty()) {
            Class<?> type = queue.poll();
            if (!seen.add(type)) {
                continue;
            }
            if (type.isSealed()) {
                queue.addAll(List.of(type.getPermittedSubclasses()));
            }
            if (!type.isRecord()) {
                continue;
            }
            records.add(type);
            for (RecordComponent component : type.getRecordComponents()) {
                heldModelRecords(component.getGenericType(), queue);
            }
        }
        return records;
    }

    private static void heldModelRecords(Type type, Deque<Class<?>> queue) {
        if (type instanceof ParameterizedType parameterized) {
            for (Type argument : parameterized.getActualTypeArguments()) {
                heldModelRecords(argument, queue);
            }
        } else if (type instanceof Class<?> held && (held.isRecord() || CONTEXTS.contains(held))
                && held != Card.class
                && held.getName().startsWith("com.github.laxika.magicalvibes.model.")
                && !held.getName().startsWith("com.github.laxika.magicalvibes.model.effect.")
                && !held.getName().startsWith("com.github.laxika.magicalvibes.model.filter.")) {
            queue.add(held);
        }
    }

    private static boolean isStringText(Type type) {
        return type == String.class
                || type instanceof ParameterizedType parameterized
                && List.class.isAssignableFrom((Class<?>) parameterized.getRawType())
                && parameterized.getActualTypeArguments()[0] == String.class;
    }

    private static String simpleName(Class<?> type) {
        return type.getSimpleName();
    }
}
