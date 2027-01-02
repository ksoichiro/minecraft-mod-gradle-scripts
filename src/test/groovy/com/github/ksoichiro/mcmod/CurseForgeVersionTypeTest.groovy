package com.github.ksoichiro.mcmod

import groovy.json.JsonOutput
import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir
import spock.lang.Unroll

class CurseForgeVersionTypeTest extends Specification {

    // [Minecraft version, registered type names, expected type name]
    static final CASES = [
            // Only the major is registered, without the prefix
            ['26.4.1', ['26.4'], '26.4'],
            ['26.4.1', ['26.4', '26.4.1'], '26.4.1'],
            ['26.4.1', ['26.4', '26.4.1', 'Minecraft 26.4'], 'Minecraft 26.4'],
            ['26.4.1', ['26.4', '26.4.1', 'Minecraft 26.4', 'Minecraft 26.4.1'], 'Minecraft 26.4.1'],
            ['1.21.1', ['1.21', 'Minecraft 1.20', 'Minecraft 1.21'], 'Minecraft 1.21'],
            ['26.1', ['Minecraft 1.21', 'Minecraft 26.1'], 'Minecraft 26.1'],
            ['26.2', ['Minecraft 26.1', '26.2'], '26.2'],
            ['26.4.1', ['Minecraft 26.3', '26.2', 'Environment'], null],
    ]

    @TempDir
    File projectDir

    @Unroll
    def "plugin: #gameVersion in #names picks #expected"() {
        expect:
        VersionUtils.findMinecraftVersionTypeId(types(names), gameVersion) == expected

        where:
        [gameVersion, names, expected] << CASES
    }

    // ProjectBuilder cannot apply script files, so the legacy script needs a real build.
    def "script picks the same types as the plugin"() {
        given:
        new File(projectDir, 'settings.gradle').text = "rootProject.name = 'testmod'\n"
        new File(projectDir, 'cases.json').text =
                JsonOutput.toJson(CASES.collect { [version: it[0], types: types(it[1])] })
        new File(projectDir, 'build.gradle').text = """
            apply from: '${new File('version-utils.gradle').absoluteFile.toURI()}'
            new groovy.json.JsonSlurper().parse(file('cases.json')).each {
                println "picked=" + ext.findMinecraftVersionTypeId.call(it.types, it.version)
            }
        """

        when:
        def result = GradleRunner.create().withProjectDir(projectDir).withArguments('help').build()

        then:
        result.output.findAll(/(?m)^picked=(.*)$/) { it[1] } == CASES.collect { it[2].toString() }
    }

    // The name doubles as the ID, so a failure shows which type was picked.
    private static List types(List names) {
        names.collect { [id: it, name: it] }
    }
}
