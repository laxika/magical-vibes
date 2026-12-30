package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.DirectMethodHandleDesc;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Holds the engine and the AI to asking {@link StaticAbilitiesInForce} which static abilities a permanent, plane or
 * emblem has. Its card's {@code getStaticEffects()} says only what is printed on it: not what it was granted, nor that
 * it lost its abilities, that it is face down, that a condition isn't met or that a text change rewrote it.
 *
 * <p>Finds the methods, lambdas included, that both take the card of such an object and read a card's static effects,
 * and those that read an emblem's. A method that is handed the card by its caller isn't found. Reads the compiled
 * classes with the JDK class-file API, since ArchUnit can't read this JDK's class files.
 */
class StaticAbilityReaderArchTest {

    /** Classes that say which static abilities are in force. */
    private static final Set<String> READERS = Set.of("StaticAbilitiesInForce", "LayerSystemService", "Emblem");

    /** The methods that read them printed on purpose, by why. */
    private static final Map<String, Set<String>> ALLOWED = Map.ofEntries(
            Map.entry("what a permanent does as it enters or is turned face up (CR 614.12), before the reader can answer "
                    + "for it", Set.of(
                    "AsEntersChoiceContinuation#chooseCreature",
                    "AsEntersDiscardSupport#begin",
                    "AsEntersInteractionService#handleCreatureEnteredBattlefield",
                    "AsEntersPlayerChoiceSupport#find",
                    "BattlefieldPlacementService#applyConditionalEnterTapped",
                    "BattlefieldPlacementService#applyEnterWithAbilities",
                    "BattlefieldPlacementService#applyEnterWithAttachedTokens",
                    "BattlefieldPlacementService#applyEnterWithCounters",
                    "BattlefieldPlacementService#applyEntryCostReplacement",
                    "BattlefieldPlacementService#applyEntryReplacementEffects",
                    "BattlefieldPlacementService#applyRandomNumberChoiceOnEnter",
                    "BattlefieldPlacementService#applyRequiredGraveyardExileReplacement",
                    "BattlefieldPlacementService#applySelfEnterTapped",
                    "BattlefieldPlacementService#asEntersEffect",
                    "BattlefieldPlacementService#beginAmplifyChoice",
                    "BattlefieldPlacementService#beginRiotChoices",
                    "BattlefieldPlacementService#beginUnleashChoice",
                    "BecomeDayAsEntersEffectHandler#applyIfPresent",
                    "ChooseModeChoiceContinuation#applyAsEntersMode",
                    "ChooseOpponentGainsControlOfSourceEffectHandler#resolveEnteringController",
                    "EtbTriggerService#processCreatureETBEffects",
                    "FlipCoinOnEnterEffectHandler#keepResult",
                    "CounterReplacements#ownEnteringPlacementReplacements",
                    "LoseLifeEqualToLifeTotalAsEntersEffectHandler#askBeforeEntering",
                    "NoteControllerLifeTotalEffectHandler#applyIfPresent",
                    "NoteMostPrevalentCreatureTypeOnEnterEffectHandler#applyAfterOpponentChoice",
                    "PendingAuraPlacementContinuation#apply",
                    "PermanentColorChoiceContinuation#apply",
                    "PreEntryChoiceSupport#beginCounterRemovalChoice",
                    "PreEntryChoiceSupport#beginCounterTypeChoice",
                    "PreEntryChoiceSupport#beginOpponentExileChoice",
                    "PreEntryChoiceSupport#beginSacrificeChoice",
                    "PreEntryChoiceSupport#devourInstances",
                    "SacrificeAllPermanentsAsEntersEffectHandler#applyIfPresent",
                    "StackResolutionService#asEntersChoice",
                    "StackResolutionService#resolveEnchantmentSpell",
                    "TurnFaceUpCopyService#applyTurnFaceUpReplacements",
                    "TurnFaceUpCopyService#completeChoice",
                    "TurnFaceUpCopyService#prepareChoice",
                    "TurnFaceUpCopyService#preparePowerToughnessChoice",
                    "UncastEnteringCreatureExileSupport#hasSelfEntryReplacement")),
            Map.entry("assembles the bonus the layers and the reader take their answers from, or gates it", Set.of(
                    "EnchantedPermanentToughnessBecomesLoyaltyEffectHandler#isFirstAttachedSource",
                    "GameQueryService#assembleStaticBonusUnguarded",
                    "GameQueryService#hasStaticEffectsToApply",
                    "PermanentCharacteristicPredicateEvaluator#hasRecursionSafeProtectionFrom",
                    "ShrinkEnchantedCreatureEffectHandler#baseToughnessWithoutOverride",
                    "StaticEffectSupport#hasAnimateArtifactEffect",
                    "StaticEffectSupport#matchesAnimateLand")),
            Map.entry("types, colors, control and words, which layers 2 to 5 decide before abilities are known (CR "
                    + "613.1); the reader would ask the layers back", Set.of(
                    "CreatureControlService#ensureControlAuraEffects",
                    "GameQueryService#addCardTypes",
                    "GameQueryService#addNoncreatureGrantedSubtypes",
                    "GameQueryService#anyBattlefieldPrintsStaticEffect",
                    "GameQueryService#cardHasSupertype",
                    "GameQueryService#computeGrantedSubtypesForOwnedCreatureCard",
                    "GameQueryService#getEffectiveCardColors",
                    "GameQueryService#hasAllZoneCreatureTypeOverride",
                    "GameQueryService#hasAuraBecomeCreatureEffect",
                    "GameQueryService#hasSelfBecomeCreatureEffect",
                    "GameQueryService#isAnimatedByPrintedStaticAnimation",
                    "GameQueryService#latestMatchingSupertypeRemovalTimestamp",
                    "GameQueryService#matchesAnimateLand",
                    "TextChangeTransformer#globalColorWordReplacements")),
            Map.entry("the last-known abilities of a permanent that left, whose copy says whether it had lost them "
                    + "(CR 603.10a)", Set.of(
                    "BattlefieldMoveReplacements#collectFromDeparted",
                    "GameQueryService#areCreatureDeathTriggersSuppressed",
                    "PermanentCharacteristicPredicateEvaluator#keywordGrantedByAttachment",
                    "PermanentRemovalService#processRemovalCleanup",
                    "TriggerIndex#lookBackConditionalGrants")),
            Map.entry("its own replacement of its move, judged after asking whether it lost its printed abilities", Set.of(
                    "OwnMoveReplacements#collect")),
            Map.entry("asks what is printed: copiable values, whether the text has an ability, what tells it was "
                    + "granted", Set.of(
                    "CreatureControlService#moveControl",
                    "GrantProtectionSharedByOwnCreaturesUntilEndOfTurnEffectHandler#collectProtectionAbilities",
                    "GrantedAbilityViewFactory#chosenProtectionColor",
                    "GrantedAbilityViewFactory#create",
                    "GrantedAbilityViewFactory#printedProtectionColors",
                    "PermanentCharacteristicPredicateEvaluator#hasAnyPrintedAbility",
                    "PermanentCharacteristicPredicateEvaluator#hasAnyPrintedNonKeywordAbility",
                    "PermanentCharacteristicPredicateEvaluator#hasAnyRemainingPrintedAbilityIgnoringKeywords",
                    "PermanentCharacteristicPredicateEvaluator#matches",
                    "PermanentCopierService#printedCopiableCard",
                    "TurnFaceDownEffectHandler#turnFaceDown",
                    "TurnFaceUpCopyService#addSourceCopyException")),
            Map.entry("the card's lasting permission to cast what it exiles, taken along when the exiling ability "
                    + "resolves, its source gone or not", Set.of(
                    "ExileBottomCardsToSourceEffectHandler#resolve",
                    "ExileTopCardsToSourceEffectHandler#resolve",
                    "SeekLibraryEffectHandler#seekFor")),
            Map.entry("a quick no: counting too much only costs time, and the answer comes from elsewhere", Set.of(
                    "CastingPermissionService#mayGrantGraveyardCastsToAll",
                    "EquipSupport#attachTogether",
                    "GameData#notifyCardsExiled")),
            Map.entry("asked inside a condition the reader would judge again", Set.of(
                    "TurnCleanupService#handSizeChanges")),
            Map.entry("reads another card: one being cast, discarded, looked at or in exile", Set.of(
                    "BattlefieldEntryService#putPermanentOntoBattlefieldFromOpponentDiscard",
                    "GainKeywordsOfCreatureCardsExiledWithSourceSelfEffectHandler#lend",
                    "LookAtTopSevenAndPerpetuallyGainKeywordsEffectHandler#resolve",
                    "SpellCastingService#costReductionChoice")));

