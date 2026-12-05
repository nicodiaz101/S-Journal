package com.example.s_journal.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Automated guardrail tests enforcing One UI 9 v2 architecture rules:
 * - Zero network permissions on `main`, allowBackup="false"
 * - Exact EN/ES strings.xml parity & format placeholder match
 * - 100% Kotlin (zero .java files)
 * - Strict ban on Material Icons, Material Switch, TopAppBar, NavigationRail, ModalNavigationDrawer,
 *   legacy oneuiproject icons, and hardcoded Color(0x...) outside core/designsystem and core/ink
 * - Room v2 schema exported with required indices
 */
class ProjectGuardrailsTest {

    private fun resolveAppDir(): File {
        val currentDir = File(System.getProperty("user.dir") ?: ".")
        return if (currentDir.name == "app" && File(currentDir, "src/main").exists()) {
            currentDir
        } else {
            File(currentDir, "app")
        }
    }

    @Test
    fun manifest_neverRequestsInternetPermission_and_disablesBackup() {
        val manifestFile = File(resolveAppDir(), "src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())

        val content = manifestFile.readText()
        assertFalse(
            "Main branch must NEVER declare INTERNET permission",
            content.contains("android.permission.INTERNET")
        )
        assertFalse(
            "Main branch must NEVER declare ACCESS_NETWORK_STATE permission",
            content.contains("android.permission.ACCESS_NETWORK_STATE")
        )
        assertFalse(
            "App must not request legacy external storage permissions",
            content.contains("READ_EXTERNAL_STORAGE") || content.contains("WRITE_EXTERNAL_STORAGE")
        )
        assertTrue(
            "AndroidManifest.xml must explicitly set android:allowBackup=\"false\"",
            content.contains("android:allowBackup=\"false\"")
        )
    }

    @Test
    fun stringsXml_englishAndSpanish_haveExactSameKeysAndFormatArgs() {
        val enFile = File(resolveAppDir(), "src/main/res/values/strings.xml")
        val esFile = File(resolveAppDir(), "src/main/res/values-es/strings.xml")

        assertTrue("Default strings.xml must exist", enFile.exists())
        assertTrue("Spanish strings.xml must exist", esFile.exists())

        val enStrings = parseStringsXml(enFile)
        val esStrings = parseStringsXml(esFile)

        val missingInEs = enStrings.keys - esStrings.keys
        val extraInEs = esStrings.keys - enStrings.keys

        assertTrue("Spanish strings.xml is missing keys: $missingInEs", missingInEs.isEmpty())
        assertTrue("Spanish strings.xml has extra keys: $extraInEs", extraInEs.isEmpty())

        val formatSpecifierRegex = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[bBhHsScCdoxXeEfgGaAtT%]")
        for ((key, enValue) in enStrings) {
            val esValue = esStrings[key].orEmpty()
            assertTrue("English string '$key' must not be blank", enValue.isNotBlank())
            assertTrue("Spanish string '$key' must not be blank", esValue.isNotBlank())

            val enPlaceholders = formatSpecifierRegex.findAll(enValue).map { it.value }.toList()
            val esPlaceholders = formatSpecifierRegex.findAll(esValue).map { it.value }.toList()
            assertEquals("Format placeholders mismatch for '$key'", enPlaceholders, esPlaceholders)
        }
    }

    @Test
    fun sourceCode_containsZeroJavaFilesInMain() {
        val mainJavaDir = File(resolveAppDir(), "src/main/java")
        assertTrue("src/main/java directory must exist", mainJavaDir.exists())

        val javaFiles = mainJavaDir.walkTopDown()
            .filter { it.isFile && it.extension.equals("java", ignoreCase = true) }
            .map { it.relativeTo(mainJavaDir).path }
            .toList()

        assertTrue("100% Kotlin required, found Java files: $javaFiles", javaFiles.isEmpty())
    }

    @Test
    fun sourceCode_forbidsIntrusiveMaterialControlsAndOldIcons() {
        val mainJavaDir = File(resolveAppDir(), "src/main/java")
        val forbiddenPatterns = listOf(
            "androidx.compose.material.icons",
            "androidx.compose.material3.Switch",
            "androidx.compose.material3.TopAppBar",
            "androidx.compose.material3.LargeTopAppBar",
            "androidx.compose.material3.MediumTopAppBar",
            "androidx.compose.material3.NavigationRail",
            "androidx.compose.material3.ModalNavigationDrawer",
            "io.github.oneuiproject"
        )

        val violations = mutableListOf<String>()
        mainJavaDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val relPath = file.relativeTo(mainJavaDir).path
                file.readLines().forEachIndexed { idx, line ->
                    for (pattern in forbiddenPatterns) {
                        if (line.contains(pattern)) {
                            violations.add("$relPath:${idx + 1} -> forbidden '$pattern'")
                        }
                    }
                }
            }

        assertTrue(
            "One UI 9 Design System violation — forbidden Material/old-icon references:\n" +
                violations.joinToString("\n"),
            violations.isEmpty()
        )
    }

