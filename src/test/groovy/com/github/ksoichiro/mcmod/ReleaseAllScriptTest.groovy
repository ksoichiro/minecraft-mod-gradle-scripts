package com.github.ksoichiro.mcmod

import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir

// ProjectBuilder cannot apply script files, so the legacy scripts need a real build.
class ReleaseAllScriptTest extends Specification {

    @TempDir
    File projectDir

    def "releaseAll runs only the applied release tasks"() {
        given:
        new File(projectDir, 'settings.gradle').text = "rootProject.name = 'testmod'\n"
        new File(projectDir, 'build.gradle').text = scripts.collect {
            "apply from: '${new File(it).absoluteFile.toURI()}'\n"
        }.join('')

        when:
        // Dry run: executing the release tasks would upload to the real platforms.
        def result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withArguments('releaseAll', '--dry-run')
                .build()

        then:
        result.output.findAll(/(?m)^:(\w+) SKIPPED/) { it[1] } as Set == expected as Set

        where:
        scripts                                                  | expected
        ['release-modrinth.gradle', 'release-curseforge.gradle'] | ['releaseModrinth', 'releaseCurseForge', 'releaseAll']
        ['release-curseforge.gradle', 'release-modrinth.gradle'] | ['releaseModrinth', 'releaseCurseForge', 'releaseAll']
        ['release-modrinth.gradle']                              | ['releaseModrinth', 'releaseAll']
        ['release-curseforge.gradle']                            | ['releaseCurseForge', 'releaseAll']
    }
}