    @Test
    @DisplayName("Only the reader of static abilities in force and named exceptions read them off an object's card")
    void onlyTheReaderReadsStaticAbilitiesOffAnObjectsCard() {
        Map<String, Set<String>> calls = new TreeMap<>();
        outputs().forEach(output -> eachClass(output, model -> collectCalls(model, calls)));
        assertThat(calls).as("the engine's methods are found").hasSizeGreaterThan(10_000);

        String staticEffects = key(Card.class, "getStaticEffects");
        String emblemEffects = key(Emblem.class, "staticEffects");
        Set<String> cardOfObject = Set.of(key(Permanent.class, "getCard"), key(Permanent.class, "getOriginalCard"),
                key(PlanarObject.class, "getCard"));
        Set<String> found = new TreeSet<>();
        calls.forEach((method, called) -> {
            if (!READERS.contains(method.substring(0, method.indexOf('#')))
                    && (called.contains(emblemEffects) || called.contains(staticEffects)
                    && called.stream().anyMatch(cardOfObject::contains))) {
                found.add(method);
            }
        });

        Set<String> allowed = ALLOWED.values().stream().flatMap(Set::stream)
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(found)
                .as("Methods that read static effects off the card of a permanent, plane or emblem. Ask "
                        + "StaticAbilitiesInForce (all, controlledBy, of, has) instead, or name the method here with "
                        + "why it reads what is printed; take out one that no longer does")
                .containsExactlyElementsOf(allowed);
    }

