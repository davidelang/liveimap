plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// en-US strings.xml is generated from S, the plural helper, and settings-tree.json. These 106 locales are the committed i18n set.
val i18nLocales = listOf(
    "af",
    "am",
    "as",
    "az",
    "b+ceb",
    "b+en+001",
    "b+es+419",
    "b+sr+Latn",
    "be",
    "bg",
    "bn",
    "bs",
    "ca",
    "cs",
    "cy",
    "da",
    "de",
    "el",
    "en-rAU",
    "en-rCA",
    "en-rGB",
    "en-rIN",
    "es",
    "es-rUS",
    "et",
    "eu",
    "fi",
    "fo",
    "fr",
    "fr-rCA",
    "fy",
    "ga",
    "gd",
    "gl",
    "gu",
    "ha",
    "hi",
    "hr",
    "hu",
    "hy",
    "ig",
    "in",
    "is",
    "it",
    "ja",
    "jv",
    "ka",
    "kk",
    "km",
    "kn",
    "ko",
    "ku",
    "ky",
    "lb",
    "lo",
    "lt",
    "lv",
    "mg",
    "mi",
    "mk",
    "ml",
    "mn",
    "mr",
    "ms",
    "mt",
    "my",
    "nb",
    "ne",
    "nl",
    "nn",
    "or",
    "pa",
    "pl",
    "pt",
    "pt-rPT",
    "qu",
    "ro",
    "rm",
    "ru",
    "rw",
    "si",
    "sk",
    "sl",
    "so",
    "sq",
    "sr",
    "su",
    "sv",
    "sw",
    "ta",
    "te",
    "tg",
    "th",
    "tk",
    "tl",
    "tr",
    "tt",
    "uk",
    "uz",
    "vi",
    "xh",
    "yo",
    "zh-rCN",
    "zh-rHK",
    "zh-rTW",
    "zu"
)

// Debug keystore only. Release has no signing config; an unset value must not stop configuration.
val androidUserHome = System.getenv("ANDROID_USER_HOME")

// versionCode policy (orchestration-example android-gradle kit): app/versionCode.txt is the
// base; store versionCode = base*10 + digit (0 Play AAB, 1 armeabi-v7a, 2 arm64-v8a,
// 3 x86_64, 4-9 reserved). ./build_app --play sets the base from Play and commits it.
// A missing or non-numeric file fails the build.
val versionBase = file("versionCode.txt").readText().trim().toInt()
require(versionBase in 1..210_000_000) { "app/versionCode.txt base $versionBase is out of range" }

