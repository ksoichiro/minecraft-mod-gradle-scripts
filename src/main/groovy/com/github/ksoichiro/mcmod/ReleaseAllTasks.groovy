package com.github.ksoichiro.mcmod

import org.gradle.api.Project

class ReleaseAllTasks {
    static void register(Project project, McmodExtension ext) {
        project.tasks.register('releaseAll') {
            group = ext.projectDisplayName.toLowerCase() + ' release'
            description = 'Release JARs to all configured platforms'

            if (ext.releaseModrinth.enabled) {
                dependsOn 'releaseModrinth'
            }
            if (ext.releaseCurseForge.enabled) {
                dependsOn 'releaseCurseForge'
            }
        }
    }
}