    /** Adds what each method of {@code model} calls, a lambda's calls to the method it is written in. */
    private static void collectCalls(ClassModel model, Map<String, Set<String>> calls) {
        String owner = simpleName(model.thisClass().asInternalName());
        for (MethodModel method : model.methods()) {
            String name = method.methodName().stringValue();
            if (name.startsWith("lambda$")) {
                name = name.substring("lambda$".length(), name.lastIndexOf('$'));
            }
            Set<String> called = calls.computeIfAbsent(owner + "#" + name, key -> new HashSet<>());
            method.code().ifPresent(code -> {
                for (CodeElement element : code) {
                    if (element instanceof InvokeInstruction invoke) {
                        called.add(simpleName(invoke.owner().asInternalName()) + "#" + invoke.name().stringValue());
                    } else if (element instanceof InvokeDynamicInstruction reference) {
                        reference.bootstrapArgs().stream()
                                .filter(DirectMethodHandleDesc.class::isInstance)
                                .map(DirectMethodHandleDesc.class::cast)
                                .forEach(target -> called.add(nameOf(target.owner()) + "#" + target.methodName()));
                    }
                }
            });
        }
    }

    private static String key(Class<?> owner, String method) {
        assertThat(owner.getMethods()).as(owner.getSimpleName() + "." + method + " exists")
                .anyMatch(candidate -> candidate.getName().equals(method));
        return simpleName(owner.getName().replace('.', '/')) + "#" + method;
    }

    private static String nameOf(ClassDesc type) {
        return type.displayName();
    }

    private static String simpleName(String internalName) {
        return internalName.substring(internalName.lastIndexOf('/') + 1);
    }

    /** The compiled main classes of the project's modules but the cards'. */
    private static List<Path> outputs() {
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .map(Path::of)
                .filter(entry -> {
                    String path = entry.toString().replace('\\', '/');
                    return path.contains("/magical-vibes-") && !path.contains("/magical-vibes-card/")
                            && !path.contains("test") && Files.exists(entry);
                })
                .toList();
    }

    private static void eachClass(Path output, Consumer<ClassModel> action) {
        try {
            if (Files.isDirectory(output)) {
                try (Stream<Path> files = Files.walk(output)) {
                    for (Path file : files.filter(file -> file.toString().endsWith(".class")).toList()) {
                        action.accept(ClassFile.of().parse(Files.readAllBytes(file)));
                    }
                }
                return;
            }
            try (JarFile jar = new JarFile(output.toFile())) {
                for (var entry : jar.stream().filter(entry -> entry.getName().endsWith(".class")).toList()) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        action.accept(ClassFile.of().parse(in.readAllBytes()));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