android {
    namespace = "com.davidlang.liveimap"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.davidlang.liveimap"
        minSdk = 23
        targetSdk = 36
        versionCode = versionBase * 10          // each abi flavor sets its own digit below
        val described = providers.exec {
            // versionName: the build kit's rule (android-build-info version-name): git describe of the
            // newest commit that changed a build input, so docs/TODO/recipe-only commits keep the name;
            // the same on any branch, detached, after a merge and in F-Droid's clone.
            workingDir = project.rootDir
            isIgnoreExitValue = true
            commandLine("python3", "android-build-info", "version-name")
        }
        val describeResult = described.result.get()
        if (describeResult.exitValue != 0) {
            val describeErr = described.standardError.asText.get().trim()
            error("versionName: android-build-info version-name failed" + if (describeErr.isEmpty()) "" else "\n$describeErr")
        }
        val rawVersion = described.standardOutput.asText.get().trim()
        if (rawVersion.isEmpty()) {
            error("versionName: android-build-info version-name printed nothing")
        }
        versionName = rawVersion
        // The commit versionName is described from (not HEAD), so a no-build commit leaves BuildConfig alone.
        val sourced = providers.exec {
            workingDir = project.rootDir
            isIgnoreExitValue = true
            commandLine("python3", "android-build-info", "version-source")
        }
        if (sourced.result.get().exitValue != 0) {
            error("GIT_COMMIT: android-build-info version-source failed\n" + sourced.standardError.asText.get().trim())
        }
        val gitCommit = sourced.standardOutput.asText.get().trim()
        if (gitCommit.isEmpty()) {
            error("GIT_COMMIT: android-build-info version-source printed nothing")
        }
        buildConfigField("String", "GIT_COMMIT", "\"$gitCommit\"")
        manifestPlaceholders["gitCommit"] = gitCommit
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // One APK per device ABI (as VehicleExpenses): app-arm64-<type>.apk for the Pixels, app-x86_64-<type>.apk
    // for the emulator.
    flavorDimensions += "abi"
    productFlavors {
        create("arm64") {
            dimension = "abi"
            ndk { abiFilters += "arm64-v8a" }
            versionCode = versionBase * 10 + 2
        }
        create("x86_64") {
            dimension = "abi"
            ndk { abiFilters += "x86_64" }
            versionCode = versionBase * 10 + 3
        }
        create("armv7") {
            dimension = "abi"
            ndk { abiFilters += "armeabi-v7a" }
            versionCode = versionBase * 10 + 1
        }
        // Play bundle only (./build_app --play runs bundlePlayRelease): every shipped ABI in one
        // AAB; Play delivers per-device splits. Its debug variant is disabled below.
        create("play") {
            dimension = "abi"
            ndk { abiFilters += listOf("arm64-v8a", "x86_64", "armeabi-v7a") }
            versionCode = versionBase * 10
        }
    }
    androidResources {
        localeFilters += listOf("en") + i18nLocales
        generateLocaleConfig = true
        // Replaces the default pattern. settings-tree.json stays a build input and is not in the APK.
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~:!settings-tree.json"
    }
    if (androidUserHome != null) {
        signingConfigs {
            getByName("debug") {
                storeFile = file("$androidUserHome/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }
    buildTypes {
        getByName("debug") {
            if (androidUserHome != null) {
                signingConfig = signingConfigs.getByName("debug")
            } else {
                signingConfig = null
            }
        }
        release {
            // F20: R8 shrinking and resource shrinking; JNI and reflection entry points in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    sourceSets {
        getByName("arm64").kotlin.directories.add("src/sideload/kotlin")
        getByName("x86_64").kotlin.directories.add("src/sideload/kotlin")
        getByName("armv7").kotlin.directories.add("src/sideload/kotlin")
    }
}

// The play flavor is for the release bundle only; debug builds stay one APK per ABI.
androidComponents {
    beforeVariants(selector().withFlavor("abi" to "play").withBuildType("debug")) { it.enable = false }
}

// Configuration stays up when the variable is unset. A debug task still fails with the same text,
// before it can open a keystore.
if (androidUserHome == null) {
    val requireAndroidUserHomeForDebug = tasks.register("requireAndroidUserHomeForDebug") {
        doFirst {
            error("ANDROID_USER_HOME unset; run ./build_app (sets worktree .android-shared)")
        }
    }
    tasks.configureEach {
        val debugVariant = name.contains("Arm64Debug") || name.contains("X86_64Debug") ||
            name.contains("Armv7Debug") || name.contains("PlayDebug")
        if (debugVariant) {
            dependsOn(requireAndroidUserHomeForDebug)
        }
    }
}

// org/dlang FindClass literals, plus BuildConfig, must survive arm64 R8.
tasks.register("checkArm64ReleaseKeeps") {
    dependsOn("assembleArm64Release")
    doLast {
        val usagePath = "app/build/outputs/mapping/arm64Release/usage.txt"
        val usage = rootProject.file(usagePath)
        if (!usage.isFile) {
            throw GradleException(usagePath)
        }
        val literal = Regex(""""(org/dlang/[^"]+)"""")
        val classes = file("src/main/cpp").walkTopDown()
            .filter { it.isFile && it.extension in setOf("c", "cc", "cpp", "h", "hpp") }
            .flatMap { literal.findAll(it.readText()).map { m -> m.groupValues[1].replace('/', '.') } }
            .toMutableSet()
        if (classes.isEmpty()) {
            throw GradleException("no org/dlang FindClass names in src/main/cpp")
        }
        classes.add("com.davidlang.liveimap.BuildConfig")
        // R8 prints static void <clinit>() after moving a kept $stable value into the dex
        // field. A -keep rule does not retain that method. Any other member, or the class
        // itself, is a failure.
        val bad = mutableListOf<String>()
        var header: String? = null
        var headerName: String? = null
        val members = mutableListOf<String>()
        fun flush() {
            val name = headerName ?: return
            val line = header ?: return
            if (name in classes) {
                val other = members.filter { it.trim() != "static void <clinit>()" }
                if (members.isEmpty() || other.isNotEmpty()) {
                    bad.add(line)
                    bad.addAll(other)
                }
            }
            header = null
            headerName = null
            members.clear()
        }
        for (line in usage.readLines()) {
            if (line.isBlank() || line.startsWith("#")) continue
            if (line[0] == ' ' || line[0] == '\t') {
                if (header != null) members.add(line)
            } else {
                flush()
                header = line
                headerName = line.trim().removeSuffix(":")
            }
        }
        flush()
        if (bad.isNotEmpty()) {
            bad.forEach { println(it) }
            throw GradleException("usage.txt lists a kept class or member")
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.browser:browser:1.8.0")
    implementation(platform("androidx.compose:compose-bom:2024.10.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3.adaptive:adaptive")
    implementation("androidx.compose.material3.adaptive:adaptive-layout")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.credentials:credentials:1.3.0")
    add("playImplementation", "com.google.android.gms:play-services-auth-blockstore:16.4.0")
    add("playImplementation", "androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("org.jsoup:jsoup:1.21.2")
    implementation("sh.calvin.reorderable:reorderable:3.1.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}


// AGP packages this directory, not src/main/assets. ignoreAssetsPattern still applies to it.
val packagedAssetsDir = layout.buildDirectory.dir("generated/packagedAssets")

abstract class StagePackagedAssetsTask : DefaultTask() {
    @get:InputFile
    abstract val scriptFile: RegularFileProperty

    @get:InputDirectory
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outDir: DirectoryProperty

    @TaskAction
    fun stage() {
        val pb = ProcessBuilder(
            "python3",
            scriptFile.get().asFile.absolutePath,
            "stage",
            sourceDir.get().asFile.absolutePath,
            outDir.get().asFile.absolutePath,
        )
        pb.environment()["PYTHONDONTWRITEBYTECODE"] = "1"
        pb.redirectErrorStream(true)
        val proc = pb.start()
        val output = proc.inputStream.bufferedReader().readText()
        val code = proc.waitFor()
        if (code != 0) throw GradleException(output.ifBlank { "stagePackagedAssets failed" })
        if (output.isNotBlank()) println(output.trim())
    }
}

val stagePackagedAssets = tasks.register<StagePackagedAssetsTask>("stagePackagedAssets") {
    scriptFile.set(file("packaged-assets.py"))
    sourceDir.set(file("src/main/assets"))
    outDir.set(packagedAssetsDir)
}

// src/main/assets is not an asset source. The staged directory is added below as a
// generated source so every reader, including Play lint, depends on stagePackagedAssets.
android.sourceSets.getByName("main").assets.setSrcDirs(emptyList<String>())

tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("Assets")) {
        dependsOn(stagePackagedAssets)
    }
}

// The settings tree is the only source. app/gen-settings-tree.py emits defaults, R.string ids, and SettingsAccessGenerated.kt.
val generateSettingsTree = tasks.register<liveimap.GenerateSettingsTreeTask>("generateSettingsTree") {
    treeFile.set(file("src/main/assets/settings-tree.json"))
    scriptFile.set(file("gen-settings-tree.py"))
    templateFile.set(file("gen-account-template.kt"))
    bindingFile.set(file("settings-display-bindings.json"))
    ktOut.set(layout.buildDirectory.dir("generated/settingsTree"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(stagePackagedAssets) { it.outDir }
        variant.sources.kotlin?.addGeneratedSourceDirectory(generateSettingsTree) { it.ktOut }
    }
}

// Packages app/src/main/i18n into values-<locale>/strings.xml. No translator. A miss is English.
private val i18nPython: String = """

import json
import re
import sys
import xml.etree.ElementTree as ET
from collections import OrderedDict
from pathlib import Path

import icu

TARGET = (
    "af am as az b+ceb b+en+001 b+es+419 b+sr+Latn be bg bn bs ca cs cy da de el "
    "en-rAU en-rCA en-rGB en-rIN es es-rUS et eu fi fo fr fr-rCA fy ga gd gl gu ha "
    "hi hr hu hy ig in is it ja jv ka kk km kn ko ku ky lb lo lt lv mg mi mk ml mn "
    "mr ms mt my nb ne nl nn or pa pl pt pt-rPT qu ro rm ru rw si sk sl so sq sr su "
    "sv sw ta te tg th tk tl tr tt uk uz vi xh yo zh-rCN zh-rHK zh-rTW zu"
).split()

Q_ORDER = ("zero", "one", "two", "few", "many", "other")
PH_RE = re.compile(r"%%|%(?:\d+\$)?[#+ 0,\-]*\d*(?:\.\d+)?[a-zA-Z]|%")


def android_unescape(text):
    if text is None:
        return ""
    out = []
    i = 0
    simple = {"n": "\n", "t": "\t", "'": "'", '"': '"', "\\": "\\", "r": "\r"}
    while i < len(text):
        if text[i] == "\\" and i + 1 < len(text):
            nxt = text[i + 1]
            if nxt in simple:
                out.append(simple[nxt])
                i += 2
                continue
            if nxt == "u" and i + 5 < len(text):
                hexv = text[i + 2 : i + 6]
                try:
                    out.append(chr(int(hexv, 16)))
                    i += 6
                    continue
                except ValueError:
                    pass
            out.append(nxt)
            i += 2
            continue
        out.append(text[i])
        i += 1
    return "".join(out)


def android_escape(text):
    out = []
    for ch in text:
        if ch == "\\":
            out.append("\\\\")
        elif ch == "\n":
            out.append("\\n")
        elif ch == "\t":
            out.append("\\t")
        elif ch == "\r":
            out.append("\\r")
        elif ch == "'":
            out.append("\\'")
        elif ch == '"':
            out.append('\\"')
        elif ch == "&":
            out.append("&amp;")
        elif ch == "<":
            out.append("&lt;")
        else:
            out.append(ch)
    return "".join(out)


def placeholders(text):
    return sorted(PH_RE.findall(text))


def language_tag(qual):
    if qual == "b+sr+Latn":
        return "sr-Latn"
    if qual == "b+ceb":
        return "ceb"
    if qual == "b+en+001":
        return "en-001"
    if qual == "b+es+419":
        return "es-419"
    if qual == "in":
        return "id"
    if "-r" in qual:
        lang, region = qual.split("-r", 1)
        return lang + "-" + region
    return qual


def plural_keywords(qual):
    loc = icu.Locale.forLanguageTag(language_tag(qual))
    rules = icu.PluralRules.forLocale(loc)
    found = [kw for kw in rules.getKeywords() if kw]
    return [q for q in Q_ORDER if q in found]


def show(value):
    if value is None:
        return ""
    if isinstance(value, dict):
        ordered = OrderedDict()
        for q in Q_ORDER:
            if q in value:
                ordered[q] = value[q]
        for q in sorted(value):
            if q not in ordered:
                ordered[q] = value[q]
        return json.dumps(ordered, ensure_ascii=False)
    return str(value)


def load_source(path):
    root = ET.parse(path).getroot()
    items = []
    by_key = {}
    for el in root:
        name = el.attrib.get("name")
        if el.tag == "string":
            value = android_unescape(el.text)
            items.append((name, value))
            by_key[name] = value
        elif el.tag == "plurals":
            quant = OrderedDict()
            for item in el:
                quant[item.attrib.get("quantity")] = android_unescape(item.text)
            items.append((name, quant))
            by_key[name] = quant
    return items, by_key


def read_json(path, issues, locale):
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        issues.append({
            "key": locale or path.name,
            "why": "missing",
            "old": "",
            "new": "",
            "locale": locale or path.name,
            "file": str(path),
        })
        issues[-1]["why"] = "unreadable: " + str(exc).splitlines()[0]
        return None
    if not isinstance(data, list):
        issues.append({
            "key": locale or path.name,
            "why": "extra",
            "old": "",
            "new": "",
            "locale": locale or path.name,
            "file": rel_file(path),
        })
        return None
    return data


def rel_file(path):
    path = Path(path)
    parts = path.parts
    if "i18n" in parts:
        i = parts.index("i18n")
        return "app/src/main/" + "/".join(parts[i:])
    if path.name == "build.gradle.kts":
        return "app/build.gradle.kts"
    return str(path)


def add(issues, key, why, old, new, locale, file):
    issues.append({
        "key": key,
        "why": why,
        "old": show(old) if not isinstance(old, str) else old,
        "new": show(new) if not isinstance(new, str) else new,
        "locale": locale,
        "file": file,
    })


def as_text_map(value, plural):
    if plural:
        if isinstance(value, dict):
            return value
        return None
    if isinstance(value, str):
        return value
    return None


def same_source(stored, current):
    if isinstance(current, dict):
        if not isinstance(stored, dict):
            return False
        if set(stored) != set(current):
            return False
        return all(stored[k] == current[k] for k in current)
    return isinstance(stored, str) and stored == current


def placeholder_lists(got, expected):
    got_list = placeholders(got) if isinstance(got, str) else []
    expected_list = placeholders(expected) if isinstance(expected, str) else []
    return "placeholder mismatch: %s vs %s" % (got_list, expected_list)


def check_texts(issues, key, text, current, locale, file, plural, required, old):
    if plural:
        got = text if isinstance(text, dict) else {}
        for quantity in required:
            if quantity not in got or not isinstance(got.get(quantity), str):
                add(issues, key, "missing plural quantity: " + quantity, old, current, locale, file)
                continue
            en_text = current[quantity] if quantity in current else current.get("other", "")
            if placeholders(got[quantity]) != placeholders(en_text):
                add(issues, key, placeholder_lists(got[quantity], en_text), old, current, locale, file)
    else:
        if not isinstance(text, str):
            add(issues, key, placeholder_lists("", current if isinstance(current, str) else ""), old, current, locale, file)
            return
        if placeholders(text) != placeholders(current):
            add(issues, key, placeholder_lists(text, current), old, current, locale, file)


def entries_by_key(data, issues, locale, file):
    found = {}
    for entry in data:
        if not isinstance(entry, dict) or not isinstance(entry.get("key"), str):
            add(issues, locale, "extra", "", "", locale, file)
            continue
        key = entry["key"]
        if key in found:
            add(issues, key, "duplicate", "", "", locale, file)
            continue
        found[key] = entry
    return found


def load_settings_gen(path):
    import importlib.util
    spec = importlib.util.spec_from_file_location("settings_tree_gen", path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def tokens_match(text, current, plural, required):
    if plural:
        if not isinstance(text, dict) or not isinstance(current, dict):
            return False
        for quantity in required:
            got = text.get(quantity)
            sample = current[quantity] if quantity in current else current.get("other", "")
            if not isinstance(got, str) or not isinstance(sample, str):
                return False
            if placeholders(got) != placeholders(sample):
                return False
        return True
    if not isinstance(text, str) or not isinstance(current, str):
        return False
    return placeholders(text) == placeholders(current)


def choose_packaged(entry, override_entry, current, plural, required):
    # An override with matching tokens replaces the catalog text.
    # A token-mismatched override is English, not the machine text.
    if override_entry is not None:
        if tokens_match(override_entry.get("text"), current, plural, required):
            return override_entry.get("text"), False
        return current, True
    if (
        entry is not None
        and same_source(entry.get("source"), current)
        and tokens_match(entry.get("text"), current, plural, required)
    ):
        return entry.get("text"), False
    return current, True


def check(strings_path, i18n_dir, locale_filters, target):
    i18n_dir = Path(i18n_dir)
    issues = []
    items, _by_key = load_source(strings_path)
    filters = list(locale_filters)
    target = list(target)
    expected = ["en"] + [loc for loc in target if loc != "en"]
    missing_filters = [loc for loc in expected if loc not in filters]
    extra_filters = [loc for loc in filters if loc not in expected]
    for loc in missing_filters:
        add(issues, loc, "locale missing from localeFilters", "", "", loc, "app/build.gradle.kts")
    for loc in extra_filters:
        add(issues, loc, "extra", "", "", loc, "app/build.gradle.kts")
    if len(filters) != len(set(filters)):
        add(issues, "localeFilters", "duplicate", "", "", "en", "app/build.gradle.kts")

    keywords = {loc: plural_keywords(loc) for loc in target}
    machines = {}
    overrides = {}
    if not i18n_dir.is_dir():
        add(issues, "i18n", "missing", "", "", "en", "app/src/main/i18n")
        return issues, {}, 0, 0
    for path in sorted(i18n_dir.iterdir()):
        if not path.is_file():
            add(issues, path.name, "extra", "", "", path.name, rel_file(path))
            continue
        name = path.name
        if name == "keep-terms.txt":
            continue
        if name.endswith(".override.json"):
            loc = name[: -len(".override.json")]
            if loc not in target:
                add(issues, loc, "extra", "", "", loc, rel_file(path))
                continue
            data = read_json(path, issues, loc)
            if data is not None:
                overrides[loc] = (path, data)
        elif name.endswith(".json"):
            loc = name[: -len(".json")]
            if loc not in target:
                add(issues, loc, "extra", "", "", loc, rel_file(path))
                continue
            data = read_json(path, issues, loc)
            if data is not None:
                machines[loc] = (path, data)
        else:
            add(issues, name, "extra", "", "", name, rel_file(path))

    generated = {}
    fallback_keys = set()
    for loc in target:
        file = "app/src/main/i18n/" + loc + ".json"
        pair = machines.get(loc)
        found = {}
        if pair is not None:
            _path, data = pair
            found = entries_by_key(data, issues, loc, file)
        override_file = "app/src/main/i18n/" + loc + ".override.json"
        override_found = {}
        if loc in overrides:
            _opath, odata = overrides[loc]
            override_found = entries_by_key(odata, issues, loc, override_file)
        lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
        required = keywords[loc]
        expect = []
        for key, current in items:
            plural = isinstance(current, dict)
            chosen, used_english = choose_packaged(
                found.get(key), override_found.get(key), current, plural, required
            )
            if used_english:
                fallback_keys.add(key)
            if plural:
                emitted = OrderedDict()
                lines.append('    <plurals name="%s">' % key)
                for quantity in required:
                    if isinstance(chosen, dict) and isinstance(chosen.get(quantity), str):
                        value = chosen[quantity]
                    elif isinstance(current, dict) and isinstance(current.get(quantity), str):
                        value = current[quantity]
                    elif isinstance(current, dict) and isinstance(current.get("other"), str):
                        value = current["other"]
                    else:
                        value = ""
                    emitted[quantity] = value
                    lines.append('        <item quantity="%s">%s</item>' % (quantity, android_escape(value)))
                lines.append("    </plurals>")
                expect.append((key, emitted))
            else:
                if isinstance(chosen, str):
                    value = chosen
                elif isinstance(current, str):
                    value = current
                else:
                    value = ""
                lines.append('    <string name="%s">%s</string>' % (key, android_escape(value)))
                expect.append((key, value))
        lines.append("</resources>")
        xml = "\n".join(lines) + "\n"
        parsed = round_trip(xml)
        if len(parsed) != len(expect):
            add(issues, loc, "changed", "", "", loc, file)
        else:
            for (name, value), (want_name, want_value) in zip(parsed, expect):
                if name != want_name or value != want_value:
                    add(issues, want_name, "changed", show(value), show(want_value), loc, file)
                    break
        generated[loc] = xml
    return issues, generated, len(items), len(fallback_keys)


def issue_reason(key, why):
    if why == "changed":
        return "source text differs for %s" % key
    if why == "missing":
        return "key missing: %s" % key
    if why == "extra":
        return "extra key: %s" % key
    if why.startswith("placeholder mismatch"):
        detail = why[len("placeholder mismatch"):].lstrip(": ")
        if detail:
            return "placeholder mismatch for %s: %s" % (key, detail)
        return "placeholder mismatch for %s" % key
    return "%s for %s" % (why, key)


def format_issues(issues):
    groups = OrderedDict()
    for item in issues:
        key = (item["key"], item["why"], item["old"], item["new"])
        bucket = groups.get(key)
        if bucket is None:
            bucket = {"locales": [], "files": []}
            groups[key] = bucket
        if item["locale"] not in bucket["locales"]:
            bucket["locales"].append(item["locale"])
        if item["file"] not in bucket["files"]:
            bucket["files"].append(item["file"])
    first = None
    lines = []
    for (key, why, old, new), bucket in groups.items():
        reason = issue_reason(key, why)
        if first is None:
            first = reason
        lines.append("key: " + key)
        lines.append("why: " + reason)
        lines.append("old: " + old)
        lines.append("new: " + new)
        lines.append("locales: " + ", ".join(bucket["locales"]))
        lines.append("files: " + ", ".join(bucket["files"]))
        lines.append("")
    lines = [first or "translation check failed", ""] + lines
    lines.append("Rules:")
    lines.append("- keep every placeholder and format argument exactly as in the en-US text")
    lines.append("- set each source to the new en-US text, exactly")
    lines.append("- delete extra entries")
    lines.append("- change no other entry")
    lines.append("- never edit an .override.json file")
    return "\n".join(lines) + "\n"


def round_trip(xml_text):
    root = ET.fromstring(xml_text)
    seen = []
    for el in root:
        if el.tag == "string":
            seen.append((el.attrib["name"], android_unescape(el.text)))
        else:
            quant = OrderedDict()
            for item in el:
                quant[item.attrib["quantity"]] = android_unescape(item.text)
            seen.append((el.attrib["name"], quant))
    return seen



def main(argv):
    # --english-only is ignored. Locale xml is still written.
    args = [argv[0]] + [arg for arg in argv[1:] if arg != "--english-only"]
    if len(args) not in (5, 8):
        print(
            "usage: i18n_check.py strings.xml i18n_dir out_dir locale,filters [tree.json bindings.json gen.py]",
            file=sys.stderr,
        )
        return 2
    strings_path, i18n_dir, out_dir, filter_arg = args[1:5]
    if len(args) == 8:
        tree_path, binding_path, gen_path = args[5:]
        gen = load_settings_gen(gen_path)
        # Repo bindings are written by ./build_app before the commit, not by this task.
        gen.align_display_english(tree_path, strings_path, binding_path, write_bindings=False)
    filters = [part for part in filter_arg.split(",") if part]
    issues, generated, _string_count, fallback_count = check(
        strings_path, i18n_dir, filters, TARGET
    )
    if len(TARGET) != 106:
        issues.append({
            "key": "locales",
            "why": "missing",
            "old": "",
            "new": "",
            "locale": "en",
            "file": "app/build.gradle.kts",
        })
    if issues:
        sys.stdout.write(format_issues(issues))
        return 1
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    for loc, xml_text in generated.items():
        folder = out / ("values-" + loc)
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "strings.xml").write_text(xml_text, encoding="utf-8")
    print("i18n fallback: %d" % fallback_count)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
"""

abstract class GenerateI18nTask : DefaultTask() {
    @get:InputFile
    abstract val stringsFile: RegularFileProperty

    @get:InputDirectory
    abstract val i18nDir: DirectoryProperty

    @get:Input
    abstract val python: Property<String>

    @get:Input
    abstract val localeFilters: ListProperty<String>

    @get:InputFile
    abstract val treeFile: RegularFileProperty

    @get:InputFile
    abstract val bindingFile: RegularFileProperty

    @get:InputFile
    abstract val settingsScript: RegularFileProperty

    @get:OutputDirectory
    abstract val resOut: DirectoryProperty

    @TaskAction
    fun generate() {
        val script = temporaryDir.resolve("i18n_check.py")
        script.writeText(python.get())
        val command = mutableListOf(
            "python3",
            script.absolutePath,
            stringsFile.get().asFile.absolutePath,
            i18nDir.get().asFile.absolutePath,
            resOut.get().asFile.absolutePath,
            localeFilters.get().joinToString(","),
            treeFile.get().asFile.absolutePath,
            bindingFile.get().asFile.absolutePath,
            settingsScript.get().asFile.absolutePath,
        )
        val proc = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = proc.inputStream.bufferedReader().readText()
        val code = proc.waitFor()
        if (code != 0) throw GradleException(output.ifBlank { "generateAppI18n failed" })
        if (output.isNotBlank()) println(output.trim())
    }
}

abstract class GenerateEnglishTask : DefaultTask() {
    @get:InputFile
    abstract val scriptFile: RegularFileProperty

    @get:InputDirectory
    abstract val sourceDir: DirectoryProperty

    @get:InputFile
    abstract val catalogFile: RegularFileProperty

    @get:InputFile
    abstract val treeFile: RegularFileProperty

    @get:InputFile
    abstract val bindingFile: RegularFileProperty

    @get:InputFile
    abstract val settingsScript: RegularFileProperty

    @get:Input
    abstract val side: Property<String>

    @get:OutputDirectory
    abstract val resOut: DirectoryProperty

    @get:OutputDirectory
    abstract val ktOut: DirectoryProperty

    @TaskAction
    fun generate() {
        val command = listOf(
            "python3",
            scriptFile.get().asFile.absolutePath,
            resOut.get().asFile.absolutePath,
            ktOut.get().asFile.absolutePath,
            side.get(),
        )
        val proc = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = proc.inputStream.bufferedReader().readText()
        val code = proc.waitFor()
        if (code != 0) throw GradleException(output.ifBlank { "generateEnglish failed" })
        if (output.isNotBlank()) println(output.trim())
    }
}

fun registerEnglish(taskName: String, sideName: String) = tasks.register<GenerateEnglishTask>(taskName) {
    scriptFile.set(file("gen-english.py"))
    sourceDir.set(file("src"))
    catalogFile.set(file("src/main/i18n/af.json"))
    treeFile.set(file("src/main/assets/settings-tree.json"))
    bindingFile.set(file("settings-display-bindings.json"))
    settingsScript.set(file("gen-settings-tree.py"))
    side.set(sideName)
    resOut.set(layout.buildDirectory.dir("generated/english/$sideName/res"))
    ktOut.set(layout.buildDirectory.dir("generated/english/$sideName/kotlin"))
}

fun registerI18n(taskName: String, sideName: String, englishTask: TaskProvider<GenerateEnglishTask>) =
    tasks.register<GenerateI18nTask>(taskName) {
        dependsOn(englishTask)
        stringsFile.set(layout.buildDirectory.file("generated/english/$sideName/res/values/strings.xml"))
        i18nDir.set(file("src/main/i18n"))
        python.set(i18nPython)
        localeFilters.set(listOf("en") + i18nLocales)
        treeFile.set(file("src/main/assets/settings-tree.json"))
        bindingFile.set(file("settings-display-bindings.json"))
        settingsScript.set(file("gen-settings-tree.py"))
        resOut.set(layout.buildDirectory.dir("generated/i18n/$sideName/res"))
    }

// Writes en-US strings.xml and StringCatalog from S, the plural helper, and the settings tree.
// Sideload and play each get the sentences defined on that side. generateEnglish also runs the
// play split, so either contaminated catalog fails this task.
val generateEnglishPlay = registerEnglish("generateEnglishPlay", "play")
val generateEnglish = registerEnglish("generateEnglish", "sideload")
generateEnglish.configure { dependsOn(generateEnglishPlay) }

// Packages the committed catalog into values-<locale>/strings.xml. No translator. A miss stays English.
// A locale string is packaged only when that side's English file has the key.
val generateAppI18n = registerI18n("generateAppI18n", "sideload", generateEnglish)
val generateAppI18nPlay = registerI18n("generateAppI18nPlay", "play", generateEnglishPlay)

generateSettingsTree.configure { dependsOn(generateAppI18n) }

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(generateAppI18n)
    dependsOn(generateAppI18nPlay)
}

androidComponents {
    onVariants { variant ->
        val play = variant.name.startsWith("play")
        val english = if (play) generateEnglishPlay else generateEnglish
        val i18n = if (play) generateAppI18nPlay else generateAppI18n
        variant.sources.res?.addGeneratedSourceDirectory(english) { it.resOut }
        variant.sources.kotlin?.addGeneratedSourceDirectory(english) { it.ktOut }
        variant.sources.res?.addGeneratedSourceDirectory(i18n) { it.resOut }
    }
}