    @Test
    fun featureUi_doesNotContainHardcodedHexColors() {
        val featureDir = File(resolveAppDir(), "src/main/java/com/example/s_journal/feature")
        if (!featureDir.exists()) return

        val hardcodedColorRegex = Regex("""\bColor\s*\(\s*0x[0-9A-Fa-f]{6,8}\s*\)""")
        val violations = mutableListOf<String>()

        featureDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val relPath = file.relativeTo(featureDir).path
                file.readLines().forEachIndexed { index, line ->
                    if (hardcodedColorRegex.containsMatchIn(line)) {
                        violations.add("$relPath:${index + 1} -> ${line.trim()}")
                    }
                }
            }

        assertTrue(
            "Hardcoded Color(0x...) found in feature/ files (use OneUiTheme.colors instead):\n" +
                violations.joinToString("\n"),
            violations.isEmpty()
        )
    }

    @Test
    fun domainLayer_hasZeroAndroidUiOrRoomDependencies() {
        val domainDir = File(resolveAppDir(), "src/main/java/com/example/s_journal/domain")
        if (!domainDir.exists()) return

        val forbidden = listOf("import androidx.room", "import androidx.compose", "import android.")
        val violations = mutableListOf<String>()

        domainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val relPath = file.relativeTo(domainDir).path
                file.readLines().forEachIndexed { index, line ->
                    for (prefix in forbidden) {
                        if (line.startsWith(prefix)) {
                            violations.add("$relPath:${index + 1} -> $line")
                        }
                    }
                }
            }

        assertTrue("Domain layer must stay pure Kotlin:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun roomSchema_v2_isExportedWithJournalsAndEntriesTables() {
        val schemaFile = File(
            resolveAppDir(),
            "schemas/com.example.s_journal.data.local.database.SJournalDatabase/1.json"
        )
        assertTrue("Room exported schema 1.json must exist at ${schemaFile.absolutePath}", schemaFile.exists())

        val json = schemaFile.readText()
        assertTrue("Schema must define journals table", json.contains("\"tableName\": \"journals\""))
        assertTrue("Schema must define journal_entries table", json.contains("\"tableName\": \"journal_entries\""))
        assertTrue(
            "Schema must define composite index on (journal_id, date_epoch_day, is_deleted)",
            json.contains("index_journal_entries_journal_id_date_epoch_day_is_deleted")
        )
    }

    private fun parseStringsXml(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        doc.documentElement.normalize()
        val nodes = doc.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i)
            val nameAttr = element.attributes?.getNamedItem("name")?.nodeValue
            if (!nameAttr.isNullOrBlank()) {
                result[nameAttr] = element.textContent ?: ""
            }
        }
        return result
    }
}
