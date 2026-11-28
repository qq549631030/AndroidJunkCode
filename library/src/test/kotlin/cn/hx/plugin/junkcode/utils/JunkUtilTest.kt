package cn.hx.plugin.junkcode.utils

import cn.hx.plugin.junkcode.ext.JunkCodeConfig
import org.gradle.api.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class JunkUtilTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun generatesOnlyDefaultRulesWhenDictionaryIsDisabledByDefault() {
        val rulesFile = temporaryFolder.root.resolve("debug/proguard-rules.pro")

        JunkUtil.generateProguard(rulesFile, listOf("example.junk"), JunkCodeConfig("debug"))

        assertEquals(listOf("-keep class example.junk.**{*;}"), rulesFile.readLines())
        assertEquals(setOf(rulesFile.name), rulesFile.parentFile.list()?.toSet())
    }

    @Test
    fun generatesSharedDictionaryAndDefaultRulesWhenEnabled() {
        val rulesFile = temporaryFolder.root.resolve("debug/proguard-rules.pro")
        val config = JunkCodeConfig("debug").apply { generateObfuscationDictionary = true }

        JunkUtil.generateProguard(rulesFile, listOf("example.junk"), config)

        assertDictionaryOutputs(rulesFile, "-keep class example.junk.**{*;}")
    }

    @Test
    fun keepsDictionaryRulesWhenUsingCustomCreator() {
        val rulesFile = temporaryFolder.root.resolve("release/proguard-rules.pro")
        val config = JunkCodeConfig("release").apply {
            generateObfuscationDictionary = true
            proguardCreator = Action { args ->
                args.v2.setLength(0)
                args.v2.append("-keepnames class ${args.v1.single()}.**")
            }
        }

        JunkUtil.generateProguard(rulesFile, listOf("example.custom"), config)

        assertDictionaryOutputs(rulesFile, "-keepnames class example.custom.**")
    }

    private fun assertDictionaryOutputs(rulesFile: File, keepRule: String) {
        assertEquals(
            listOf(
                "-obfuscationdictionary dict.txt",
                "-classobfuscationdictionary dict.txt",
                "-packageobfuscationdictionary dict.txt",
                keepRule
            ),
            rulesFile.readLines()
        )
        assertEquals(setOf(rulesFile.name, "dict.txt"), rulesFile.parentFile.list()?.toSet())
        val entries = rulesFile.resolveSibling("dict.txt").readLines()
        assertEquals(10_000, entries.size)
        assertEquals(entries.size, entries.toSet().size)
        val identifier = Regex("[a-z]+")
        assertTrue(entries.all(identifier::matches))
    }
}
